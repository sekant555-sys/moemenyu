package ru.moemenyu.app.data

import java.net.HttpURLConnection
import java.net.URL

/** Performs the only network call of the app: a GitHub "latest release" lookup. */
class UpdateRepository(
    private val latestUrl: String = UpdateChecker.RELEASES_LATEST_URL,
    private val userAgent: String = "MoeMenu-Android",
) {
    fun fetchLatest(): Result<UpdateInfo> = runCatching {
        val connection = (URL(latestUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 6000
            readTimeout = 6000
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", userAgent)
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) error("HTTP $code")
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            UpdateChecker.parseRelease(body) ?: error("Некорректный ответ сервера")
        } finally {
            connection.disconnect()
        }
    }
}
