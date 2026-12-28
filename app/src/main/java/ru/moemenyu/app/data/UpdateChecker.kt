package ru.moemenyu.app.data

import org.json.JSONObject

data class UpdateInfo(
    /** Normalized version without the leading "v": e.g. "1.1". */
    val version: String,
    val tagName: String,
    val title: String,
    val notes: String,
    val releaseUrl: String,
    /** Direct APK asset URL when the release has one, otherwise the release page. */
    val downloadUrl: String,
    /** Direct APK asset URL (null when the release has no APK asset). */
    val apkUrl: String? = null,
    /** APK asset size in bytes when provided by GitHub. */
    val apkSize: Long? = null,
    /** SHA-256 of the APK asset (lowercase hex) when provided by GitHub digest. */
    val apkSha256: String? = null,
)

/**
 * Pure update-check logic: the app compares its own version with the latest
 * published GitHub release and offers to download a newer APK.
 */
object UpdateChecker {
    const val REPO = "sekant555-sys/moemenyu"
    const val RELEASES_LATEST_URL = "https://api.github.com/repos/$REPO/releases/latest"
    const val RELEASES_PAGE_URL = "https://github.com/$REPO/releases/latest"

    fun normalizeVersion(raw: String): String =
        raw.trim().trimStart('v', 'V').substringBefore('-').substringBefore('+').trim()

    private fun segments(version: String): List<Int> =
        normalizeVersion(version).split('.').map { part ->
            part.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
        }

    /** Returns 1 if [a] is newer than [b], -1 if older, 0 if equal. Missing segments count as zero. */
    fun compareVersions(a: String, b: String): Int {
        val left = segments(a)
        val right = segments(b)
        val size = maxOf(left.size, right.size)
        for (i in 0 until size) {
            val l = left.getOrElse(i) { 0 }
            val r = right.getOrElse(i) { 0 }
            if (l != r) return if (l > r) 1 else -1
        }
        return 0
    }

    fun isNewer(remote: String, current: String): Boolean =
        normalizeVersion(remote).isNotEmpty() && compareVersions(remote, current) > 0

    /** Turns Markdown release notes into compact plain text for the in-app dialog. */
    fun plainNotes(notes: String): String = notes.lineSequence()
        .map { raw ->
            var line = raw.trim()
            line = line.replace(Regex("\\*\\*(.+?)\\*\\*")) { it.groupValues[1] }
            line = line.replace(Regex("__(.+?)__")) { it.groupValues[1] }
            line = line.replace("`", "")
            line = line.replace(Regex("^#{1,6}\\s*"), "")
            line = line.replace(Regex("^[-*]\\s+"), "• ")
            line
        }
        .filter { it.isNotBlank() }
        .joinToString("\n")

    /** Parses a GitHub "release" object. Drafts, pre-releases and malformed payloads are ignored. */
    fun parseRelease(json: String): UpdateInfo? = runCatching {
        val root = JSONObject(json)
        val tag = root.optString("tag_name", "").trim()
        val ignored = root.optBoolean("draft", false) || root.optBoolean("prerelease", false) || tag.isEmpty()
        if (ignored) {
            null
        } else {
            val htmlUrl = root.optString("html_url", "").ifBlank { RELEASES_PAGE_URL }
            var apkUrl: String? = null
            var apkSize: Long? = null
            var apkSha256: String? = null
            val assets = root.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "")
                    val url = asset.optString("browser_download_url", "")
                    if (name.endsWith(".apk", ignoreCase = true) && url.startsWith("https://")) {
                        apkUrl = url
                        if (asset.has("size") && !asset.isNull("size")) {
                            val size = asset.optLong("size", 0L)
                            if (size > 0L) apkSize = size
                        }
                        val digest = asset.optString("digest", "").trim().lowercase().removePrefix("sha256:")
                        if (digest.matches(Regex("[0-9a-f]{64}"))) apkSha256 = digest
                        break
                    }
                }
            }
            UpdateInfo(
                version = normalizeVersion(tag),
                tagName = tag,
                title = root.optString("name", "").ifBlank { "МоеМеню $tag" },
                notes = root.optString("body", "").trim(),
                releaseUrl = htmlUrl,
                downloadUrl = apkUrl ?: htmlUrl,
                apkUrl = apkUrl,
                apkSize = apkSize,
                apkSha256 = apkSha256,
            )
        }
    }.getOrNull()
}
