package com.blacksmith.quranlib.data.model

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuranAyaRangeTest {
    private val range = QuranAyaRange(2, 280, 4, 3, Color.Red)

    @Test
    fun `holds both ends and every surah between them`() {
        for ((surah, aya) in listOf(2 to 280, 2 to 285, 3 to 1, 3 to 200, 4 to 1, 4 to 3)) {
            assertTrue("$surah:$aya", range.contains(surah, aya))
        }
    }

    @Test
    fun `leaves out what is before and after`() {
        for ((surah, aya) in listOf(1 to 7, 2 to 279, 4 to 4, 5 to 1)) {
            assertFalse("$surah:$aya", range.contains(surah, aya))
        }
    }

    @Test
    fun `an end before the start holds nothing`() {
        val reversed = QuranAyaRange(2, 5, 2, 3, Color.Red)
        assertFalse((1..10).any { reversed.contains(2, it) })
    }
}
