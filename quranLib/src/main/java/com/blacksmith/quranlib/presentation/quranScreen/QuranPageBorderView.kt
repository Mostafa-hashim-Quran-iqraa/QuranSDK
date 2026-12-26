package com.blacksmith.quranlib.presentation.quranScreen

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.withMatrix

/** The part of a page's shorter side its border takes, on each side, and the most it takes. */
internal const val BORDER_DEPTH = 0.055f
private val MAX_BORDER_DEPTH = 40.dp

/**
 * The room between the border and the text. A letter reaches 7.5 dp out of its line on page 272 of
 * Hafs, the furthest of all: PageBorderTest measures them.
 */
internal val BORDER_GAP = 8.dp

/** The two pieces of a border. */
internal class QuranPageBorderArt(val corner: Bitmap, val side: Bitmap)

@Composable
internal fun rememberPageBorderArt(border: QuranPageBorder): QuranPageBorderArt? {
    val context = LocalContext.current
    return remember(border) {
        if (border.corner == null || border.side == null) null
        else QuranPageBorderArt(loadPiece(context, border.corner), loadPiece(context, border.side))
    }
}

private fun loadPiece(context: Context, id: Int): Bitmap =
    BitmapFactory.decodeResource(
        context.resources, id, BitmapFactory.Options().apply { inScaled = false }
    ).apply { setHasMipMap(true) }

/**
 * Draws an ornament in one [color]: what is dark in it is full, and what is white is left out. In
 * its own colours when [color] is null.
 */
internal fun ornamentFilter(color: Int?): ColorFilter? = color?.let {
    val gain = 1.3f
    ColorMatrixColorFilter(
        ColorMatrix(
            floatArrayOf(
                0f, 0f, 0f, 0f, android.graphics.Color.red(it).toFloat(),
                0f, 0f, 0f, 0f, android.graphics.Color.green(it).toFloat(),
                0f, 0f, 0f, 0f, android.graphics.Color.blue(it).toFloat(),
                -0.299f * gain, -0.587f * gain, -0.114f * gain, gain, 0f,
            )
        )
    )
}

/**
 * [content] inside a page's [border], which is never drawn over it.
 *
 * @param color of the border; its own colours when unspecified
 * @param depth how much of the shorter side the border takes, on each side. In a small picture of a
 *              page it has to be more than on the page, for the drawing to be seen.
 */
@Composable
fun QuranPageBorderBox(
    border: QuranPageBorder,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    gap: Dp = BORDER_GAP,
    depth: Float = BORDER_DEPTH,
    content: @Composable () -> Unit = {},
) = QuranPageBorderBox(rememberPageBorderArt(border), color, gap, depth, modifier, content)

@Composable
internal fun QuranPageBorderBox(
    art: QuranPageBorderArt?,
    color: Color,
    gap: Dp,
    depth: Float,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    if (art == null) {
        Box(modifier) { content() }
        return
    }
    BoxWithConstraints(modifier) {
        val density = LocalDensity.current
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val layout = remember(art, width, height, depth, density) {
            pageBorderLayout(art, width, height, depth, with(density) { MAX_BORDER_DEPTH.toPx() })
        }
        val paint = remember(color) {
            Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply {
                colorFilter = ornamentFilter(color.takeIf { it != Color.Unspecified }?.toArgb())
            }
        }
        Canvas(Modifier.fillMaxSize()) {
            drawIntoCanvas { drawPageBorder(it.nativeCanvas, layout, art, paint) }
        }
        Box(Modifier.fillMaxSize().padding(with(density) { layout.depth.toDp() } + gap)) { content() }
    }
}

internal fun pageBorderLayout(art: QuranPageBorderArt, width: Int, height: Int, depth: Float, maxDepth: Float) =
    QuranPageBorderLayout.compute(
        width, height, art.corner.width, art.side.width, art.side.height,
        minOf(minOf(width, height) * depth, maxDepth),
    )

internal fun drawPageBorder(
    canvas: Canvas,
    layout: QuranPageBorderLayout,
    art: QuranPageBorderArt,
    paint: Paint,
) {
    val w = layout.width.toFloat()
    val h = layout.height.toFloat()
    fun matrix(vararg values: Float) = Matrix().apply { setValues(values) }
    val piece = Rect()
    fun side(rows: IntArray, place: Matrix) = canvas.withMatrix(place) {
        for (i in 1 until rows.size) {
            piece.set(0, rows[i - 1], layout.depth, rows[i])
            drawBitmap(art.side, null, piece, paint)
        }
    }
    side(layout.rows, matrix(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f))
    side(layout.rows, matrix(-1f, 0f, w, 0f, 1f, 0f, 0f, 0f, 1f))
    // The upper and the lower side are the left one with x and y swapped.
    side(layout.columns, matrix(0f, 1f, 0f, 1f, 0f, 0f, 0f, 0f, 1f))
    side(layout.columns, matrix(0f, 1f, 0f, -1f, 0f, h, 0f, 0f, 1f))
    for (x in listOf(1f, -1f)) for (y in listOf(1f, -1f)) {
        canvas.withMatrix(matrix(x, 0f, if (x < 0) w else 0f, 0f, y, if (y < 0) h else 0f, 0f, 0f, 1f)) {
            piece.set(0, 0, layout.corner, layout.corner)
            drawBitmap(art.corner, null, piece, paint)
        }
    }
}
