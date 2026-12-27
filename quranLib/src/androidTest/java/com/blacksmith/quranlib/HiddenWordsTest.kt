package com.blacksmith.quranlib

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.compose.ui.unit.IntSize
import androidx.core.content.res.ResourcesCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.blacksmith.quranlib.data.model.ChapterModel
import com.blacksmith.quranlib.data.model.LineModel
import com.blacksmith.quranlib.data.model.QuranPageModel
import com.blacksmith.quranlib.data.model.SurahModel
import com.blacksmith.quranlib.data.model.WordModel
import com.blacksmith.quranlib.data.util.QuranConstants
import com.blacksmith.quranlib.data.util.Riwaya
import com.blacksmith.quranlib.presentation.quranScreen.PlacedWord
import com.blacksmith.quranlib.presentation.quranScreen.QuranPageCache
import com.blacksmith.quranlib.presentation.quranScreen.QuranPageHighlight
import com.blacksmith.quranlib.presentation.quranScreen.QuranPagePainter
import com.blacksmith.quranlib.presentation.quranScreen.QuranPageSpec
import com.blacksmith.quranlib.presentation.quranScreen.QuranPageStyle
import com.blacksmith.quranlib.presentation.quranScreen.drawHighlights
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

private const val WIDTH = 800
private const val HEIGHT = 1280

/** Draws a page of two lines and looks at the pixels of its words. */
@RunWith(AndroidJUnit4::class)
class HiddenWordsTest {
    private val font = ResourcesCompat.getFont(
        InstrumentationRegistry.getInstrumentation().targetContext, Riwaya.WARSH.font
    )!!

    private val page = QuranPageModel(
        1,
        listOf(1, 2).map { aya ->
            LineModel(
                lineNumber = aya, isCentered = false, surahId = 1, surahName = "", chapterId = 1,
                chapterName = "", line_type = "ayah",
                words = listOf("مالك", "يوم", "الدين", "نعبد").mapIndexed { i, text ->
                    WordModel(
                        id = aya * 10 + i, glyph = text, wordText = text, surahId = 1, surahName = "",
                        chapterId = 1, chapterName = "", ayah = aya, word = i + 1,
                        location = "1:$aya:${i + 1}",
                    )
                },
            )
        },
        SurahModel(), ChapterModel(),
    )
    private val layout =
        QuranPageCache().obtain(0, page, QuranPageSpec(font, IntSize(WIDTH, HEIGHT), 40f, 4f, 1f, 0.2f))
    private val painter = QuranPagePainter(
        QuranPageStyle(
            font, 40f, 40f, 0f, false, Color.BLACK, Color.BLACK, Color.RED, Color.BLACK, Color.BLACK,
            font, 1f, null, false, Bitmap.createBitmap(8, 1, Bitmap.Config.ARGB_8888),
        )
    )
    private val words = layout.lines.flatMap { line -> line.words.map { line to it } }

    private fun draw(
        hidden: Set<String> = emptySet(),
        errors: Set<String> = emptySet(),
        focused: String? = null,
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.WHITE)
        val canvas = Canvas(bitmap)
        drawHighlights(
            canvas, layout,
            QuranPageHighlight(
                QuranConstants.HIGHLIGHT_TYPE_AYA, null, null, null, emptySet(), emptyList(), 0, 0,
                errorWords = errors, errorBackgroundColor = Color.YELLOW, hiddenWords = hidden,
                focusedWord = focused, focusedWordColor = Color.GREEN,
            ),
        )
        painter.draw(canvas, layout, errors, hidden)
        return bitmap
    }

    /** How many pixels of a word's middle [test] is true of. */
    private fun Bitmap.count(location: String, test: (Int) -> Boolean): Int {
        val (line, word) = words.single { it.second.word.location == location }
        val quarter = (word.right - word.left) / 4
        var n = 0
        for (y in line.top.toInt() + 1 until line.bottom.toInt()) {
            for (x in (word.left + quarter).toInt()..(word.right - quarter).toInt()) {
                if (test(getPixel(x, y))) n++
            }
        }
        return n
    }

    private val PlacedWord.location get() = word.location!!

    @Test
    fun hiddenWordsLeaveTheirPlacesEmpty() {
        val whole = draw()
        val without = draw(hidden = setOf("1:1:2", "1:2:3"))
        for ((_, word) in words) {
            val ink = whole.count(word.location) { it != Color.WHITE }
            assertTrue("${word.location}: $ink", ink > 20)
            val left = without.count(word.location) { it != Color.WHITE }
            assertEquals(word.location, if (word.location in setOf("1:1:2", "1:2:3")) 0 else ink, left)
        }
        // A hidden word is not told of by its mistake.
        val all = words.map { it.second.location }.toSet()
        assertTrue(draw(hidden = all).sameAs(draw(hidden = all, errors = setOf("1:1:1"))))
    }

    @Test
    fun oneWordIsFocused() {
        val focused = draw(focused = "1:2:1")
        for ((_, word) in words) {
            val green = focused.count(word.location) { it == Color.GREEN }
            assertEquals(word.location, word.location == "1:2:1", green > 0)
        }
    }

    @Test
    fun wordsWithAMistakeHaveABackground() {
        val errors = setOf("1:1:3", "1:2:4")
        val marked = draw(errors = errors)
        for ((_, word) in words) {
            val yellow = marked.count(word.location) { it == Color.YELLOW }
            assertEquals(word.location, word.location in errors, yellow > 0)
        }
    }
}
