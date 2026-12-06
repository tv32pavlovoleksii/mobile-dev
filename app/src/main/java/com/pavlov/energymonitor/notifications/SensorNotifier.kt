package com.pavlov.energymonitor.notifications

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.pavlov.energymonitor.domain.PhoneSensorType
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

const val ACTION_CONFIRM = "CONFIRM"
const val ACTION_POSTPONE = "POSTPONE"
const val EXTRA_ACTION = "extra_action"
const val EXTRA_SENSOR_LABEL = "extra_sensor_label"
const val EXTRA_NOTIFICATION_ID = "extra_notification_id"

/** ПЗ 18: інтерфейс, щоб `ViewModel` не залежав від Android-реалізації напряму (легше тестувати). */
interface SensorNotifier {
    /** Базовий рівень: просте сповіщення без категорій і дій. */
    fun notifySimple(title: String, text: String)

    /** Просунутий рівень: перевищення порогу — інтерактивне сповіщення з кнопками дій. */
    fun notifyThresholdExceeded(type: PhoneSensorType, value: Float, threshold: Float)

    /** Середній рівень: заплановане нагадування через WorkManager (а не миттєво). */
    fun scheduleReminder(delaySeconds: Long, title: String, text: String)
}

class AndroidSensorNotifier(private val context: Context) : SensorNotifier {
    private val nextId = AtomicInteger(1000)

    override fun notifySimple(title: String, text: String) {
        val notification = NotificationCompat.Builder(context, NotificationChannels.REMINDERS)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(nextId.incrementAndGet(), notification)
    }

    override fun notifyThresholdExceeded(type: PhoneSensorType, value: Float, threshold: Float) {
        val id = nextId.incrementAndGet()
        val confirm = actionPendingIntent(id, type.label, ACTION_CONFIRM)
        val postpone = actionPendingIntent(id, type.label, ACTION_POSTPONE)
        val notification = NotificationCompat.Builder(context, NotificationChannels.THRESHOLD_ALERTS)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("${type.label}: поріг перевищено")
            .setContentText("Значення %.1f ${type.unit} ≥ порогу %.1f ${type.unit}".format(value, threshold))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .addAction(0, "Підтвердити", confirm)
            .addAction(0, "Відкласти", postpone)
            .build()
        NotificationManagerCompat.from(context).notify(id, notification)
    }

    override fun scheduleReminder(delaySeconds: Long, title: String, text: String) {
        val data = workDataOf(ReminderWorker.KEY_TITLE to title, ReminderWorker.KEY_TEXT to text)
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delaySeconds, TimeUnit.SECONDS)
            .setInputData(data)
            .build()
        WorkManager.getInstance(context).enqueue(request)
    }

    private fun actionPendingIntent(notificationId: Int, sensorLabel: String, action: String): PendingIntent {
        val intent = Intent(context, NotificationActionReceiver::class.java).apply {
            putExtra(EXTRA_ACTION, action)
            putExtra(EXTRA_SENSOR_LABEL, sensorLabel)
            putExtra(EXTRA_NOTIFICATION_ID, notificationId)
        }
        // requestCode має бути унікальним для кожної дії, інакше PendingIntent-и переписують один одного.
        val requestCode = notificationId * 10 + if (action == ACTION_CONFIRM) 1 else 2
        return PendingIntent.getBroadcast(context, requestCode, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }
}
