package com.pavlov.energymonitor.data

import com.pavlov.energymonitor.domain.EnergyLogEntry
import java.io.File

/** ПЗ 25: фейкове сховище журналу в пам'яті — замінює файловий I/O у тестах `ReportsViewModel`. */
class FakeLogStorage : LogStorage {
    private var csv: List<EnergyLogEntry>? = null
    private var json: List<EnergyLogEntry>? = null
    var pdfGenerations = 0
        private set

    override fun saveCsv(entries: List<EnergyLogEntry>) { csv = entries }
    override fun loadCsv(): List<EnergyLogEntry> = csv.orEmpty()
    override fun deleteCsv(): Boolean = (csv != null).also { csv = null }

    override fun saveJson(entries: List<EnergyLogEntry>) { json = entries }
    override fun loadJson(): List<EnergyLogEntry> = json.orEmpty()
    override fun deleteJson(): Boolean = (json != null).also { json = null }

    override fun generatePdf(entries: List<EnergyLogEntry>): File {
        pdfGenerations++
        return File.createTempFile("fake_report", ".pdf").apply { deleteOnExit() }
    }
}
