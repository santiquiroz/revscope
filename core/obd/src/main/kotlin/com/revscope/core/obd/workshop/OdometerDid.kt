package com.revscope.core.obd.workshop

import com.revscope.core.obd.diagnostics.uds.ParserUds
import com.revscope.core.obd.diagnostics.uds.RespuestaUds
import com.revscope.core.obd.diagnostics.uds.SecuenciaUds
import kotlinx.coroutines.CancellationException

enum class OdometerFuente { PID_A6, DID_0178 }

object OdometerDid {
    const val DID = "0178"
    const val COMANDO = "22 01 78"

    fun parse(raw: String): Double? {
        try {
            val respuestas = ParserUds.interpretar(raw, 0x22, conHeaders = false)
            val positiva = respuestas.filterIsInstance<RespuestaUds.Positiva>().firstOrNull() ?: return null
            if (positiva.datos.size < 6) return null
            if (positiva.datos[0] != 0x01 || positiva.datos[1] != 0x78) return null
            val valor = SecuenciaUds.datosSinEco(0x22, positiva)
            if (valor.size < 4) return null
            val entero = (valor[0].toLong() shl 24) or
                (valor[1].toLong() shl 16) or
                (valor[2].toLong() shl 8) or
                valor[3].toLong()
            if (entero <= 0) return null
            val km = entero / 100.0
            if (km > 2_000_000.0) return null
            return km
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return null
        }
    }
}
