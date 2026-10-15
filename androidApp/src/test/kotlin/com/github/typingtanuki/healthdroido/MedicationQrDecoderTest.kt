package com.github.typingtanuki.healthdroido

import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.qrcode.QRCodeWriter
import kotlin.test.Test
import kotlin.test.assertEquals

class MedicationQrDecoderTest {
    @Test
    fun decodesShiftJisJahisPayload() {
        val payload = "JAHISTC08,1\n201,1,テスト薬,1,錠,1,,1"
        assertEquals(setOf(payload), decodeMedicationQrCodes(source(listOf(payload))).toSet())
    }

    @Test
    fun capturesMultipleQrSymbolsFromOneImage() {
        val first = "JAHISTC08,1\n911,12345678901234,2,1"
        val second = "JAHISTC08,1\n911,12345678901234,2,2"
        assertEquals(setOf(first, second), decodeMedicationQrCodes(source(listOf(first, second))).toSet())
    }

    private fun source(payloads: List<String>): PlanarYUVLuminanceSource {
        val size = 300
        val gap = 24
        val matrices = payloads.map { payload ->
            QRCodeWriter().encode(
                payload,
                BarcodeFormat.QR_CODE,
                size,
                size,
                mapOf(EncodeHintType.CHARACTER_SET to "Shift_JIS"),
            )
        }
        val width = size * matrices.size + gap * (matrices.size - 1)
        val luminance = ByteArray(width * size) { 0xFF.toByte() }
        matrices.forEachIndexed { codeIndex, matrix ->
            for (y in 0 until size) {
                for (x in 0 until size) {
                    if (matrix.get(x, y)) luminance[y * width + codeIndex * (size + gap) + x] = 0
                }
            }
        }
        return PlanarYUVLuminanceSource(luminance, width, size, 0, 0, width, size, false)
    }
}
