package com.pavlov.energymonitor.notifications

import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import java.util.concurrent.atomic.AtomicInteger

/**
 * ПЗ 18 (середній рівень): заплановане нагадування. На відміну від миттєвого сповіщення
 * при натисканні кнопки, `WorkManager` сам вирішує, коли саме запустити [doWork] — це
 * саме механізм «планування», який вимагає методичка, а не просто `delay()` у корутині.
 */
class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val title = inputData.getString(KEY_TITLE) ?: "Нагадування"
        val text = inputData.getString(KEY_TEXT) ?: ""
        val notification = NotificationCompat.Builder(applicationContext, NotificationChannels.REMINDERS)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(text)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(applicationContext).notify(idCounter.incrementAndGet(), notification)
        return Result.success()
    }

    companion object {
        const val KEY_TITLE = "title"
        const val KEY_TEXT = "text"
        private val idCounter = AtomicInteger(2000)
    }
}
