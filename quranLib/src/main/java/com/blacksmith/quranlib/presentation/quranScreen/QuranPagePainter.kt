package com.blacksmith.quranlib.presentation.quranScreen

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.withSave
import com.blacksmith.quranlib.data.model.LineModel
import com.blacksmith.quranlib.data.model.QuranAyaRange
import com.blacksmith.quranlib.data.model.WordModel
import com.blacksmith.quranlib.data.util.helper.measureWordWidth
import com.blacksmith.quranlib.data.util.QuranConstants

/**
 * Width of the outline that fakes a bold weight for the Mushaf fonts, which have none, in font
 * sizes. It grows with the text so it looks the same on every screen.
 */
internal const val QURAN_BOLD_STROKE = 0.035f

/** The part of a surah's frame that is free for its name, in the narrowest of the frames. */
private const val SURA_NAME_ROOM = 0.34f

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
    /** Null for the own colours of the image. */
    val suraHeaderColor: Int?,
    val suraNameColor: Int,
    val suraNameTypeface: Typeface,
    /** Size of the surah's name in [baseTextSize]s. */
    val suraNameScale: Float,
    val suraHeader: Bitmap?,
    val isSuraHeaderSilhouette: Boolean,
    val basmala: Bitmap,
    /** Written in the page's font instead of [basmala], where the riwaya spells it its own way. */
    val basmalaText: ((surahId: Int) -> String?)? = null,
    /**
     * Draws the outline of a bold text after its inside. The fonts of the riwayat have dots whose contours
     * turn the other way (the two under يَوْمَئِذٍ): drawn at once, they come out hollow.
     */
    val isBoldApart: Boolean = false,
)

/** Draws the lines of a page, without its highlights. */
internal class QuranPagePainter(private val pageStyle: QuranPageStyle) {
    private val textPaint = quranTextPaint(pageStyle.typeface, pageStyle.textSize).apply {
        if (pageStyle.isBold) {
            if (!pageStyle.isBoldApart) style = Paint.Style.FILL_AND_STROKE
            strokeWidth = pageStyle.textSize * QURAN_BOLD_STROKE
            strokeJoin = Paint.Join.ROUND
        }
    }
    private fun Canvas.drawMushafText(text: String, x: Float, y: Float) {
        drawText(text, x, y, textPaint)
        if (pageStyle.isBold && pageStyle.isBoldApart) {
            textPaint.style = Paint.Style.STROKE
            drawText(text, x, y, textPaint)
            textPaint.style = Paint.Style.FILL
        }
    }

