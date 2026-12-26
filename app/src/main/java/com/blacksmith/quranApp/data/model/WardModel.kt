package com.blacksmith.quranApp.data.model

data class WardModel(val fromSurah: Int, val fromAya: Int, val toSurah: Int, val toAya: Int) {

    /** An end before the new start is dropped: the portion is then one aya. */
    fun startingAt(surah: Int, aya: Int): WardModel =
        if (isBefore(toSurah, toAya, surah, aya)) of(surah, aya)
        else copy(fromSurah = surah, fromAya = aya)

    /** Null when it would end before it starts. */
    fun endingAt(surah: Int, aya: Int): WardModel? =
        if (isBefore(surah, aya, fromSurah, fromAya)) null else copy(toSurah = surah, toAya = aya)

    companion object {
        fun of(surah: Int, aya: Int) = WardModel(surah, aya, surah, aya)

        private fun isBefore(surah: Int, aya: Int, otherSurah: Int, otherAya: Int) =
            surah < otherSurah || surah == otherSurah && aya < otherAya
    }
}
