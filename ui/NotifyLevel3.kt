package com.example.pw18.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pw18.viewmodel.AlertsControlViewModel

/**
 * Просунутий рівень: кілька інтерактивних сповіщень одночасно (дії у шторці),
 * синхронізація їхнього статусу з UI та відображення актуального показника сенсора.
 */
@Composable
fun NotifyLevel3(vm: AlertsControlViewModel = viewModel()) {
    val alerts by vm.alerts.collectAsState()
    val sensorVal by vm.liveSensorValue.collectAsState()
    val status by vm.statusInfo.collectAsState()

    Box(modifier = Modifier.fillMaxSize().padding(14.dp), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = 560.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Просунутий: інтерактивні сповіщення + сенсор", style = MaterialTheme.typography.titleMedium)
            Text("Активний сенсор вібрації (Live): ${String.format("%.2f", sensorVal)} м/с²", color = MaterialTheme.colorScheme.primary)
            Text(status, style = MaterialTheme.typography.bodySmall)

            Button(onClick = { vm.sendSimultaneousInteractiveAlerts() }, modifier = Modifier.fillMaxWidth()) {
                Text("Надіслати 2 інтерактивні сповіщення")
            }

            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                items(alerts, key = { it.id }) { alert ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("#${alert.id} ${alert.title}", style = MaterialTheme.typography.titleSmall)
                            Text(alert.message, style = MaterialTheme.typography.bodySmall)
                            Text("Статус у реальному часі: ${alert.status}", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}