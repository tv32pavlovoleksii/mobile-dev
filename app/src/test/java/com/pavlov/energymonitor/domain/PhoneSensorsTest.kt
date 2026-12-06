package com.pavlov.energymonitor.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** ПЗ 17: чисті функції обробки сенсорних даних — без SensorManager, тож без Robolectric. */
class SensorMathTest {
    @Test fun magnitude_knownVector() {
        assertEquals(5f, SensorMath.magnitude(3f, 4f, 0f), 1e-4f)
        assertEquals(0f, SensorMath.magnitude(0f, 0f, 0f), 1e-4f)
    }

    @Test fun isPlausible_rejectsNaNAndNegativeAndTooLarge() {
        assertTrue(SensorMath.isPlausible(PhoneSensorType.ACCELEROMETER, 9.8f))
        assertFalse(SensorMath.isPlausible(PhoneSensorType.ACCELEROMETER, Float.NaN))
        assertFalse(SensorMath.isPlausible(PhoneSensorType.ACCELEROMETER, -1f))
        assertFalse(SensorMath.isPlausible(PhoneSensorType.ACCELEROMETER, 1000f))
    }

    @Test fun isPlausible_perTypeLimits() {
        // Освітлення може легітимно сягати десятків тисяч люксів (сонячний день), акселерометр - ні.
        assertTrue(SensorMath.isPlausible(PhoneSensorType.LIGHT, 50_000f))
        assertFalse(SensorMath.isPlausible(PhoneSensorType.ACCELEROMETER, 50_000f))
    }

    @Test fun exceedsThreshold() {
        assertTrue(SensorMath.exceedsThreshold(15f, 10f))
        assertTrue(SensorMath.exceedsThreshold(10f, 10f))
        assertFalse(SensorMath.exceedsThreshold(9.9f, 10f))
    }
}
