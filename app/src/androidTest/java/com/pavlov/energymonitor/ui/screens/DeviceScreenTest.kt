package com.pavlov.energymonitor.ui.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.pavlov.energymonitor.data.DeviceStatsProvider
import com.pavlov.energymonitor.domain.DeviceStats
import com.pavlov.energymonitor.ui.theme.EnergyMonitorTheme
import com.pavlov.energymonitor.viewmodel.DeviceViewModel
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * ПЗ 25 (UI-тест, ПЗ 21/26): перевіряє, що екран «Пристрій» справді показує відсотки,
 * отримані від [DeviceStatsProvider], а не випадкові чи заглушкові значення.
 */
@RunWith(AndroidJUnit4::class)
class DeviceScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private class ConstantDeviceStatsProvider(private val stats: DeviceStats) : DeviceStatsProvider {
        override suspend fun snapshot(): DeviceStats = stats
    }

    @Test
    fun deviceScreen_showsLivePercentagesForAllThreeMetrics() {
        val vm = DeviceViewModel(ConstantDeviceStatsProvider(DeviceStats(cpuPercent = 42, memoryPercent = 55, batteryPercent = 80)))
        composeRule.setContent { EnergyMonitorTheme { DeviceScreen(vm) } }

        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("42%").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Процесор (CPU)").assertIsDisplayed()
        composeRule.onNodeWithText("42%").assertIsDisplayed()
        composeRule.onNodeWithText("55%").assertIsDisplayed()
        composeRule.onNodeWithText("80%").assertIsDisplayed()
    }
}
