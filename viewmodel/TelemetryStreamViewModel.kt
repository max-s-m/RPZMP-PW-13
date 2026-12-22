package com.example.pw13.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pw13.data.LoadPrediction
import com.example.pw13.data.SensorMeasurement
import com.example.pw13.data.SubstationFlowEngine
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.launch

data class ProcessedTelemetryUi(
    val title: String,
    val formattedLoad: String,
    val loadLevel: String
)

data class CombinedGridState(
    val livePowerMw: Double = 0.0,
    val liveVoltageKv: Double = 0.0,
    val forecastMw: Double = 0.0,
    val deviationMw: Double = 0.0,
    val statusNote: String = "Очікування потоків...",
    val tick: Int = 0
)

class TelemetryStreamViewModel : ViewModel() {
    private val engine = SubstationFlowEngine()

    // --- Базовий рівень (колекція холодного потоку) ---
    private val _basicLog = MutableStateFlow<List<String>>(emptyList())
    val basicLog: StateFlow<List<String>> = _basicLog.asStateFlow()
    private var basicJob: Job? = null

    // --- Середній рівень (filter, map, debounce, catch) ---
    private val _minPowerFilterText = MutableStateFlow("15")
    val minPowerFilterText: StateFlow<String> = _minPowerFilterText.asStateFlow()

    private val _mediumTelemetry = MutableStateFlow<ProcessedTelemetryUi?>(null)
    val mediumTelemetry: StateFlow<ProcessedTelemetryUi?> = _mediumTelemetry.asStateFlow()

    private val _mediumError = MutableStateFlow<String?>(null)
    val mediumError: StateFlow<String?> = _mediumError.asStateFlow()
    private var mediumJob: Job? = null

    // --- Просунутий рівень (гарячий потік + combine + retryWhen) ---
    private val _combinedState = MutableStateFlow(CombinedGridState())
    val combinedState: StateFlow<CombinedGridState> = _combinedState.asStateFlow()

    private val _simulateTransientFault = MutableStateFlow(false)
    val simulateTransientFault: StateFlow<Boolean> = _simulateTransientFault.asStateFlow()
    private var advancedJob: Job? = null

    /**
     * Базовий рівень: запуск колекції холодного потоку датчика.
     */
    fun startBasicColdFlow() {
        basicJob?.cancel()
        _basicLog.value = emptyList()
        basicJob = viewModelScope.launch {
            engine.coldSensorFlow(simulateFailure = false).collect { sample ->
                val row = "#${sample.tick} ${sample.sensorName}: ${String.format("%.1f", sample.powerMw)} МВт"
                _basicLog.value = (listOf(row) + _basicLog.value).take(12)
            }
        }
    }

    fun updateMinPowerFilter(value: String) {
        _minPowerFilterText.value = value
    }

    /**
     * Середній рівень: трансформація потоку операторами debounce, filter, map
     * та перехоплення винятків через оператор catch.
     */
    @OptIn(FlowPreview::class)
    fun startTransformedFlow(simulateError: Boolean) {
        mediumJob?.cancel()
        _mediumError.value = null
        mediumJob = viewModelScope.launch {
            val thresholdFlow = _minPowerFilterText
                .debounce(350)
                .map { it.toDoubleOrNull() ?: 0.0 }

            combine(engine.coldSensorFlow(simulateFailure = simulateError), thresholdFlow) { sample, minMw ->
                sample to minMw
            }
                .filter { (sample, minMw) -> sample.powerMw >= minMw }
                .map { (sample, _) ->
                    val level = if (sample.powerMw > 30.0) "ВИСОКЕ НАВАНТАЖЕННЯ" else "Штатний режим"
                    ProcessedTelemetryUi(
                        title = "${sample.sensorName} (крок ${sample.tick})",
                        formattedLoad = "${String.format("%.2f", sample.powerMw)} МВт | ${String.format("%.1f", sample.voltageKv)} кВ",
                        loadLevel = level
                    )
                }
                .catch { e ->
                    _mediumError.value = "Помилка потоку: ${e.message}"
                }
                .collect { uiModel ->
                    _mediumTelemetry.value = uiModel
                }
        }
    }

    fun triggerAdvancedTransientError() {
        _simulateTransientFault.value = true
    }

    /**
     * Просунутий рівень: об'єднання гарячого потоку телеметрії та потоку прогнозу (combine)
     * з автоматичним повторним перезапуском при збоях (retryWhen).
     */
    fun startCombinedHotStreams() {
        if (advancedJob?.isActive == true) return
        advancedJob = viewModelScope.launch {
            combine(engine.hotTelemetryStream, engine.coldForecastFlow()) { live, forecast ->
                live to forecast
            }
                .map { (live: SensorMeasurement, forecast: LoadPrediction) ->
                    if (_simulateTransientFault.value) {
                        _simulateTransientFault.value = false
                        throw IllegalStateException("Короткочасний збій каналу телеметрії")
                    }
                    val diff = live.powerMw - forecast.predictedMw
                    CombinedGridState(
                        livePowerMw = live.powerMw,
                        liveVoltageKv = live.voltageKv,
                        forecastMw = forecast.predictedMw,
                        deviationMw = diff,
                        statusNote = "Синхронізовано (гарячий + прогнозний потоки)",
                        tick = live.tick
                    )
                }
                .retryWhen { cause, attempt ->
                    _combinedState.value = _combinedState.value.copy(
                        statusNote = "Збій (${cause.message}). Автоповтор #${attempt + 1}..."
                    )
                    delay(800)
                    attempt < 3
                }
                .catch { e ->
                    _combinedState.value = _combinedState.value.copy(
                        statusNote = "Критична зупинка потоку: ${e.message}"
                    )
                }
                .collect { state ->
                    _combinedState.value = state
                }
        }
    }
}