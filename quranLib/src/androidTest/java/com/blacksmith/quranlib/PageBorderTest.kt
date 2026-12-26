package com.blacksmith.quranlib

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import androidx.compose.ui.unit.IntSize
import androidx.core.content.res.ResourcesCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.blacksmith.quranlib.data.model.PageEntity
import com.blacksmith.quranlib.data.model.QuranPageModel
import com.blacksmith.quranlib.data.model.WordEntity
import com.blacksmith.quranlib.data.util.buildQuranPages
import com.blacksmith.quranlib.domain.parseFromJson
import com.blacksmith.quranlib.domain.response.QuranFileResponseModel
import com.blacksmith.quranlib.data.util.Riwaya
import com.blacksmith.quranlib.presentation.quranScreen.BORDER_GAP
import com.blacksmith.quranlib.presentation.quranScreen.MIN_REFLOW_GAP
import com.blacksmith.quranlib.presentation.quranScreen.QuranPageCache
import com.blacksmith.quranlib.presentation.quranScreen.QuranPagePainter
import com.blacksmith.quranlib.presentation.quranScreen.QuranPageSpec
import com.blacksmith.quranlib.presentation.quranScreen.QuranPageStyle
import com.blacksmith.quranlib.presentation.quranScreen.TEXT_FONT_WORD_GAP
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.nio.ByteBuffer

private const val DENSITY = 2f
private const val MARGIN = 40

/**
 * Draws every page and looks for ink that leaves the room of the text by more than the gap to a
 * page's border. The folder has `hafs`, `warsh` and so on, as the unit tests read them from QURAN_DATA and
 * QURAN_DATA_RIWAYAT, with the fonts of the pages in `hafs/fonts`.
 */
@RunWith(AndroidJUnit4::class)
class PageBorderTest {
    private val root = File("/data/local/tmp/quran_pages")
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @Test
    fun hafsStaysInsideTheBorder() {
        val fonts = File(root, "hafs/fonts").listFiles().orEmpty()
            .associateBy { it.nameWithoutExtension.filter(Char::isDigit).toInt() }
        check("hafs", hasTextFont = false) { Typeface.createFromFile(fonts.getValue(it)) }
    }

    @Test
    fun warshStaysInsideTheBorder() = check(Riwaya.WARSH)

    @Test
    fun qalunStaysInsideTheBorder() = check(Riwaya.QALUN)

    @Test
    fun shubahStaysInsideTheBorder() = check(Riwaya.SHUBAH)

    @Test
    fun duriStaysInsideTheBorder() = check(Riwaya.DURI)

    @Test
    fun susiStaysInsideTheBorder() = check(Riwaya.SUSI)

    private fun check(riwaya: Riwaya) {
        val font = ResourcesCompat.getFont(instrumentation.targetContext, riwaya.font)!!
        check(riwaya.key, hasTextFont = true) { font }
    }

    private fun check(folder: String, hasTextFont: Boolean, typeface: (Int) -> Typeface) {
        assumeTrue("no pages on the device", File(root, "$folder/pages.tsv").canRead())
        val pages = pages(File(root, folder))
        val image = Bitmap.createBitmap(8, 1, Bitmap.Config.ARGB_8888)
        val problems = mutableListOf<String>()
        val furthest = IntArray(4)
        // Room for the text, in dp, inside a border on a phone, and on a small one.
        for ((widthDp, heightDp) in listOf(344 to 586, 296 to 436)) {
            val width = (widthDp * DENSITY).toInt()
            val height = (heightDp * DENSITY).toInt()
            val bitmap = Bitmap.createBitmap(width + 2 * MARGIN, height + 2 * MARGIN, Bitmap.Config.ALPHA_8)
            val canvas = Canvas(bitmap)
            val pixels = ByteArray(bitmap.rowBytes * bitmap.height)
            for (page in pages) {
                val font = typeface(page.pageNumber)
                val textSize = 20 * DENSITY * widthDp / (widthDp + 47f)
                val layout = QuranPageCache().obtain(
                    0, page, QuranPageSpec(
                        font, IntSize(width, height), textSize,
                        if (hasTextFont) textSize * TEXT_FONT_WORD_GAP else DENSITY, 1f,
                        if (hasTextFont) TEXT_FONT_WORD_GAP else MIN_REFLOW_GAP,
                    )
                )
                val painter = QuranPagePainter(
                    QuranPageStyle(
                        font, textSize, textSize, 0f, true, Color.BLACK, Color.BLACK, Color.BLACK,
                        Color.BLACK, Color.BLACK, font, 1f, null, false, image, null, hasTextFont,
                    )
                )
                bitmap.eraseColor(Color.TRANSPARENT)
                canvas.save()
                canvas.translate(MARGIN.toFloat(), MARGIN.toFloat())
                painter.draw(canvas, layout, emptySet())
                canvas.restore()
                bitmap.copyPixelsToBuffer(ByteBuffer.wrap(pixels))
                val out = inkOutside(pixels, bitmap.rowBytes, bitmap.width, bitmap.height)
                out.forEachIndexed { i, far -> furthest[i] = maxOf(furthest[i], far) }
                if (out.max() > BORDER_GAP.value * DENSITY) problems += "page ${page.pageNumber}, $widthDp dp: $out"
            }
        }
        val summary = "$folder: ${pages.size} pages, furthest out (left, top, right, bottom) in dp: " +
            furthest.map { it / DENSITY }
        instrumentation.sendStatus(0, Bundle().apply { putString("stream", "\n$summary\n") })
        assertTrue("$summary; ${problems.size} over the border: ${problems.take(12)}", problems.isEmpty())
    }

    /** How many pixels the ink goes into the margin: left, top, right, bottom. */
    private fun inkOutside(pixels: ByteArray, rowBytes: Int, width: Int, height: Int): List<Int> {
        var left = MARGIN
        var top = MARGIN
        var right = MARGIN
        var bottom = MARGIN
        for (y in 0 until height) {
            val row = y * rowBytes
            // Only the margins of a row, unless the whole row is in one.
            val fromBottom = height - 1 - y
            if (y < top || fromBottom < bottom) {
                for (x in 0 until width) if (pixels[row + x].toInt() != 0) {
                    top = minOf(top, y)
                    bottom = minOf(bottom, fromBottom)
                    break
                }
            }
            for (x in 0 until left) if (pixels[row + x].toInt() != 0) {
                left = x
                break
            }
            for (x in 0 until right) if (pixels[row + width - 1 - x].toInt() != 0) {
                right = x
                break
            }
        }
        return listOf(left, top, right, bottom).map { MARGIN - it }
    }

    private fun pages(folder: File): List<QuranPageModel> {
        fun rows(name: String) =
            File(folder, name).readLines().filter { it.isNotEmpty() }.map { it.split('\t') }
        return buildQuranPages(
            parseFromJson<QuranFileResponseModel>(File(folder, "quran.json").readText())!!,
            rows("pages.tsv").map { r ->
                fun n(i: Int) = r[i].toIntOrNull()
                PageEntity(0, n(0)!!, n(1)!!, r[2], n(3), n(4), n(5), n(6), n(7))
            },
            rows("words.tsv").map { r ->
                WordEntity(r[0].toInt(), r[1], r[2].toInt(), r[3].toInt(), r[4].toInt(), null, r[5], r[6])
            },
        )
    }
}
