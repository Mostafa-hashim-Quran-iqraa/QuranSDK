package com.blacksmith.quranlib.presentation.quranScreen

import com.blacksmith.quranlib.data.model.LineModel
import com.blacksmith.quranlib.data.model.QuranPageModel
import com.blacksmith.quranlib.data.model.WordModel
import kotlin.math.max
import kotlin.math.min

/** Size of the Mushaf text at a font scale of 1, in dp. */
internal const val BASE_TEXT_SIZE_DP = 20f

/** Gap kept between words, in dp. The fonts of the pages have their spaces inside the words. */
internal const val WORD_GAP_DP = 1f

/** The same for a font without them, in font sizes. */
internal const val TEXT_FONT_WORD_GAP = 0.2f

private const val MUSHAF_LINES_PER_PAGE = 16

/** True for the pseudo-word that holds an aya's number. */
internal val WordModel.isAyahNumber: Boolean
    get() = wordText.isNotEmpty() && wordText.all { it in '٠'..'٩' }

/**
 * The parts of a word that are drawn apart, right to left, [QURAN_PART_GAP] font sizes from each
 * other. Only the ۞ is apart from the word after it: the page fonts kern it like a pause mark,
 * which pulls it over the letters.
 */
internal val WordModel.glyphParts: List<String>
    get() = if (wordText.startsWith('۞') && glyph.length > 1) {
        listOf(glyph.substring(0, 1), glyph.substring(1))
    } else {
        listOf(glyph)
    }

internal const val QURAN_PART_GAP = 0.14f

/** The width of a word's parts, at the size of the text on the page. */
internal class MeasuredWord(val parts: List<String>, val partWidths: FloatArray, val partGap: Float) {
    val width: Float = partWidths.sum() + partGap * (parts.size - 1)
}

internal fun measureWord(word: WordModel, textSize: Float, measure: (String) -> Float): MeasuredWord {
    val parts = word.glyphParts
    return MeasuredWord(
        parts, FloatArray(parts.size) { measure(parts[it]) }, QURAN_PART_GAP * textSize
    )
}

/** A word on the page. [left] and [right] are on the screen, after the line is squeezed. */
internal class PlacedWord(
    val word: WordModel,
    val measured: MeasuredWord,
    /** Left edge in the line's own coordinates, before it is squeezed. */
    val x: Float,
    val left: Float,
    val right: Float,
)

/** One line. The painter squeezes it by [scaleX] around the page's right edge. */
internal class LineLayout(
    val line: LineModel,
    val top: Float,
    val height: Float,
    val scaleX: Float,
    val words: List<PlacedWord>,
) {
    val bottom: Float get() = top + height
    val baseline: Float get() = top + height * 0.78f
}

/** Where to scroll a page to, from [scroll], so that [line] is in sight with the lines around it. */
internal fun scrollToShow(line: LineLayout, scroll: Int, viewport: Int): Int {
    val top = (line.top - line.height).toInt().coerceAtLeast(0)
    val bottom = (line.bottom + line.height).toInt()
    return when {
        top < scroll || bottom - top > viewport -> top
        bottom > scroll + viewport -> bottom - viewport
        else -> scroll
    }
}

/**
 * Where every word of a page goes, in pixels. Computed once per page and size, and shared by the
 * drawing and the hit-testing.
 */
internal class QuranPageLayout(val width: Float, val height: Float, val lines: List<LineLayout>) {

    /** The word under a point, or the nearest one when it is between two words, with its line. */
    fun wordAt(x: Float, y: Float): Pair<LineLayout, PlacedWord>? {
        for (line in lines) {
            if (y < line.top || y >= line.bottom) continue
            val words = line.words
            if (words.isEmpty() || x >= words.maxOf { it.right } || x < words.minOf { it.left }) return null
            return line to words.minBy { maxOf(it.left - x, x - it.right, 0f) }
        }
        return null
    }

