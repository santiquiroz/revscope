package com.revscope.core.obd.protocol

import com.revscope.core.obd.R
import com.revscope.core.obd.pid.PidRegistry
import com.revscope.core.obd.pid.TestPids
import com.revscope.core.obd.testing.FakeElmTransport
import com.revscope.core.uitesting.XmlStringResolver
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProtocolNegotiatorTest {

    private val es = XmlStringResolver.es(R::class.java)

    private fun fake(): FakeElmTransport = FakeElmTransport { comando ->
        when (comando) {
            "ATZ" -> "ELM327 v1.5\r>"
            "ATE0", "ATL0", "ATS0", "ATH0", "ATAT1", "ATSP0" -> "OK\r>"
            "0100" -> "4100BE3FA813>"
            "0120" -> "NO DATA>"
            "0140" -> "NO DATA>"
            "0160" -> "NO DATA>"
            "0180" -> "418000000001>"
            "01A0" -> "41A004000000>"
            "ATI" -> "ELM327 v1.5\r>"
            else -> "NO DATA>"
        }
    }

    @Test
    fun `initialize descubre A6 via bitmap 01 A0`() = runTest {
        val result = ProtocolNegotiator(fake(), es).initialize()

        assertTrue(result.isSuccess)
        assertTrue(result.getOrThrow().supportedPids.contains("A6"))
    }

    @Test
    fun `initialize consulta 0180 y 01A0 en orden`() = runTest {
        val transport = fake()

        assertTrue(ProtocolNegotiator(transport, es).initialize().isSuccess)

        val comandos = transport.comandos
        val idx80 = comandos.indexOf("0180")
        val idxA0 = comandos.indexOf("01A0")
        assertTrue(idx80 >= 0)
        assertTrue(idxA0 >= 0)
        assertTrue(idx80 < idxA0)
    }

    @Test
    fun `A6 anunciado pasa el filtro de PidRegistry`() = runTest {
        val result = ProtocolNegotiator(fake(), es).initialize().getOrThrow()

        val registry = PidRegistry(TestPids.load()).apply { setSupportedPids(result.supportedPids) }

        assertEquals(true, registry.isSupported("A6"))
    }
}
