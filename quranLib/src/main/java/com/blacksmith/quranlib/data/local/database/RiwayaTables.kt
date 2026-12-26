package com.blacksmith.quranlib.data.local.database

import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.blacksmith.quranlib.data.model.AyaModel
import com.blacksmith.quranlib.data.model.ChapterModel
import com.blacksmith.quranlib.data.model.SurahModel
import com.blacksmith.quranlib.data.model.WordEntity
import com.blacksmith.quranlib.data.util.QuarterStart
import com.blacksmith.quranlib.data.util.Riwaya
import com.blacksmith.quranlib.domain.response.QuranFileResponseModel

private fun <T> SQLiteDatabase.rows(query: String, row: (Cursor) -> T): List<T> =
    rawQuery(query, null).use { cursor ->
        buildList { while (cursor.moveToNext()) add(row(cursor)) }
    }

/** What `quran.json` has for Hafs: the surahs with their ayas, and the juzs. */
internal fun readRiwaya(db: SQLiteDatabase, riwaya: Riwaya): QuranFileResponseModel {
    val chapters = db.rows(
        "SELECT id, name_ar, name_en, page_number, first_aya_id FROM chapters_${riwaya.key} ORDER BY id"
    ) {
        ChapterModel(
            id = it.getString(0),
            name_ar = it.getString(1),
            name_en = it.getString(2),
            page_number = it.getInt(3),
            first_aya_id = it.getInt(4),
        )
    }
    val ayas = db.rows(
        "SELECT id, sura, aya, chapter_id, page, line_start, line_end, text, aya_text " +
            "FROM ayas_${riwaya.key} ORDER BY id"
    ) {
        AyaModel(
            id = it.getString(0),
            sura = it.getString(1),
            aya = it.getString(2),
            chapter_id = it.getInt(3),
            page = it.getInt(4),
            line_start = it.getString(5),
            line_end = it.getString(6),
            text = it.getString(7),
            aya_text = it.getString(8),
        )
    }.groupBy { it.sura }
    val suras = db.rows(
        "SELECT id, name_ar, name_en, aya_numbers, page_number, ligature, basmala " +
            "FROM suras_${riwaya.key} ORDER BY id"
    ) {
        val own = ayas[it.getString(0)].orEmpty()
        SurahModel(
            id = it.getString(0),
            name_ar = it.getString(1),
            name_en = it.getString(2),
            aya_numbers = it.getInt(3),
            page_number = it.getInt(4),
            ligature = it.getString(5),
            basmala = it.getString(6),
            ayas = ArrayList(own),
            chapters = ArrayList(chaptersOf(own, chapters)),
        )
    }
    return QuranFileResponseModel().also {
        it.suras = ArrayList(suras)
        it.chapters = ArrayList(chapters)
    }
}

/** The juzs a surah is in, each with the page where the surah's part of it starts. */
internal fun chaptersOf(ayas: List<AyaModel>, chapters: List<ChapterModel>): List<ChapterModel> =
    ayas.groupBy { it.chapter_id }.mapNotNull { (id, part) ->
        chapters.firstOrNull { it.id == id.toString() }?.copy(page_number = part.first().page)
    }

/**
 * What the view `words_<riwaya>` has, from the table under it. The view is far slower here: a cursor
 * runs its query again from the first row for every part it reads.
 */
internal fun readRiwayaWords(db: SQLiteDatabase, riwaya: Riwaya): List<WordEntity> =
    db.rows("SELECT id, surah, ayah, word, glyph FROM glyphs_${riwaya.key} ORDER BY id") {
        val surah = it.getInt(1)
        val ayah = it.getInt(2)
        val word = it.getInt(3)
        val glyph = it.getString(4)
        WordEntity(
            id = it.getInt(0),
            location = "$surah:$ayah:$word",
            surah = surah,
            ayah = ayah,
            word = word,
            glyphV2 = glyph,
            glyphV4 = glyph,
            wordText = riwayaWordText(glyph, ayah),
        )
    }

/** The word as text to copy and share, from what the font is given. */
internal fun riwayaWordText(glyph: String, ayah: Int): String =
    if (glyph == (FIRST_AYA_MARK + ayah - 1).toString()) {
        ayah.toString().map { '\u0660' + it.digitToInt() }.joinToString("")
    } else {
        // Drawing needs the variation selectors; the ۞ is a word of its own.
        glyph.replace("\uFE00", "").replace("۞", "۞ ")
    }

/** The font draws the number of aya 1 here, that of aya 2 on the next one, and so on. */
private const val FIRST_AYA_MARK = '\uFC00'

internal fun readRiwayaQuarters(db: SQLiteDatabase, riwaya: Riwaya): List<QuarterStart> =
    db.rows("SELECT sura, aya, page FROM quarters_${riwaya.key} ORDER BY id") {
        QuarterStart(it.getInt(0), it.getInt(1), it.getInt(2))
    }
