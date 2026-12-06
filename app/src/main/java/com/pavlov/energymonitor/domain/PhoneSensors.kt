package com.pavlov.energymonitor.domain

import android.hardware.Sensor
import kotlin.math.sqrt

/** ПЗ 17/20: сенсори телефону, якими оперує застосунок. */
enum class PhoneSensorType(val label: String, val androidType: Int, val unit: String, val maxPlausible: Float) {
    ACCELEROMETER("Акселерометр", Sensor.TYPE_ACCELEROMETER, "м/с²", 80f),
    GYROSCOPE("Гіроскоп", Sensor.TYPE_GYROSCOPE, "рад/с", 50f),
    LIGHT("Освітлення", Sensor.TYPE_LIGHT, "лк", 100_000f),
}

/** ПЗ 17 (просунутий рівень): критерій сортування списку сенсорів. */
enum class SensorSortOption(val label: String) {
    NAME("За назвою"),
    VALUE("За значенням"),
}

data class SensorReading(val type: PhoneSensorType, val value: Float, val timestampMs: Long)

/**
 * Чисті функції без залежності від Android-фреймворку (окрім констант [Sensor]) —
 * тому легко тестуються звичайним JUnit без Robolectric.
 */
object SensorMath {
    /** Модуль вектора (x, y, z) — спільна формула для акселерометра й гіроскопа. */
    fun magnitude(x: Float, y: Float, z: Float): Float = sqrt(x * x + y * y + z * z)

    /** Фільтрація «сирих» показників: відкидає NaN/Infinity та фізично неможливі значення. */
    fun isPlausible(type: PhoneSensorType, value: Float): Boolean =
        value.isFinite() && value >= 0f && value <= type.maxPlausible

    /** ПЗ 17: чи перевищує показник поріг сповіщення. */
    fun exceedsThreshold(value: Float, threshold: Float): Boolean = value >= threshold
}
