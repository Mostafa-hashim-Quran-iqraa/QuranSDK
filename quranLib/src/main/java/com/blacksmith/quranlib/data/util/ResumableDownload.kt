package com.blacksmith.quranlib.data.util

import kotlinx.coroutines.delay
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Downloads [url] to [dest]. The phone may cut the connection when its screen goes off: the
 * download then goes on from where it stopped, now or the next time it is asked for.
 *
 * @param retryDelays Waited before each new try, in milliseconds. They start over once a try
 *                    brings something.
 */
internal class ResumableDownload(
    private val url: String,
    private val dest: File,
    private val retryDelays: List<Long> = listOf(1_000, 2_000, 4_000),
) {
    /** Which file of the server [dest] is a part of. */
    private val etagFile = File(dest.path + ".etag")

    suspend fun run(onProgress: suspend (Int) -> Unit) {
        var tries = 0
        while (true) {
            val had = dest.length()
            try {
                return downloadRest(onProgress)
            } catch (e: Refused) {
                throw e
            } catch (e: IOException) {
                if (dest.length() > had) tries = 0
                if (tries >= retryDelays.size) throw e
                delay(retryDelays[tries++])
            }
        }
    }

    fun delete() {
        etagFile.delete()
        dest.delete()
    }

    /** The server sends the whole file instead when its file is no longer the one of [etagFile]. */
    private suspend fun downloadRest(onProgress: suspend (Int) -> Unit) {
        val etag = if (etagFile.exists()) etagFile.readText() else ""
        val have = if (etag.isEmpty()) 0L else dest.length()
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 30_000
        conn.readTimeout = 20_000
        // A part of a file compressed on the way is of no use.
        conn.setRequestProperty("Accept-Encoding", "identity")
        if (have > 0) {
            conn.setRequestProperty("Range", "bytes=$have-")
            conn.setRequestProperty("If-Range", etag)
        }
        try {
            val status = conn.responseCode
            if (status == 416) {
                // Nothing is missing, or what is here is not of this file.
                if (conn.getHeaderField("Content-Range") == "bytes */$have") return
                etagFile.delete()
                throw IOException("HTTP $status")
            }
            if (status != 200 && status != 206) {
                if (status >= 500 || status == 408 || status == 429) throw IOException("HTTP $status")
                throw Refused("HTTP $status")
            }
            var downloaded = if (status == 206) have else 0L
            val total = conn.contentLengthLong.let { if (it >= 0) downloaded + it else -1L }
            if (downloaded == 0L) {
                // Without the old name first: the new bytes must never be taken for it.
                etagFile.delete()
                dest.writeBytes(ByteArray(0))
                // A weak one cannot vouch for the bytes.
                conn.getHeaderField("ETag")?.takeIf { !it.startsWith("W/") }
                    ?.let { etagFile.writeText(it) }
            }
            conn.inputStream.use { input ->
                FileOutputStream(dest, true).use { out ->
                    val buffer = ByteArray(8 * 1024)
                    var lastPct = -1
                    var n: Int
                    while (input.read(buffer).also { n = it } != -1) {
                        out.write(buffer, 0, n)
                        downloaded += n
                        if (total > 0) {
                            val pct = ((downloaded * 100) / total).toInt().coerceIn(0, 99)
                            if (pct != lastPct) {
                                lastPct = pct
                                onProgress(pct)
                            }
                        }
                    }
                }
            }
            if (total > 0 && downloaded != total) {
                throw IOException("Incomplete download ($downloaded of $total bytes)")
            }
        } finally {
            conn.disconnect()
        }
    }

    /** An answer that asking again does not change. */
    private class Refused(message: String) : IOException(message)
}
