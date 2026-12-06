package com.pavlov.energymonitor.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build

/** ПЗ 18: канали сповіщень — групують повідомлення за пріоритетом, звуком і призначенням. */
object NotificationChannels {
    const val THRESHOLD_ALERTS = "threshold_alerts"
    const val REMINDERS = "reminders"

    /** Викликається один раз при старті застосунку ([com.pavlov.energymonitor.EnergyMonitorApp]). */
    fun ensure(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(THRESHOLD_ALERTS, "Перевищення порогу сенсора", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Миттєві сповіщення, коли показник сенсора перевищує встановлений поріг."
                enableVibration(true)
            },
        )
        manager.createNotificationChannel(
            NotificationChannel(REMINDERS, "Заплановані нагадування", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Нагадування, заплановані через WorkManager."
            },
        )
    }
}
