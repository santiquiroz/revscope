package com.revscope.core.obd.mcp

import com.revscope.core.data.db.dao.SessionDao
import com.revscope.core.obd.session.ObdSessionManager
import com.revscope.core.obd.trip.MaintenanceCalculator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject

class GetOdometroTool @Inject constructor(
    private val sessionManager: ObdSessionManager,
    private val sessionDao: SessionDao,
) : McpTool {

    override val name = "get_odometro"
    override val description =
        "Odometro del ECU (PID A6 o DID 0178 por UDS Mode 22), diagnostico de manipulacion, historial, odometro de la app y kilometros registrados en sesiones"
    override val inputSchema: JSONObject = McpSchemas.objeto(
        "leerAhora" to McpSchemas.booleano("Si es true y hay conexion, hace una lectura en vivo del ECU antes de responder"),
    )

    override suspend fun call(arguments: JSONObject): String {
        if (arguments.optBoolean("leerAhora", false)) {
            try {
                sessionManager.checkOdometerNow()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
            }
        }
        val profile = sessionManager.activeProfile.value
        // El resultado global pertenece al perfil con el que se leyo: tras cambiar de perfil
        // no se muestra la lectura ni el historial del vehiculo anterior junto al nuevo.
        val check = sessionManager.odometerCheck.value
            ?.takeIf { profile != null && (it.profileId == null || it.profileId == profile.id) }
        val soportado = sessionManager.odometerSupported.value
        val sumaSesiones: Double? = if (profile != null) {
            sessionDao.observeSumDistanceKmForProfile(profile.id).first()
        } else {
            null
        }
        val odometroApp: Double? = if (profile != null && sumaSesiones != null) {
            MaintenanceCalculator.odometroActual(profile.odometerBaseKm, sumaSesiones)
        } else {
            null
        }
        return JSONObject()
            .put("odometroEcuKm", check?.reading?.km ?: JSONObject.NULL)
            .put("fuente", check?.fuente?.name ?: JSONObject.NULL)
            .put("leidoEnMs", check?.reading?.epochMs ?: JSONObject.NULL)
            .put(
                "diagnostico",
                check?.let {
                    JSONObject()
                        .put("nivel", it.diagnosis.nivel.name)
                        .put("titulo", it.diagnosis.titulo)
                        .put("causa", it.diagnosis.causaProbable)
                } ?: JSONObject.NULL,
            )
            .put(
                "historial",
                JSONArray((check?.historial ?: emptyList()).map {
                    JSONObject().put("epochMs", it.epochMs).put("km", it.km)
                }),
            )
            .put("odometroAppKm", odometroApp ?: JSONObject.NULL)
            .put("odometroBaseKm", profile?.odometerBaseKm ?: JSONObject.NULL)
            .put("distanciaSesionesKm", sumaSesiones ?: JSONObject.NULL)
            .put("soportado", soportado ?: JSONObject.NULL)
            .toString()
    }
}
