package com.blacksmith.quranlib

import com.blacksmith.quranlib.data.local.database.riwayaWordText
import com.blacksmith.quranlib.data.model.PageEntity
import com.blacksmith.quranlib.data.model.WordEntity
import com.blacksmith.quranlib.data.util.QuarterStart
import com.blacksmith.quranlib.data.respositoryImp.stripTashkeel
import com.blacksmith.quranlib.data.respositoryImp.toSearchText
import com.blacksmith.quranlib.data.util.buildQuarters
import com.blacksmith.quranlib.data.util.buildQuranPages
import com.blacksmith.quranlib.domain.parseFromJson
import com.blacksmith.quranlib.domain.response.QuranFileResponseModel
import com.blacksmith.quranlib.presentation.quranScreen.QuranPageLayout
import com.blacksmith.quranlib.presentation.quranScreen.TEXT_FONT_WORD_GAP
import com.blacksmith.quranlib.presentation.quranScreen.isAyahNumber
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized
import java.io.File

/**
 * [FullMushafTest] for the other riwayat, on the folders that `tools/export_riwaya_test_data.py` writes
 * (`warsh`, `qalun` and so on), all in the one the environment variable QURAN_DATA_RIWAYAT names.
 */
@RunWith(Parameterized::class)
class RiwayaMushafTest(private val riwaya: String, private val wordCount: Int, private val ayaCount: Int) {
    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun riwayat() = listOf(
            arrayOf<Any>("warsh", 83639, 6214),
            arrayOf<Any>("qalun", 83639, 6214),
            arrayOf<Any>("shubah", 83666, 6236),
            arrayOf<Any>("duri", 83642, 6217),
            arrayOf<Any>("susi", 83642, 6217),
        )
    }

    private val root = System.getenv("QURAN_DATA_RIWAYAT")?.let { File(it, riwaya) }

    @Before
    fun needsData() = assumeTrue("QURAN_DATA_RIWAYAT is not set", root != null)

    private fun rows(name: String) =
        File(root, name).readLines().filter { it.isNotEmpty() }.map { it.split('\t') }

    private val data by lazy {
        parseFromJson<QuranFileResponseModel>(File(root, "quran.json").readText())!!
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
        val advance = rows("widths.tsv").associate { it[0] to it[1].toFloat() }

        var words = 0
        val ayas = mutableSetOf<Pair<Int, Int>>()
        val problems = mutableListOf<String>()
        for (page in pages) {
            val all = page.lines.flatMap { it.words }
            val ids = all.map { it.id }
            words += ids.size
            all.filter { it.isAyahNumber }.forEach { ayas += it.surahId to it.ayah }
            all.filter { it.chapterId == 0 }.forEach { problems += "${it.location} has no juz" }
            for ((width, height) in listOf(300f to 480f, 340f to 560f, 373f to 640f, 748f to 900f)) {
                for (scale in listOf(1f, 1.1f, 1.25f, 1.5f, 1.75f, 2f, 2.5f, 3f)) {
                    val at = "page ${page.pageNumber}, $width x $height, scale $scale"
                    val layout = QuranPageLayout.compute(
                        page, width, height, 20f, 20f * TEXT_FONT_WORD_GAP, scale, TEXT_FONT_WORD_GAP,
                    ) { text -> advance.getValue(text) * 20f * scale }
                    val placed = layout.lines.flatMap { it.words }
                    if (placed.map { it.word.id } != ids) problems += "$at: words differ"
                    placed.filter { it.left < -0.5f || it.right > width + 0.5f }
                        .forEach { problems += "$at: ${it.word.location} is outside" }
                    if (layout.lines.first().top < -0.5f || layout.lines.last().bottom > layout.height + 0.5f) {
                        problems += "$at: lines outside"
                    }
                    for (line in layout.lines) line.words.zipWithNext { right, left ->
                        if (left.right > right.left + 0.5f) problems += "$at: ${left.word.location} overlaps"
                    }
                }
            }
        }
        assertTrue("${problems.size} problems: ${problems.take(10)}", problems.isEmpty())
        assertEquals(wordCount, words)
        assertEquals(ayaCount, ayas.size)
    }

    @Test
    fun `the text of a word is made from its glyph`() = rows("words.tsv").forEach { r ->
        assertEquals(r[1], r[6], riwayaWordText(r[5], r[3].toInt()))
    }

    @Test
    fun `the quarters are found, and every juz starts with one`() {
        val starts = rows("quarters.tsv").map { QuarterStart(it[0].toInt(), it[1].toInt(), it[2].toInt()) }
        val quarters = buildQuarters(data, starts)
        assertEquals((1..240).toList(), quarters.map { it.number })
        for (juz in data.chapters!!) {
            assertEquals("juz ${juz.id}", juz.page_number, quarters[(juz.id!!.toInt() - 1) * 8].page)
        }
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
        assertTrue("${lost.size} lost: ${lost.take(10)}", lost.isEmpty())
    }
}