    companion object {
        /**
         * Lays out [page] on a canvas of [width] x [height]. The 16 Mushaf lines share the height
         * evenly; a page with fewer lines is centred vertically.
         *
         * With a [fontScale] above 1 the Mushaf lines no longer fit: the same words flow, in order,
         * into as many lines as they need, and the layout can be taller than [height].
         *
         * @param baseTextSize the text's size at a scale of 1
         * @param wordGap      the least gap between words at a scale of 1
         * @param minReflowGap the least gap between words above a scale of 1, in font sizes
         * @param measure      the width of a glyph string at [baseTextSize] x [fontScale]
         */
        fun compute(
            page: QuranPageModel,
            width: Float,
            height: Float,
            baseTextSize: Float,
            wordGap: Float,
            fontScale: Float = 1f,
            minReflowGap: Float = MIN_REFLOW_GAP,
            measure: (String) -> Float,
        ): QuranPageLayout {
            val textSize = baseTextSize * max(1f, fontScale)
            val measured = { word: WordModel -> measureWord(word, textSize, measure) }
            return if (fontScale > 1f) {
                reflowed(page, width, height, baseTextSize, fontScale, minReflowGap, measured)
            } else {
                printed(page, width, height, wordGap, measured)
            }
        }

        private fun printed(
            page: QuranPageModel,
            width: Float,
            height: Float,
            wordGap: Float,
            measure: (WordModel) -> MeasuredWord,
        ): QuranPageLayout {
            val lineHeight = height / MUSHAF_LINES_PER_PAGE
            val topOffset = (height - lineHeight * page.lines.size) / 2f
            val lines = page.lines.mapIndexed { i, line ->
                val words = if (line.isText) line.words.map(measure) else emptyList()
                val total = words.widthSum() + wordGap * max(0, words.size - 1)
                val scaleX = if (total > width) width / total else 1f
                placeLine(
                    line, words, topOffset + i * lineHeight, lineHeight, width, scaleX,
                    printedPositions(width / scaleX, line.isCentered, words, wordGap),
                )
            }
            return QuranPageLayout(width, height, lines)
        }

        private fun reflowed(
            page: QuranPageModel,
            width: Float,
            viewportHeight: Float,
            baseTextSize: Float,
            fontScale: Float,
            minReflowGap: Float,
            measure: (WordModel) -> MeasuredWord,
        ): QuranPageLayout {
            val textSize = baseTextSize * fontScale
            // The Mushaf page's own line spacing, kept readable on any screen shape.
            val lineHeight = (viewportHeight / MUSHAF_LINES_PER_PAGE)
                .coerceIn(baseTextSize * 1.7f, baseTextSize * 2.2f) * fontScale

            val lines = mutableListOf<Pair<LineModel, List<MeasuredWord>>>()
            // The text lines between two headings flow together, so a surah's words never mix
            // with the next one's.
            val block = mutableListOf<LineModel>()
            fun flush() {
                if (block.isNotEmpty()) lines += reflow(block, width, textSize * minReflowGap, measure)
                block.clear()
            }
            for (line in page.lines) {
                if (!line.isText) {
                    flush()
                    lines += line to emptyList()
                } else if (line.words.isNotEmpty()) {
                    block += line
                }
            }
            flush()

            val height = max(viewportHeight, lineHeight * lines.size)
            val topOffset = (height - lineHeight * lines.size) / 2f
            return QuranPageLayout(width, height, lines.mapIndexed { i, (line, words) ->
                val total = words.widthSum()
                // Only a single word wider than the screen is squeezed.
                val scaleX = if (total > width) width / total else 1f
                placeLine(
                    line, words, topOffset + i * lineHeight, lineHeight, width, scaleX,
                    reflowedPositions(
                        width / scaleX, line.isCentered, words, textSize * MAX_REFLOW_GAP
                    ),
                )
            })
        }

        /** The words of [block] in lines no wider than [width]. */
        private fun reflow(
            block: List<LineModel>,
            width: Float,
            minGap: Float,
            measure: (WordModel) -> MeasuredWord,
        ): List<Pair<LineModel, List<MeasuredWord>>> {
            val centered = block.all { it.isCentered }
            val lines = mutableListOf<Pair<LineModel, List<MeasuredWord>>>()
            var words = mutableListOf<WordModel>()
            var measured = mutableListOf<MeasuredWord>()
            var used = 0f
            var source = block.first()

            fun endLine(isCentered: Boolean) {
                lines += source.copy(words = words, isCentered = isCentered) to measured
                words = mutableListOf()
                measured = mutableListOf()
                used = 0f
            }

            for (line in block) {
                val lineWords = line.words.map(measure)
                line.words.forEachIndexed { i, word ->
                    val wordWidth = lineWords[i].width
                    // An aya's number stays on the line of its last word.
                    val withNumber =
                        if (line.words.getOrNull(i + 1)?.isAyahNumber == true && !word.isAyahNumber) {
                            wordWidth + minGap + lineWords[i + 1].width
                        } else {
                            wordWidth
                        }
                    val needed = if (withNumber <= width) withNumber else wordWidth
                    if (words.isNotEmpty() && used + minGap + needed > width) endLine(centered)
                    if (words.isEmpty()) source = line
                    used += (if (words.isEmpty()) 0f else minGap) + wordWidth
                    words += word
                    measured += lineWords[i]
                }
            }
            if (words.isNotEmpty()) endLine(block.last().isCentered)
            return lines
        }

        /** [xs] are for a line starting at 0; the line is squeezed around the right edge. */
        private fun placeLine(
            line: LineModel,
            words: List<MeasuredWord>,
            top: Float,
            height: Float,
            width: Float,
            scaleX: Float,
            xs: FloatArray,
        ): LineLayout {
            val shift = width - width / scaleX
            return LineLayout(line, top, height, scaleX, words.mapIndexed { i, measured ->
                val x = xs[i] + shift
                PlacedWord(
                    word = line.words[i],
                    measured = measured,
                    x = x,
                    left = width - (width - x) * scaleX,
                    right = width - (width - (x + measured.width)) * scaleX,
                )
            })
        }
    }
}

