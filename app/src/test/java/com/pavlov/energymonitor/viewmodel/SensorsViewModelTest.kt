package com.pavlov.energymonitor.viewmodel

import com.pavlov.energymonitor.data.FakeSensorSource
import com.pavlov.energymonitor.domain.PhoneSensorType
import com.pavlov.energymonitor.domain.SensorSortOption
import com.pavlov.energymonitor.notifications.FakeSensorNotifier
import com.pavlov.energymonitor.notifications.NotificationActionBus
import com.pavlov.energymonitor.notifications.NotificationActionEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * ПЗ 17/18: фільтрація/сортування/поріг і виклики сповіщень — усе перевіряється через
 * [FakeSensorSource] (без реального SensorManager) і [FakeSensorNotifier] (без реального
 * NotificationManager), тому тест швидкий і не залежить від Android-фреймворку.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SensorsViewModelTest {
    @Before fun setup() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun tearDown() = Dispatchers.resetMain()

    @Test fun cards_showOnlySelectedSensorsByDefault() = runTest {
        val source = FakeSensorSource()
        val vm = SensorsViewModel(source, FakeSensorNotifier())
        source.emit(PhoneSensorType.ACCELEROMETER, 5f)
        source.emit(PhoneSensorType.LIGHT, 100f)

        val cards = vm.cards.first { it.size == 2 && it.all { c -> c.value != null } }
        assertEquals(setOf(PhoneSensorType.ACCELEROMETER, PhoneSensorType.LIGHT), cards.map { it.type }.toSet())
    }

    @Test fun toggleSelected_addsSensorToList() = runTest {
        val source = FakeSensorSource()
        val vm = SensorsViewModel(source, FakeSensorNotifier())
        vm.toggleSelected(PhoneSensorType.GYROSCOPE)
        source.emit(PhoneSensorType.GYROSCOPE, 3f)

        val cards = vm.cards.first { it.any { c -> c.type == PhoneSensorType.GYROSCOPE && c.value != null } }
        assertTrue(cards.any { it.type == PhoneSensorType.GYROSCOPE })
    }

    @Test fun thresholdExceeded_triggersNotification() = runTest {
        val source = FakeSensorSource()
        val notifier = FakeSensorNotifier()
        val vm = SensorsViewModel(source, notifier)
        vm.onThresholdChange(5f)

        source.emit(PhoneSensorType.ACCELEROMETER, 10f)
        vm.cards.first { it.any { c -> c.type == PhoneSensorType.ACCELEROMETER && c.value != null } }

        assertEquals(1, notifier.thresholdCalls.size)
        assertEquals(PhoneSensorType.ACCELEROMETER, notifier.thresholdCalls.first().first)
    }

    @Test fun belowThreshold_doesNotNotify() = runTest {
        val source = FakeSensorSource()
        val notifier = FakeSensorNotifier()
        val vm = SensorsViewModel(source, notifier)
        vm.onThresholdChange(50f)

        source.emit(PhoneSensorType.ACCELEROMETER, 10f)
        vm.cards.first { it.any { c -> c.type == PhoneSensorType.ACCELEROMETER && c.value != null } }

        assertTrue(notifier.thresholdCalls.isEmpty())
    }

    @Test fun sortByValue_ordersDescending() = runTest {
        val source = FakeSensorSource()
        val vm = SensorsViewModel(source, FakeSensorNotifier())
        vm.onSortChange(SensorSortOption.VALUE)

        source.emit(PhoneSensorType.ACCELEROMETER, 3f)
        source.emit(PhoneSensorType.LIGHT, 100f)

        val cards = vm.cards.first { it.size == 2 && it.all { c -> c.value != null } }
        assertEquals(listOf(PhoneSensorType.LIGHT, PhoneSensorType.ACCELEROMETER), cards.map { it.type })
    }

    @Test fun notificationAction_appearsInActionLog() = runTest {
        val vm = SensorsViewModel(FakeSensorSource(), FakeSensorNotifier())
        NotificationActionBus.emit(NotificationActionEvent("Акселерометр", "CONFIRM"))

        val log = vm.actionLog.first { it.isNotEmpty() }
        assertEquals("Акселерометр", log.first().sensorLabel)
    }
}
