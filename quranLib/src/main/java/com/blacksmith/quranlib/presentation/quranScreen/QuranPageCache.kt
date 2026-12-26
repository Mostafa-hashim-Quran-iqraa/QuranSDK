package com.blacksmith.quranlib.presentation.quranScreen

import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.unit.IntSize
import com.blacksmith.quranlib.data.model.QuranPageModel
import com.blacksmith.quranlib.data.util.helper.measureWordWidth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs

/** Everything a page's layout depends on, besides the page itself. */
internal data class QuranPageSpec(
    val typeface: Typeface,
    val size: IntSize,
    val baseTextSize: Float,
    val wordGap: Float,
    val fontScale: Float,
    /** The least gap between the words of a reflowed line, in font sizes. */
    val minReflowGap: Float = MIN_REFLOW_GAP,
)

/**
 * Keeps the layouts of the pages around the current one. Measuring a page's words takes longer than
 * a frame, so it is done in the background before the page is turned to.
 */
internal class QuranPageCache {
    private class Entry(val page: QuranPageModel, val spec: QuranPageSpec, val layout: QuranPageLayout)

    private val entries = mutableStateMapOf<Int, Entry>()

    private fun find(index: Int, page: QuranPageModel, spec: QuranPageSpec): QuranPageLayout? =
        entries[index]?.takeIf { it.page === page && it.spec == spec }?.layout

    /** The page's layout, measured now if [prepare] has not done it yet. */
    fun obtain(index: Int, page: QuranPageModel, spec: QuranPageSpec): QuranPageLayout =
        find(index, page, spec) ?: layoutOf(page, spec).also { entries[index] = Entry(page, spec, it) }

    suspend fun prepare(index: Int, page: QuranPageModel, spec: QuranPageSpec) {
        if (find(index, page, spec) != null) return
        val layout = withContext(Dispatchers.Default) { layoutOf(page, spec) }
        entries[index] = Entry(page, spec, layout)
    }

    /** Forgets the pages further than [range] from [current]. */
    fun trim(current: Int, range: Int) {
        entries.keys.filter { abs(it - current) > range }.forEach(entries::remove)
    }

    private fun layoutOf(page: QuranPageModel, spec: QuranPageSpec): QuranPageLayout {
        val paint = quranTextPaint(spec.typeface, spec.baseTextSize * spec.fontScale)
        return QuranPageLayout.compute(
            page = page,
            width = spec.size.width.toFloat(),
            height = spec.size.height.toFloat(),
            baseTextSize = spec.baseTextSize,
            wordGap = spec.wordGap,
            fontScale = spec.fontScale,
            minReflowGap = spec.minReflowGap,
            measure = { glyphWidth(paint, it) },
        )
    }
}

internal fun quranTextPaint(typeface: Typeface, textSize: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    this.typeface = typeface
    this.textSize = textSize
    isSubpixelText = true
}

/**
 * The width the font gives a word. Its letters may reach past it (the tail of a kaf over the next
 * word): that is how the Mushaf's fonts space the words, so what is drawn is not measured.
 *
 * Some Samsung devices report almost no width for some glyphs: only then the drawn width is used.
 */
private fun glyphWidth(paint: Paint, text: String): Float {
    val advance = measureWordWidth(paint, text)
    val bounds = Rect()
    paint.getTextBounds(text, 0, text.length, bounds)
    return if (bounds.right > advance * 3f) bounds.right.toFloat() else advance
}

/** [index], then its neighbours up to [range] pages away, nearest first. */
internal fun pagesAround(index: Int, range: Int, count: Int = QuranViewModel.TOTAL_PAGES): List<Int> =
    buildList {
        add(index)
        for (distance in 1..range) {
            add(index + distance)
            add(index - distance)
        }
    }.filter { it in 0 until count }