private val LineModel.isText: Boolean
    get() = line_type != LineModel.LINE_TYPE_SURAH_NAME && line_type != LineModel.LINE_TYPE_BASMALAH

private fun List<MeasuredWord>.widthSum(): Float {
    var sum = 0f
    for (word in this) sum += word.width
    return sum
}

/**
 * Space between the words of a reflowed line, in font sizes: at least the first, and never
 * stretched past the second to fill the line.
 */
internal const val MIN_REFLOW_GAP = 0.08f
private const val MAX_REFLOW_GAP = 0.8f

/** Right-to-left positions: centred lines keep the least gap, the others are justified. */
private fun printedPositions(
    width: Float,
    isCentered: Boolean,
    words: List<MeasuredWord>,
    wordGap: Float,
): FloatArray {
    val free = max(0f, width - words.widthSum())
    val gaps = words.size - 1
    return if (isCentered || gaps < 1) {
        positions(width - (free - wordGap * max(0, gaps)) / 2f, words, wordGap)
    } else {
        positions(width, words, free / gaps)
    }
}

/**
 * Right-to-left positions on a reflowed line: justified, or centred when it [isCentered] or has too
 * few words to fill the line.
 */
private fun reflowedPositions(
    width: Float,
    isCentered: Boolean,
    words: List<MeasuredWord>,
    maxGap: Float,
): FloatArray {
    val free = max(0f, width - words.widthSum())
    val gaps = words.size - 1
    var gap = if (gaps > 0) free / gaps else 0f
    if (isCentered || gap > maxGap) gap = min(gap, maxGap / 4f)
    return positions(width - (free - gap * max(0, gaps)) / 2f, words, gap)
}

private fun positions(right: Float, words: List<MeasuredWord>, gap: Float): FloatArray {
    var x = right
    return FloatArray(words.size) {
        val left = x - words[it].width
        x = left - gap
        left
    }
}
