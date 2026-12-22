package com.blacksmith.quranlib.presentation.quranScreen

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.runtime.Immutable
import com.blacksmith.quranlib.data.model.LineModel
import com.blacksmith.quranlib.data.model.WordModel
import com.blacksmith.quranlib.data.util.QuranConstants

/**
 * Width of the outline that fakes a bold weight for the Mushaf fonts, which have none, in font
 * sizes. It grows with the text so it looks the same on every screen.
 */
internal const val QURAN_BOLD_STROKE = 0.035f

/** The colours and images a page is drawn with. */
@Immutable
internal class QuranPageStyle(
    val typeface: Typeface,
    val textSize: Float,
    val baseTextSize: Float,
    val horizontalPadding: Float,
    val isBold: Boolean,
    val fontColor: Int,
    val ayahNumberColor: Int,
    val errorColor: Int,
    val suraHeaderColor: Int,
    val suraNameColor: Int,
    val suraNameTypeface: Typeface,
    val suraHeader: Bitmap,
    val basmala: Bitmap,
)

/** Draws the lines of a page, without its highlights. */
internal class QuranPagePainter(private val pageStyle: QuranPageStyle) {
    private val textPaint = quranTextPaint(pageStyle.typeface, pageStyle.textSize).apply {
        if (pageStyle.isBold) {
            style = Paint.Style.FILL_AND_STROKE
            strokeWidth = pageStyle.textSize * QURAN_BOLD_STROKE
            strokeJoin = Paint.Join.ROUND
        }
    }
    private val suraNamePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = pageStyle.suraNameTypeface
        // The frame around it is as wide as the page at every font size.
        textSize = pageStyle.baseTextSize * 1.4f
        color = pageStyle.suraNameColor
        textAlign = Paint.Align.CENTER
    }

    // Both images are larger than the page: without filtering their edges are jagged.
    private val headerPaint = tinted(pageStyle.suraHeaderColor)
    private val basmalaPaint = tinted(pageStyle.fontColor)

    private fun tinted(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        colorFilter = PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN)
    }

    fun draw(canvas: Canvas, layout: QuranPageLayout, errorWords: Set<String>) {
        for (line in layout.lines) {
            when (line.line.line_type) {
                LineModel.LINE_TYPE_SURAH_NAME -> drawSuraHeader(canvas, line, layout.width)
                LineModel.LINE_TYPE_BASMALAH -> drawBasmala(canvas, line, layout.width)
                else -> drawWords(canvas, line, layout.width, errorWords)
            }
        }
    }

    private fun drawWords(canvas: Canvas, line: LineLayout, width: Float, errorWords: Set<String>) =
        canvas.squeezed(line, width) {
            for (placed in line.words) {
                val measured = placed.measured
                textPaint.color = when {
                    placed.word.isAyahNumber -> pageStyle.ayahNumberColor
                    placed.word.location in errorWords -> pageStyle.errorColor
                    else -> pageStyle.fontColor
                }
                var x = placed.x + measured.width
                measured.parts.forEachIndexed { i, part ->
                    x -= measured.partWidths[i]
                    drawText(part, x, line.baseline, textPaint)
                    x -= measured.partGap
                }
            }
        }

    private fun drawSuraHeader(canvas: Canvas, line: LineLayout, width: Float) {
        val image = pageStyle.suraHeader
        val drawnWidth = width + pageStyle.horizontalPadding * 2f
        val drawnHeight = drawnWidth * image.height / image.width
        val top = line.top + (line.height - drawnHeight) / 2f
        val left = -pageStyle.horizontalPadding
        canvas.drawBitmap(
            image, null, RectF(left, top, left + drawnWidth, top + drawnHeight), headerPaint
        )
        canvas.drawText(
            line.line.surahLigature,
            width / 2f,
            line.top + line.height / 2f - (suraNamePaint.descent() + suraNamePaint.ascent()) / 2f,
            suraNamePaint,
        )
    }

    private fun drawBasmala(canvas: Canvas, line: LineLayout, width: Float) {
        val image = pageStyle.basmala
        val ratio = image.width.toFloat() / image.height
        val drawnWidth = (line.height * 0.85f * ratio).coerceAtMost(width * 0.8f)
        val drawnHeight = drawnWidth / ratio
        val left = (width - drawnWidth) / 2f
        val top = line.top + (line.height - drawnHeight) / 2f
        canvas.drawBitmap(
            image, null, RectF(left, top, left + drawnWidth, top + drawnHeight), basmalaPaint
        )
    }
}

/** Runs [draw] with the line squeezed around the page's right edge, if it is wider than the page. */
private inline fun Canvas.squeezed(line: LineLayout, width: Float, draw: Canvas.() -> Unit) {
    val count = save()
    if (line.scaleX < 1f) scale(line.scaleX, 1f, width, 0f)
    draw()
    restoreToCount(count)
}

/** What is highlighted on a page. */
@Immutable
internal data class QuranPageHighlight(
    val highlightType: Int,
    val selectedWord: WordModel?,
    /** Surah and aya. */
    val selectedAya: Pair<Int, Int>?,
    /** From outside (a search result): it hides the selection. */
    val shownAya: Pair<Int, Int>?,
    val bookmarks: Set<Pair<Int, Int>>,
    val color: Int,
    val bookmarkColor: Int,
)

internal fun drawHighlights(canvas: Canvas, layout: QuranPageLayout, highlight: QuranPageHighlight) {
    val aya = highlight.shownAya
        ?: highlight.selectedAya.takeIf { highlight.highlightType == QuranConstants.HIGHLIGHT_TYPE_AYA }
    val word = highlight.selectedWord.takeIf { highlight.shownAya == null && aya == null }
    if (aya == null && word == null && highlight.bookmarks.isEmpty()) return
    val paint = Paint()

    for (line in layout.lines) {
        fun fill(words: List<PlacedWord>, color: Int) {
            if (words.isEmpty()) return
            paint.color = color
            canvas.drawRect(
                words.minOf { it.left }, line.top, words.maxOf { it.right }, line.bottom, paint
            )
        }
        if (highlight.bookmarks.isNotEmpty()) {
            line.words.groupBy { it.word.surahId to it.word.ayah }
                .filterKeys { it in highlight.bookmarks }
                .values.forEach { fill(it, highlight.bookmarkColor) }
        }
        fill(line.words.filter {
            if (aya != null) it.word.surahId == aya.first && it.word.ayah == aya.second
            else word != null && it.word.location == word.location
        }, highlight.color)
    }
}
