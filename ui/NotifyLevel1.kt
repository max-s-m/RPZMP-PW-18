package com.example.pw18.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pw18.viewmodel.AlertsControlViewModel

@Composable
fun NotifyLevel1(vm: AlertsControlViewModel = viewModel()) {
    val status by vm.statusInfo.collectAsState()

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Базовий: локальні сповіщення", style = MaterialTheme.typography.titleMedium)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            OutlinedButton(
                onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Надати дозвіл на сповіщення (Android 13+)") }
        }
        Button(onClick = { vm.sendImmediateBasicNotification() }, modifier = Modifier.fillMaxWidth()) {
            Text("Показати сповіщення зараз")
        }
        OutlinedButton(onClick = { vm.startTimerNotification(3) }, modifier = Modifier.fillMaxWidth()) {
            Text("Сповіщення за таймером (3 с)")
        }
        Text(status, style = MaterialTheme.typography.bodySmall)
    }
}