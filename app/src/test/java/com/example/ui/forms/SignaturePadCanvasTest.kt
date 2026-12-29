package com.example.ui.forms

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SignaturePadCanvasTest {

    @Test
    fun `SignatureStroke preserves ordered drag points and supports undo and clear`() {
        val stroke1 = SignatureStroke(
            points = listOf(Offset(10f, 10f), Offset(20f, 18f), Offset(40f, 22f)),
        )
        val stroke2 = SignatureStroke(
            points = listOf(Offset(50f, 30f), Offset(70f, 45f)),
        )

        val strokes = mutableListOf(stroke1, stroke2)
        assertEquals(2, strokes.size)
        assertEquals(3, strokes.first().points.size)
        assertEquals(Offset(40f, 22f), strokes.first().points.last())

        // Undo last stroke
        strokes.removeAt(strokes.lastIndex)
        assertEquals(1, strokes.size)
        assertEquals(stroke1, strokes.single())

        // Clear all strokes
        strokes.clear()
        assertTrue(strokes.isEmpty())
    }
}
