package com.blacksmith.quranApp

import com.blacksmith.quranApp.data.model.WardModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WardModelTest {
    private val ward = WardModel(2, 10, 2, 20)

    @Test
    fun `the end moves, but not before the start`() {
        assertEquals(WardModel(2, 10, 3, 1), ward.endingAt(3, 1))
        assertEquals(WardModel(2, 10, 2, 10), ward.endingAt(2, 10))
        assertNull(ward.endingAt(2, 9))
        assertNull(ward.endingAt(1, 7))
    }

    @Test
    fun `a start after the end begins a new portion`() {
        assertEquals(WardModel(2, 5, 2, 20), ward.startingAt(2, 5))
        assertEquals(WardModel(3, 1, 3, 1), ward.startingAt(3, 1))
    }
}
