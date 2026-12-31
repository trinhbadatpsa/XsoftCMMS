package com.example.data.iot

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class SensorReadingTest {

    @Test
    fun sensorReading_preservesValuesEqualityAndCopy() {
        val r1 = SensorReading(topic = "xsoft/chiller/1/temp", value = 7.2, ts = 1_700_000_000L)
        val r2 = SensorReading(topic = "xsoft/chiller/1/temp", value = 7.2, ts = 1_700_000_000L)
        val r3 = r1.copy(value = 8.5)

        assertEquals("xsoft/chiller/1/temp", r1.topic)
        assertEquals(7.2, r1.value, 0.0001)
        assertEquals(1_700_000_000L, r1.ts)
        assertEquals(r1, r2)
        assertEquals(r1.hashCode(), r2.hashCode())
        assertNotEquals(r1, r3)
        assertEquals(8.5, r3.value, 0.0001)
    }
}
