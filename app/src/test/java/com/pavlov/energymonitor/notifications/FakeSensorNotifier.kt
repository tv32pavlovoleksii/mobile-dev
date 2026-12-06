package com.pavlov.energymonitor.notifications

import com.pavlov.energymonitor.domain.PhoneSensorType

/** ПЗ 18: фіксує виклики замість показу справжніх сповіщень — для перевірки в тестах. */
class FakeSensorNotifier : SensorNotifier {
    val simpleCalls = mutableListOf<Pair<String, String>>()
    val thresholdCalls = mutableListOf<Triple<PhoneSensorType, Float, Float>>()
    val scheduledCalls = mutableListOf<Long>()

    override fun notifySimple(title: String, text: String) {
        simpleCalls += title to text
    }

    override fun notifyThresholdExceeded(type: PhoneSensorType, value: Float, threshold: Float) {
        thresholdCalls += Triple(type, value, threshold)
    }

    override fun scheduleReminder(delaySeconds: Long, title: String, text: String) {
        scheduledCalls += delaySeconds
    }
}
