package com.blacksmith.quranlib.data.model

/**
 * A quarter of a hizb (rub), where a ۞ is printed unless a surah starts there.
 *
 * @param number       1–240 in the whole Mushaf
 * @param surahId      The surah the quarter starts in
 * @param aya          The aya (number inside its surah) it starts with
 * @param page         Mushaf page of that aya
 * @param firstAyaText Text (with tashkeel) of that aya, without the ۞
 */
data class QuarterIndexItem(
    val number: Int,
    val surahId: Int,
    val surahNameAr: String,
    val aya: Int,
    val page: Int,
    val firstAyaText: String,
) {
    /** 1–30. */
    val juzId: Int get() = (number - 1) / 8 + 1

    /** 1–60. */
    val hizbId: Int get() = (number - 1) / 4 + 1

    /** 1–8. */
    val numberInJuz: Int get() = (number - 1) % 8 + 1

    /** 1–4. */
    val numberInHizb: Int get() = (number - 1) % 4 + 1
}
