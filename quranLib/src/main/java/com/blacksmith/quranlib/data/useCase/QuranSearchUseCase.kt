package com.blacksmith.quranlib.data.useCase

import android.content.Context
import com.blacksmith.quranlib.data.model.AyaModel
import com.blacksmith.quranlib.data.model.JuzIndexItem
import com.blacksmith.quranlib.data.model.QuarterIndexItem
import com.blacksmith.quranlib.data.model.SurahListItem
import com.blacksmith.quranlib.data.util.QuranConstants.VERSION_KING_FAHD_1441
import com.blacksmith.quranlib.domain.remote.QuranRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class QuranSearchUseCase @Inject constructor(
    private val repository: QuranRepository,
) {
    /**
     * Search Quran verses by text (without tashkeel).
     * Returns up to 30 matching [AyaModel] with surah info populated.
     * Query must be at least 2 characters, otherwise returns empty list.
     */
    suspend fun searchAyas(
        context: Context,
        query: String,
        version: Int = VERSION_KING_FAHD_1441,
    ): List<AyaModel> = repository.searchAyas(context, query, version)

    /**
     * Returns the full Quran index: 30 Juz, each with the Surahs that START inside it.
     * Result is cached after the first call (reads from the same quran.json cache).
     */
    suspend fun getJuzIndex(
        context: Context,
        version: Int = VERSION_KING_FAHD_1441,
    ): List<JuzIndexItem> = repository.getJuzIndexWithSurasInsideJuz(context, version)

    /** Returns the 240 quarters of the Mushaf's hizbs, in order. */
    suspend fun getQuarters(
        context: Context,
        version: Int = VERSION_KING_FAHD_1441,
    ): List<QuarterIndexItem> = repository.getQuarters(context, version)

    /** Returns all 114 Surahs as a flat sorted list. */
    suspend fun getSurahList(
        context: Context,
        version: Int = VERSION_KING_FAHD_1441,
    ): List<SurahListItem> = repository.getSurahList(context, version)
}