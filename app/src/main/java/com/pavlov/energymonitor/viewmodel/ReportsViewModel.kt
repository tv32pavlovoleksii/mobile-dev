package com.pavlov.energymonitor.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pavlov.energymonitor.data.LogStorage
import com.pavlov.energymonitor.domain.EnergyCalculator
import com.pavlov.energymonitor.domain.EnergyLogEntry
import com.pavlov.energymonitor.domain.Evidence
import com.pavlov.energymonitor.domain.EvidenceType
import com.pavlov.energymonitor.domain.PowerReading
import com.pavlov.energymonitor.domain.TariffPlan
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

private const val MAX_ENTRIES = 200

/** Увесь стан екрана «Звіти» одним знімком: журнал показників, докази, останнє повідомлення. */
data class ReportsUiState(
    val entries: List<EnergyLogEntry> = emptyList(),
    val evidence: List<Evidence> = emptyList(),
    val message: String? = null,
    val lastPdf: File? = null,
)

/**
 * ПЗ 22 (CSV/JSON) + ПЗ 23 (фото/документи) + ПЗ 24 (PDF). [readingProvider] — те саме
 * джерело миттєвого показника, що й у [MonitorViewModel] (`MonitorRepository.nextLocalReading`),
 * тож «Додати поточний показник» завжди логує реальне (симульоване) значення лічильника,
 * а не випадкове число, як у методичці.
 */
class ReportsViewModel(
    private val repository: LogStorage,
    private val readingProvider: () -> PowerReading,
) : ViewModel() {
    private val _state = MutableStateFlow(ReportsUiState(entries = initialEntries()))
    val state: StateFlow<ReportsUiState> = _state.asStateFlow()

    private fun initialEntries(): List<EnergyLogEntry> =
        repository.loadJson().ifEmpty { repository.loadCsv() }

    /** Базовий рівень ПЗ 22: нове вимірювання стає рядком майбутнього CSV/JSON. */
    fun addCurrentReading() {
        val reading = readingProvider()
        val cost = EnergyCalculator.cost(reading.powerW / 1000.0, TariffPlan.SINGLE)
        val entry = EnergyLogEntry(System.currentTimeMillis(), reading.powerW, cost)
        _state.update { it.copy(entries = (it.entries + entry).takeLast(MAX_ENTRIES), message = null) }
    }

    fun saveCsv() = runIo({ repository.saveCsv(_state.value.entries) }, "Журнал збережено у CSV")
    fun loadCsv() = runIo({ repository.loadCsv() }, "Журнал завантажено з CSV") { entries -> _state.update { it.copy(entries = entries) } }
    fun deleteCsv() = runIo({ repository.deleteCsv() }, "CSV-файл видалено")

    fun saveJson() = runIo({ repository.saveJson(_state.value.entries) }, "Журнал збережено у JSON")
    fun loadJson() = runIo({ repository.loadJson() }, "Журнал завантажено з JSON") { entries -> _state.update { it.copy(entries = entries) } }
    fun deleteJson() = runIo({ repository.deleteJson() }, "JSON-файл видалено")

    fun clearEntries() = _state.update { it.copy(entries = emptyList(), message = "Журнал очищено") }

    /** ПЗ 23: додає доказ (фото лічильника або документ) до списку. URI вже вибраний у UI. */
    fun addEvidence(uriString: String, type: EvidenceType, displayName: String) {
        val evidence = Evidence(uriString, type, displayName, System.currentTimeMillis())
        _state.update { it.copy(evidence = it.evidence + evidence) }
    }

    fun removeEvidence(evidence: Evidence) = _state.update { it.copy(evidence = it.evidence - evidence) }

    /** ПЗ 24: генерує PDF-звіт із поточного журналу. */
    fun generatePdf() {
        viewModelScope.launch {
            val file = repository.generatePdf(_state.value.entries)
            _state.update { it.copy(lastPdf = file, message = "PDF-звіт згенеровано: ${file.name}") }
        }
    }

    fun dismissMessage() = _state.update { it.copy(message = null) }

    private fun <T> runIo(action: () -> T, successMessage: String, onResult: ((T) -> Unit)? = null) {
        viewModelScope.launch {
            val result = action()
            onResult?.invoke(result)
            _state.update { it.copy(message = successMessage) }
        }
    }
}
