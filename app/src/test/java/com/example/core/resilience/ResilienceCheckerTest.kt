package com.example.core.resilience

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ResilienceCheckerTest {

    @Test
    fun cleanEnvironment_returnsNone() {
        val checker = ResilienceChecker(
            buildTagsProvider = { "release-keys" },
            fileExistsProvider = { false },
            mountsProvider = { "/dev/block/dm-0 /system ext4 ro,seclabel 0 0" },
            debuggerCheck = { false },
            expectedSha256Provider = { "aa:bb:cc" },
            runtimeSha256Provider = { "aabbcc" },
        )
        assertFalse(checker.isRooted())
        assertFalse(checker.isDebuggerAttached())
        assertFalse(checker.isTampered())
        assertEquals(ResilienceSignal.NONE, checker.evaluate())
    }

    @Test
    fun testKeysSuBinaryAndRwSystemMount_triggerRooted() {
        val byTags = ResilienceChecker(
            buildTagsProvider = { "test-keys" },
            fileExistsProvider = { false },
            mountsProvider = { "" },
            debuggerCheck = { false },
            expectedSha256Provider = { "" },
        )
        assertEquals(ResilienceSignal.ROOTED, byTags.evaluate())

        val bySu = ResilienceChecker(
            buildTagsProvider = { "release-keys" },
            fileExistsProvider = { it == "/system/xbin/su" },
            mountsProvider = { "" },
            debuggerCheck = { false },
            expectedSha256Provider = { "" },
        )
        assertEquals(ResilienceSignal.ROOTED, bySu.evaluate())

        val byMount = ResilienceChecker(
            buildTagsProvider = { "release-keys" },
            fileExistsProvider = { false },
            mountsProvider = { "/dev/block/system /system ext4 rw,relatime 0 0" },
            debuggerCheck = { false },
            expectedSha256Provider = { "" },
        )
        assertTrue(byMount.isRooted())
    }

    @Test
    fun debuggerAttached_returnsDebugger() {
        val checker = ResilienceChecker(
            buildTagsProvider = { "release-keys" },
            fileExistsProvider = { false },
            mountsProvider = { "" },
            debuggerCheck = { true },
            expectedSha256Provider = { "" },
        )
        assertTrue(checker.isDebuggerAttached())
        assertEquals(ResilienceSignal.DEBUGGER, checker.evaluate())
    }

    @Test
    fun mismatchedSignature_returnsTampered() {
        val checker = ResilienceChecker(
            buildTagsProvider = { "release-keys" },
            fileExistsProvider = { false },
            mountsProvider = { "" },
            debuggerCheck = { false },
            expectedSha256Provider = { "112233" },
            runtimeSha256Provider = { "998877" },
        )
        assertTrue(checker.isTampered())
        assertEquals(ResilienceSignal.TAMPERED, checker.evaluate())
    }

    @Test
    fun blankExpectedSignature_skipsTamperCheck() {
        val checker = ResilienceChecker(
            buildTagsProvider = { "release-keys" },
            fileExistsProvider = { false },
            mountsProvider = { "" },
            debuggerCheck = { false },
            expectedSha256Provider = { "" },
            runtimeSha256Provider = { "998877" },
        )
        assertFalse(checker.isTampered())
        assertEquals(ResilienceSignal.NONE, checker.evaluate())
    }

    @Test
    fun multipleSignals_returnsMultiple() {
        val checker = ResilienceChecker(
            buildTagsProvider = { "test-keys" },
            fileExistsProvider = { true },
            mountsProvider = { "" },
            debuggerCheck = { true },
            expectedSha256Provider = { "aabb" },
            runtimeSha256Provider = { "ccdd" },
        )
        assertEquals(ResilienceSignal.MULTIPLE, checker.evaluate())
    }
}
