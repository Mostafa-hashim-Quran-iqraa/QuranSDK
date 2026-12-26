package com.blacksmith.quranlib.data.util

import androidx.annotation.FontRes
import com.blacksmith.quranlib.R

/**
 * The riwayat other than Hafs, as the King Fahd Complex prints them. Each has its own tables in
 * `quran.db`, whose names end in [key], and one [font] for all its pages, which comes with the library.
 */
internal enum class Riwaya(val version: Int, val key: String, @param:FontRes val font: Int) {
    WARSH(QuranConstants.VERSION_WARSH, "warsh", R.font.kfgqpc_warsh),
    QALUN(QuranConstants.VERSION_QALUN, "qalun", R.font.kfgqpc_qalun),
    SHUBAH(QuranConstants.VERSION_SHUBAH, "shubah", R.font.kfgqpc_shubah),
    DURI(QuranConstants.VERSION_DURI, "duri", R.font.kfgqpc_duri),
    SUSI(QuranConstants.VERSION_SUSI, "susi", R.font.kfgqpc_susi);

    companion object {
        /** Null for the versions of Hafs. */
        fun of(version: Int): Riwaya? = entries.firstOrNull { it.version == version }
    }
}
