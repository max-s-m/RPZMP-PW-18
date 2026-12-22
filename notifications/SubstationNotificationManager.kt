package com.example.pw18.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.example.pw18.MainActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AlertCategory(val label: String, val channelId: String) {
    TEMPERATURE("Температура трансформатора", "pw18_temp_channel"),
    REMINDER("Нагадування про огляд", "pw18_reminder_channel")
}

data class ActiveAlertItem(
    val id: Int,
    val title: String,
    val message: String,
    val category: AlertCategory,
    val status: String = "Очікує реакції"
)

/**
 * Спільний реактивний стан сповіщень для миттєвої синхронізації між
 * BroadcastReceiver (дії зі шторки сповіщень) та Compose UI.
 */
object NotificationAlertRepository {
    private val _alerts = MutableStateFlow<List<ActiveAlertItem>>(emptyList())
    val alerts: StateFlow<List<ActiveAlertItem>> = _alerts.asStateFlow()

    fun upsertAlert(item: ActiveAlertItem) {
        _alerts.value = listOf(item) + _alerts.value.filterNot { it.id == item.id }
    }

    fun updateStatus(alertId: Int, newStatus: String) {
        _alerts.value = _alerts.value.map {
            if (it.id == alertId) it.copy(status = newStatus) else it
        }
    }
}

object SubstationNotificationHelper {
    const val BASIC_CHANNEL_ID = "pw18_basic_channel"
    const val ACTION_CONFIRM = "com.example.pw18.ACTION_CONFIRM"
    const val ACTION_DEFER = "com.example.pw18.ACTION_DEFER"
    const val EXTRA_ALERT_ID = "extra_alert_id"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val basic = NotificationChannel(BASIC_CHANNEL_ID, "Загальні події ПС-17", NotificationManager.IMPORTANCE_DEFAULT)
        val temp = NotificationChannel(
            AlertCategory.TEMPERATURE.channelId,
            "Аварійна температура",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION), null)
        }
        val reminder = NotificationChannel(
            AlertCategory.REMINDER.channelId,
            "Планові нагадування",
            NotificationManager.IMPORTANCE_DEFAULT
        )

        nm.createNotificationChannels(listOf(basic, temp, reminder))
    }

    fun showSimpleNotification(context: Context, id: Int, title: String, text: String, channelId: String = BASIC_CHANNEL_ID) {
        ensureChannels(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val openIntent = PendingIntent.getActivity(
            context, id, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openIntent)
            .setAutoCancel(true)
            .build()

        nm.notify(id, notification)
    }

    fun showInteractiveAlert(context: Context, item: ActiveAlertItem) {
        ensureChannels(context)
        NotificationAlertRepository.upsertAlert(item)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val confirmIntent = PendingIntent.getBroadcast(
            context,
            item.id * 10 + 1,
            Intent(context, NotificationActionReceiver::class.java).apply {
                action = ACTION_CONFIRM
                putExtra(EXTRA_ALERT_ID, item.id)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val deferIntent = PendingIntent.getBroadcast(
            context,
            item.id * 10 + 2,
            Intent(context, NotificationActionReceiver::class.java).apply {
                action = ACTION_DEFER
                putExtra(EXTRA_ALERT_ID, item.id)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, item.category.channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(item.title)
            .setContentText(item.message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .addAction(0, "Підтвердити", confirmIntent)
            .addAction(0, "Відкласти", deferIntent)
            .setAutoCancel(true)
            .build()

        nm.notify(item.id, notification)
    }
}

/**
 * Обробляє натискання кнопок прямо в сповіщенні без відкриття інтерфейсу застосунку.
 */
class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val alertId = intent.getIntExtra(SubstationNotificationHelper.EXTRA_ALERT_ID, -1)
        if (alertId == -1) return

        when (intent.action) {
            SubstationNotificationHelper.ACTION_CONFIRM ->
                NotificationAlertRepository.updateStatus(alertId, "Підтверджено зі сповіщення")
            SubstationNotificationHelper.ACTION_DEFER ->
                NotificationAlertRepository.updateStatus(alertId, "Відкладено на 5 хв")
        }

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(alertId)
    }
}

/**
 * Фоновий Worker (WorkManager) для відкладеного запуску запланованих сповіщень.
 */
class ScheduledAlertWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        val id = inputData.getInt("id", 300)
        val title = inputData.getString("title") ?: "Подія ПС-17"
        val message = inputData.getString("message") ?: "Планове повідомлення"
        val categoryName = inputData.getString("category") ?: AlertCategory.REMINDER.name
        val category = AlertCategory.valueOf(categoryName)

        SubstationNotificationHelper.showSimpleNotification(
            context = applicationContext,
            id = id,
            title = title,
            text = message,
            channelId = category.channelId
        )
        return Result.success()
    }
}