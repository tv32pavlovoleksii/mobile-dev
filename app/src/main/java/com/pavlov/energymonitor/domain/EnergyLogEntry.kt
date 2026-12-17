package com.pavlov.energymonitor.domain

/**
 * ПЗ 22: один запис журналу показників для експорту/імпорту (CSV, JSON).
 * [timestampMs] — епоха в мілісекундах (а не готовий рядок дати), щоб формат
 * серіалізації можна було міняти, не зачіпаючи сам запис.
 */
data class EnergyLogEntry(
    val timestampMs: Long,
    val powerW: Int,
    val costUah: Double,
    val status: String = "Активна",
)
