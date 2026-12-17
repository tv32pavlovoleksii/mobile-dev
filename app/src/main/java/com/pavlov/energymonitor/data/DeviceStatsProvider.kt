package com.pavlov.energymonitor.data

import android.app.ActivityManager
import android.content.Context
import android.os.BatteryManager
import com.pavlov.energymonitor.domain.DeviceStats
import kotlinx.coroutines.delay
import java.io.RandomAccessFile

/**
 * ПЗ 26: джерело знімків стану ресурсів пристрою. Інтерфейс (а не конкретний клас)
 * дозволяє підмінити реальні системні виміри фейком у тестах `DeviceViewModel` (ПЗ 25) —
 * так само, як [com.pavlov.energymonitor.data.SensorSource] відокремлює `ViewModel`
 * від реального `SensorManager`.
 */
interface DeviceStatsProvider {
    suspend fun snapshot(): DeviceStats
}

/**
 * Реальна реалізація: заряд батареї через [BatteryManager], використання пам'яті через
 * [ActivityManager.MemoryInfo], завантаження CPU — класичним способом без root-прав:
 * два читання `/proc/stat` з короткою паузою між ними, різниця лічильників idle/total.
 */
class AndroidDeviceStatsProvider(private val context: Context) : DeviceStatsProvider {
    override suspend fun snapshot(): DeviceStats = DeviceStats(
        cpuPercent = readCpuPercent(),
        memoryPercent = readMemoryPercent(),
        batteryPercent = readBatteryPercent(),
    )

    private fun readBatteryPercent(): Int {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        return bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)
    }

    private fun readMemoryPercent(): Int {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        if (info.totalMem <= 0L) return 0
        val used = info.totalMem - info.availMem
        return ((used.toDouble() / info.totalMem) * 100).toInt().coerceIn(0, 100)
    }

    /** На деяких пристроях `/proc/stat` буває недоступний — тоді чесно повертаємо 0, а не падаємо. */
    private suspend fun readCpuPercent(): Int = try {
        val (idle1, total1) = readProcStat()
        delay(260)
        val (idle2, total2) = readProcStat()
        val totalDelta = total2 - total1
        if (totalDelta <= 0L) 0
        else (((totalDelta - (idle2 - idle1)).toDouble() / totalDelta) * 100).toInt().coerceIn(0, 100)
    } catch (e: Exception) {
        0
    }

    private fun readProcStat(): Pair<Long, Long> {
        RandomAccessFile("/proc/stat", "r").use { reader ->
            val values = reader.readLine().split(" ").filter { it.isNotBlank() }.drop(1).map { it.toLong() }
            return values[3] to values.sum()
        }
    }
}
