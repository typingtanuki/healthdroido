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
    fun capturesMultipleQrSymbolsInPrintedOrderIncludingRotatedFrames() {
        val first = "JAHISTC07,1\r\n5,20261013,1\r\n51"
        val second = ",すぎのこクリニック,14,1,5211040,1\r\n201,1,テスト薬,10,g,4,12345,1\r\n"
        val source = source(listOf(first, second))
        assertEquals(listOf(first, second), decodeMedicationQrCodes(source))
        assertEquals(listOf(first, second), decodeMedicationQrCodes(rotateCounterClockwise(source), 90))
    }

    private fun rotateCounterClockwise(source: PlanarYUVLuminanceSource): PlanarYUVLuminanceSource {
        val rotatedWidth = source.height
        val rotatedHeight = source.width
        val original = source.matrix
        val rotated = ByteArray(original.size)
        for (y in 0 until source.height) {
            for (x in 0 until source.width) {
                val newX = y
                val newY = source.width - 1 - x
                rotated[newY * rotatedWidth + newX] = original[y * source.width + x]
            }
        }
        return PlanarYUVLuminanceSource(rotated, rotatedWidth, rotatedHeight, 0, 0, rotatedWidth, rotatedHeight, false)
    }

    private fun source(payloads: List<String>): PlanarYUVLuminanceSource {
        val size = 300
        val gap = 24
        val matrices =
            payloads.map { payload ->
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
