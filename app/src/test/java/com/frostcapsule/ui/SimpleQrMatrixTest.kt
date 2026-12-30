package com.frostcapsule.ui

import com.frostcapsule.ui.screens.arena.SimpleQrMatrix
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SimpleQrMatrixTest {

    @Test
    fun encode_isDeterministicDistinctAndDrawsFinderCorners() {
        val m1 = SimpleQrMatrix.encode("frostcapsule://invite/abc-123")
        val m2 = SimpleQrMatrix.encode("frostcapsule://invite/abc-123")
        val m3 = SimpleQrMatrix.encode("frostcapsule://invite/xyz-999")

        assertEquals(21, m1.size)
        assertEquals(m1, m2)
        assertNotEquals(m1, m3)

        // Top-left 7x7 finder outer border true & inner ring false
        assertTrue(m1[0][0])
        assertTrue(m1[0][6])
        assertFalse(m1[1][1])
        assertTrue(m1[3][3])
    }
}
