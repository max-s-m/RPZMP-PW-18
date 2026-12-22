package com.example.pw18.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pw18.notifications.AlertCategory
import com.example.pw18.viewmodel.AlertsControlViewModel

@Composable
fun NotifyLevel2(vm: AlertsControlViewModel = viewModel()) {
    val enabled by vm.notificationsEnabled.collectAsState()
    val category by vm.selectedCategory.collectAsState()
    val status by vm.statusInfo.collectAsState()

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Середній: канали, категорії та WorkManager", style = MaterialTheme.typography.titleMedium)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Увімкнути сповіщення")
            Switch(checked = enabled, onCheckedChange = { vm.toggleNotificationsEnabled(it) })
        }

        Text("Категорія події:", style = MaterialTheme.typography.titleSmall)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            AlertCategory.entries.forEach { cat ->
                FilterChip(
                    selected = category == cat,
                    onClick = { vm.selectCategory(cat) },
                    label = { Text(cat.label) }
                )
            }
        }

        Button(onClick = { vm.scheduleCategorizedNotification() }, modifier = Modifier.fillMaxWidth()) {
            Text("Запланувати через WorkManager (2 с)")
        }
        Text(status, style = MaterialTheme.typography.bodySmall)
    }
}