package com.pavlov.energymonitor.viewmodel

import com.pavlov.energymonitor.data.FakeDeviceStatsProvider
import com.pavlov.energymonitor.domain.DeviceStats
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * ПЗ 25 (ПЗ 26): `refreshOnce` є публічним і `suspend`, саме щоб тест міг викликати його
 * напряму, без таймера й опитування (`DeviceViewModel` навмисно НЕ запускає цикл
 * опитування сам у `init` — його вмикає/вимикає екран через `startPolling`/`stopPolling`).
 */
class DeviceViewModelTest {
    @Test fun refreshOnce_updatesStatsAndHistory() = runTest {
        val vm = DeviceViewModel(FakeDeviceStatsProvider(mutableListOf(DeviceStats(10, 20, 90))))

        vm.refreshOnce()

        assertEquals(DeviceStats(10, 20, 90), vm.state.value.stats)
        assertEquals(listOf(10), vm.state.value.cpuHistory)
    }

    @Test fun refreshOnce_calledRepeatedly_appendsToHistory() = runTest {
        val provider = FakeDeviceStatsProvider(mutableListOf(DeviceStats(10, 20, 90), DeviceStats(30, 40, 85)))
        val vm = DeviceViewModel(provider)

        vm.refreshOnce()
        vm.refreshOnce()

        assertEquals(listOf(10, 30), vm.state.value.cpuHistory)
        assertEquals(DeviceStats(30, 40, 85), vm.state.value.stats)
    }

    @Test fun history_isCappedAtTwentyEntries() = runTest {
        val snapshots = MutableList(25) { DeviceStats(it, it, it) }
        val vm = DeviceViewModel(FakeDeviceStatsProvider(snapshots))

        repeat(25) { vm.refreshOnce() }

        assertEquals(20, vm.state.value.cpuHistory.size)
    }
}
