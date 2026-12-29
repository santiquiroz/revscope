package com.revscope.feature.sensors

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.revscope.core.common.export.CsvShare
import com.revscope.core.common.i18n.StringResolver
import com.revscope.core.common.units.UnitFormatter
import com.revscope.core.common.units.UnitSystem
import com.revscope.core.common.units.fromMetric
import com.revscope.core.common.units.labelForMetric
import com.revscope.core.data.datastore.PreferencesKeys
import com.revscope.core.obd.connection.ConnectionState
import com.revscope.core.obd.pid.EstadoSoporte
import com.revscope.core.obd.pid.PidDefinition
import com.revscope.core.obd.pid.PidRegistry
import com.revscope.core.obd.session.ObdSessionManager
import com.revscope.core.data.db.entities.VehicleType
import com.revscope.core.obd.taller.grafica.EstadoVref
import com.revscope.core.obd.taller.pid.CapacidadesEcu
import com.revscope.core.obd.taller.pid.DisponibilidadPid
import com.revscope.core.obd.taller.grafica.FuenteVref
import com.revscope.core.obd.taller.grafica.ResolutorVref
import com.revscope.core.obd.taller.grafica.UnidadPosicion
import com.revscope.core.obd.taller.pruebas.ReferenciaVoltaje
import com.revscope.core.obd.taller.referencia.BandaReferencia
import com.revscope.core.obd.taller.sesion.RegistroTaller
import com.revscope.core.obd.taller.sesion.TallerRepository
import com.revscope.core.obd.taller.sesion.VehiculoActivo
import com.revscope.core.obd.taller.sesion.terminadasDesdeAhora
import com.revscope.core.obd.telemetry.captura.CapturaCsv
import com.revscope.core.obd.telemetry.captura.ConfigCaptura
import com.revscope.core.obd.telemetry.captura.EstadisticasCaptura
import com.revscope.core.obd.telemetry.captura.EstadoCaptura
import com.revscope.core.obd.telemetry.captura.LimitesCaptura
import com.revscope.core.obd.telemetry.captura.ResumenCaptura
import com.revscope.core.obd.telemetry.captura.SeleccionPids
import com.revscope.core.obd.telemetry.captura.VentanaCaptura
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import timber.log.Timber
import java.io.File
import javax.inject.Inject

