package com.example.pw13.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlin.random.Random

data class SensorMeasurement(
    val sensorName: String,
    val powerMw: Double,
    val voltageKv: Double,
    val tick: Int
)

data class LoadPrediction(
    val predictedMw: Double,
    val horizonMinutes: Int
)

/**
 * Джерело асинхронних потоків даних для підстанції:
 * - "холодні" потоки (flow { ... }), що активуються при підписці;
 * - "гарячий" потік (SharedFlow), що постійно генерує телеметрію у фоні.
 */
class SubstationFlowEngine {
    private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _hotTelemetryStream = MutableSharedFlow<SensorMeasurement>(replay = 1)
    val hotTelemetryStream: SharedFlow<SensorMeasurement> = _hotTelemetryStream.asSharedFlow()

    init {
        // Постійна фонова генерація даних у "гарячий" потік
        engineScope.launch {
            var step = 1
            while (true) {
                val sample = SensorMeasurement(
                    sensorName = "Шина 110 кВ (Live)",
                    powerMw = 18.0 + Random.nextInt(22) + Random.nextDouble(0.0, 0.9),
                    voltageKv = 109.2 + Random.nextDouble(0.0, 2.1),
                    tick = step++
                )
                _hotTelemetryStream.emit(sample)
                delay(1000)
            }
        }
    }

    /**
     * "Холодний" потік датчика потужності підстанції.
     */
    fun coldSensorFlow(simulateFailure: Boolean = false): Flow<SensorMeasurement> = flow {
        for (i in 1..20) {
            delay(850)
            if (simulateFailure && i == 3) {
                throw IllegalStateException("Втрачено зв'язок із датчиком Т1 (крок $i)")
            }
            emit(
                SensorMeasurement(
                    sensorName = "Трансформатор Т1",
                    powerMw = 12.0 + Random.nextInt(26) + Random.nextDouble(0.0, 0.8),
                    voltageKv = 110.0 + Random.nextDouble(-1.2, 1.4),
                    tick = i
                )
            )
        }
    }

    /**
     * "Холодний" потік прогнозної моделі споживання електроенергії.
     */
    fun coldForecastFlow(): Flow<LoadPrediction> = flow {
        while (true) {
            emit(
                LoadPrediction(
                    predictedMw = 24.0 + Random.nextInt(14) + Random.nextDouble(0.0, 0.5),
                    horizonMinutes = 30
                )
            )
            delay(1500)
        }
    }
}