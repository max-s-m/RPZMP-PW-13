package com.example.pw13.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pw13.viewmodel.TelemetryStreamViewModel

@Composable
fun FlowLevel3(vm: TelemetryStreamViewModel = viewModel()) {
    val state by vm.combinedState.collectAsState()

    LaunchedEffect(Unit) {
        vm.startCombinedHotStreams()
    }

    Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = 540.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Просунутий Flow: combine + SharedFlow + retryWhen", style = MaterialTheme.typography.titleLarge)
            Text(state.statusNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Пакет гарячого потоку #${state.tick}", style = MaterialTheme.typography.titleSmall)
                    Text("Поточне навантаження: ${String.format("%.2f", state.livePowerMw)} МВт")
                    Text("Напруга шини: ${String.format("%.1f", state.liveVoltageKv)} кВ")
                    Text("Прогноз моделі (30 хв): ${String.format("%.2f", state.forecastMw)} МВт")
                    Text("Відхилення від прогнозу: ${String.format("%+.2f", state.deviationMw)} МВт")
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { vm.startCombinedHotStreams() }, modifier = Modifier.weight(1f)) {
                    Text("Підключити потоки")
                }
                OutlinedButton(onClick = { vm.triggerAdvancedTransientError() }, modifier = Modifier.weight(1f)) {
                    Text("Збій + автоповтор")
                }
            }
        }
    }
}