package com.pavlov.energymonitor.data

import com.pavlov.energymonitor.domain.DeviceStats

/** ПЗ 25: фейкове джерело знімків ресурсів — черга заздалегідь підготовлених значень. */
class FakeDeviceStatsProvider(private val snapshots: MutableList<DeviceStats>) : DeviceStatsProvider {
    override suspend fun snapshot(): DeviceStats =
        if (snapshots.size > 1) snapshots.removeAt(0) else snapshots.first()
}
