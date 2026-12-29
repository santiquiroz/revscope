package com.revscope.core.obd.workshop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OdometerDidTest {

    @Test
    fun `parsea odometro exacto 11315_79`() {
        assertEquals(11315.79, OdometerDid.parse("62 01 78 00 11 44 3B\r>")!!, 1e-6)
    }

    @Test
    fun `parsea odometro exacto 11312_29`() {
        assertEquals(11312.29, OdometerDid.parse("62 01 78 00 11 42 DD\r>")!!, 1e-6)
    }

    @Test
    fun `acepta minusculas y espacios`() {
        assertEquals(11315.79, OdometerDid.parse("62 01 78 00 11 44 3B")!!, 1e-6)
        assertEquals(11315.79, OdometerDid.parse("  62   01 78 00 11 44 3b \r\n> ")!!, 1e-6)
    }

    @Test
    fun `rechaza respuestas no validas`() {
        assertNull(OdometerDid.parse("7F 22 31\r>"))
        assertNull(OdometerDid.parse("NO DATA\r>"))
        assertNull(OdometerDid.parse("NODATA\r>"))
        assertNull(OdometerDid.parse("62 01 79 00 11 44 3B\r>"))
        assertNull(OdometerDid.parse("62 01 78 00 11\r>"))
        assertNull(OdometerDid.parse(""))
        assertNull(OdometerDid.parse("62 01 78 00 00 00 00\r>"))
        assertNull(OdometerDid.parse("basura"))
    }

    @Test
    fun `limite superior se evalua sin overflow ni signo`() {
        assertEquals(2_000_000.0, OdometerDid.parse("62 01 78 0B EB C2 00")!!, 1e-6)
        assertNull(OdometerDid.parse("62 01 78 0B EB C2 01"))
        assertNull(OdometerDid.parse("62 01 78 80 00 00 00"))
        assertNull(OdometerDid.parse("62 01 78 FF FF FF FF"))
    }
}
