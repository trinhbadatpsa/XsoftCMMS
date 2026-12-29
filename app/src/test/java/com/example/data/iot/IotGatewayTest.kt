package com.example.data.iot

import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IotGatewayTest {

    @Test
    fun featureFlag_iotEnabledDefaultsToFalse() {
        assertFalse(FeatureFlags.IOT_ENABLED)
    }

    @Test
    fun disabledIotGateway_emitsEmptyFlowAndDisconnectsCleanly() = runTest {
        val readings = DisabledIotGateway.subscribe("cmms/chiller/1").toList()
        assertTrue(readings.isEmpty())
        DisabledIotGateway.disconnect()
    }

    @Test
    fun mqttIotGateway_throwsExplicitDisabledErrorWhenFlagIsOff() = runTest {
        val gateway = MqttIotGateway("ssl://broker.example:8883")
        val error = runCatching { gateway.subscribe("cmms/chiller/1") }.exceptionOrNull()
        assertTrue(error is IllegalStateException)
        assertTrue(error!!.message!!.contains("ADR-0001"))
        gateway.disconnect()
    }

    @Test
    fun sensorReading_preservesFieldsAndEquality() {
        val r1 = SensorReading(topic = "cmms/chiller/1/temp", value = 7.2, ts = 1000L)
        val r2 = r1.copy()
        assertEquals(r1, r2)
        assertEquals("cmms/chiller/1/temp", r1.topic)
        assertEquals(7.2, r1.value, 0.001)
        assertEquals(1000L, r1.ts)
    }
}
