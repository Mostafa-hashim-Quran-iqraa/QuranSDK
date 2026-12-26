package com.blacksmith.quranlib.domain.remote

import android.content.Context
import com.blacksmith.quranlib.data.model.AyaModel
import com.blacksmith.quranlib.data.model.JuzIndexItem
import com.blacksmith.quranlib.data.model.QuarterIndexItem
import com.blacksmith.quranlib.data.model.PageEntity
import com.blacksmith.quranlib.data.model.QuranWordModel
import com.blacksmith.quranlib.data.model.SurahListItem
import com.blacksmith.quranlib.data.model.WordEntity
import com.blacksmith.quranlib.data.model.WordTextEntity
import com.blacksmith.quranlib.data.util.QuranConstants.VERSION_KING_FAHD_1441
import com.blacksmith.quranlib.domain.response.QuranFileResponseModel

/** `version` is the Mushaf: one of [com.blacksmith.quranlib.data.util.QuranConstants]. */
interface QuranRepository {

    suspend fun getQuranData(context: Context, version: Int = VERSION_KING_FAHD_1441): QuranFileResponseModel

    suspend fun getPages(version: Int = VERSION_KING_FAHD_1441): List<PageEntity>
    suspend fun getWords(version: Int = VERSION_KING_FAHD_1441): List<WordEntity>

    suspend fun searchAyas(
        context: Context,
        query: String,
        version: Int = VERSION_KING_FAHD_1441,
    ): List<AyaModel>

    /** Returns 30 Juz entries, each with the Surahs that start inside it. */
    suspend fun getJuzIndexWithSurasInsideJuz(
        context: Context,
        version: Int = VERSION_KING_FAHD_1441,
    ): List<JuzIndexItem>

    /** Returns the 240 quarters of the Mushaf's hizbs, in order. */
    suspend fun getQuarters(
        context: Context,
        version: Int = VERSION_KING_FAHD_1441,
    ): List<QuarterIndexItem>

    /** Returns all 114 Surahs as a flat list for the surah index screen. */
    suspend fun getSurahList(
        context: Context,
        version: Int = VERSION_KING_FAHD_1441,
    ): List<SurahListItem>
}
