package com.revscope.core.obd.protocol

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ResponseParserTest {

    // ── cleanResponse ─────────────────────────────────────────────────────────

    @Test
    fun `cleanResponse strips spaces and prompt from spaced format`() {
        val result = ResponseParser.cleanResponse("41 0C 0F A0 >")
        assertEquals("410C0FA0", result)
    }

    @Test
    fun `cleanResponse handles compact format without spaces`() {
        val result = ResponseParser.cleanResponse("410C0FA0>")
        assertEquals("410C0FA0", result)
    }

    @Test
    fun `cleanResponse strips carriage returns and line feeds`() {
        val result = ResponseParser.cleanResponse("41 0C 0F A0\r\n>")
        assertEquals("410C0FA0", result)
    }

    @Test
    fun `cleanResponse uppercases hex`() {
        val result = ResponseParser.cleanResponse("410c0fa0>")
        assertEquals("410C0FA0", result)
    }

    @Test
    fun `cleanResponse returns empty string for only prompt`() {
        val result = ResponseParser.cleanResponse(">")
        assertEquals("", result)
    }

    // ── Transient prefixes (real Vgate iCar Pro 2S behaviour) ────────────────

    @Test
    fun `parseSupportedPids handles SEARCHING banner glued to payload`() {
        // Real response captured from Mazda CX-30 on first 01 00 after AT SP 0
        val pids = ResponseParser.parseSupportedPids("SEARCHING...\r4100BE3F9011\r>")
        assertEquals(
            setOf("01", "03", "04", "05", "06", "07", "0B", "0C", "0D", "0E", "0F", "10", "11", "14", "1C", "20"),
            pids,
        )
    }

    @Test
    fun `parsePidResponse handles SEARCHING banner glued to payload`() {
        val bytes = ResponseParser.parsePidResponse("SEARCHING...\r410C0FA0\r>", "0C")
        assertArrayEquals(byteArrayOf(0x0F, 0xA0.toByte()), bytes)
    }

    @Test
    fun `parsePidResponse handles STOPPED banner glued to payload`() {
        val bytes = ResponseParser.parsePidResponse("STOPPED\r410D3C\r>", "0D")
        assertArrayEquals(byteArrayOf(0x3C), bytes)
    }

    @Test
    fun `bare SEARCHING without payload is still an error`() {
        assertTrue(ResponseParser.isErrorResponse("SEARCHING...\r>"))
        assertEquals(emptySet<String>(), ResponseParser.parseSupportedPids("SEARCHING...\r>"))
        assertNull(ResponseParser.parsePidResponse("SEARCHING...\r>", "0C"))
    }

    // ── Multi-PID batched responses ───────────────────────────────────────────

    @Test
    fun `parseMultiPidResponse walks single-frame batch of two PIDs`() {
        // "01 0C 0D" → 41 | 0C 1A F0 | 0D 3C
        val result = ResponseParser.parseMultiPidResponse(
            "410C1AF00D3C>",
            mapOf("0C" to 2, "0D" to 1),
        )
        checkNotNull(result)
        assertArrayEquals(byteArrayOf(0x1A, 0xF0.toByte()), result["0C"])
        assertArrayEquals(byteArrayOf(0x3C), result["0D"])
    }

    @Test
    fun `parseMultiPidResponse handles ISO-TP multi-frame framing`() {
        // ELM output for a >7 byte payload: length prefix + "N:" segments
        val raw = "00A\r0:410C1AF00D3C\r1:055A\r>"
        val result = ResponseParser.parseMultiPidResponse(
            raw,
            mapOf("0C" to 2, "0D" to 1, "05" to 1),
        )
        checkNotNull(result)
        assertArrayEquals(byteArrayOf(0x1A, 0xF0.toByte()), result["0C"])
        assertArrayEquals(byteArrayOf(0x3C), result["0D"])
        assertArrayEquals(byteArrayOf(0x5A), result["05"])
    }

    @Test
    fun `parseMultiPidResponse stops at padding bytes`() {
        // Trailing 0000 padding must not be misread as a PID
        val result = ResponseParser.parseMultiPidResponse(
            "410D3C0000>",
            mapOf("0C" to 2, "0D" to 1),
        )
        checkNotNull(result)
        assertEquals(setOf("0D"), result.keys)
    }

    @Test
    fun `parseMultiPidResponse returns null on NO DATA or missing header`() {
        assertNull(ResponseParser.parseMultiPidResponse("NO DATA>", mapOf("0C" to 2)))
        assertNull(ResponseParser.parseMultiPidResponse("?>", mapOf("0C" to 2)))
    }

    // ── Freeze frame (Mode 02) ───────────────────────────────────────────────

    @Test
    fun `parseFreezeFramePid extracts data after frame byte`() {
        // 42 0C 00 1A F0 → RPM bytes captured at fault time
        val bytes = ResponseParser.parseFreezeFramePid("420C001AF0>", "0C")
        assertArrayEquals(byteArrayOf(0x1A, 0xF0.toByte()), bytes)
    }

    @Test
    fun `parseFreezeFramePid returns null when no frame stored`() {
        assertNull(ResponseParser.parseFreezeFramePid("NO DATA>", "0C"))
        assertNull(ResponseParser.parseFreezeFramePid("7F0212>", "0C"))
    }

    // ── VIN (Mode 09 02) ─────────────────────────────────────────────────────

    @Test
    fun `parseVinResponse decodes ISO-TP multiframe VIN`() {
        // VIN "1HGBH41JXMN109186" as ASCII hex, split across ISO-TP frames
        val vinHex = "314847424834314A584D4E313039313836"
        val raw = "014\r0:490201${vinHex.take(8)}\r1:${vinHex.substring(8, 22)}\r2:${vinHex.drop(22)}\r>"
        assertEquals("1HGBH41JXMN109186", ResponseParser.parseVinResponse(raw))
    }

    @Test
    fun `parseVinResponse decodes single-line VIN`() {
        val vinHex = "314847424834314A584D4E313039313836"
        assertEquals("1HGBH41JXMN109186", ResponseParser.parseVinResponse("490201$vinHex>"))
    }

    @Test
    fun `parseVinResponse returns null on NO DATA or garbage`() {
        assertNull(ResponseParser.parseVinResponse("NO DATA>"))
        assertNull(ResponseParser.parseVinResponse("7F0912>"))
        assertNull(ResponseParser.parseVinResponse("4902013132>")) // too short
    }

    // ── hexToBytes ────────────────────────────────────────────────────────────

    @Test
    fun `hexToBytes converts valid hex string`() {
        val bytes = ResponseParser.hexToBytes("0FA0")
        assertArrayEquals(byteArrayOf(0x0F, 0xA0.toByte()), bytes)
    }

    @Test
    fun `hexToBytes returns null for odd length string`() {
        assertNull(ResponseParser.hexToBytes("0FA"))
    }

    @Test
    fun `hexToBytes returns null for empty string`() {
        assertNull(ResponseParser.hexToBytes(""))
    }

    @Test
    fun `hexToBytes returns null for non-hex characters`() {
        assertNull(ResponseParser.hexToBytes("ZZZZ"))
    }

    @Test
    fun `hexToBytes single byte`() {
        val bytes = ResponseParser.hexToBytes("FF")
        assertArrayEquals(byteArrayOf(0xFF.toByte()), bytes)
    }

    // ── parsePidResponse ──────────────────────────────────────────────────────

    @Test
    fun `parsePidResponse RPM from spaced format`() {
        // RPM = ((A*256)+B)/4 = ((0x0F*256)+0xA0)/4 = (3840+160)/4 = 1000 rpm
        val bytes = ResponseParser.parsePidResponse("41 0C 0F A0 >", "0C")
        assertArrayEquals(byteArrayOf(0x0F, 0xA0.toByte()), bytes)
    }

    @Test
    fun `parsePidResponse RPM from compact format`() {
        val bytes = ResponseParser.parsePidResponse("410C0FA0>", "0C")
        assertArrayEquals(byteArrayOf(0x0F, 0xA0.toByte()), bytes)
    }

    @Test
    fun `parsePidResponse speed single byte`() {
        // Speed = A = 0x59 = 89 km/h
        val bytes = ResponseParser.parsePidResponse("410D59>", "0D")
        assertArrayEquals(byteArrayOf(0x59), bytes)
    }

    @Test
    fun `parsePidResponse returns null for NO DATA`() {
        assertNull(ResponseParser.parsePidResponse("NO DATA>", "0C"))
    }

    @Test
    fun `parsePidResponse returns null for UNABLE TO CONNECT`() {
        assertNull(ResponseParser.parsePidResponse("UNABLE TO CONNECT>", "0C"))
    }

    @Test
    fun `parsePidResponse returns null for wrong PID in header`() {
        // Response is for PID 0D but we asked for 0C
        assertNull(ResponseParser.parsePidResponse("410D59>", "0C"))
    }

    @Test
    fun `parsePidResponse returns null for empty response`() {
        assertNull(ResponseParser.parsePidResponse(">", "0C"))
    }

    @Test
    fun `parsePidResponse coolant temp`() {
        // Temp = A - 40 → A = 0x7F = 127 → 127 - 40 = 87°C
        val bytes = ResponseParser.parsePidResponse("41 05 7F >", "05")
        assertArrayEquals(byteArrayOf(0x7F), bytes)
    }

    @Test
    fun `parsePidResponse MAF two bytes`() {
        // MAF = ((A*256)+B)/100 → A=0x07, B=0xD0 → (7*256+208)/100 = 20 g/s
        val bytes = ResponseParser.parsePidResponse("411007D0>", "10")
        assertArrayEquals(byteArrayOf(0x07, 0xD0.toByte()), bytes)
    }

    // ── parseSupportedPids ────────────────────────────────────────────────────

    @Test
    fun `parseSupportedPids decodes standard bitmask from 01 00`() {
        // Response "4100BE1FA813"
        // BE = 1011_1110 → PIDs 01,03,04,05,06,07
        // 1F = 0001_1111 → PIDs 0B,0C,0D,0E,0F
        // A8 = 1010_1000 → PIDs 11,13,15
        // 13 = 0001_0011 → PIDs 1C,1F,20
        val supported = ResponseParser.parseSupportedPids("4100BE1FA813>")
        assertTrue(supported.contains("01"))
        assertTrue(supported.contains("0C")) // RPM — bit in BE
        assertTrue(supported.contains("0D")) // Speed
        assertTrue(supported.contains("0F")) // IAT
        assertTrue(supported.contains("11")) // Throttle
        assertTrue(supported.contains("20")) // signals more PIDs available
    }

    @Test
    fun `parseSupportedPids returns empty set for error response`() {
        val supported = ResponseParser.parseSupportedPids("NO DATA>")
        assertTrue(supported.isEmpty())
    }

    @Test
    fun `parseSupportedPids handles extended range 01 20`() {
        // All bits set → PIDs 0x21 through 0x40
        val supported = ResponseParser.parseSupportedPids("4120FFFFFFFF>")
        assertTrue(supported.contains("21"))
        assertTrue(supported.contains("40"))
        assertFalse(supported.contains("0C")) // out of range
    }

    @Test
    fun `parseSupportedPids unions bitmaps from two ECUs without inventing PIDs`() {
        // CAN car with ECM + TCM, ATH0: one "41 00" line per ECU
        val supported = ResponseParser.parseSupportedPids("4100BE3FA813\r4100 98180001\r>")
        assertEquals(
            setOf(
                "01", "03", "04", "05", "06", "07", "0B", "0C", "0D", "0E", "0F",
                "10", "11", "13", "15", "1C", "1F", "20",
            ),
            supported,
        )
        assertFalse(supported.contains("22"))
        assertFalse(supported.contains("28"))
    }

    @Test
    fun `parseSupportedPids keeps PIDs reported only by the second ECU`() {
        val supported = ResponseParser.parseSupportedPids("SEARCHING...\r4100BE3F9011\r41 00 80 40 00 01\r>")
        assertEquals(
            setOf(
                "01", "03", "04", "05", "06", "07", "0A", "0B", "0C", "0D", "0E",
                "0F", "10", "11", "14", "1C", "20",
            ),
            supported,
        )
    }

    @Test
    fun `parseSupportedPids decodes A6 bit from 01 A0 bitmap`() {
        val supported = ResponseParser.parseSupportedPids("41A004000000>")
        assertTrue(supported.contains("A6"))
        assertFalse(supported.contains("A5"))
        assertFalse(supported.contains("A7"))
    }

    @Test
    fun `parseSupportedPids decodes A0 bit from 01 80 bitmap`() {
        val supported = ResponseParser.parseSupportedPids("418000000001>")
        assertTrue(supported.contains("A0"))
    }

    @Test
    fun `parseSupportedPids ignores NO DATA, garbage and foreign lines`() {
        val raw = "4100BE1FA813\rNO DATA\rGARBAGE\r410012\r410C0FA0\r4120FFFFFFFF\r>"
        assertEquals(ResponseParser.parseSupportedPids("4100BE1FA813>"), ResponseParser.parseSupportedPids(raw))
    }

    // ── parseDtcResponse ──────────────────────────────────────────────────────

    @Test
    fun `parseDtcResponse single P-code`() {
        // Mode 03 response "430143011" = 43 + "01 43 01 10"
        // Byte pair 01 43 → P (00) + 1 + 4 + 3 = P0143? Let's use known values
        // P0300: type=P(00), d1=0, d2=3, d3=0, d4=0 → high=0x03, low=0x00
        val dtcs = ResponseParser.parseDtcResponse("43 03 00 >")
        assertEquals(listOf("P0300"), dtcs)
    }

    @Test
    fun `parseDtcResponse multiple codes`() {
        // P0300 (0x03, 0x00) and P0301 (0x03, 0x01)
        val dtcs = ResponseParser.parseDtcResponse("43 03 00 03 01 >")
        assertEquals(listOf("P0300", "P0301"), dtcs)
    }

    @Test
    fun `parseDtcResponse returns empty for NO DATA`() {
        val dtcs = ResponseParser.parseDtcResponse("NO DATA>")
        assertTrue(dtcs.isEmpty())
    }

    @Test
    fun `parseDtcResponse returns empty for zero padding only`() {
        val dtcs = ResponseParser.parseDtcResponse("43 00 00 00 00 >")
        assertTrue(dtcs.isEmpty())
    }

    @Test
    fun `parseDtcResponse chassis code C`() {
        // C-code: bits 7-6 of high byte = 01 → C prefix
        // C0121: high = 0x41 (0100_0001), low = 0x21
        val dtcs = ResponseParser.parseDtcResponse("43 41 21 >")
        assertEquals(listOf("C0121"), dtcs)
    }

    // ── isErrorResponse ───────────────────────────────────────────────────────

    @Test
    fun `isErrorResponse true for NO DATA`() {
        assertTrue(ResponseParser.isErrorResponse("NO DATA>"))
    }

    @Test
    fun `isErrorResponse true for UNABLE TO CONNECT`() {
        assertTrue(ResponseParser.isErrorResponse("UNABLE TO CONNECT>"))
    }

    @Test
    fun `isErrorResponse true for BUFFER FULL`() {
        assertTrue(ResponseParser.isErrorResponse("BUFFER FULL>"))
    }

    @Test
    fun `isErrorResponse true for question mark`() {
        assertTrue(ResponseParser.isErrorResponse("?>"))
    }

    @Test
    fun `isErrorResponse true for empty string`() {
        assertTrue(ResponseParser.isErrorResponse(""))
    }

    @Test
    fun `isErrorResponse false for valid response`() {
        assertFalse(ResponseParser.isErrorResponse("410C0FA0>"))
    }

    @Test
    fun `isErrorResponse false for ELM version string`() {
        assertFalse(ResponseParser.isErrorResponse("ELM327 v2.1>"))
    }

    // ── isNoData / isUnableToConnect / isBufferFull ──────────────────────────

    @Test
    fun `isNoData true for spaced NO DATA`() {
        assertTrue(ResponseParser.isNoData("NO DATA>"))
    }

    @Test
    fun `isUnableToConnect true for standard message`() {
        assertTrue(ResponseParser.isUnableToConnect("UNABLE TO CONNECT>"))
    }

    @Test
    fun `isUnableToConnect true for CAN ERROR`() {
        assertTrue(ResponseParser.isUnableToConnect("CAN ERROR>"))
    }

    @Test
    fun `isBufferFull true for standard message`() {
        assertTrue(ResponseParser.isBufferFull("BUFFER FULL>"))
    }
}
