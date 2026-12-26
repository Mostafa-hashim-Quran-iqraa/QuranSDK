package com.blacksmith.quranlib.presentation.quranScreen

import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Where the pieces of a page's border go, in pixels: a corner of [corner] x [corner] in each corner,
 * and whole repeats between them. Nothing of the border is further than [depth] from the edge.
 */
internal class QuranPageBorderLayout private constructor(
    val width: Int,
    val height: Int,
    val corner: Int,
    val depth: Int,
    /** Where the repeats of the upper and the lower side start, and where the last one ends. */
    val columns: IntArray,
    /** The same for the left and the right side. */
    val rows: IntArray,
) {
    companion object {
        /**
         * @param cornerSize the pieces' sizes, as they are in the images
         * @param wantedDepth how deep the border should be; it may be up to an eighth more or less,
         *                    so that the repeats are hardly stretched to fill the sides
         */
        fun compute(
            width: Int,
            height: Int,
            cornerSize: Int,
            sideDepth: Int,
            sideRepeat: Int,
            wantedDepth: Float,
        ): QuranPageBorderLayout {
            val wanted = min(wantedDepth / sideDepth, min(width, height) / (2f * cornerSize))
            fun repeats(length: Int, scale: Float): Float = (length - 2 * cornerSize * scale) / (sideRepeat * scale)
            fun stretch(length: Int, scale: Float): Float {
                val repeats = repeats(length, scale)
                return if (repeats <= 0f) 0f else abs(ln(repeats / max(1, repeats.roundToInt())))
            }
            val scale = (-12..12).map { wanted * (1 + it / 100f) }
                .filter { 2 * cornerSize * it <= min(width, height) }
                .minByOrNull {
                    max(stretch(width, it), stretch(height, it)) + abs(ln(it / wanted)) / 4
                } ?: wanted
            val corner = min((cornerSize * scale).roundToInt(), min(width, height) / 2)
            fun edges(length: Int): IntArray {
                val count = max(1, repeats(length, scale).roundToInt())
                return IntArray(count + 1) { corner + ((length - 2 * corner) * it / count.toFloat()).roundToInt() }
            }
            return QuranPageBorderLayout(
                width, height, corner, (sideDepth * scale).roundToInt(), edges(width), edges(height)
            )
        }
    }
}
