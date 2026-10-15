package com.github.typingtanuki.healthdroido

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.SystemClock
import android.util.Size
import android.view.Surface
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.zxing.PlanarYUVLuminanceSource
import java.util.concurrent.Executors

class MedicationQrScannerActivity : ComponentActivity() {
    companion object {
        const val EXTRA_PAYLOADS = "medication_qr_payloads"
        const val EXTRA_ALLOW_CONTINUATION = "allow_jahis_qr_continuation"
    }

    private val cameraPermissionRequest = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) startCamera() else cameraMessage = "Camera permission is needed to scan medication QR codes."
    }
    private val cameraExecutor = Executors.newSingleThreadExecutor()
    private val capturedLock = Any()
    private val capturedPayloads = linkedSetOf<String>()
    private lateinit var previewView: PreviewView
    private var cameraProvider: ProcessCameraProvider? = null
    private var scannedPayloads by mutableStateOf(emptyList<String>())
    private var cameraMessage by mutableStateOf("Requesting camera permission…")
    private var sawOtherQr by mutableStateOf(false)
    private var lastAnalyzedAt = 0L
    private var allowContinuation = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        allowContinuation = intent.getBooleanExtra(EXTRA_ALLOW_CONTINUATION, false)
        previewView = PreviewView(this).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
        setContent {
            val black = Color(0xFF080B08)
            val gold = Color(0xFFFFC84A)
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = gold,
                    onPrimary = black,
                    background = black,
                    onBackground = Color.White,
                    surface = black,
                    onSurface = Color.White,
                ),
            ) {
                Box(Modifier.fillMaxSize()) {
                    AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
                    Column(
                        Modifier.align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(black.copy(alpha = 0.88f))
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("Scan medication QR codes", style = MaterialTheme.typography.titleLarge)
                        Text("Start with the JAHIS header symbol. Hold split symbols in view or scan them in printed order; no zoom is applied.")
                        Text(
                            when {
                                scannedPayloads.isNotEmpty() -> "${scannedPayloads.size} distinct QR part(s) captured."
                                sawOtherQr -> "No JAHIS header found. Start with the first printed symbol."
                                else -> cameraMessage
                            },
                            color = gold,
                        )
                        if (ContextCompat.checkSelfPermission(this@MedicationQrScannerActivity, Manifest.permission.CAMERA) !=
                            PackageManager.PERMISSION_GRANTED
                        ) {
                            Button(
                                onClick = { cameraPermissionRequest.launch(Manifest.permission.CAMERA) },
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text("Allow camera") }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { setResult(RESULT_CANCELED); finish() }, modifier = Modifier.weight(1f)) {
                                Text("Cancel")
                            }
                            Button(
                                onClick = ::returnScannedPayloads,
                                enabled = scannedPayloads.isNotEmpty(),
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = gold, contentColor = black),
                            ) { Text(if (scannedPayloads.size == 1) "Use 1 code" else "Use ${scannedPayloads.size} codes") }
                        }
                    }
                }
            }
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            startCamera()
        } else {
            cameraPermissionRequest.launch(Manifest.permission.CAMERA)
        }
    }

    private fun startCamera() {
        cameraMessage = "Starting camera…"
        val providerFuture = ProcessCameraProvider.getInstance(this)
        providerFuture.addListener({
            val provider = runCatching { providerFuture.get() }.getOrElse {
                cameraMessage = "Camera could not be started: ${it.localizedMessage ?: "unavailable"}"
                return@addListener
            }
            cameraProvider = provider
            val rotation = previewView.display?.rotation ?: Surface.ROTATION_0
            val preview = Preview.Builder().setTargetRotation(rotation).build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }
            val resolutionSelector = ResolutionSelector.Builder()
                .setAspectRatioStrategy(AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY)
                .setResolutionStrategy(
                    ResolutionStrategy(Size(1920, 1080), ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER),
                )
                .build()
            val analysis = ImageAnalysis.Builder()
                .setTargetRotation(rotation)
                .setResolutionSelector(resolutionSelector)
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
            analysis.setAnalyzer(cameraExecutor, ::analyzeFrame)
            try {
                provider.unbindAll()
                provider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
                cameraMessage = "Camera ready. Point it at the QR symbol(s)."
            } catch (error: Exception) {
                cameraMessage = "Camera could not be started: ${error.localizedMessage ?: "unavailable"}"
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun analyzeFrame(imageProxy: ImageProxy) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastAnalyzedAt < 150L) {
            imageProxy.close()
            return
        }
        lastAnalyzedAt = now
        try {
            val source = imageProxy.yPlaneSource() ?: return
            val decoded = decodeMedicationQrCodes(source, imageProxy.imageInfo.rotationDegrees)
            val hasJahisHeader = decoded.any { it.startsWith("JAHISTC") }
            val hasStartedDataset = synchronized(capturedLock) { capturedPayloads.isNotEmpty() }
            val found = if (hasJahisHeader || hasStartedDataset || allowContinuation) decoded else emptyList()
            val allPayloads = synchronized(capturedLock) {
                capturedPayloads.addAll(found)
                capturedPayloads.toList()
            }
            runOnUiThread {
                if (!isFinishing) {
                    scannedPayloads = allPayloads
                    if (decoded.isNotEmpty() && found.isEmpty()) sawOtherQr = true
                }
            }
        } catch (error: Exception) {
            runOnUiThread {
                if (!isFinishing) cameraMessage = "QR scan failed: ${error.localizedMessage ?: "try again"}"
            }
        } finally {
            imageProxy.close()
        }
    }

    private fun ImageProxy.yPlaneSource(): PlanarYUVLuminanceSource? {
        val plane = planes.firstOrNull() ?: return null
        val imageWidth = this.width
        val imageHeight = this.height
        val buffer = plane.buffer.duplicate()
        val start = buffer.position()
        val bytes = ByteArray(imageWidth * imageHeight)
        for (row in 0 until imageHeight) {
            for (column in 0 until imageWidth) {
                val index = start + row * plane.rowStride + column * plane.pixelStride
                if (index >= buffer.limit()) return null
                bytes[row * imageWidth + column] = buffer.get(index)
            }
        }
        return PlanarYUVLuminanceSource(bytes, imageWidth, imageHeight, 0, 0, imageWidth, imageHeight, false)
    }

    private fun returnScannedPayloads() {
        val payloads = synchronized(capturedLock) { ArrayList(capturedPayloads) }
        if (payloads.isEmpty()) return
        setResult(RESULT_OK, Intent().putStringArrayListExtra(EXTRA_PAYLOADS, payloads))
        finish()
    }

    override fun onDestroy() {
        cameraProvider?.unbindAll()
        cameraExecutor.shutdown()
        super.onDestroy()
    }
}
