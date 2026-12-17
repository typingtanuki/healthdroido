package com.github.typingtanuki.healthdroido

import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.LuminanceSource
import com.google.zxing.MultiFormatReader
import com.google.zxing.NotFoundException
import com.google.zxing.Result
import com.google.zxing.ResultPoint
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.multi.GenericMultipleBarcodeReader

fun decodeMedicationQrCodes(
    source: LuminanceSource,
    rotationDegrees: Int = 0,
): List<String> {
    val rotation = rotationDegrees.mod(360)
    val hints =
        mapOf(
            DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
            DecodeHintType.CHARACTER_SET to "Shift_JIS",
            DecodeHintType.TRY_HARDER to true,
        )
    val reader = MultiFormatReader()
    return try {
        GenericMultipleBarcodeReader(reader)
            .decodeMultiple(BinaryBitmap(HybridBinarizer(source)), hints)
            .sortedWith(
                compareBy<Result>(
                    { result -> result.readingPosition(source, rotation).first },
                    { result -> result.readingPosition(source, rotation).second },
                ),
            ).map { it.text }
            .distinct()
    } catch (_: NotFoundException) {
        emptyList()
    } finally {
        reader.reset()
    }
}

private fun Result.readingPosition(
    source: LuminanceSource,
    rotation: Int,
): Pair<Float, Float> {
    val points = resultPoints.orEmpty().map { point -> point.upright(source, rotation) }
    val xs = points.map(ResultPoint::getX)
    val ys = points.map(ResultPoint::getY)
    val centerX = (xs.minOrNull()?.plus(xs.maxOrNull() ?: 0f) ?: 0f) / 2f
    val centerY = (ys.minOrNull()?.plus(ys.maxOrNull() ?: 0f) ?: 0f) / 2f
    return centerY to centerX
}

private fun ResultPoint.upright(
    source: LuminanceSource,
    rotation: Int,
): ResultPoint =
    when (rotation) {
        90 -> ResultPoint(source.height - y, x)
        180 -> ResultPoint(source.width - x, source.height - y)
        270 -> ResultPoint(y, source.width - x)
        else -> this
    }