/** Taller → Sensores → Captura rápida: elegir PIDs, iniciar/detener, gráfica de 10 s, tasa medida y CSV. */
@HiltViewModel
class FastCaptureViewModel @Inject constructor(
    private val manager: ObdSessionManager,
    private val registry: PidRegistry,
    private val settings: DataStore<Preferences>,
    private val registro: RegistroTaller,
    private val fuenteVref: FuenteVref,
    private val repositorio: TallerRepository,
    private val vehiculo: VehiculoActivo,
    private val resolver: StringResolver,
    private val units: UnitFormatter,
) : ViewModel() {

    private val captura = manager.captura

    val estado: StateFlow<EstadoCaptura> = captura.estado
    val estadisticas: StateFlow<EstadisticasCaptura?> = captura.estadisticas
    val ultimoResumen: StateFlow<ResumenCaptura?> = captura.ultimoResumen
    val capacidadesEcu: StateFlow<CapacidadesEcu> = manager.capacidadesEcu
    val conectado: StateFlow<Boolean> = manager.connectionState
        .map { it is ConnectionState.Connected }
        .stateIn(viewModelScope, SharingStarted.Eagerly, manager.connectionState.value is ConnectionState.Connected)

    private val _seleccion = MutableStateFlow(SeleccionPids.PEDAL_Y_MARIPOSA)
    val seleccion: StateFlow<List<String>> = _seleccion.asStateFlow()

    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje.asStateFlow()

    private val _pidNoDisponible = MutableStateFlow<DisponibilidadPid?>(null)
    val pidNoDisponible: StateFlow<DisponibilidadPid?> = _pidNoDisponible.asStateFlow()

    private val ventana = VentanaCaptura(VENTANA_MAXIMA_MS)
    private val _series = MutableStateFlow<Map<String, SerieCaptura>>(emptyMap())

    private val opciones = MutableStateFlow(OpcionesGrafica())

    val dialogoVref: StateFlow<Boolean> = opciones.map { it.dialogoVref }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val grafica: StateFlow<GraficaCapturaUi> = combine(_series, opciones, estadisticas) { series, o, stats ->
        MapeoGraficaCaptura.de(
            EntradaGraficaCaptura(
                series = o.congeladas ?: series,
                nombre = ::nombreDe,
                unidadPid = { registry.getDefinition(it)?.unit.orEmpty() },
                hz = stats?.hzPorPid.orEmpty(),
                unidad = o.unidad,
                referencia = o.referencia,
                ventanaMs = o.ventanaMs,
                pausada = o.congeladas != null,
                bandas = o.bandas,
            ).enUnidades(units),
            resolver,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MapeoGraficaCaptura.de(entradaVacia(), resolver))

    private var refresco: Job? = null

    init {
        viewModelScope.launch { cargarReferencias() }
        viewModelScope.launch { cargarSeleccion() }
        viewModelScope.launch { capacidadesEcu.collect { reconciliarSeleccion() } }
        viewModelScope.launch { estado.collect(::alCambiarEstado) }
        viewModelScope.launch { anotarCapturasTerminadas() }
    }

    /** PIDs de modo 01, incluidos los que la ECU no anuncia para poder explicarlos. */
    fun candidatos(): List<PidDefinition> =
        registry.allDefinitions().filter { it.mode == "01" }.sortedBy { it.pid }

    fun disponibilidad(pid: String): DisponibilidadPid {
        val nombre = registry.getDefinition(pid)?.displayName(resolver.locale)?.lowercase()
            ?: resolver.get(R.string.sensors_this_parameter)
        return DisponibilidadPid.resolver(pid, nombre, registry, resolver)
    }

    fun nombreDe(pid: String): String = registry.getDefinition(pid)?.displayName(resolver.locale) ?: pid

    fun alternar(pid: String) {
        val disponibilidad = disponibilidad(pid)
        val nuevaSeleccion = seleccionTrasAlternar(_seleccion.value, pid, disponibilidad)
        if (nuevaSeleccion == null) {
            _pidNoDisponible.value = resolverAvisoPidNoDisponible(
                actual = _pidNoDisponible.value,
                rechazo = disponibilidad,
                disponibilidad = ::disponibilidad,
            )
            return
        }
        _pidNoDisponible.value = resolverAvisoPidNoDisponible(
            actual = _pidNoDisponible.value,
            seleccionValida = true,
            disponibilidad = ::disponibilidad,
        )
        guardarSeleccion(nuevaSeleccion)
    }

    fun elegirPedalYMariposa() {
        val estados = SeleccionPids.PEDAL_Y_MARIPOSA.map(::disponibilidad)
        val disponibles = estados.filter(DisponibilidadPid::puedeConsultarse).map(DisponibilidadPid::pid)
        if (disponibles.isEmpty()) {
            val rechazo = estados.first().copy(motivo = resolver.get(R.string.sensors_pedal_throttle_not_reported))
            _pidNoDisponible.value = resolverAvisoPidNoDisponible(
                actual = _pidNoDisponible.value,
                rechazo = rechazo,
                disponibilidad = ::disponibilidad,
            )
            return
        }
        _pidNoDisponible.value = resolverAvisoPidNoDisponible(
            actual = _pidNoDisponible.value,
            seleccionValida = true,
            disponibilidad = ::disponibilidad,
        )
        guardarSeleccion(disponibles)
    }

    fun iniciar() {
        viewModelScope.launch {
            val minutos = settings.data.first()[PreferencesKeys.FAST_CAPTURE_MAX_MIN] ?: DURACION_DEFAULT_MIN
            val config = ConfigCaptura(_seleccion.value, minutos.coerceIn(1, 30) * 60_000L)
            captura.iniciar(config)
                .onSuccess { inicio ->
                    _mensaje.value = inicio.pidsNoSoportados.takeIf { it.isNotEmpty() }
                        ?.let { resolver.get(R.string.sensors_capture_pid_unsupported, it.joinToString()) }
                }
                .onFailure { _mensaje.value = it.message }
        }
    }

    fun detener() {
        viewModelScope.launch { captura.detener() }
    }

    fun descartarMensaje() {
        _mensaje.value = null
    }

    fun motivoVisible(motivo: String): String = motivoVisible(motivo, resolver)

    fun textoRestablecerVref(referencia: EstadoVref): String? = ResolutorVref.textoRestablecer(referencia, resolver)

    fun elegirUnidad(unidad: UnidadPosicion) = opciones.update { it.copy(unidad = unidad) }

    fun elegirVentana(ms: Long) = opciones.update { it.copy(ventanaMs = ms.coerceIn(VENTANA_MINIMA_MS, VENTANA_MAXIMA_MS)) }

    // Congela el dibujo, no la captura: el anillo sigue llenándose y al reanudar se ve lo último.
    fun pausar(pausada: Boolean) = opciones.update { it.copy(congeladas = if (pausada) _series.value else null) }

    fun pedirVref() = opciones.update { it.copy(dialogoVref = true) }

    fun cerrarVref() = opciones.update { it.copy(dialogoVref = false) }

    fun guardarVref(voltios: Double?) {
        cerrarVref()
        viewModelScope.launch {
            runCatching { fuenteVref.guardar(voltios) }.onFailure { Timber.w(it, "FastCapture: no se pudo guardar la referencia") }
            cargarReferencias()
        }
    }

    suspend fun exportarLargo(context: Context) {
        val ruta = ultimoResumen.value?.rutaCsv ?: return
        CsvShare.shareFile(context, File(ruta), resolver)
    }

    suspend fun exportarAncho(context: Context) {
        val inicio = captura.capturaEnMemoria() ?: return
        val inicioEpochMs = captura.inicioEpochMs(inicio.id) ?: return
        val muestras = captura.muestrasActuales()
        if (muestras.isEmpty()) return
        CsvShare.shareCsv(
            context = context,
            tipo = "ancho-captura",
            header = CapturaCsv.cabeceraAncha(inicio.pidsAceptados),
            rows = CapturaCsv.filasAnchas(muestras, inicio.pidsAceptados, inicioEpochMs).asSequence(),
            comment = "revscope-captura v1 (ancho); pids=${inicio.pidsAceptados.joinToString(",")}", // i18n-ignore
            resolver = resolver,
        )
    }

    // La referencia puede venir del multímetro de la sesión abierta: se relee al empezar cada captura.
    private suspend fun cargarReferencias() {
        val actual = vehiculo.actual()
        val referencia = runCatching { fuenteVref.actual() }.onFailure { Timber.w(it, "FastCapture: sin referencia") }.getOrNull()
        val bandas = runCatching { repositorio.bandasResueltas(actual?.claveModelo, actual?.tipo ?: VehicleType.MOTORCYCLE) }
            .onFailure { Timber.w(it, "FastCapture: sin bandas del vehículo") }
            .getOrNull()
        opciones.update { o -> o.copy(referencia = referencia ?: o.referencia, bandas = bandas ?: o.bandas) }
    }

    private fun entradaVacia() = EntradaGraficaCaptura(
        emptyMap(), ::nombreDe, { "" }, emptyMap(), UnidadPosicion.PORCENTAJE,
        OpcionesGrafica().referencia, VENTANA_MINIMA_MS, pausada = false, bandas = emptyMap(),
    )

    private suspend fun cargarSeleccion() {
        runCatching { settings.data.first()[PreferencesKeys.FAST_CAPTURE_PIDS] }
            .onSuccess {
                _seleccion.value = SeleccionPids.desdeCsv(it)
                reconciliarSeleccion()
            }
            .onFailure { Timber.w(it, "FastCapture: no se pudo leer la selección") }
    }

    private fun reconciliarSeleccion() {
        val resultado = reconciliarPids(_seleccion.value, ::disponibilidad)
        _pidNoDisponible.value = resolverAvisoPidNoDisponible(
            actual = _pidNoDisponible.value,
            rechazo = resultado.rechazados.firstOrNull(),
            disponibilidad = ::disponibilidad,
        )
        if (resultado.aceptados != _seleccion.value) guardarSeleccion(resultado.aceptados)
    }

    private fun guardarSeleccion(pids: List<String>) {
        _seleccion.value = pids
        viewModelScope.launch {
            runCatching { settings.edit { it[PreferencesKeys.FAST_CAPTURE_PIDS] = SeleccionPids.aCsv(pids) } }
                .onFailure { Timber.w(it, "FastCapture: no se pudo guardar la selección") }
        }
    }

    private suspend fun anotarCapturasTerminadas() {
        ultimoResumen.terminadasDesdeAhora().collect { resumen ->
            registro.anotarCaptura(resumen, captura.muestrasActuales())
        }
    }

    private fun alCambiarEstado(nuevo: EstadoCaptura) {
        refresco?.cancel()
        if (nuevo !is EstadoCaptura.Activa) return
        ventana.reiniciar()
        pausar(false)
        viewModelScope.launch { cargarReferencias() }
        refresco = viewModelScope.launch { refrescarGrafica(nuevo.inicio.id) }
    }

    private suspend fun refrescarGrafica(id: String) {
        while (true) {
            captura.pagina(id, ventana.cursor, MAX_POR_REFRESCO, pids = null)?.let(ventana::agregar)
            _series.value = ventana.series()
            delay(REFRESCO_GRAFICA_MS)
        }
    }

    companion object {
        const val MAX_PIDS = LimitesCaptura.MAX_PIDS
        private const val DURACION_DEFAULT_MIN = 5
        private const val REFRESCO_GRAFICA_MS = 150L
        private const val MAX_POR_REFRESCO = 20_000
        const val VENTANA_MINIMA_MS = 10_000L
        const val VENTANA_MAXIMA_MS = 30_000L
    }
}

internal data class OpcionesGrafica(
    val unidad: UnidadPosicion = UnidadPosicion.PORCENTAJE,
    val ventanaMs: Long = FastCaptureViewModel.VENTANA_MINIMA_MS,
    val congeladas: Map<String, SerieCaptura>? = null,
    val referencia: EstadoVref = EstadoVref(ReferenciaVoltaje.TIPICA, null, null),
    val bandas: Map<String, BandaReferencia> = emptyMap(),
    val dialogoVref: Boolean = false,
)

// La captura guardada sigue en métrico; la gráfica recibe números y etiquetas ya en el sistema elegido.
internal fun EntradaGraficaCaptura.enUnidades(units: UnitFormatter): EntradaGraficaCaptura {
    if (units.system == UnitSystem.METRIC) return this
    val metrica = unidadPid
    return copy(
        series = series.mapValues { (pid, serie) -> serieEnUnidades(serie, metrica(pid), units) },
        unidadPid = { units.labelForMetric(metrica(it)) },
    )
}

private fun serieEnUnidades(serie: SerieCaptura, unidad: String, units: UnitFormatter): SerieCaptura =
    serie.map { (t, v) -> t to units.fromMetric(v, unidad) }

internal data class ReconciliacionPids(
    val aceptados: List<String>,
    val rechazados: List<DisponibilidadPid>,
)

internal fun reconciliarPids(
    seleccion: List<String>,
    disponibilidad: (String) -> DisponibilidadPid,
): ReconciliacionPids {
    val estados = seleccion.map(disponibilidad)
    return ReconciliacionPids(
        aceptados = estados.filter(DisponibilidadPid::puedeConsultarse).map(DisponibilidadPid::pid),
        rechazados = estados.filterNot(DisponibilidadPid::puedeConsultarse),
    )
}

internal fun seleccionTrasAlternar(
    seleccion: List<String>,
    pid: String,
    disponibilidad: DisponibilidadPid,
): List<String>? {
    if (pid in seleccion) return seleccion - pid
    if (!disponibilidad.puedeConsultarse) return null
    return SeleccionPids.alternar(seleccion, pid)
}

internal fun resolverAvisoPidNoDisponible(
    actual: DisponibilidadPid?,
    rechazo: DisponibilidadPid? = null,
    seleccionValida: Boolean = false,
    disponibilidad: (String) -> DisponibilidadPid,
): DisponibilidadPid? {
    if (rechazo != null) return rechazo
    if (seleccionValida || actual == null) return null
    return actual.takeIf { disponibilidad(it.pid).estado == EstadoSoporte.NoSoportado }
}
