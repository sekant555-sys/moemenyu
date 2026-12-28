package ru.moemenyu.app.data

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import java.util.zip.GZIPInputStream

/**
 * Minimal client for the public web endpoints of magnit.ru (the same ones the website uses):
 * bootstraps cookies from the home page and searches goods via /webgate/v2/goods/search.
 * There is no official open API key; the client sends the same headers as the browser site.
 */
class MagnitClient(
    private val userAgent: String =
        "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Mobile Safari/537.36",
    private val timeoutMs: Int = 8000,
) {
    var storeCode: String = "992301"
        private set
    var siteVersion: String = "2026.12.28-14.1"
        private set
    private val deviceId: String = UUID.randomUUID().toString()
    private val cookies = LinkedHashMap<String, String>()

    /** Loads the home page: sets session cookies, detects the store code for the user's region and the site version. */
    fun bootstrap() {
        val conn = open("https://magnit.ru/", "GET")
        conn.setRequestProperty("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
        conn.setRequestProperty("Accept-Language", "ru-RU,ru;q=0.9")
        try {
            val code = conn.responseCode
            if (code !in 200..299) error("magnit.ru: HTTP $code")
            collectCookies(conn)
            val html = readText(conn)
            Regex("version:\"([^\"]+)\"").find(html)?.groupValues?.get(1)?.let { siteVersion = it }
            Regex("shopCode=(\\d+)").find(html)?.groupValues?.get(1)?.let { storeCode = it }
        } finally {
            conn.disconnect()
        }
    }

    /** Runs a goods search and returns parsed items (empty list when nothing is found). */
    fun search(term: String, limit: Int = 12): List<MagnitItem> {
        val body = JSONObject().apply {
            put("categories", JSONArray())
            put("correctQuery", true)
            put("filters", JSONArray())
            put("includeAdultGoods", true)
            put("pagination", JSONObject().put("limit", limit).put("offset", 0))
            put("sort", JSONObject().put("order", "desc").put("type", "popularity"))
            put("term", term)
            put("storeCode", storeCode)
            put("storeType", "dostavka")
            put("catalogType", "3")
        }.toString()

        val conn = open("https://magnit.ru/webgate/v2/goods/search", "POST")
        conn.doOutput = true
        conn.setRequestProperty("Accept", "application/json")
        conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
        conn.setRequestProperty("Accept-Language", "ru-RU,ru;q=0.9")
        conn.setRequestProperty("X-Device-ID", deviceId)
        conn.setRequestProperty("X-Client-Name", "magnit")
        conn.setRequestProperty("X-Device-Platform", "Web")
        conn.setRequestProperty("X-App-Version", siteVersion)
        conn.setRequestProperty("X-Device-Tag", "disabled")
        conn.setRequestProperty("X-Platform-Version", "10")
        conn.setRequestProperty("Origin", "https://magnit.ru")
        conn.setRequestProperty("Referer", "https://magnit.ru/")
        try {
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            if (code !in 200..299) error("magnit.ru: HTTP $code")
            collectCookies(conn)
            val text = readText(conn)
            val items = JSONObject(text).optJSONArray("items") ?: return emptyList()
            return (0 until items.length()).mapNotNull { index ->
                items.optJSONObject(index)?.let { RuleMatcher.parseItem(it) }
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun open(url: String, method: String): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", userAgent)
            if (cookies.isNotEmpty()) {
                setRequestProperty("Cookie", cookies.entries.joinToString("; ") { "${it.key}=${it.value}" })
            }
        }

    private fun collectCookies(conn: HttpURLConnection) {
        val fields = conn.headerFields ?: return
        for ((key, values) in fields) {
            if (!key.equals("Set-Cookie", ignoreCase = true)) continue
            for (value in values) {
                val pair = value.substringBefore(';')
                val eq = pair.indexOf('=')
                if (eq > 0) cookies[pair.substring(0, eq).trim()] = pair.substring(eq + 1).trim()
            }
        }
    }

    private fun readText(conn: HttpURLConnection): String {
        val raw = conn.inputStream.use { it.readBytes() }
        val bytes = if (raw.size >= 2 && raw[0] == 0x1f.toByte() && raw[1] == 0x8b.toByte()) {
            GZIPInputStream(raw.inputStream()).use { it.readBytes() }
        } else raw
        return String(bytes, Charsets.UTF_8)
    }
}
