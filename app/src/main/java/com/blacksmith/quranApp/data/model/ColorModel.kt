package com.blacksmith.quranApp.data.model

import androidx.compose.ui.graphics.Color
import androidx.core.graphics.toColorInt

/** In place of a colour's code: the colours that a frame is drawn in. */
const val OWN_COLORS = "own"

data class ColorModel(
    var colorCode: String,
    var selected: Boolean = false
)

/** The colour of a frame, unspecified for its own ones. */
fun frameColor(code: String): Color =
    if (code == OWN_COLORS) Color.Unspecified else Color(code.toColorInt())
