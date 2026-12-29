package com.revscope.core.obd.workshop

import com.revscope.core.common.i18n.StringResolver
import com.revscope.core.data.db.dao.SessionDao
import com.revscope.core.obd.connection.Transport
import com.revscope.core.obd.pid.PidRegistry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import timber.log.Timber

/**
 * ECU odometer read + tamper-evidence check (PID 01 A6, con fallback a DID 0178 por UDS Mode 22).
 *
 * Intenta primero el PID 01 A6; cuando no esta soportado o la lectura falla, lee el DID
 * 0178 ("22 01 78") de la ECU de motor. No es un singleton inyectado con Hilt — lo crea
 * [com.revscope.core.obd.session.ObdSessionManager] junto a sus otros colaboradores bt
 * (MilWatcher, VoltagePoller, SessionAggregator), porque necesita el [Transport] vivo que
 * solo el manager tiene. Corre como `exchange` unico (nunca por el loop de
 * [com.revscope.core.obd.telemetry.PidScheduler]) una vez por conexion tras la negociacion
 * de protocolo, mas bajo demanda con el boton "Leer ahora".
 */
class OdometerChecker(
    private val registry: PidRegistry,
    private val historyStore: OdometerHistoryStore,
    private val sessionDao: SessionDao,
    private val resolver: StringResolver,
    private val isCurrentProfile: (Long) -> Boolean = { true },
) {

    data class Result(
        val reading: OdometerVerifier.Reading,
        val diagnosis: DiagnosticRules.Diagnosis,
        val historial: List<OdometerVerifier.Reading>,
        val fuente: OdometerFuente = OdometerFuente.PID_A6,
        val profileId: Long? = null,
    )

    private val _lastResult = MutableStateFlow<Result?>(null)
    val lastResult: StateFlow<Result?> = _lastResult.asStateFlow()
    private val publicationLock = Any()
    private var generation = 0L

    fun clear() = synchronized(publicationLock) {
        generation++
        _lastResult.value = null
    }

    /** Only meaningful once ECU support has been negotiated (i.e. while connected). */
    fun isSupported(): Boolean = registry.isSupported(ODOMETER_PID)

    /** Returns null when neither source could be read; cancellation propagates. */
    suspend fun check(bt: Transport, profileId: Long): Result? {
        val startedGeneration = synchronized(publicationLock) { generation }
        var fuente = OdometerFuente.PID_A6
        var km: Double? = null
        if (isSupported()) {
            km = readPidOdometer(bt)
        }
        if (km == null) {
            km = readDidOdometer(bt) ?: return null
            fuente = OdometerFuente.DID_0178
        }
        if (!isCurrentProfile(profileId)) return null
        val reading = OdometerVerifier.Reading(epochMs = System.currentTimeMillis(), km = km)
        val result = evaluate(profileId, reading).copy(fuente = fuente, profileId = profileId)
        return publishIfCurrent(startedGeneration, profileId, result)
    }

    private fun publishIfCurrent(startedGeneration: Long, profileId: Long, result: Result): Result? = synchronized(publicationLock) {
        // clear() invalida tambien las lecturas que estaban suspendidas en transporte o historial.
        if (generation != startedGeneration) return null
        if (!isCurrentProfile(profileId)) return null
        _lastResult.value = result
        result
    }

    private suspend fun readPidOdometer(bt: Transport): Double? =
        try {
            val raw = bt.exchange("01 $ODOMETER_PID\r", TIMEOUT_MS)
            registry.parseAndEvaluate(ODOMETER_PID, raw)?.value
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.w(e, "OdometerChecker: exchange failed")
            null
        }

    private suspend fun readDidOdometer(bt: Transport): Double? =
        try {
            val raw = bt.exchange(OdometerDid.COMANDO + "\r", TIMEOUT_MS)
            OdometerDid.parse(raw)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.w(e, "OdometerChecker: DID exchange failed")
            null
        }

    private suspend fun evaluate(profileId: Long, nueva: OdometerVerifier.Reading): Result {
        val historialPrevio = historyStore.historialPara(profileId)
        val distanciaAppKm = distanciaAppEntre(profileId, historialPrevio.lastOrNull(), nueva)
        val diagnosis = OdometerVerifier.evaluar(historialPrevio, nueva, distanciaAppKm, resolver)
        // Same open trip as the last reading (<30 min): app-km hasn't accrued yet, so persisting
        // a new entry would just add an inert same-trip reading — evaluate but don't store it.
        val historialActualizado = if (esMismoViajeQueUltimaLectura(historialPrevio, nueva)) {
            historialPrevio
        } else {
            historyStore.agregar(profileId, nueva)
        }
        return Result(nueva, diagnosis, historialActualizado)
    }

    private fun esMismoViajeQueUltimaLectura(historial: List<OdometerVerifier.Reading>, nueva: OdometerVerifier.Reading): Boolean {
        val ultima = historial.lastOrNull() ?: return false
        return nueva.epochMs - ultima.epochMs < VENTANA_MISMO_VIAJE_MS
    }

    private suspend fun distanciaAppEntre(
        profileId: Long,
        anterior: OdometerVerifier.Reading?,
        nueva: OdometerVerifier.Reading,
    ): Double {
        anterior ?: return 0.0
        return runCatching { sessionDao.sumDistanceKmBetween(profileId, anterior.epochMs, nueva.epochMs) }
            .getOrDefault(0.0)
    }

    companion object {
        const val ODOMETER_PID = "A6"
        private const val TIMEOUT_MS = 5_000L
        private const val VENTANA_MISMO_VIAJE_MS = 30 * 60 * 1_000L
    }
}
