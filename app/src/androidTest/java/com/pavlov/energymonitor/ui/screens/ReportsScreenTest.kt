package com.pavlov.energymonitor.ui.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.pavlov.energymonitor.data.ReportRepository
import com.pavlov.energymonitor.domain.PowerReading
import com.pavlov.energymonitor.ui.theme.EnergyMonitorTheme
import com.pavlov.energymonitor.viewmodel.ReportsViewModel
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * ПЗ 25 (UI-тест, ПЗ 22): натискання «Додати поточний показник» має одразу показати
 * новий рядок у журналі — перевіряється через реальний [ReportsScreen], а не лише `ViewModel`.
 */
@RunWith(AndroidJUnit4::class)
class ReportsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun clearBefore() = cleanup()

    @After
    fun cleanup() {
        listOf("energy_log.csv", "energy_log.json", "energy_report.pdf").forEach { File(context.filesDir, it).delete() }
    }

    @Test
    fun addCurrentReading_showsNewRowInLog() {
        val vm = ReportsViewModel(ReportRepository(context)) { PowerReading(powerW = 777, voltageV = 230, currentA = 3.4) }
        composeRule.setContent { EnergyMonitorTheme { ReportsScreen(vm) } }

        composeRule.onNodeWithText("Журнал порожній. Додайте перший показник вище.").assertIsDisplayed()

        composeRule.onNodeWithText("Додати поточний показник").performClick()

        composeRule.onNodeWithText("777 Вт").assertIsDisplayed()
    }
}
