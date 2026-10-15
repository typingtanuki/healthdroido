package com.github.typingtanuki.healthdroido

import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.LuminanceSource
import com.google.zxing.MultiFormatReader
import com.google.zxing.NotFoundException
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.multi.GenericMultipleBarcodeReader

fun decodeMedicationQrCodes(source: LuminanceSource): List<String> {
    val hints = mapOf(
        DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
        DecodeHintType.CHARACTER_SET to "Shift_JIS",
        DecodeHintType.TRY_HARDER to true,
    )
    val reader = MultiFormatReader()
    return try {
        GenericMultipleBarcodeReader(reader)
            .decodeMultiple(BinaryBitmap(HybridBinarizer(source)), hints)
            .map { it.text }
            .distinct()
    } catch (_: NotFoundException) {
        emptyList()
    } finally {
        reader.reset()
    }
}
