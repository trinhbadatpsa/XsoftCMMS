package com.example.data.ai

enum class VisionSource {
    CLOUD_PRIMARY,
    CLOUD_FALLBACK,
    LOCAL,
}

data class VisionResult(
    val source: VisionSource,
    val gaugeValue: Double?,
    val defectClass: String?,
    val raw: String,
    val readings: Map<String, String> = emptyMap(),
    val warnings: List<String> = emptyList(),
)
