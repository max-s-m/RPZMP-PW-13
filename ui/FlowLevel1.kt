package com.example.pw13.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pw13.viewmodel.TelemetryStreamViewModel

@Composable
fun FlowLevel1(vm: TelemetryStreamViewModel = viewModel()) {
    val logs by vm.basicLog.collectAsState()

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Базовий Flow: холодний потік датчика", style = MaterialTheme.typography.titleMedium)
        Button(onClick = { vm.startBasicColdFlow() }, modifier = Modifier.fillMaxWidth()) {
            Text("Запустити збір даних")
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            items(logs) { line ->
                Text(line, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}