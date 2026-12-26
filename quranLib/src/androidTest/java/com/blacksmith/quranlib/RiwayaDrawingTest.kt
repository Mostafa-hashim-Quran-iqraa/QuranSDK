package com.blacksmith.quranlib

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.core.content.res.ResourcesCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.blacksmith.quranlib.data.util.Riwaya
import com.blacksmith.quranlib.presentation.quranScreen.quranTextPaint
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.DataOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.util.zip.GZIPOutputStream
import kotlin.math.ceil

private const val SIZE = 64
private const val HEIGHT = 4 * SIZE
private const val MAX_WIDTH = 1200

/**
 * Draws every word of the riwayat as the mushaf does, so that tools/compare_android_drawing.py can hold it
 * against the drawing that equals the printed one. That script puts the words on the device.
 */
@RunWith(AndroidJUnit4::class)
class RiwayaDrawingTest {

    @Test fun warsh() = drawEveryWord(Riwaya.WARSH)
    @Test fun qalun() = drawEveryWord(Riwaya.QALUN)
    @Test fun shubah() = drawEveryWord(Riwaya.SHUBAH)
    @Test fun duri() = drawEveryWord(Riwaya.DURI)
    @Test fun susi() = drawEveryWord(Riwaya.SUSI)

    private fun drawEveryWord(riwaya: Riwaya) {
        val words = File("/data/local/tmp/${riwaya.key}_words.txt")
        assumeTrue("no words on the device", words.canRead())
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val paint = quranTextPaint(
            ResourcesCompat.getFont(context, riwaya.font)!!, SIZE.toFloat()
        ).apply { color = Color.BLACK }
        val bitmap = Bitmap.createBitmap(MAX_WIDTH, HEIGHT, Bitmap.Config.ALPHA_8)
        val canvas = Canvas(bitmap)
        val pixels = ByteArray(bitmap.rowBytes * HEIGHT)
        val out = File(context.filesDir, "${riwaya.key}_drawn.bin.gz")
        DataOutputStream(GZIPOutputStream(out.outputStream()).buffered(1 shl 16)).use { file ->
            words.readLines().forEach { word ->
                bitmap.eraseColor(Color.TRANSPARENT)
                val advance = paint.measureText(word)
                canvas.drawText(word, SIZE.toFloat(), 2f * SIZE, paint)
                bitmap.copyPixelsToBuffer(ByteBuffer.wrap(pixels))
                val width = (ceil(advance).toInt() + 2 * SIZE).coerceAtMost(MAX_WIDTH)
                file.writeFloat(advance)
                file.writeShort(width)
                for (y in 0 until HEIGHT) {
                    var bits = 0
                    for (x in 0 until ((width + 7) and 7.inv())) {
                        val on = x < width && (pixels[y * bitmap.rowBytes + x].toInt() and 0xFF) > 128
                        bits = (bits shl 1) or (if (on) 1 else 0)
                        if (x and 7 == 7) {
                            file.writeByte(bits)
                            bits = 0
                        }
                    }
                }
            }
        }
    }
}
