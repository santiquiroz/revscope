package com.revscope.core.obd.mcp

import com.revscope.core.data.db.dao.SessionDao
import com.revscope.core.data.db.entities.VehicleProfileEntity
import com.revscope.core.obd.session.ObdSessionManager
import com.revscope.core.obd.workshop.DiagnosticRules
import com.revscope.core.obd.workshop.OdometerChecker
import com.revscope.core.obd.workshop.OdometerFuente
import com.revscope.core.obd.workshop.OdometerVerifier
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GetOdometroToolTest {

    private fun profile() = VehicleProfileEntity(
        id = 1L,
        name = "TVS",
        type = "MOTORCYCLE",
        vin = null,
        enabledPids = "[]",
        gearRatios = null,
        createdAt = 0L,
        odometerBaseKm = 1000.0,
    )

    private fun diagnosis() = DiagnosticRules.Diagnosis(
        DiagnosticRules.Nivel.OK,
        "Odometro",
        "titulo",
        "causa",
    )

    private fun result() = OdometerChecker.Result(
        reading = OdometerVerifier.Reading(epochMs = 123L, km = 11315.79),
        diagnosis = diagnosis(),
        historial = listOf(OdometerVerifier.Reading(epochMs = 123L, km = 11315.79)),
        fuente = OdometerFuente.DID_0178,
    )

    @Test
    fun `con perfil activo devuelve odometro y app km`() = runTest {
        val manager = mockk<ObdSessionManager>()
        val sessionDao = mockk<SessionDao>()
        every { manager.activeProfile } returns MutableStateFlow(profile())
        every { manager.odometerCheck } returns MutableStateFlow(result())
        every { manager.odometerSupported } returns MutableStateFlow(true)
        coEvery { sessionDao.observeSumDistanceKmForProfile(1L) } returns flowOf(5.0)

        val json = JSONObject(GetOdometroTool(manager, sessionDao).call(JSONObject()))

        assertEquals(11315.79, json.getDouble("odometroEcuKm"), 1e-6)
        assertEquals("DID_0178", json.getString("fuente"))
        assertEquals(1005.0, json.getDouble("odometroAppKm"), 1e-6)
        assertEquals(5.0, json.getDouble("distanciaSesionesKm"), 1e-6)
        assertEquals(true, json.getBoolean("soportado"))
        assertEquals(1, json.getJSONArray("historial").length())
        assertEquals(123L, json.getLong("leidoEnMs"))
        assertEquals("OK", json.getJSONObject("diagnostico").getString("nivel"))
        assertEquals("titulo", json.getJSONObject("diagnostico").getString("titulo"))
        assertEquals("causa", json.getJSONObject("diagnostico").getString("causa"))
    }

    @Test
    fun `sin perfil activo devuelve NULL y no rompe`() = runTest {
        val manager = mockk<ObdSessionManager>()
        val sessionDao = mockk<SessionDao>()
        every { manager.activeProfile } returns MutableStateFlow(null)
        every { manager.odometerCheck } returns MutableStateFlow(null)
        every { manager.odometerSupported } returns MutableStateFlow(null)

        val json = JSONObject(GetOdometroTool(manager, sessionDao).call(JSONObject()))

        assertTrue(json.isNull("odometroAppKm"))
        assertTrue(json.isNull("odometroEcuKm"))
    }

    @Test
    fun `tras cambiar de perfil no muestra lectura del vehiculo anterior`() = runTest {
        val manager = mockk<ObdSessionManager>()
        val sessionDao = mockk<SessionDao>()
        every { manager.activeProfile } returns MutableStateFlow(profile())
        every { manager.odometerCheck } returns MutableStateFlow(result().copy(profileId = 2L))
        every { manager.odometerSupported } returns MutableStateFlow(true)
        coEvery { sessionDao.observeSumDistanceKmForProfile(1L) } returns flowOf(5.0)

        val json = JSONObject(GetOdometroTool(manager, sessionDao).call(JSONObject()))

        assertTrue(json.isNull("odometroEcuKm"))
        assertTrue(json.isNull("fuente"))
        assertEquals(1005.0, json.getDouble("odometroAppKm"), 1e-6)
    }

    @Test
    fun `leerAhora llama a checkOdometerNow`() = runTest {
        val manager = mockk<ObdSessionManager>()
        val sessionDao = mockk<SessionDao>()
        every { manager.activeProfile } returns MutableStateFlow(null)
        every { manager.odometerCheck } returns MutableStateFlow(null)
        every { manager.odometerSupported } returns MutableStateFlow(null)
        coEvery { manager.checkOdometerNow() } returns null

        GetOdometroTool(manager, sessionDao).call(JSONObject().put("leerAhora", true))

        coVerify(exactly = 1) { manager.checkOdometerNow() }
    }

    @Test
    fun `leerAhora devuelve estado disponible si falla lectura`() = runTest {
        val manager = mockk<ObdSessionManager>()
        every { manager.activeProfile } returns MutableStateFlow(null)
        every { manager.odometerCheck } returns MutableStateFlow(null)
        every { manager.odometerSupported } returns MutableStateFlow(false)
        coEvery { manager.checkOdometerNow() } throws IllegalStateException("offline")

        val json = JSONObject(GetOdometroTool(manager, mockk()).call(JSONObject().put("leerAhora", true)))

        assertTrue(json.isNull("odometroEcuKm"))
        assertEquals(false, json.getBoolean("soportado"))
    }

    @Test(expected = CancellationException::class)
    fun `leerAhora propaga cancelacion`() = runTest {
        val manager = mockk<ObdSessionManager>()
        coEvery { manager.checkOdometerNow() } throws CancellationException("cancelled")

        GetOdometroTool(manager, mockk()).call(JSONObject().put("leerAhora", true))
    }
}
