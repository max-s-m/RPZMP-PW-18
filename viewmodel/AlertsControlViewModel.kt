package com.example.pw18.viewmodel

import android.app.Application
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.pw18.notifications.ActiveAlertItem
import com.example.pw18.notifications.AlertCategory
import com.example.pw18.notifications.NotificationAlertRepository
import com.example.pw18.notifications.ScheduledAlertWorker
import com.example.pw18.notifications.SubstationNotificationHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import kotlin.math.sqrt

class AlertsControlViewModel(application: Application) : AndroidViewModel(application), SensorEventListener {

    private val workManager = WorkManager.getInstance(application)
    private val sensorManager = application.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    val alerts: StateFlow<List<ActiveAlertItem>> = NotificationAlertRepository.alerts

    private val _notificationsEnabled = MutableStateFlow(true)
    val notificationsEnabled: StateFlow<Boolean> = _notificationsEnabled.asStateFlow()

    private val _selectedCategory = MutableStateFlow(AlertCategory.TEMPERATURE)
    val selectedCategory: StateFlow<AlertCategory> = _selectedCategory.asStateFlow()

    private val _liveSensorValue = MutableStateFlow(9.81f)
    val liveSensorValue: StateFlow<Float> = _liveSensorValue.asStateFlow()

    private val _statusInfo = MutableStateFlow("Готово до надсилання сповіщень")
    val statusInfo: StateFlow<String> = _statusInfo.asStateFlow()

    init {
        accelSensor?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
    }

    fun toggleNotificationsEnabled(enabled: Boolean) {
        _notificationsEnabled.value = enabled
        _statusInfo.value = if (enabled) "Сповіщення увімкнено" else "Сповіщення вимкнено"
    }

    fun selectCategory(category: AlertCategory) {
        _selectedCategory.value = category
    }

    fun sendImmediateBasicNotification() {
        if (!_notificationsEnabled.value) {
            _statusInfo.value = "Сповіщення вимкнено користувачем"
            return
        }
        SubstationNotificationHelper.showSimpleNotification(
            context = getApplication(),
            id = 101,
            title = "Підстанція АУ-17",
            text = "Перевірка каналу зв'язку завершена успішно."
        )
        _statusInfo.value = "Надіслано миттєве сповіщення"
    }

    fun startTimerNotification(seconds: Int = 3) {
        if (!_notificationsEnabled.value) return
        viewModelScope.launch {
            _statusInfo.value = "Таймер: $seconds с..."
            delay(seconds * 1000L)
            SubstationNotificationHelper.showSimpleNotification(
                context = getApplication(),
                id = 102,
                title = "Таймер огляду ПС-17",
                text = "Час планового контролю напруги на шинах 10 кВ."
            )
            _statusInfo.value = "Таймер завершено, сповіщення показано"
        }
    }

    fun scheduleCategorizedNotification() {
        if (!_notificationsEnabled.value) return
        val cat = _selectedCategory.value
        val msg = if (cat == AlertCategory.TEMPERATURE) {
            "Температура масла трансформатора Т1 досягла 68°C!"
        } else {
            "Нагадування: провести огляд комірки КРУЕ-110."
        }

        val data = Data.Builder()
            .putInt("id", (200..299).random())
            .putString("title", cat.label)
            .putString("message", msg)
            .putString("category", cat.name)
            .build()

        val request = OneTimeWorkRequestBuilder<ScheduledAlertWorker>()
            .setInitialDelay(2, TimeUnit.SECONDS)
            .setInputData(data)
            .build()

        workManager.enqueue(request)
        _statusInfo.value = "Заплановано через WorkManager (${cat.label})"
    }

    fun sendSimultaneousInteractiveAlerts() {
        if (!_notificationsEnabled.value) return
        val ctx = getApplication<Application>()
        val sensorNow = String.format("%.2f", _liveSensorValue.value)

        SubstationNotificationHelper.showInteractiveAlert(
            ctx,
            ActiveAlertItem(
                id = 401,
                title = "Перегрів Т1 (69°C)",
                message = "Вібрація сенсора: $sensorNow м/с². Підтвердьте переключення.",
                category = AlertCategory.TEMPERATURE
            )
        )
        SubstationNotificationHelper.showInteractiveAlert(
            ctx,
            ActiveAlertItem(
                id = 402,
                title = "Контроль фідера-2",
                message = "Поточний стан телеметрії: $sensorNow м/с². Потрібна реакція.",
                category = AlertCategory.REMINDER
            )
        )
        _statusInfo.value = "Надіслано 2 інтерактивні сповіщення одночасно"
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event ?: return
        if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
            val x = event.values[0]; val y = event.values[1]; val z = event.values[2]
            _liveSensorValue.value = sqrt(x * x + y * y + z * z)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    override fun onCleared() {
        super.onCleared()
        sensorManager.unregisterListener(this)
    }
}