package com.github.typingtanuki.healthdroido

import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction

fun decodeJahisQrPayload(rawValue: String?, rawBytes: ByteArray?): String? {
    rawValue?.takeIf { '\uFFFD' !in it }?.let { return it }
    if (rawBytes == null) return null
    return runCatching {
        Charset.forName("Shift_JIS").newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(rawBytes))
            .toString()
    }.getOrNull()
}
