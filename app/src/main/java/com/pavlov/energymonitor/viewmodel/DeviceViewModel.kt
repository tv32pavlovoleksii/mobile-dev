package com.pavlov.energymonitor.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pavlov.energymonitor.data.DeviceStatsProvider
import com.pavlov.energymonitor.domain.DeviceStats
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val MAX_HISTORY = 20
private const val POLL_INTERVAL_MS = 2_000L

/** Увесь стан екрана «Пристрій»: останній знімок і коротка історія для графіків (ПЗ 21/26). */
data class DeviceUiState(
    val stats: DeviceStats = DeviceStats(0, 0, 0),
    val cpuHistory: List<Int> = emptyList(),
    val memoryHistory: List<Int> = emptyList(),
    val batteryHistory: List<Int> = emptyList(),
)

/**
 * ПЗ 26: періодично знімає стан ресурсів пристрою через [DeviceStatsProvider] і накопичує
 * коротку історію для графіка. На відміну від [com.pavlov.energymonitor.viewmodel.SensorsViewModel]
 * (де слухачі підписуються в `init` і живуть, доки живе `ViewModel`), цикл опитування тут
 * свідомо НЕ запускається сам у `init`: [DeviceScreen][com.pavlov.energymonitor.ui.screens.DeviceScreen]
 * вмикає/вимикає його через [startPolling]/[stopPolling] з `DisposableEffect`, щоб застосунок
 * не опитував CPU/пам'ять/батарею, поки вкладка «Пристрій» не видно на екрані.
 */
class DeviceViewModel(private val provider: DeviceStatsProvider) : ViewModel() {
    private val _state = MutableStateFlow(DeviceUiState())
    val state: StateFlow<DeviceUiState> = _state.asStateFlow()

    private var pollingJob: Job? = null

    fun startPolling() {
        if (pollingJob?.isActive == true) return
        pollingJob = viewModelScope.launch {
            while (true) {
                refreshOnce()
                delay(POLL_INTERVAL_MS)
            }
        }
    }

    fun stopPolling() {
        pollingJob?.cancel()
        pollingJob = null
    }

    /** Публічний і `suspend`, щоб тест (ПЗ 25) міг викликати його напряму, без таймера й опитування. */
    suspend fun refreshOnce() {
        val snapshot = provider.snapshot()
        _state.update { current ->
            current.copy(
                stats = snapshot,
                cpuHistory = (current.cpuHistory + snapshot.cpuPercent).takeLast(MAX_HISTORY),
                memoryHistory = (current.memoryHistory + snapshot.memoryPercent).takeLast(MAX_HISTORY),
                batteryHistory = (current.batteryHistory + snapshot.batteryPercent).takeLast(MAX_HISTORY),
            )
        }
    }
}
