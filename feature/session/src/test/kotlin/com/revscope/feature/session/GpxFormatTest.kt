package com.revscope.feature.session

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GpxFormatTest {

    @Test
    fun `la cabecera declara gpx 1_1 con xmlns de topografix`() {
        val gpx = GpxFormat.build("Trip", listOf(GpxPoint(0L, 6.25, -75.5)))

        assertTrue(gpx.startsWith("<?xml version=\"1.0\" encoding=\"UTF-8\"?>"))
        assertTrue(gpx.contains("<gpx version=\"1.1\" creator=\"RevScope\" xmlns=\"http://www.topografix.com/GPX/1/1\">"))
        assertTrue(gpx.contains("<trk>"))
        assertTrue(gpx.contains("<trkseg>"))
        assertTrue(gpx.endsWith("</gpx>"))
    }

    @Test
    fun `lat y lon siempre usan punto aunque el locale por defecto sea espanol`() {
        val previousLocale = Locale.getDefault()
        try {
            Locale.setDefault(Locale("es"))

            val gpx = GpxFormat.build("Trip", listOf(GpxPoint(0L, 6.25, -75.5)))

            assertTrue(gpx.contains("lat=\"6.250000\" lon=\"-75.500000\""))
        } finally {
            Locale.setDefault(previousLocale)
        }
    }

    @Test
    fun `el tiempo se escribe en UTC ISO-8601`() {
        val gpx = GpxFormat.build("Trip", listOf(GpxPoint(0L, 6.25, -75.5)))

        assertTrue(gpx.contains("<time>1970-01-01T00:00:00Z</time>"))
    }

    @Test
    fun `el nombre del track escapa xml`() {
        val gpx = GpxFormat.build("Ruta A&B <loop> \"alta\" 'circular'", emptyList())

        assertTrue(gpx.contains("<name>Ruta A&amp;B &lt;loop&gt; &quot;alta&quot; &apos;circular&apos;</name>"))
    }

    @Test
    fun `dos puntos generan dos trkpt`() {
        val gpx = GpxFormat.build(
            "Trip",
            listOf(
                GpxPoint(0L, 6.25, -75.5),
                GpxPoint(60_000L, 6.26, -75.51),
            ),
        )

        assertEquals(2, gpx.split("<trkpt").size - 1)
        assertTrue(gpx.contains("<time>1970-01-01T00:00:00Z</time>"))
        assertTrue(gpx.contains("<time>1970-01-01T00:01:00Z</time>"))
    }

    @Test
    fun `la lista vacia deja un trkseg vacio pero valido`() {
        val gpx = GpxFormat.build("Trip", emptyList())

        assertTrue(gpx.contains("<trkseg></trkseg>"))
        assertTrue(gpx.contains("<gpx version=\"1.1\""))
        assertEquals(0, gpx.split("<trkpt").size - 1)
    }
}
