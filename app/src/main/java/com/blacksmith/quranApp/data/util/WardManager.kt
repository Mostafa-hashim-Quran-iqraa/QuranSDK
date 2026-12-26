package com.blacksmith.quranApp.data.util

import android.content.Context
import androidx.core.content.edit
import com.blacksmith.quranApp.data.model.WardModel

/** The daily portion of each riwaya: its first and last ayas. */
object WardManager {
    private const val KEY_WARD = "ward"

    fun getWard(context: Context, version: Int): WardModel? =
        prefs(context, version).getString(KEY_WARD, null)
            ?.split(',')?.mapNotNull { it.toIntOrNull() }
            ?.takeIf { it.size == 4 }
            ?.let { WardModel(it[0], it[1], it[2], it[3]) }

    fun saveWard(context: Context, version: Int, ward: WardModel?) = prefs(context, version).edit {
        if (ward == null) remove(KEY_WARD)
        else putString(
            KEY_WARD, listOf(ward.fromSurah, ward.fromAya, ward.toSurah, ward.toAya).joinToString(",")
        )
    }

    private fun prefs(context: Context, version: Int) =
        context.getSharedPreferences(riwayaPrefs("quran_ward", version), Context.MODE_PRIVATE)
}
