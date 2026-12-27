package com.blacksmith.quranlib.data.util

import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import kotlin.concurrent.thread
import kotlin.random.Random

class ResumableDownloadTest {
    @get:Rule
    val folder = TemporaryFolder()

    /** Sends a file as S3 does, and closes the connection after [cuts] bytes of each answer. */
    private class Server(var file: ByteArray) {
        @Volatile var etag = "\"a\""
        @Volatile var status: Int? = null
        val cuts = ArrayDeque<Int>()
        val ranges = mutableListOf<String?>()
        private val socket = ServerSocket(0, 50, InetAddress.getLoopbackAddress())
        val url = "http://127.0.0.1:${socket.localPort}/quranDB.zip"

        init {
            thread(isDaemon = true) {
                try {
                    while (true) socket.accept().use { client ->
                        val headers = client.getInputStream().bufferedReader().let { reader ->
                            generateSequence { reader.readLine()?.ifEmpty { null } }.drop(1)
                                .associate { it.substringBefore(": ") to it.substringAfter(": ") }
                        }
                        val range = headers["Range"]
                        ranges += range
                        val from = if (range != null && headers["If-Range"] == etag)
                            range.removePrefix("bytes=").removeSuffix("-").toInt() else 0
                        val code = status ?: if (from > 0) 206 else 200
                        val body = file.copyOfRange(from, file.size)
                        client.getOutputStream().run {
                            write(
                                ("HTTP/1.1 $code X\r\nETag: $etag\r\nContent-Length: ${body.size}\r\n" +
                                    "Connection: close\r\n\r\n").toByteArray()
                            )
                            write(body, 0, cuts.removeFirstOrNull() ?: body.size)
                            flush()
                        }
                    }
                } catch (_: IOException) {
                    // Closed.
                }
            }
        }

        fun close() = socket.close()
    }

    private val server = Server(Random(1).nextBytes(50_000))
    private val dest by lazy { File(folder.root, "quran.zip") }

    @After
    fun close() = server.close()

    private fun download(tries: Int = 3, onProgress: (Int) -> Unit = {}) = runBlocking {
        ResumableDownload(server.url, dest, List(tries - 1) { 0L }).run { onProgress(it) }
    }

    @Test
    fun `a cut download goes on by itself from where it stopped`() {
        server.cuts += listOf(30_000, 10_000)
        val progress = mutableListOf<Int>()
        download { progress += it }
        assertEquals(listOf(null, "bytes=30000-", "bytes=40000-"), server.ranges)
        assertArrayEquals(server.file, dest.readBytes())
        assertEquals(progress.sorted(), progress)
    }

    @Test
    fun `tries as long as each one brings something`() {
        repeat(9) { server.cuts += 1_000 }
        download(tries = 2)
        assertArrayEquals(server.file, dest.readBytes())
    }

    @Test
    fun `what came is kept for the next time after a failure`() {
        server.cuts += listOf(40_000, 0, 0, 0)
        assertThrows(IOException::class.java) { download() }
        server.cuts.clear()
        server.ranges.clear()
        val progress = mutableListOf<Int>()
        download { progress += it }
        assertEquals(listOf("bytes=40000-"), server.ranges)
        assertTrue(progress.first() >= 80)
        assertArrayEquals(server.file, dest.readBytes())
    }

    @Test
    fun `a file replaced on the server starts anew`() {
        server.cuts += listOf(40_000, 0, 0, 0)
        assertThrows(IOException::class.java) { download() }
        server.cuts.clear()
        server.file = Random(2).nextBytes(45_000)
        server.etag = "\"b\""
        download()
        assertArrayEquals(server.file, dest.readBytes())
    }

    @Test
    fun `a file that is not there is not asked for again`() {
        server.status = 404
        assertThrows(IOException::class.java) { download() }
        assertEquals(1, server.ranges.size)
    }
}
