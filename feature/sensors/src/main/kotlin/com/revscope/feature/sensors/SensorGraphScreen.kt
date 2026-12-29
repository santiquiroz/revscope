package com.revscope.feature.sensors

import com.revscope.core.designsystem.RevScopeColors
import com.revscope.core.designsystem.BarraConVolver
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import android.content.Context
import com.revscope.core.common.export.CsvShare
import com.revscope.core.common.i18n.AndroidStringResolver
import com.revscope.core.common.i18n.StringResolver
import com.revscope.core.common.i18n.LocaleNumbers
import com.revscope.core.designsystem.ChipSeleccion
import com.revscope.core.designsystem.CapacidadesEcuCard
import com.revscope.core.designsystem.rememberUnitFormatter
import com.revscope.core.common.units.fromMetric
import com.revscope.core.common.units.labelForMetric
import com.revscope.core.obd.model.ObdReading
import com.revscope.core.obd.pid.PidDefinition
import kotlinx.coroutines.launch
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberBottom
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberStart
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.core.cartesian.CartesianMeasuringContext
import com.patrykandpatrick.vico.core.cartesian.axis.Axis
import com.patrykandpatrick.vico.core.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.core.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.core.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.core.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.core.cartesian.data.lineSeries
import com.revscope.core.common.format.formatElapsedMmSs
import com.revscope.core.obd.viewmodel.ConnectionViewModel


/** Bottom-axis tick label — the x value is already elapsed seconds since the first reading. */
private val ElapsedTimeFormatter = object : CartesianValueFormatter {
    override fun format(
        context: CartesianMeasuringContext,
        value: Double,
        verticalAxisPosition: Axis.Position.Vertical?,
    ): CharSequence = formatElapsedMmSs(value)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SensorGraphScreen(
    onNavigateBack: () -> Unit,
    connectionVm: ConnectionViewModel = hiltViewModel(),
    vm: SensorViewModel = hiltViewModel(),
) {
    val selectedPid by vm.selectedPid.collectAsState()
    val history by vm.history.collectAsState()
    val capacidades by connectionVm.capacidadesEcu.collectAsState()
    val currentDef = vm.availablePids.find { it.pid == selectedPid }
    val context = LocalContext.current
    val resolver = remember(context) { AndroidStringResolver(context) }
    val locale = LocalConfiguration.current.locales[0]
    val units = rememberUnitFormatter()
    val unidadMetrica = currentDef?.unit.orEmpty()
    val unidadMostrada = units.labelForMetric(unidadMetrica)
    val scope = rememberCoroutineScope()
    // Fresh producer per PID: cancelling a runTransaction mid-flight (old code keyed
    // the effect on `history`) leaves Vico with an empty partial → crash on next update.
    val modelProducer = remember(selectedPid) { CartesianChartModelProducer() }
    var modoCaptura by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        vm.observeReadings(connectionVm)
        vm.observeCapabilities(connectionVm)
    }

    LaunchedEffect(selectedPid) {
        vm.history.collect { points ->
            if (points.size >= 2) {
                val startMs = points.first().timestamp
                modelProducer.runTransaction {
                    lineSeries {
                        series(
                            x = points.map { (it.timestamp - startMs) / 1000.0 },
                            y = points.map { units.fromMetric(it.value, unidadMetrica) },
                        )
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RevScopeColors.Background),
    ) {
        BarraConVolver(
            titulo = stringResource(if (modoCaptura) R.string.sensors_title_fast_capture else R.string.sensors_title),
            onVolver = onNavigateBack,
            acciones = {
                IconButton(onClick = { modoCaptura = !modoCaptura }) {
                    Icon(
                        if (modoCaptura) Icons.Default.ShowChart else Icons.Default.Speed,
                        contentDescription = stringResource(
                            if (modoCaptura) R.string.sensors_content_description_back_to_graph
                            else R.string.sensors_content_description_fast_capture,
                        ),
                        tint = RevScopeColors.Accent,
                    )
                }
                if (!modoCaptura) {
                    IconButton(
                        onClick = { scope.launch { exportSensorHistory(context, currentDef, history, resolver, locale) } },
                        enabled = currentDef != null && history.isNotEmpty(),
                    ) {
                        Icon(
                            Icons.Default.Download,
                            contentDescription = stringResource(R.string.sensors_content_description_export_csv),
                            tint = RevScopeColors.Accent,
                        )
                    }
                }
            },
        )

        if (modoCaptura) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                FastCaptureContent()
            }
            return@Column
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            CapacidadesEcuCard(
                protocolo = capacidades.protocolo,
                pids = capacidades.pidsAnunciados,
                pidsPorRango = capacidades.pidsPorRango,
                tasaEsperada = capacidades.tasaMedidaHz?.let {
                    stringResource(
                        R.string.sensors_measured_expected_rate,
                        LocaleNumbers.decimal(it, 1, locale),
                        capacidades.tasaEsperada,
                    )
                } ?: capacidades.tasaEsperada,
                explicacion = capacidades.explicacion,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                vm.availablePids.forEach { def ->
                    ChipSeleccion(
                        texto = def.displayName(locale),
                        seleccionado = def.pid == selectedPid,
                        onClick = { vm.selectPid(def.pid) },
                    )
                }
            }

            val latestReading = history.lastOrNull()
            if (currentDef != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = latestReading?.value?.let { LocaleNumbers.decimal(units.fromMetric(it, unidadMetrica), 1, locale) }
                            ?: stringResource(R.string.sensors_no_sensor_reading),
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Bold,
                        color = RevScopeColors.Accent,
                    )
                    Text(
                        text = unidadMostrada,
                        fontSize = 16.sp,
                        color = RevScopeColors.TextSecondary,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            if (history.size >= 2) {
                CartesianChartHost(
                    chart = rememberCartesianChart(
                        rememberLineCartesianLayer(),
                        startAxis = VerticalAxis.rememberStart(title = currentDef?.let { unidadMostrada }),
                        bottomAxis = HorizontalAxis.rememberBottom(
                            valueFormatter = ElapsedTimeFormatter,
                            title = stringResource(R.string.sensors_time_axis),
                        ),
                    ),
                    modelProducer = modelProducer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp)
                        .padding(horizontal = 8.dp),
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        stringResource(R.string.sensors_graph_waiting_sensor_data),
                        color = RevScopeColors.TextSecondary,
                        fontSize = 13.sp,
                    )
                }
            }
        }
    }
}

private suspend fun exportSensorHistory(
    context: Context,
    def: PidDefinition?,
    history: List<ObdReading>,
    resolver: StringResolver,
    locale: java.util.Locale,
) {
    if (def == null || history.isEmpty()) return
    CsvShare.shareCsv(
        context = context,
        tipo = "sensor-${def.pid}",
        header = listOf("timestamp_iso", "epoch_ms", "pid", "nombre", "valor", "unidad"),
        rows = history.asSequence().map { reading ->
            listOf(
                CsvShare.isoTimestamp(reading.timestamp),
                reading.timestamp,
                def.pid,
                def.displayName(locale),
                reading.value,
                def.unit,
            )
        },
        resolver = resolver,
    )
}
