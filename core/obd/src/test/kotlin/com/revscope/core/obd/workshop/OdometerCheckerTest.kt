package com.revscope.core.obd.workshop

import com.revscope.core.data.db.dao.SessionDao
import com.revscope.core.obd.R
import com.revscope.core.obd.connection.Transport
import com.revscope.core.obd.model.ObdReading
import com.revscope.core.obd.pid.PidRegistry
import com.revscope.core.uitesting.XmlStringResolver
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class OdometerCheckerTest {
    private val registry = mockk<PidRegistry>()
    private val history = mockk<OdometerHistoryStore>()
    private val transport = mockk<Transport>()
    private val checker = OdometerChecker(
        registry, history, mockk<SessionDao>(), XmlStringResolver.es(R::class.java),
    )

    init {
        every { registry.isSupported("A6") } returns false
        coEvery { history.historialPara(any()) } returns emptyList()
        coEvery { history.agregar(any(), any()) } answers { listOf(secondArg()) }
        coEvery { transport.exchange("22 01 78\r", any()) } returns "62 01 78 00 11 44 3B\r>"
    }

    @Test
    fun `DID disponible sin soporte A6`() = runTest {
        val result = checker.check(transport, 1L)!!

        assertEquals(11315.79, result.reading.km, 1e-6)
        assertEquals(OdometerFuente.DID_0178, result.fuente)
        assertSame(result, checker.lastResult.value)
        coVerify(exactly = 0) { transport.exchange("01 A6\r", any()) }
    }

    @Test
    fun `PID valido tiene prioridad`() = runTest {
        every { registry.isSupported("A6") } returns true
        coEvery { transport.exchange("01 A6\r", any()) } returns "pid"
        every { registry.parseAndEvaluate("A6", "pid") } returns ObdReading("A6", 1234.0, "km")

        val result = checker.check(transport, 1L)!!

        assertEquals(1234.0, result.reading.km, 1e-6)
        assertEquals(OdometerFuente.PID_A6, result.fuente)
        coVerify(exactly = 0) { transport.exchange("22 01 78\r", any()) }
    }

    @Test
    fun `PID sin datos usa DID`() = runTest {
        every { registry.isSupported("A6") } returns true
        coEvery { transport.exchange("01 A6\r", any()) } returns "NO DATA"
        every { registry.parseAndEvaluate("A6", "NO DATA") } returns null

        assertEquals(OdometerFuente.DID_0178, checker.check(transport, 1L)?.fuente)
    }

    @Test
    fun `error al interpretar PID usa DID`() = runTest {
        every { registry.isSupported("A6") } returns true
        coEvery { transport.exchange("01 A6\r", any()) } returns "pid"
        every { registry.parseAndEvaluate("A6", "pid") } throws IllegalArgumentException("pid")

        assertEquals(OdometerFuente.DID_0178, checker.check(transport, 1L)?.fuente)
    }

    @Test
    fun `error de transporte PID usa DID`() = runTest {
        every { registry.isSupported("A6") } returns true
        coEvery { transport.exchange("01 A6\r", any()) } throws IllegalStateException("pid")

        assertEquals(OdometerFuente.DID_0178, checker.check(transport, 1L)?.fuente)
    }

    @Test
    fun `error de transporte DID devuelve null`() = runTest {
        coEvery { transport.exchange(any(), any()) } throws IllegalStateException("offline")

        assertNull(checker.check(transport, 1L))
        assertNull(checker.lastResult.value)
    }

    @Test(expected = CancellationException::class)
    fun `cancelacion no se convierte en fallo de lectura`() = runTest {
        coEvery { transport.exchange(any(), any()) } throws CancellationException("cancelled")

        checker.check(transport, 1L)
    }

    @Test
    fun `clear invalida lectura pendiente y conserva resultado del nuevo perfil`() = runTest {
        val started = CompletableDeferred<Unit>()
        val response = CompletableDeferred<String>()
        coEvery { transport.exchange(any(), any()) } coAnswers {
            started.complete(Unit)
            response.await()
        }
        val previous = async { checker.check(transport, 1L) }
        started.await()

        checker.clear()
        assertNull(checker.lastResult.value)
        coEvery { transport.exchange(any(), any()) } returns "62 01 78 00 11 42 DD\r>"
        val current = checker.check(transport, 2L)
        response.complete("62 01 78 00 11 44 3B\r>")

        assertNull(previous.await())
        assertSame(current, checker.lastResult.value)
        assertEquals(2L, checker.lastResult.value?.profileId)
    }

    @Test
    fun `clear invalida publicacion suspendida durante evaluacion`() = runTest {
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        coEvery { history.agregar(any(), any()) } coAnswers {
            started.complete(Unit)
            release.await()
            listOf(secondArg<OdometerVerifier.Reading>())
        }
        val pending = async { checker.check(transport, 1L) }
        started.await()

        checker.clear()
        release.complete(Unit)

        assertNull(pending.await())
        assertNull(checker.lastResult.value)
    }

    @Test
    fun `perfil que dejo de estar activo no publica aunque empiece despues de clear`() = runTest {
        val guarded = OdometerChecker(
            registry, history, mockk<SessionDao>(), XmlStringResolver.es(R::class.java),
            isCurrentProfile = { it == 2L },
        )
        guarded.clear()

        assertNull(guarded.check(transport, 1L))
        assertNull(guarded.lastResult.value)
        coVerify(exactly = 0) { history.agregar(1L, any()) }
    }
}
