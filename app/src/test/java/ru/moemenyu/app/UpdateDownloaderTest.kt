package ru.moemenyu.app

import com.sun.net.httpserver.HttpServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import ru.moemenyu.app.data.UpdateDownloader
import java.io.File
import java.net.InetSocketAddress
import java.security.MessageDigest

class UpdateDownloaderTest {

    private lateinit var server: HttpServer
    private lateinit var tempDir: File
    private val payload = ByteArray(64 * 1024) { (it % 251).toByte() }
    private val sha256: String = MessageDigest.getInstance("SHA-256").digest(payload)
        .joinToString("") { "%02x".format(it) }

    @Before
    fun setUp() {
        tempDir = File(System.getProperty("java.io.tmpdir"), "update-downloader-test-${System.nanoTime()}").apply { mkdirs() }
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/app.apk") { exchange ->
            exchange.sendResponseHeaders(200, payload.size.toLong())
            exchange.responseBody.use { it.write(payload) }
        }
        server.createContext("/redirect.apk") { exchange ->
            exchange.responseHeaders.add("Location", "/app.apk")
            exchange.sendResponseHeaders(302, -1)
            exchange.close()
        }
        server.createContext("/missing.apk") { exchange ->
            exchange.sendResponseHeaders(404, -1)
            exchange.close()
        }
        server.start()
    }

    @After
    fun tearDown() {
        server.stop(0)
        tempDir.deleteRecursively()
    }

    private fun url(path: String) = "http://127.0.0.1:${server.address.port}$path"

    @Test
    fun downloadsFileReportsProgressAndVerifiesDigest() {
        val dest = File(tempDir, "nested/MoeMenu.apk")
        val progress = ArrayList<Long>()
        val result = UpdateDownloader().download(
            url = url("/app.apk"),
            dest = dest,
            expectedSize = payload.size.toLong(),
            expectedSha256 = sha256,
            onProgress = { read, total ->
                progress.add(read)
                assertEquals(payload.size.toLong(), total)
            },
        )
        assertTrue(dest.isFile)
        assertTrue(dest.readBytes().contentEquals(payload))
        assertEquals(payload.size.toLong(), result.bytes)
        assertTrue("progress must be reported", progress.isNotEmpty())
        assertEquals(payload.size.toLong(), progress.last())
        assertFalse("temporary .part file must be gone", File(dest.parentFile, dest.name + ".part").exists())
    }

    @Test
    fun followsRedirect() {
        val dest = File(tempDir, "redirect.apk")
        val result = UpdateDownloader().download(
            url = url("/redirect.apk"),
            dest = dest,
            expectedSize = payload.size.toLong(),
            expectedSha256 = sha256,
        )
        assertEquals(payload.size.toLong(), result.bytes)
        assertTrue(dest.readBytes().contentEquals(payload))
    }

    @Test
    fun rejectsWrongSizeAndRemovesPartialFile() {
        val dest = File(tempDir, "bad-size.apk")
        try {
            UpdateDownloader().download(url = url("/app.apk"), dest = dest, expectedSize = payload.size + 10L)
            fail("expected size mismatch")
        } catch (e: Exception) {
            assertTrue(e.message.orEmpty().contains("Размер"))
        }
        assertFalse(dest.exists())
        assertFalse(File(dest.parentFile, dest.name + ".part").exists())
    }

    @Test
    fun rejectsWrongDigestAndRemovesPartialFile() {
        val dest = File(tempDir, "bad-digest.apk")
        try {
            UpdateDownloader().download(
                url = url("/app.apk"), dest = dest, expectedSha256 = "0".repeat(64),
            )
            fail("expected digest mismatch")
        } catch (e: Exception) {
            assertTrue(e.message.orEmpty().contains("SHA"))
        }
        assertFalse(dest.exists())
    }

    @Test
    fun reportsHttpErrorAndRemovesPartialFile() {
        val dest = File(tempDir, "missing.apk")
        try {
            UpdateDownloader().download(url = url("/missing.apk"), dest = dest)
            fail("expected HTTP error")
        } catch (e: Exception) {
            assertTrue(e.message.orEmpty().contains("HTTP 404"))
        }
        assertFalse(dest.exists())
    }
}
