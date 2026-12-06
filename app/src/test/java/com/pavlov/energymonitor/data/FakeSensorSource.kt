package com.pavlov.energymonitor.data

import com.pavlov.energymonitor.domain.PhoneSensorType
import com.pavlov.energymonitor.domain.SensorReading
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * ПЗ 17: фейкове джерело сенсорних даних для тестів `SensorsViewModel` — на відміну від
 * [PhoneSensorMonitor], не потребує реального [android.hardware.SensorManager]/Robolectric,
 * а головне — не має жодного `delay()`, тож тест керує кожною емісією вручну й не ризикує
 * повторити зависання `runTest`, яке сталось із «гарячим» потоком у ПЗ 13 (PW4).
 */
class FakeSensorSource : SensorSource {
    private val unavailable = mutableSetOf<PhoneSensorType>()
    private val flows = PhoneSensorType.entries.associateWith { MutableSharedFlow<SensorReading>(extraBufferCapacity = 8) }

    override fun isAvailable(type: PhoneSensorType): Boolean = type !in unavailable

    override fun readings(type: PhoneSensorType): Flow<SensorReading> = flows.getValue(type).asSharedFlow()

    override fun vector(type: PhoneSensorType): Flow<FloatArray> = MutableSharedFlow<FloatArray>().asSharedFlow()

    fun markUnavailable(type: PhoneSensorType) {
        unavailable += type
    }

    suspend fun emit(type: PhoneSensorType, value: Float) {
        flows.getValue(type).emit(SensorReading(type, value, System.currentTimeMillis()))
    }
}
