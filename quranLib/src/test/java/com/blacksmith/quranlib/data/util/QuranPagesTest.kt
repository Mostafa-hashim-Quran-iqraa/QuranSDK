package com.blacksmith.quranlib.data.util

import com.blacksmith.quranlib.R
import com.blacksmith.quranlib.data.model.AyaModel
import com.blacksmith.quranlib.data.model.ChapterModel
import com.blacksmith.quranlib.data.model.PageEntity
import com.blacksmith.quranlib.data.model.QuarterIndexItem
import com.blacksmith.quranlib.data.model.SurahModel
import com.blacksmith.quranlib.data.model.WordEntity
import com.blacksmith.quranlib.domain.response.QuranFileResponseModel
import com.blacksmith.quranlib.presentation.quranScreen.quarterNameRes
import org.junit.Assert.assertEquals
import org.junit.Test

class QuranPagesTest {
    private val data = QuranFileResponseModel().apply {
        chapters = arrayListOf(ChapterModel(id = "3", name_ar = "الجزء الثالث"), ChapterModel(id = "4"))
        suras = arrayListOf(
            SurahModel(
                id = "3", name_ar = "ال عمران", page_number = 50,
                // `id` counts the ayas of the whole Mushaf, `aya` those of the surah.
                ayas = arrayListOf(
                    AyaModel(id = "15", aya = "2", chapter_id = 4, page = 50),
                    AyaModel(id = "308", aya = "15", chapter_id = 3, page = 51, text = "۞ قُلۡ"),
                ),
            )
        )
    }

    @Test
    fun `a word gets the juz of its own aya`() {
        val word = WordEntity(7, "3:15:1", 3, 15, 1, null, "g", "قُلۡ")
        val line = PageEntity(0, 51, 1, "ayah", 0, 7, 7, 3, 3)
        val page = buildQuranPages(data, listOf(line), listOf(word)).single()
        assertEquals(3, page.lines.single().words.single().chapterId)
        assertEquals("الجزء الثالث", page.chapterModel.name_ar)
    }

    @Test
    fun `surah names get their hamza`() {
        fixSurahNames(data)
        assertEquals("آل عمران", data.suras!!.single().name_ar)
    }

    @Test
    fun `a quarter keeps its number when others are missing`() {
        val quarter = buildQuarters(data).single()
        assertEquals(21, quarter.number)
        assertEquals(51, quarter.page)
        assertEquals("قُلۡ", quarter.firstAyaText)
    }

    @Test
    fun `a quarter knows its juz and hizb`() {
        val quarter = QuarterIndexItem(240, 100, "", 9, 599, "")
        assertEquals(
            listOf(30, 60, 8, 4),
            listOf(quarter.juzId, quarter.hizbId, quarter.numberInJuz, quarter.numberInHizb),
        )
        assertEquals(R.string.quran_hizb_three_quarters, quarterNameRes(quarter.numberInHizb))
        assertEquals(R.string.quran_hizb, quarterNameRes(1))
    }
}
