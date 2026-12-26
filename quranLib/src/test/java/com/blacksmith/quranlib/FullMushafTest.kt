package com.blacksmith.quranlib

import com.blacksmith.quranlib.data.model.PageEntity
import com.blacksmith.quranlib.data.model.WordEntity
import com.blacksmith.quranlib.data.respositoryImp.stripTashkeel
import com.blacksmith.quranlib.data.respositoryImp.toSearchText
import com.blacksmith.quranlib.data.util.buildQuarters
import com.blacksmith.quranlib.data.util.buildQuranPages
import com.blacksmith.quranlib.data.util.fixSurahNames
import com.blacksmith.quranlib.domain.parseFromJson
import com.blacksmith.quranlib.domain.response.QuranFileResponseModel
import com.blacksmith.quranlib.presentation.quranScreen.QuranPageLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * Runs on the real Mushaf when the environment variable QURAN_DATA names a folder with `quran.json`
 * and three tab-separated exports of the database and the fonts:
 * - `pages.tsv`: the columns of `pages_v4`, in the order of [PageEntity]
 * - `words.tsv`: id, location, surah, ayah, word, glyph_v4, word_text
 * - `widths.tsv`: page, glyph, its advance in the page's font for a text size of 1
 */
class FullMushafTest {
    private val root = System.getenv("QURAN_DATA")?.let(::File)

    @Before
    fun needsData() = assumeTrue("QURAN_DATA is not set", root != null)

    private fun rows(name: String) =
        File(root, name).readLines().filter { it.isNotEmpty() }.map { it.split('\t') }

    private val data by lazy {
        parseFromJson<QuranFileResponseModel>(File(root, "quran.json").readText())!!
            .also(::fixSurahNames)
    }

    @Test
    fun `no word is lost, repeated, reordered or off the screen at any size`() {
        val pages = buildQuranPages(
            data,
            rows("pages.tsv").map { r ->
                fun n(i: Int) = r[i].toIntOrNull()
                PageEntity(0, n(0)!!, n(1)!!, r[2], n(3), n(4), n(5), n(6), n(7))
            },
            rows("words.tsv").map { r ->
                WordEntity(r[0].toInt(), r[1], r[2].toInt(), r[3].toInt(), r[4].toInt(), null, r[5], r[6])
            },
        )
        assertEquals(604, pages.size)
        val widths = rows("widths.tsv").groupBy({ it[0].toInt() }) { it[1][0] to it[2].toFloat() }
            .mapValues { it.value.toMap() }

        var words = 0
        val problems = mutableListOf<String>()
        for (page in pages) {
            val advance = widths.getValue(page.pageNumber)
            val ids = page.lines.flatMap { l -> l.words.map { it.id } }
            words += ids.size
            page.lines.flatMap { it.words }.filter { it.chapterId == 0 }
                .forEach { problems += "${it.location} has no juz" }
            for ((width, height) in listOf(300f to 480f, 340f to 560f, 373f to 640f, 748f to 900f)) {
                for (scale in listOf(1f, 1.1f, 1.25f, 1.5f, 1.75f, 2f, 2.5f, 3f)) {
                    val at = "page ${page.pageNumber}, $width x $height, scale $scale"
                    val layout = QuranPageLayout.compute(page, width, height, 20f, 1f, scale) { text ->
                        text.sumOf { advance.getValue(it).toDouble() }.toFloat() * 20f * scale
                    }
                    val placed = layout.lines.flatMap { it.words }
                    if (placed.map { it.word.id } != ids) problems += "$at: words differ"
                    placed.filter { it.left < -0.5f || it.right > width + 0.5f }
                        .forEach { problems += "$at: ${it.word.location} is outside" }
                    if (layout.lines.first().top < -0.5f || layout.lines.last().bottom > layout.height + 0.5f) {
                        problems += "$at: lines outside"
                    }
                    val headings = page.lines.filter { it.words.isEmpty() }.map { it.line_type }
                    if (layout.lines.filter { it.words.isEmpty() }.map { it.line.line_type } != headings) {
                        problems += "$at: headings differ"
                    }
                }
            }
        }
        assertTrue("${problems.size} problems: ${problems.take(10)}", problems.isEmpty())
        assertEquals(83668, words)
    }

    @Test
    fun `the quarters are where the Mushaf prints the rub sign, or a surah starts`() {
        val quarters = buildQuarters(data)
        assertEquals((1..240).toList(), quarters.map { it.number })
        val starts = quarters.map { it.surahId to it.aya }.toSet()
        for (surah in data.suras!!) for (aya in surah.ayas!!) {
            val number = aya.aya!!.toInt()
            val marked = '۞' in aya.text!!
            val isStart = (surah.id!!.toInt() to number) in starts
            if (marked) assertTrue("${surah.id}:$number", isStart)
            if (isStart) assertTrue("${surah.id}:$number", marked || number == 1)
        }
        for (juz in data.chapters!!) {
            assertEquals("juz ${juz.id}", juz.page_number, quarters[(juz.id!!.toInt() - 1) * 8].page)
        }
    }

    @Test
    fun `no surah name misses its hamza`() {
        val names = data.suras!!.map { it.name_ar }
        assertEquals(114, names.size)
        assertTrue(names.containsAll(listOf("آل عمران", "الأنعام", "النبأ", "الإخلاص")))
        assertTrue("ال عمران" !in names)
    }

    @Test
    fun `an aya copied from its page is found by the search`() {
        val texts = data.suras!!.flatMap { surah ->
            surah.ayas!!.map { (surah.id!!.toInt() to it.aya!!.toInt()) to it.text!!.stripTashkeel() }
        }.toMap()
        val lost = rows("words.tsv").groupBy({ it[2].toInt() to it[3].toInt() }) { it[6] }
            .filter { (aya, words) ->
                val query = (words.joinToString(" ") + "\nسورة").toSearchText()
                query.length < 2 || query !in texts.getValue(aya)
            }.keys
        // quran.json and the database do not divide or spell a word of these alike.
        val known = setOf(
            2 to 72, 2 to 181, 8 to 6, 13 to 37, 15 to 7, 27 to 20, 36 to 22, 37 to 164, 41 to 47,
        )
        assertEquals(known, lost)
    }
}