    private val suraNamePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = pageStyle.suraNameTypeface
        // The frame around it is as wide as the page at every font size.
        textSize = pageStyle.baseTextSize * pageStyle.suraNameScale
        color = pageStyle.suraNameColor
        textAlign = Paint.Align.CENTER
    }

    // Both images are larger than the page: without filtering their edges are jagged.
    private val headerPaint = if (pageStyle.isSuraHeaderSilhouette && pageStyle.suraHeaderColor != null) {
        tinted(pageStyle.suraHeaderColor)
    } else {
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ornamentFilter(pageStyle.suraHeaderColor)
        }
    }
    private val basmalaPaint = tinted(pageStyle.fontColor)

    private fun tinted(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        colorFilter = PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN)
    }

    /** The places of the [hiddenWords] stay empty. */
    fun draw(
        canvas: Canvas,
        layout: QuranPageLayout,
        errorWords: Set<String>,
        hiddenWords: Set<String> = emptySet(),
    ) {
        for (line in layout.lines) {
            when (line.line.line_type) {
                LineModel.LINE_TYPE_SURAH_NAME -> drawSuraHeader(canvas, line, layout.width)
                LineModel.LINE_TYPE_BASMALAH -> drawBasmala(canvas, line, layout.width)
                else -> drawWords(canvas, line, layout.width, errorWords, hiddenWords)
            }
        }
    }

    private fun drawWords(
        canvas: Canvas,
        line: LineLayout,
        width: Float,
        errorWords: Set<String>,
        hiddenWords: Set<String>,
    ) =
        canvas.squeezed(line, width) {
            for (placed in line.words) {
                if (placed.word.location in hiddenWords) continue
                val measured = placed.measured
                textPaint.color = when {
                    placed.word.isAyahNumber -> pageStyle.ayahNumberColor
                    placed.word.location in errorWords -> pageStyle.errorColor
                    else -> pageStyle.fontColor
                }
                var x = placed.x + measured.width
                measured.parts.forEachIndexed { i, part ->
                    x -= measured.partWidths[i]
                    drawMushafText(part, x, line.baseline)
                    x -= measured.partGap
                }
            }
        }

    private fun drawSuraHeader(canvas: Canvas, line: LineLayout, width: Float) {
        val middle = line.top + line.height / 2f
        var room = width
        pageStyle.suraHeader?.let { image ->
            // No higher than its line, so that it never covers the words of the next one.
            val fit = minOf(
                (width + pageStyle.horizontalPadding * 2f) / image.width, line.height / image.height
            )
            val halfWidth = image.width * fit / 2f
            val halfHeight = image.height * fit / 2f
            canvas.drawBitmap(
                image, null,
                RectF(width / 2f - halfWidth, middle - halfHeight, width / 2f + halfWidth, middle + halfHeight),
                headerPaint,
            )
            room = 2f * halfWidth * SURA_NAME_ROOM
        }
        val name = line.line.surahLigature
        val fit = (room / suraNamePaint.measureText(name)).coerceAtMost(1f)
        canvas.withSave {
            scale(fit, fit, width / 2f, middle)
            drawText(
                name, width / 2f,
                middle - (suraNamePaint.descent() + suraNamePaint.ascent()) / 2f, suraNamePaint,
            )
        }
    }

    private fun drawBasmala(canvas: Canvas, line: LineLayout, width: Float) {
        pageStyle.basmalaText?.invoke(line.line.surahId)?.let { text ->
            textPaint.color = pageStyle.fontColor
            val textWidth = measureWordWidth(textPaint, text)
            canvas.withSave {
                val fit = (width / textWidth).coerceAtMost(1f)
                scale(fit, fit, width / 2f, line.baseline)
                drawMushafText(text, (width - textWidth) / 2f, line.baseline)
            }
            return
        }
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
    val ranges: List<QuranAyaRange>,
    val color: Int,
    val bookmarkColor: Int,
    /** Over [errorBackgroundColor], but not the [hiddenWords]. */
    val errorWords: Set<String> = emptySet(),
    val errorBackgroundColor: Int = 0,
    val hiddenWords: Set<String> = emptySet(),
    val focusedWord: String? = null,
    val focusedWordColor: Int = 0,
)

internal fun drawHighlights(canvas: Canvas, layout: QuranPageLayout, highlight: QuranPageHighlight) {
    val aya = highlight.shownAya
        ?: highlight.selectedAya.takeIf { highlight.highlightType == QuranConstants.HIGHLIGHT_TYPE_AYA }
    val word = highlight.selectedWord.takeIf { highlight.shownAya == null && aya == null }
    if (aya == null && word == null && highlight.focusedWord == null &&
        highlight.bookmarks.isEmpty() && highlight.ranges.isEmpty() && highlight.errorWords.isEmpty()
    ) return
    val paint = Paint()

    for (line in layout.lines) {
        fun fill(words: List<PlacedWord>, color: Int) {
            if (words.isEmpty()) return
            paint.color = color
            canvas.drawRect(
                words.minOf { it.left }, line.top, words.maxOf { it.right }, line.bottom, paint
            )
        }
        for (range in highlight.ranges) {
            fill(line.words.filter { range.contains(it.word.surahId, it.word.ayah) }, range.color.toArgb())
        }
        if (highlight.bookmarks.isNotEmpty()) {
            line.words.groupBy { it.word.surahId to it.word.ayah }
                .filterKeys { it in highlight.bookmarks }
                .values.forEach { fill(it, highlight.bookmarkColor) }
        }
        if (highlight.errorWords.isNotEmpty()) {
            line.words.filter {
                it.word.location in highlight.errorWords && it.word.location !in highlight.hiddenWords
            }.forEach { fill(listOf(it), highlight.errorBackgroundColor) }
        }
        fill(line.words.filter {
            if (aya != null) it.word.surahId == aya.first && it.word.ayah == aya.second
            else word != null && it.word.location == word.location
        }, highlight.color)
        if (highlight.focusedWord != null) {
            fill(line.words.filter { it.word.location == highlight.focusedWord }, highlight.focusedWordColor)
        }
    }
}
