package ru.moemenyu.app.data

import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Downloads the release APK into app-private storage. Pure JVM (no Android APIs),
 * so it is unit-tested with a local HTTP server. Redirects (GitHub asset -> CDN)
 * are followed manually; size and optional SHA-256 are verified before the file
 * is moved into place atomically.
 */
class UpdateDownloader(
    private val userAgent: String = "MoeMenu-Android",
    private val connectTimeoutMs: Int = 15_000,
    private val readTimeoutMs: Int = 30_000,
) {
    data class Result(val file: File, val bytes: Long)

    fun download(
        url: String,
        dest: File,
        expectedSize: Long? = null,
        expectedSha256: String? = null,
        onProgress: (bytesRead: Long, totalBytes: Long?) -> Unit = { _, _ -> },
    ): Result {
        val parent = dest.parentFile
        if (parent != null && !parent.exists()) parent.mkdirs()
        val part = File(parent, dest.name + ".part")
        part.delete()
        var activeConnection: HttpURLConnection? = null
        try {
            var currentUrl = URL(url)
            var redirects = 0
            var response: HttpURLConnection? = null
            while (true) {
                val conn = currentUrl.openConnection() as? HttpURLConnection
                    ?: error("Неподдерживаемая ссылка для скачивания")
                activeConnection = conn
                conn.connectTimeout = connectTimeoutMs
                conn.readTimeout = readTimeoutMs
                conn.instanceFollowRedirects = false
                conn.setRequestProperty("User-Agent", userAgent)
                conn.setRequestProperty("Accept", "application/octet-stream")
                val code = conn.responseCode
                if (code in 300..399) {
                    val location = conn.getHeaderField("Location") ?: error("Редирект без адреса")
                    conn.disconnect()
                    if (++redirects > 5) error("Слишком много редиректов")
                    currentUrl = URL(currentUrl, location)
                    continue
                }
                if (code !in 200..299) error("HTTP $code")
                response = conn
                break
            }
            val conn = response ?: error("Не удалось подключиться к серверу")
            activeConnection = conn
            val total = conn.contentLengthLong.takeIf { it > 0L }
            val digest = MessageDigest.getInstance("SHA-256")
            var readTotal = 0L
            onProgress(0L, total)
            FileOutputStream(part).use { out ->
                conn.inputStream.use { input ->
                    val buffer = ByteArray(32 * 1024)
                    while (true) {
                        val n = input.read(buffer)
                        if (n < 0) break
                        out.write(buffer, 0, n)
                        digest.update(buffer, 0, n)
                        readTotal += n
                        onProgress(readTotal, total)
                    }
                }
            }
            if (expectedSize != null && expectedSize > 0L && readTotal != expectedSize) {
                error("Размер файла не совпадает: ожидалось $expectedSize, получено $readTotal")
            }
            if (!expectedSha256.isNullOrBlank()) {
                val actual = digest.digest().joinToString("") { "%02x".format(it) }
                if (!actual.equals(expectedSha256.trim().lowercase(), ignoreCase = true)) {
                    error("SHA-256 файла не совпадает")
                }
            }
            if (dest.exists()) dest.delete()
            if (!part.renameTo(dest)) {
                part.copyTo(dest, overwrite = true)
                part.delete()
            }
            return Result(dest, readTotal)
        } catch (e: Exception) {
            part.delete()
            throw e
        } finally {
            activeConnection?.disconnect()
        }
    }
}
