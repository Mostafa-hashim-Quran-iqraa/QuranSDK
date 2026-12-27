package com.blacksmith.quranlib.presentation.quranScreen

import com.blacksmith.quranlib.data.model.ChapterModel
import com.blacksmith.quranlib.data.model.LineModel
import com.blacksmith.quranlib.data.model.QuranPageModel
import com.blacksmith.quranlib.data.model.SurahModel
import com.blacksmith.quranlib.data.model.WordModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuranPageLayoutTest {
    private fun word(id: Int, text: String = "x", glyph: String = "x") = WordModel(
        id = id, glyph = glyph, wordText = text, surahId = 1, surahName = "", chapterId = 1,
        chapterName = "", ayah = 1, word = id, location = "1:1:$id",
    )

    private fun line(n: Int, words: List<WordModel>, type: String = "ayah", centered: Boolean = false) =
        LineModel(
            lineNumber = n, isCentered = centered, surahId = 1, surahName = "", chapterId = 1,
            chapterName = "", line_type = type, words = words,
        )

    private fun layout(lines: List<LineModel>, scale: Float) = QuranPageLayout.compute(
        page = QuranPageModel(1, lines, SurahModel(), ChapterModel()),
        width = 300f, height = 640f, baseTextSize = 20f, wordGap = 1f, fontScale = scale,
        measure = { 40f * scale },
    )

    private fun rows(layout: QuranPageLayout) = layout.lines.map { l -> l.words.map { it.word.id } }

    private val page = listOf(
        line(1, emptyList(), LineModel.LINE_TYPE_SURAH_NAME),
        line(2, emptyList(), LineModel.LINE_TYPE_BASMALAH),
        line(3, (1..7).map { word(it) }),
        line(4, (8..13).map { word(it) } + word(14, text = "١")),
    )

    @Test
    fun `keeps the Mushaf lines at a scale of 1`() {
        val l = layout(page, 1f)
        assertEquals(listOf(emptyList(), emptyList(), (1..7).toList(), (8..14).toList()), rows(l))
        assertEquals(640f, l.height)
        val words = l.lines[2].words
        assertEquals(300f, words.first().right, 0.01f)
        assertEquals(0f, words.last().left, 0.01f)
        val gaps = words.zipWithNext { a, b -> a.left - b.right }
        gaps.forEach { assertEquals(20f / 6, it, 0.01f) }
    }

    @Test
    fun `centres a centred line`() {
        val words = layout(listOf(line(1, (1..3).map { word(it) }, centered = true)), 1f).lines[0].words
        assertEquals(211f, words.first().right, 0.01f)
        assertEquals(89f, words.last().left, 0.01f)
    }

    @Test
    fun `squeezes a line wider than the page inside it`() {
        val words = layout(listOf(line(1, (1..10).map { word(it) })), 1f).lines[0].words
        assertEquals(300f, words.first().right, 0.01f)
        assertEquals(0f, words.last().left, 0.01f)
    }

    @Test
    fun `flows the words into more lines above it`() {
        val l = layout(page, 2f)
        assertEquals(
            listOf(
                emptyList(), emptyList(), listOf(1, 2, 3), listOf(4, 5, 6), listOf(7, 8, 9),
                // The aya's number stays with its last word.
                listOf(10, 11, 12), listOf(13, 14),
            ),
            rows(l),
        )
    }

    @Test
    fun `grows past the screen when the lines do not fit`() {
        val l = layout((1..15).map { n -> line(n, (0..6).map { word(n * 10 + it) }) }, 2f)
        assertTrue(l.height > 640f)
        assertEquals(l.height, l.lines.last().bottom, 0.1f)
    }

    @Test
    fun `squeezes a word wider than the screen instead of cutting it`() {
        val word = layout(listOf(line(1, listOf(word(1)))), 10f).lines.single().words.single()
        assertEquals(0f, word.left, 0.01f)
        assertEquals(300f, word.right, 0.01f)
    }

    @Test
    fun `finds the word under a finger`() {
        val l = layout(page, 1f)
        val (line, hit) = l.wordAt(299f, l.lines[3].top + 1f)!!
        assertEquals(8, hit.word.id)
        assertEquals(l.lines[3], line)
        assertNull(l.wordAt(150f, 1f))
    }

    @Test
    fun `takes the nearest word between two, and none beside the line`() {
        val l = layout(page, 1f)
        val line = l.lines.first { it.words.size > 1 }
        val (right, left) = line.words
        assertTrue(right.left - left.right > 1f)
        assertEquals(right.word, l.wordAt(right.left - 0.1f, line.top + 1f)!!.second.word)
        assertEquals(left.word, l.wordAt(left.right + 0.1f, line.top + 1f)!!.second.word)
        assertNull(l.wordAt(line.words.maxOf { it.right } + 1f, line.top + 1f))
    }

    @Test
    fun `draws only the rub sign apart`() {
        assertEquals(listOf("a", "b"), word(1, "۞ إِنَّ", "ab").glyphParts)
        assertEquals(listOf("ab"), word(1, "ٱلنُّورَۖ", "ab").glyphParts)
        assertEquals(80f + 2.8f, measureWord(word(1, "۞ إِنَّ", "ab"), 20f) { 40f }.width, 0.01f)
    }

    @Test
    fun `prepares the nearest pages first, inside the Mushaf`() {
        assertEquals(listOf(5, 6, 4, 7, 3), pagesAround(5, 2))
        assertEquals(listOf(603, 602, 601), pagesAround(603, 2))
    }

    @Test
    fun `scrolls only as far as shows the line with those around it`() {
        val l = layout((1..15).map { n -> line(n, (0..6).map { word(n * 10 + it) }) }, 2f)
        val height = l.lines[0].height
        val (first, middle, last) = listOf(l.lines.first(), l.lines[10], l.lines.last())
        assertEquals(0, scrollToShow(first, 500, 640))
        assertEquals((middle.bottom + height).toInt() - 640, scrollToShow(middle, 0, 640))
        val there = (middle.top - 3 * height).toInt()
        assertEquals(there, scrollToShow(middle, there, 640))
        assertTrue(scrollToShow(last, 0, 640) >= l.height.toInt() - 640)
    }
}
