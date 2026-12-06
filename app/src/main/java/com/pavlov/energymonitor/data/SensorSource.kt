package com.pavlov.energymonitor.data

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.pavlov.energymonitor.domain.PhoneSensorType
import com.pavlov.energymonitor.domain.SensorMath
import com.pavlov.energymonitor.domain.SensorReading
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * ПЗ 17: абстракція над джерелом сенсорних даних. Інтерфейс дозволяє підмінити
 * реальний [SensorManager] фейком у тестах `ViewModel` (`FakeSensorSource`),
 * так само, як [com.pavlov.energymonitor.data.remote.SessionStore] був абстрагований у ПЗ 11.
 */
interface SensorSource {
    fun isAvailable(type: PhoneSensorType): Boolean

    /** Потік показників сенсора: модуль вектора для акселерометра/гіроскопа, люкси для освітлення. */
    fun readings(type: PhoneSensorType): Flow<SensorReading>

    /** Сирий вектор (x, y, z) — потрібен для кастомного компонента (ПЗ 20). */
    fun vector(type: PhoneSensorType): Flow<FloatArray>
}

class PhoneSensorMonitor(context: Context) : SensorSource {
    private val sensorManager = context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    override fun isAvailable(type: PhoneSensorType): Boolean = sensorManager.getDefaultSensor(type.androidType) != null

    override fun readings(type: PhoneSensorType): Flow<SensorReading> = callbackFlow {
        val sensor = sensorManager.getDefaultSensor(type.androidType)
        if (sensor == null) {
            close()
            return@callbackFlow
        }
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val value = when (type) {
                    PhoneSensorType.LIGHT -> event.values[0]
                    PhoneSensorType.ACCELEROMETER, PhoneSensorType.GYROSCOPE ->
                        SensorMath.magnitude(event.values[0], event.values[1], event.values[2])
                }
                if (SensorMath.isPlausible(type, value)) {
                    trySend(SensorReading(type, value, System.currentTimeMillis()))
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        // ПЗ 17: реєструємо слухача під час підписки на потік.
        sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        // ПЗ 17: відписка через DisposableEffect-подібний механізм callbackFlow — awaitClose
        // гарантовано спрацьовує, коли корутина збирання скасована, тож витоку ресурсу немає.
        awaitClose { sensorManager.unregisterListener(listener) }
    }

    override fun vector(type: PhoneSensorType): Flow<FloatArray> = callbackFlow {
        val sensor = sensorManager.getDefaultSensor(type.androidType)
        if (sensor == null) {
            close()
            return@callbackFlow
        }
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                trySend(event.values.copyOf())
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        awaitClose { sensorManager.unregisterListener(listener) }
    }
}
