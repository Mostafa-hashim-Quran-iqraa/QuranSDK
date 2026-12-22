package com.blacksmith.quranlib.data.util

import com.blacksmith.quranlib.data.model.AyaModel
import com.blacksmith.quranlib.data.model.ChapterModel
import com.blacksmith.quranlib.data.model.LineModel
import com.blacksmith.quranlib.data.model.PageEntity
import com.blacksmith.quranlib.data.model.QuranPageModel
import com.blacksmith.quranlib.data.model.SurahModel
import com.blacksmith.quranlib.data.model.WordEntity
import com.blacksmith.quranlib.data.model.WordModel
import com.blacksmith.quranlib.domain.response.QuranFileResponseModel

/** Surah names that `quran.json` spells without their hamza or madda. */
private val SURAH_NAME_FIXES = mapOf(
    "ال عمران" to "آل عمران",
    "الانعام" to "الأنعام",
    "الاعراف" to "الأعراف",
    "الانفال" to "الأنفال",
    "ابراهيم" to "إبراهيم",
    "الاسراء" to "الإسراء",
    "الانبياء" to "الأنبياء",
    "الاحزاب" to "الأحزاب",
    "الاحقاف" to "الأحقاف",
    "الانسان" to "الإنسان",
    "النبا" to "النبأ",
    "الاعلى" to "الأعلى",
    "الاخلاص" to "الإخلاص",
)

internal fun fixSurahNames(data: QuranFileResponseModel) {
    data.suras?.forEach { surah -> SURAH_NAME_FIXES[surah.name_ar]?.let { surah.name_ar = it } }
}

/** Builds the 604 pages from the database rows and `quran.json`. */
internal fun buildQuranPages(
    data: QuranFileResponseModel,
    pages: List<PageEntity>,
    words: List<WordEntity>,
): List<QuranPageModel> {
    val emptySurah = SurahModel()
    val emptyChapter = ChapterModel()
    val wordsById = words.associateBy { it.id }
    val surahById = data.suras.orEmpty().associateBy { it.id?.toIntOrNull() }
    val chapterById = data.chapters.orEmpty().associateBy { it.id?.toIntOrNull() }
    // By the aya's number inside its surah, which is what the words have.
    val ayaBySurah: Map<Int?, Map<Int?, AyaModel>> = surahById.mapValues { (_, surah) ->
        surah.ayas.orEmpty().associateBy { it.aya?.toIntOrNull() }
    }

    fun wordModel(word: WordEntity): WordModel {
        val chapter = chapterById[ayaBySurah[word.surah]?.get(word.ayah)?.chapter_id]
        return WordModel(
            id = word.id,
            glyph = word.glyphV4 ?: "",
            wordText = word.wordText ?: "",
            location = word.location,
            surahId = word.surah ?: 0,
            surahName = surahById[word.surah]?.name_ar ?: "",
            chapterId = chapter?.id?.toIntOrNull() ?: 0,
            chapterName = chapter?.name_ar ?: "",
            ayah = word.ayah ?: 0,
            word = word.word ?: 0,
        )
    }

    return pages.groupBy { it.page_number }.toSortedMap().map { (pageNumber, rows) ->
        var surah = emptySurah
        var chapter = emptyChapter
        val lines = rows.sortedBy { it.line_number }.map { row ->
            surah = surahById[row.surah_number] ?: emptySurah
            chapter = chapterById[row.chapter_number] ?: emptyChapter
            LineModel(
                lineNumber = row.line_number,
                isCentered = row.is_centered == 1,
                surahId = surah.id?.toIntOrNull() ?: 0,
                surahName = surah.name_ar ?: "",
                surahLigature = surah.ligature,
                chapterId = chapter.id?.toIntOrNull() ?: 0,
                chapterName = chapter.name_ar ?: "",
                line_type = row.line_type,
                words = ((row.first_word_id ?: 0)..(row.last_word_id ?: -1))
                    .mapNotNull { id -> wordsById[id]?.let(::wordModel) },
            )
        }
        QuranPageModel(
            pageNumber = pageNumber,
            lines = lines,
            surahModel = surah,
            chapterModel = chapter,
        )
    }
}
