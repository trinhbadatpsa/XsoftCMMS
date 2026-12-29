package com.example.data.ai

import com.google.firebase.ai.type.ThinkingLevel
import org.junit.Assert.assertEquals
import org.junit.Test

class ThinkingLevelCompatTest {

    @Test
    fun low_mapsToZeroBudgetAndFirebaseLow() {
        assertEquals(0, ThinkingLevelCompat.LOW.thinkingBudgetHint())
        assertEquals(ThinkingLevel.LOW, ThinkingLevelCompat.LOW.toFirebaseThinkingLevel())
    }

    @Test
    fun minimal_mapsToSmallBudgetAndFirebaseMinimal() {
        assertEquals(128, ThinkingLevelCompat.MINIMAL.thinkingBudgetHint())
        assertEquals(ThinkingLevel.MINIMAL, ThinkingLevelCompat.MINIMAL.toFirebaseThinkingLevel())
    }

    @Test
    fun mediumAndHigh_mapToExpectedBudgetsAndFirebaseLevels() {
        assertEquals(1024, ThinkingLevelCompat.MEDIUM.thinkingBudgetHint())
        assertEquals(ThinkingLevel.MEDIUM, ThinkingLevelCompat.MEDIUM.toFirebaseThinkingLevel())
        assertEquals(4096, ThinkingLevelCompat.HIGH.thinkingBudgetHint())
        assertEquals(ThinkingLevel.HIGH, ThinkingLevelCompat.HIGH.toFirebaseThinkingLevel())
    }

    @Test
    fun fromNameOrDefault_unknownOrNullFallsBackToLow() {
        assertEquals(ThinkingLevelCompat.LOW, ThinkingLevelCompat.fromNameOrDefault("UNKNOWN"))
        assertEquals(ThinkingLevelCompat.LOW, ThinkingLevelCompat.fromNameOrDefault(null))
        assertEquals(ThinkingLevelCompat.MINIMAL, ThinkingLevelCompat.fromNameOrDefault("minimal"))
    }
}
