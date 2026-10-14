package com.github.typingtanuki.healthdroido

import java.nio.charset.Charset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MedicationQrEncodingTest {
    @Test
    fun prefersTheScannersDecodedUtf8Value() {
        assertEquals("JAHISTC08,1", decodeJahisQrPayload("JAHISTC08,1", byteArrayOf(0x82.toByte())))
    }

    @Test
    fun decodesJahisShiftJisBytes() {
        val payload = "JAHISTC08,1\n201,1,テスト薬,1,錠,1,,1"
        assertEquals(payload, decodeJahisQrPayload(null, payload.toByteArray(Charset.forName("Shift_JIS"))))
    }

    @Test
    fun rejectsUndecodableOrReplacementText() {
        assertNull(decodeJahisQrPayload(null, byteArrayOf(0x82.toByte())))
        assertNull(decodeJahisQrPayload("JAHISTC08,1\uFFFD", null))
    }
}
