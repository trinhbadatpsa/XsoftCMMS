package com.example.data.ai

import com.google.firebase.ai.type.ThinkingLevel

enum class ThinkingLevelCompat {
    MINIMAL,
    LOW,
    MEDIUM,
    HIGH,
    ;

    fun toFirebaseThinkingLevel(): ThinkingLevel = when (this) {
        MINIMAL -> ThinkingLevel.MINIMAL
        LOW -> ThinkingLevel.LOW
        MEDIUM -> ThinkingLevel.MEDIUM
        HIGH -> ThinkingLevel.HIGH
    }

    fun thinkingBudgetHint(): Int = when (this) {
        MINIMAL -> 128
        LOW -> 0
        MEDIUM -> 1024
        HIGH -> 4096
    }

    companion object {
        fun fromNameOrDefault(raw: String?): ThinkingLevelCompat =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: LOW
    }
}
