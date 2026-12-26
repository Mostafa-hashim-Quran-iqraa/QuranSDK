package com.blacksmith.quranlib

import com.blacksmith.quranlib.presentation.quranScreen.QuranPageBorderLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class QuranPageBorderLayoutTest {
    /** Corner, depth and repeat of the borders' images. */
    private val designs = listOf(
        Triple(212, 110, 149), Triple(334, 110, 265), Triple(349, 110, 274),
        Triple(382, 110, 636), Triple(199, 110, 129), Triple(131, 110, 151),
    )

    @Test
    fun `whole repeats fill the sides, hardly stretched, on every screen`() {
        val screens = listOf(720 to 1250, 1080 to 1900, 1440 to 2700, 2100 to 900, 1600 to 2300, 1080 to 1080)
        for ((width, height) in screens) for ((corner, depth, repeat) in designs) {
            val wanted = minOf(width, height) * 0.055f
            val layout = QuranPageBorderLayout.compute(width, height, corner, depth, repeat, wanted)
            val at = "$width x $height, $corner"
            assertTrue("$at: depth ${layout.depth}", abs(layout.depth / wanted - 1) < 0.15f)
            val whole = repeat * layout.corner / corner.toFloat()
            for ((edges, length) in listOf(layout.columns to width, layout.rows to height)) {
                assertEquals(at, layout.corner, edges.first())
                assertEquals(at, length - layout.corner, edges.last())
                for (i in 1 until edges.size) {
                    val stretch = (edges[i] - edges[i - 1]) / whole
                    assertTrue("$at: a repeat is stretched by $stretch", stretch in 0.8f..1.25f)
                }
            }
        }
    }

    @Test
    fun `the corners of a very small page do not cross`() {
        for ((corner, depth, repeat) in designs) {
            val layout = QuranPageBorderLayout.compute(60, 90, corner, depth, repeat, 10f)
            assertTrue(layout.corner * 2 <= 60)
            assertEquals(90 - layout.corner, layout.rows.last())
        }
    }
}
