package com.pavlov.energymonitor.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat

/**
 * ПЗ 18 (просунутий рівень): обробляє натискання кнопок «Підтвердити»/«Відкласти»
 * прямо зі сповіщення, без відкриття застосунку. Результат передається у
 * [NotificationActionBus], щоб `SensorsViewModel` могла відобразити дію в інтерфейсі.
 */
class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.getStringExtra(EXTRA_ACTION) ?: return
        val sensorLabel = intent.getStringExtra(EXTRA_SENSOR_LABEL) ?: ""
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)
        NotificationActionBus.emit(NotificationActionEvent(sensorLabel, action))
        if (notificationId != -1) {
            NotificationManagerCompat.from(context).cancel(notificationId)
        }
    }
}
