package com.pavlov.energymonitor.notifications

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/** Дія користувача з інтерактивного сповіщення (ПЗ 18, просунутий рівень). */
data class NotificationActionEvent(val sensorLabel: String, val action: String, val atMs: Long = System.currentTimeMillis())

/**
 * [android.content.BroadcastReceiver] не має доступу до `ViewModel` напряму, тому дії
 * з кнопок сповіщення («Підтвердити»/«Відкласти») передаються через цю спільну шину —
 * `SensorsViewModel` підписується на неї, щоб синхронізувати стан інтерфейсу (ПЗ 18).
 */
object NotificationActionBus {
    private val _events = MutableSharedFlow<NotificationActionEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<NotificationActionEvent> = _events.asSharedFlow()

    fun emit(event: NotificationActionEvent) {
        _events.tryEmit(event)
    }
}
