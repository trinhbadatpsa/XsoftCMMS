# ADR-0001: Defer Live MQTT / IoT Sensor Ingestion

## Status
Deferred (Stub interface shipped in `com.example.data.iot`)

## Context
Xsoft CMMS v7.0.0 included an `edge-gateway` and Mosquitto MQTT broker for live BMS/PLC telemetry ingestion. The standalone Android build runs serverless against Cloud Firestore, Firebase Auth, and Firebase AI Logic without maintaining persistent broker connections or foreground services on handheld devices.

## Decision
Defer live MQTT client integration and foreground telemetry ingestion. Keep `FeatureFlags.IOT_ENABLED = false` and ship lightweight Kotlin contracts (`SensorReading`, `IotGateway`, `DisabledIotGateway`, and `MqttIotGateway` stub) with zero extra Gradle dependencies or Android background permissions.

## Consequences
- Faster builds, smaller APK, better device battery life, and simpler Google Play compliance.
- Real-time sensor streams are not shown on mobile until an external TLS MQTT broker or Cloud IoT bridge is deployed.

## Revisit Triggers
- Dedicated plant-floor MQTT broker with TLS/mTLS client certificates is provisioned.
- Business requirement confirms mobile technicians need sub-minute live streaming telemetry instead of Cloud Firestore snapshots.

## Test coverage snapshot
- `data/iot` | 100.0% line | N/A (0 branches) | 2026-12-30

