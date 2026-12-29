package com.revscope.core.obd.pid

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class PidDefinitionTest {

    private val def = PidDefinition(
        mode = "01",
        pid = "0C",
        name = "Engine RPM",
        nameEs = "RPM Motor",
        bytes = 2,
        formula = "((A*256)+B)/4",
        unit = "rpm",
        min = 0.0,
        max = 16383.0,
        priority = 1,
    )

    @Test
    fun `displayName returns English for ENGLISH`() {
        assertEquals("Engine RPM", def.displayName(Locale.ENGLISH))
    }

    @Test
    fun `displayName returns English for UK`() {
        assertEquals("Engine RPM", def.displayName(Locale.UK))
    }

    @Test
    fun `displayName returns Spanish for es-CO`() {
        assertEquals("RPM Motor", def.displayName(Locale.forLanguageTag("es-CO")))
    }

    @Test
    fun `displayName returns English for pt-BR`() {
        assertEquals("Engine RPM", def.displayName(Locale.forLanguageTag("pt-BR")))
    }
}
