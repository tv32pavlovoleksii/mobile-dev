package com.pavlov.energymonitor.data

import android.content.Context
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import com.pavlov.energymonitor.domain.EnergyLogEntry
import com.pavlov.energymonitor.domain.EnergyLogFormat
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale

private const val CSV_FILE_NAME = "energy_log.csv"
private const val JSON_FILE_NAME = "energy_log.json"
private const val PDF_FILE_NAME = "energy_report.pdf"

/**
 * ПЗ 22/24: файлове сховище журналу показників. Інтерфейс (а не `ReportRepository` напряму)
 * дозволяє підмінити файловий I/O фейком у тестах `ReportsViewModel` (ПЗ 25) — так само,
 * як [com.pavlov.energymonitor.notifications.SensorNotifier] відокремлює `ViewModel`
 * від реального `NotificationManager`.
 */
interface LogStorage {
    fun saveCsv(entries: List<EnergyLogEntry>)
    fun loadCsv(): List<EnergyLogEntry>
    fun deleteCsv(): Boolean

    fun saveJson(entries: List<EnergyLogEntry>)
    fun loadJson(): List<EnergyLogEntry>
    fun deleteJson(): Boolean

    fun generatePdf(entries: List<EnergyLogEntry>): File
}

/**
 * CSV/JSON читаються й пишуться у внутрішнє сховище застосунку ([Context.getFilesDir]) —
 * воно приватне, тому не потребує дозволів на доступ до пам'яті (на відміну від зовнішнього
 * сховища). Саму серіалізацію робить Android-незалежний [EnergyLogFormat] (ПЗ 25: його
 * можна протестувати без файлів і без емулятора).
 */
class ReportRepository(private val context: Context) : LogStorage {
    private val csvFile get() = File(context.filesDir, CSV_FILE_NAME)
    private val jsonFile get() = File(context.filesDir, JSON_FILE_NAME)

    override fun saveCsv(entries: List<EnergyLogEntry>) = csvFile.writeText(EnergyLogFormat.toCsv(entries))
    override fun loadCsv(): List<EnergyLogEntry> = if (csvFile.exists()) EnergyLogFormat.fromCsv(csvFile.readText()) else emptyList()
    override fun deleteCsv(): Boolean = csvFile.exists() && csvFile.delete()

    override fun saveJson(entries: List<EnergyLogEntry>) = jsonFile.writeText(EnergyLogFormat.toJson(entries))
    override fun loadJson(): List<EnergyLogEntry> = if (jsonFile.exists()) EnergyLogFormat.fromJson(jsonFile.readText()) else emptyList()
    override fun deleteJson(): Boolean = jsonFile.exists() && jsonFile.delete()

    /**
     * ПЗ 24: формує багатосторінковий PDF-звіт стандартним Android-класом [PdfDocument]
     * (без сторонніх бібліотек) — заголовок, таблиця останніх показників, підсумок.
     * Повертає файл у `filesDir`, звідки його можна відкрити через `FileProvider`.
     */
    override fun generatePdf(entries: List<EnergyLogEntry>): File {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val titlePaint = Paint().apply { textSize = 20f; isFakeBoldText = true }
        val textPaint = Paint().apply { textSize = 14f }
        val rowHeight = 24f
        val maxRowsPerPage = ((PAGE_HEIGHT - 120) / rowHeight).toInt()
        val pages = entries.chunked(maxRowsPerPage).ifEmpty { listOf(emptyList()) }
        val dateFormat = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.forLanguageTag("uk-UA"))

        pages.forEachIndexed { pageIndex, pageEntries ->
            val page = document.startPage(pageInfo)
            val canvas = page.canvas
            var y = 40f
            canvas.drawText("Звіт енергоспоживання — сторінка ${pageIndex + 1} з ${pages.size}", 24f, y, titlePaint)
            y += 30f
            canvas.drawText("Час", 24f, y, textPaint)
            canvas.drawText("Потужність, Вт", 180f, y, textPaint)
            canvas.drawText("Вартість, грн", 340f, y, textPaint)
            canvas.drawText("Статус", 460f, y, textPaint)
            y += rowHeight
            pageEntries.forEach { entry ->
                canvas.drawText(dateFormat.format(entry.timestampMs), 24f, y, textPaint)
                canvas.drawText(entry.powerW.toString(), 180f, y, textPaint)
                canvas.drawText("%.2f".format(entry.costUah), 340f, y, textPaint)
                canvas.drawText(entry.status, 460f, y, textPaint)
                y += rowHeight
            }
            if (pageIndex == pages.lastIndex) {
                y += rowHeight
                canvas.drawText("Усього записів: ${entries.size}", 24f, y, titlePaint)
            }
            document.finishPage(page)
        }

        val file = File(context.filesDir, PDF_FILE_NAME)
        document.writeTo(file.outputStream())
        document.close()
        return file
    }

    companion object {
        private const val PAGE_WIDTH = 595 // A4 при 72 dpi
        private const val PAGE_HEIGHT = 842
    }
}
