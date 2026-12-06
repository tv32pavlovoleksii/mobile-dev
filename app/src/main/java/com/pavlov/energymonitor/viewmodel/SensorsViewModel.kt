package com.pavlov.energymonitor.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pavlov.energymonitor.data.SensorSource
import com.pavlov.energymonitor.domain.PhoneSensorType
import com.pavlov.energymonitor.domain.SensorMath
import com.pavlov.energymonitor.domain.SensorReading
import com.pavlov.energymonitor.domain.SensorSortOption
import com.pavlov.energymonitor.notifications.NotificationActionBus
import com.pavlov.energymonitor.notifications.NotificationActionEvent
import com.pavlov.energymonitor.notifications.SensorNotifier
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val MAX_HISTORY = 30

/** Один рядок у списку сенсорів (ПЗ 17): значення може бути відсутнім, доки не прийшло перше. */
data class SensorCard(val type: PhoneSensorType, val value: Float?, val exceeded: Boolean, val available: Boolean)

/**
 * ПЗ 17 (список сенсорів із фільтром/сортуванням/порогом) + ПЗ 18 (сповіщення при
 * перевищенні порогу, журнал дій зі сповіщень) + дані для графіка ПЗ 19.
 */
class SensorsViewModel(
    private val source: SensorSource,
    private val notifier: SensorNotifier,
) : ViewModel() {
    private val _selected = MutableStateFlow(setOf(PhoneSensorType.ACCELEROMETER, PhoneSensorType.LIGHT))
    val selected: StateFlow<Set<PhoneSensorType>> = _selected.asStateFlow()

    private val _threshold = MutableStateFlow(15f)
    val threshold: StateFlow<Float> = _threshold.asStateFlow()

    private val _sort = MutableStateFlow(SensorSortOption.NAME)
    val sort: StateFlow<SensorSortOption> = _sort.asStateFlow()

    private val _latest = MutableStateFlow<Map<PhoneSensorType, SensorReading>>(emptyMap())

    /** ПЗ 19: коротка історія показників на сенсор — джерело для графіка. */
    private val _history = MutableStateFlow<Map<PhoneSensorType, List<SensorReading>>>(emptyMap())
    val history: StateFlow<Map<PhoneSensorType, List<SensorReading>>> = _history.asStateFlow()

    private val _actionLog = MutableStateFlow<List<NotificationActionEvent>>(emptyList())
    val actionLog: StateFlow<List<NotificationActionEvent>> = _actionLog.asStateFlow()

    /** ПЗ 17 (просунутий рівень): фільтрація за вибраними типами + сортування за назвою/значенням. */
    val cards: StateFlow<List<SensorCard>> = combine(_latest, _selected, _sort, _threshold) { latest, selected, sort, threshold ->
        PhoneSensorType.entries
            .filter { it in selected }
            .map { type ->
                val reading = latest[type]
                SensorCard(
                    type = type,
                    value = reading?.value,
                    exceeded = reading != null && SensorMath.exceedsThreshold(reading.value, threshold),
                    available = source.isAvailable(type),
                )
            }
            .sortedWith(
                when (sort) {
                    SensorSortOption.NAME -> compareBy { it.type.label }
                    SensorSortOption.VALUE -> compareByDescending { it.value ?: -1f }
                },
            )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        // ПЗ 17: окремий збирач на кожен тип сенсора — кожен реєструє власний SensorEventListener.
        PhoneSensorType.entries.forEach { type ->
            viewModelScope.launch {
                source.readings(type).collect { reading ->
                    _latest.update { it + (type to reading) }
                    _history.update { map -> map + (type to (map[type].orEmpty() + reading).takeLast(MAX_HISTORY)) }
                    if (type in _selected.value && SensorMath.exceedsThreshold(reading.value, _threshold.value)) {
                        notifier.notifyThresholdExceeded(type, reading.value, _threshold.value)
                    }
                }
            }
        }
        // ПЗ 18: синхронізація дій з інтерактивного сповіщення з інтерфейсом застосунку.
        viewModelScope.launch {
            NotificationActionBus.events.collect { event -> _actionLog.update { (listOf(event) + it).take(10) } }
        }
    }

    fun toggleSelected(type: PhoneSensorType) {
        _selected.update { if (type in it) it - type else it + type }
    }

    fun onThresholdChange(value: Float) {
        _threshold.value = value
    }

    fun onSortChange(option: SensorSortOption) {
        _sort.value = option
    }

    /** ПЗ 20: сирий вектор для кастомного компонента-індикатора. */
    fun vectorFlow(type: PhoneSensorType): Flow<FloatArray> = source.vector(type)

    /** ПЗ 18, базовий рівень: просте сповіщення без категорій і дій. */
    fun sendTestNotification() =
        notifier.notifySimple("Тестове сповіщення", "Просте локальне сповіщення — ПЗ 18, базовий рівень.")

    /** ПЗ 18, середній рівень: не миттєве, а заплановане через WorkManager сповіщення. */
    fun scheduleReminder() =
        notifier.scheduleReminder(10, "Заплановане нагадування", "Минуло 10 секунд — WorkManager спрацював (ПЗ 18, середній рівень).")
}
