package com.pavlov.energymonitor.viewmodel

import com.pavlov.energymonitor.data.FakeLogStorage
import com.pavlov.energymonitor.domain.EvidenceType
import com.pavlov.energymonitor.domain.PowerReading
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** ПЗ 25: `ReportsViewModel` (ПЗ 22-24) тестується з фейковим файловим сховищем (ПЗ 7-стиль). */
@OptIn(ExperimentalCoroutinesApi::class)
class ReportsViewModelTest {
    @Before fun setup() = Dispatchers.setMain(StandardTestDispatcher())
    @After fun tearDown() = Dispatchers.resetMain()

    private fun newViewModel(storage: FakeLogStorage = FakeLogStorage()) =
        ReportsViewModel(storage) { PowerReading(powerW = 1000, voltageV = 230, currentA = 4.3) }

    @Test fun addCurrentReading_appendsEntryFromProvider() {
        val vm = newViewModel()
        vm.addCurrentReading()
        assertEquals(1, vm.state.value.entries.size)
        assertEquals(1000, vm.state.value.entries.first().powerW)
    }

    @Test fun saveCsv_thenLoadCsv_roundTripsThroughStorage() = runTest {
        val storage = FakeLogStorage()
        val vm = newViewModel(storage)
        vm.addCurrentReading()
        vm.saveCsv()
        advanceUntilIdle()

        vm.clearEntries()
        assertTrue(vm.state.value.entries.isEmpty())

        vm.loadCsv()
        advanceUntilIdle()
        assertEquals(1, vm.state.value.entries.size)
    }

    @Test fun deleteJson_reportsSuccessMessage() = runTest {
        val vm = newViewModel()
        vm.saveJson()
        advanceUntilIdle()

        vm.deleteJson()
        advanceUntilIdle()
        assertEquals("JSON-файл видалено", vm.state.value.message)
    }

    @Test fun addEvidence_thenRemove_clearsList() {
        val vm = newViewModel()
        vm.addEvidence("content://photo/1", EvidenceType.PHOTO, "Фото лічильника")
        assertEquals(1, vm.state.value.evidence.size)

        vm.removeEvidence(vm.state.value.evidence.first())
        assertTrue(vm.state.value.evidence.isEmpty())
    }

    @Test fun generatePdf_setsLastPdfFile() = runTest {
        val storage = FakeLogStorage()
        val vm = newViewModel(storage)
        vm.addCurrentReading()

        vm.generatePdf()
        advanceUntilIdle()

        assertNotNull(vm.state.value.lastPdf)
        assertEquals(1, storage.pdfGenerations)
    }
}
