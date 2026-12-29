package com.example.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CmmsModelsTest {

    @Test
    fun enumsFromRaw_fallbackSafelyOnUnknownValues() {
        assertEquals(AssetStatus.FAULT, AssetStatus.fromRaw("FAULT"))
        assertEquals(AssetStatus.OPERATIONAL, AssetStatus.fromRaw("UNKNOWN"))

        assertEquals(WorkOrderType.CM, WorkOrderType.fromRaw("CM"))
        assertEquals(WorkOrderType.PM, WorkOrderType.fromRaw("UNKNOWN"))

        assertEquals(WorkOrderPriority.CRITICAL, WorkOrderPriority.fromRaw("CRITICAL"))
        assertEquals(WorkOrderPriority.MEDIUM, WorkOrderPriority.fromRaw("UNKNOWN"))

        assertEquals(WorkOrderStatus.COMPLETED, WorkOrderStatus.fromRaw("COMPLETED"))
        assertEquals(WorkOrderStatus.OPEN, WorkOrderStatus.fromRaw("UNKNOWN"))
    }

    @Test
    fun scheduleUtils_handlesMonthMathAndInvalidDates() {
        assertEquals("2026-12-31", ScheduleUtils.addDaysToDateKey("2026-12-29", 2))
        assertEquals("", ScheduleUtils.addDaysToDateKey("bad", 5))
        assertEquals(28, ScheduleUtils.daysInMonth("2026-02"))
        assertEquals(29, ScheduleUtils.daysInMonth("2024-02"))
        assertEquals("2027-01", ScheduleUtils.shiftMonth("2026-12", 1))
        assertEquals("2026-11", ScheduleUtils.shiftMonth("2026-12", -1))
        assertEquals(10, ScheduleUtils.todayDateKey().length)
        assertEquals(7, ScheduleUtils.currentMonthKey().length)
        assertEquals(5, ScheduleUtils.currentTimeKey().length)
    }

    @Test
    fun anomalyEvaluator_flagsCheckChoiceNumberAndIgnoresTextOrEmpty() {
        val form = OperationFormTemplate(
            id = "test_form",
            code = "BM.QT.KT.04.03.TEST",
            title = "Test Form",
            systemName = "CHILLER",
            fields = listOf(
                OpField("c1", "Flow", "ü/û", OpFieldKind.CHECK),
                OpField("ch1", "State", "", OpFieldKind.CHOICE, listOf("ON", "OFF", "FAULT")),
                OpField("n1", "Temp", "°C", OpFieldKind.NUMBER, minNormal = 5.0, maxNormal = 12.0),
                OpField("t1", "Note", "", OpFieldKind.TEXT),
            ),
        )
        val okWarnings = AnomalyEvaluator.evaluate(
            form,
            mapOf("c1" to AnomalyEvaluator.CHECK_OK, "ch1" to "ON", "n1" to "7.5", "t1" to "Bình thường"),
        )
        assertTrue(okWarnings.isEmpty())

        val badWarnings = AnomalyEvaluator.evaluate(
            form,
            mapOf("c1" to AnomalyEvaluator.CHECK_NG, "ch1" to "FAULT", "n1" to "15.0"),
        )
        assertEquals(3, badWarnings.size)

        val lowAndInvalid = AnomalyEvaluator.evaluate(form, mapOf("n1" to "2.0"))
        assertEquals(1, lowAndInvalid.size)
        val nanWarning = AnomalyEvaluator.evaluate(form, mapOf("n1" to "abc"))
        assertEquals(1, nanWarning.size)
        val emptyWarning = AnomalyEvaluator.evaluate(form, mapOf("n1" to ""))
        assertTrue(emptyWarning.isEmpty())
    }

    @Test
    fun modelDefaultsAndEquality_workCleanly() {
        val a1 = TechnicalAsset(id = "id1", name = "Pump 1", assetCode = "1.1")
        val a2 = a1.copy()
        assertEquals(a1, a2)
        assertEquals(AssetStatus.OPERATIONAL.name, a1.status)

        val log = OperationLog(id = "l1", formCode = "BM.QT.KT.04.03")
        assertFalse(log.abnormalFlag)

        val wo = WorkOrder(id = "w1", title = "PM Chiller")
        assertEquals(WorkOrderStatus.OPEN.name, wo.status)

        val step = RepairStep(id = "s1", order = 1, title = "Check", description = "Desc", markerOffset = Vec3(0f, 1f, 2f))
        assertEquals(AnchorType.PLANE_VERTICAL, step.anchorType)
    }
}
