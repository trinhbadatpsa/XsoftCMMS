package com.example.data.iot

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

/**
 * Future MQTT/IoT telemetry gateway interface (deferred; see docs/adr/0001-mqtt-iot-deferred.md).
 */
interface IotGateway {
    fun subscribe(topic: String): Flow<SensorReading>
    suspend fun disconnect()
}

/**
 * Safe no-op implementation used while [FeatureFlags.IOT_ENABLED] is false.
 */
object DisabledIotGateway : IotGateway {
    override fun subscribe(topic: String): Flow<SensorReading> = emptyFlow()
    override suspend fun disconnect() = Unit
}

/**
 * Stub placeholder for a future TLS-secured MQTT client (e.g., Eclipse Paho or HiveMQ).
 * No networking library or background service is bundled in this release.
 */
class MqttIotGateway(
    private val brokerUri: String,
) : IotGateway {
    override fun subscribe(topic: String): Flow<SensorReading> {
        check(FeatureFlags.IOT_ENABLED) {
            "MQTT IoT telemetry is disabled (broker=$brokerUri, topic=$topic). See ADR-0001."
        }
        return emptyFlow()
    }

    override suspend fun disconnect() = Unit
}
