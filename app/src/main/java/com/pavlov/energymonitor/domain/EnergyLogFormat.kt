package com.pavlov.energymonitor.domain

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/**
 * ПЗ 22: серіалізація/десеріалізація [EnergyLogEntry] у CSV та JSON.
 * Логіка навмисно відокремлена від файлового I/O (яке лежить у `ReportRepository`
 * і потребує Android `Context`) — завдяки цьому її можна перевірити звичайним
 * JUnit-тестом на JVM, без емулятора (ПЗ 25).
 */
object EnergyLogFormat {
    private const val CSV_HEADER = "timestampMs,powerW,costUah,status"
    private val gson = Gson()
    private val jsonListType = object : TypeToken<List<EnergyLogEntry>>() {}.type

    fun toCsv(entries: List<EnergyLogEntry>): String {
        val rows = entries.joinToString("\n") { e ->
            "${e.timestampMs},${e.powerW},${e.costUah},${escapeCsv(e.status)}"
        }
        return if (rows.isEmpty()) "$CSV_HEADER\n" else "$CSV_HEADER\n$rows\n"
    }

    /** Толерантний до порожніх/пошкоджених рядків: пропускає їх, а не падає з винятком. */
    fun fromCsv(text: String): List<EnergyLogEntry> =
        text.lineSequence()
            .drop(1) // заголовок
            .filter { it.isNotBlank() }
            .mapNotNull { line -> parseCsvLine(line) }
            .toList()

    fun toJson(entries: List<EnergyLogEntry>): String = gson.toJson(entries)

    fun fromJson(text: String): List<EnergyLogEntry> {
        if (text.isBlank()) return emptyList()
        return gson.fromJson(text, jsonListType) ?: emptyList()
    }

    private fun parseCsvLine(line: String): EnergyLogEntry? {
        val parts = splitCsv(line)
        if (parts.size != 4) return null
        val timestamp = parts[0].toLongOrNull() ?: return null
        val power = parts[1].toIntOrNull() ?: return null
        val cost = parts[2].toDoubleOrNull() ?: return null
        return EnergyLogEntry(timestamp, power, cost, parts[3])
    }

    private fun escapeCsv(field: String): String =
        if (field.contains(',') || field.contains('"')) "\"${field.replace("\"", "\"\"")}\"" else field

    /** Розбиває один рядок CSV на поля, коректно обробляючи лапки-екранування (`""` всередині поля). */
    private fun splitCsv(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                c == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> {
                    current.append('"')
                    i++ // пропускаємо другу лапку пари-екранування
                }
                c == '"' -> inQuotes = !inQuotes
                c == ',' && !inQuotes -> { result.add(current.toString()); current.clear() }
                else -> current.append(c)
            }
            i++
        }
        result.add(current.toString())
        return result
    }
}
