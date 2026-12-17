package com.pavlov.energymonitor.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * ПЗ 25 (ПЗ 22): чиста Kotlin-логіка серіалізації не потребує Android-фреймворку чи
 * емулятора — звичайний JUnit-тест на JVM, саме так, як методичка радить тестувати CSV/JSON.
 */
class EnergyLogFormatTest {
    private val sample = listOf(
        EnergyLogEntry(timestampMs = 1_700_000_000_000, powerW = 1200, costUah = 5.18, status = "Активна"),
        EnergyLogEntry(timestampMs = 1_700_000_100_000, powerW = 950, costUah = 4.1, status = "Активна"),
    )

    @Test fun toCsv_hasHeaderAndOneRowPerEntry() {
        val csv = EnergyLogFormat.toCsv(sample)
        val lines = csv.trim().lines()
        assertEquals(3, lines.size) // заголовок + 2 рядки
        assertTrue(lines[0].startsWith("timestampMs"))
    }

    @Test fun csv_roundTrip_restoresOriginalEntries() {
        val csv = EnergyLogFormat.toCsv(sample)
        val restored = EnergyLogFormat.fromCsv(csv)
        assertEquals(sample, restored)
    }

    @Test fun csv_roundTrip_escapesCommaAndQuoteInStatus() {
        val tricky = listOf(EnergyLogEntry(1L, 100, 1.0, "Помилка, \"перегрів\""))
        val restored = EnergyLogFormat.fromCsv(EnergyLogFormat.toCsv(tricky))
        assertEquals(tricky, restored)
    }

    @Test fun fromCsv_emptyLog_returnsEmptyList() {
        assertEquals(emptyList<EnergyLogEntry>(), EnergyLogFormat.fromCsv(EnergyLogFormat.toCsv(emptyList())))
    }

    @Test fun json_roundTrip_restoresOriginalEntries() {
        val json = EnergyLogFormat.toJson(sample)
        val restored = EnergyLogFormat.fromJson(json)
        assertEquals(sample, restored)
    }

    @Test fun fromJson_blankText_returnsEmptyList() {
        assertEquals(emptyList<EnergyLogEntry>(), EnergyLogFormat.fromJson(""))
    }
}
