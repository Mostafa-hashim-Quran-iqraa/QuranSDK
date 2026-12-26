package com.blacksmith.quranlib.data.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Ayas to highlight together, from the first to the last and over any pages between them, such as
 * a daily portion. The numbers are those of the Mushaf on the screen: Hafs and Warsh do not number
 * every surah alike.
 */
@Immutable
data class QuranAyaRange(
    val fromSurah: Int,
    val fromAya: Int,
    val toSurah: Int,
    val toAya: Int,
    val color: Color,
) {
    fun contains(surah: Int, aya: Int): Boolean =
        (surah > fromSurah || surah == fromSurah && aya >= fromAya) &&
            (surah < toSurah || surah == toSurah && aya <= toAya)
}
