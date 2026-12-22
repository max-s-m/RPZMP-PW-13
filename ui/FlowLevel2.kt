package com.example.pw13.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pw13.viewmodel.TelemetryStreamViewModel

@Composable
fun FlowLevel2(vm: TelemetryStreamViewModel = viewModel()) {
    val filterText by vm.minPowerFilterText.collectAsState()
    val telemetry by vm.mediumTelemetry.collectAsState()
    val error by vm.mediumError.collectAsState()
    var simulateError by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Середній Flow: filter, map, debounce, catch", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = filterText,
            onValueChange = { vm.updateMinPowerFilter(it) },
            label = { Text("Мін. поріг потужності (МВт, debounce)") },
            modifier = Modifier.fillMaxWidth()
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = simulateError, onCheckedChange = { simulateError = it })
            Text("Симулювати збій датчика на 3-му кроці")
        }
        Button(onClick = { vm.startTransformedFlow(simulateError) }, modifier = Modifier.fillMaxWidth()) {
            Text("Запустити потік з трансформацією")
        }
        if (error != null) {
            Text(error!!, color = MaterialTheme.colorScheme.error)
        }
        telemetry?.let { item ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(item.title, style = MaterialTheme.typography.titleSmall)
                    Text(item.formattedLoad)
                    Text(item.loadLevel, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}