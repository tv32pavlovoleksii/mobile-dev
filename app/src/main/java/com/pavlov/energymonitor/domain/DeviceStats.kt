package com.pavlov.energymonitor.domain

/**
 * ПЗ 26: одне знімання стану ресурсів пристрою. Значення — відсотки (0..100),
 * щоб UI (ПЗ 21: анімовані індикатори) міг малювати їх однаково, не знаючи,
 * звідки саме вони взялись (`BatteryManager`, `ActivityManager` чи `/proc/stat`).
 */
data class DeviceStats(
    val cpuPercent: Int,
    val memoryPercent: Int,
    val batteryPercent: Int,
)
