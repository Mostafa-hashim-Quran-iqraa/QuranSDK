package com.blacksmith.quranlib.presentation.quranScreen

import androidx.annotation.DrawableRes
import com.blacksmith.quranlib.R

/** The frame around the name of a surah. */
enum class QuranSuraFrame(
    @DrawableRes val image: Int?,
    /** All of the image takes the chosen colour; of the others, the more the darker it is. */
    internal val isSilhouette: Boolean = false,
) {
    NONE(null),
    CLASSIC(R.drawable.surah_title, isSilhouette = true),
    MADINAH_LARGE(R.drawable.sura_frame_madinah_large),
    MADINAH_FINE(R.drawable.sura_frame_madinah_fine),
    MADINAH_1414(R.drawable.sura_frame_madinah_1414),
    HAFS(R.drawable.sura_frame_hafs),
    WARSH(R.drawable.sura_frame_warsh),
    QALUN(R.drawable.sura_frame_qalun),
    DURI(R.drawable.sura_frame_duri),
    SUSI(R.drawable.sura_frame_susi),
    SHUBAH(R.drawable.sura_frame_shubah),

    /** From quran_android, which is under the GPL 3. */
    QURAN_ANDROID(R.drawable.sura_frame_quran_android),
}

/**
 * The border around the text of a page: its top left [corner], and one repeat of its left [side].
 * tools/build_frames.py makes them.
 */
enum class QuranPageBorder(@DrawableRes val corner: Int?, @DrawableRes val side: Int?) {
    NONE(null, null),
    MADINAH_LARGE(R.drawable.page_border_madinah_large_corner, R.drawable.page_border_madinah_large_side),
    MADINAH_FINE(R.drawable.page_border_madinah_fine_corner, R.drawable.page_border_madinah_fine_side),
    MADINAH_1414(R.drawable.page_border_madinah_1414_corner, R.drawable.page_border_madinah_1414_side),
    HAFS(R.drawable.page_border_hafs_corner, R.drawable.page_border_hafs_side),
    WARSH(R.drawable.page_border_warsh_corner, R.drawable.page_border_warsh_side),
    QALUN(R.drawable.page_border_qalun_corner, R.drawable.page_border_qalun_side),
    DURI(R.drawable.page_border_duri_corner, R.drawable.page_border_duri_side),
    SUSI(R.drawable.page_border_susi_corner, R.drawable.page_border_susi_side),
    SHUBAH(R.drawable.page_border_shubah_corner, R.drawable.page_border_shubah_side),
}
