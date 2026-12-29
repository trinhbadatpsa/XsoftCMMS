package com.example.data.iot

data class SensorReading(
    val topic: String,
    val value: Double,
    val ts: Long,
)
