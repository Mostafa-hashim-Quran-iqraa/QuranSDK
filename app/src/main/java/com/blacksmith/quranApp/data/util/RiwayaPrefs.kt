package com.blacksmith.quranApp.data.util

import com.blacksmith.quranlib.data.util.QuranConstants

/**
 * What the reader marks belongs to one riwaya, since they do not number the ayas and the words
 * alike. Hafs keeps the [name] it always had.
 */
internal fun riwayaPrefs(name: String, version: Int): String =
    when (version) {
        QuranConstants.VERSION_WARSH -> "${name}_warsh"
        QuranConstants.VERSION_QALUN -> "${name}_qalun"
        QuranConstants.VERSION_SHUBAH -> "${name}_shubah"
        QuranConstants.VERSION_DURI -> "${name}_duri"
        QuranConstants.VERSION_SUSI -> "${name}_susi"
        else -> name
    }
