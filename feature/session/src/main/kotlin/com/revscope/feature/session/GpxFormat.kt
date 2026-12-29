package com.revscope.feature.session

import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** Un punto GPS para exportar: epoch ms + coordenadas WGS84. */
data class GpxPoint(
    val timestamp: Long,
    val latitude: Double,
    val longitude: Double,
    val speedKmh: Float = 0f,
)

/** Builder puro (sin Android) del GPX 1.1 para compartir la ruta del viaje. */
object GpxFormat {

    private val TIME_FORMAT: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).withZone(ZoneOffset.UTC)

    fun build(trackName: String, points: List<GpxPoint>): String {
        val out = StringBuilder()
        out.appendLine("<?xml version=\"1.0\" encoding=\"UTF-8\"?>") // i18n-ignore
        out.appendLine("<gpx version=\"1.1\" creator=\"RevScope\" xmlns=\"http://www.topografix.com/GPX/1/1\">") // i18n-ignore
        out.appendLine("  <trk>") // i18n-ignore
        out.appendLine("    <name>" + escape(trackName) + "</name>") // i18n-ignore
        if (points.isEmpty()) {
            out.appendLine("    <trkseg></trkseg>") // i18n-ignore
        } else {
            out.appendLine("    <trkseg>") // i18n-ignore
            points.forEach { point ->
                val lat = "%.6f".format(Locale.US, point.latitude)
                val lon = "%.6f".format(Locale.US, point.longitude)
                out.appendLine("      <trkpt lat=\"$lat\" lon=\"$lon\">") // i18n-ignore
                out.appendLine("        <time>" + formatTime(point.timestamp) + "</time>") // i18n-ignore
                out.appendLine("      </trkpt>") // i18n-ignore
            }
            out.appendLine("    </trkseg>") // i18n-ignore
        }
        out.appendLine("  </trk>") // i18n-ignore
        out.append("</gpx>")
        return out.toString()
    }

    private fun formatTime(epochMs: Long): String =
        TIME_FORMAT.format(Instant.ofEpochMilli(epochMs).truncatedTo(ChronoUnit.SECONDS))

    private fun escape(text: String): String =
        text
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
}
