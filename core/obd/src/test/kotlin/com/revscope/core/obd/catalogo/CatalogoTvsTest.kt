package com.revscope.core.obd.catalogo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogoTvsTest {
    private val entradas = CodecCatalogo.leer(
        requireNotNull(javaClass.classLoader!!.getResource("catalogo_propietario.json")).readText(),
    ).second

    @Test
    fun `catalogo embebido conserva entradas y agrega seis lecturas TVS`() {
        assertEquals(467, entradas.size)
        assertEquals(467, entradas.map { it.id }.distinct().size)
        val tvs = entradas.takeLast(6)
        assertTrue(tvs.all { it.id.startsWith("tvs.apache.ecu.") })
        tvs.forEach {
            assertEquals("TVS", it.marca)
            assertEquals(listOf("Apache RTR 160 4V"), it.modelos)
            assertEquals("2024", it.anios)
            assertEquals("ECM", it.modulo)
            assertEquals("7E0", it.header)
            assertEquals("lectura", it.tipo)
            assertFalse(it.requiereSecurityAccess)
            assertEquals("bajo", it.riesgo)
            assertEquals("RevScope sobre TVS Apache RTR 160 4V 2024 (medido 2026-12-28)", it.fuente)
            assertEquals("CC-BY-SA-4.0", it.licencia)
            assertTrue(it.verificado)
        }
    }

    @Test
    fun `odometro exacto usa valor de cuatro bytes tras eco DID`() {
        val entrada = entradas.single { it.id == "tvs.apache.ecu.odometro_exacto" }

        assertEquals(listOf("22 0178"), entrada.pasos)
        assertEquals("km", entrada.unidad)
        assertEquals(11315.79, FormulaCatalogo.evaluar(entrada.formula!!, listOf(0, 0x11, 0x44, 0x3B))!!, 1e-6)
    }
}
