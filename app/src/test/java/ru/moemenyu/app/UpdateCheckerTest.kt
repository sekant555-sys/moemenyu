package ru.moemenyu.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.moemenyu.app.data.UpdateChecker

class UpdateCheckerTest {

    @Test
    fun versionsAreNormalizedAndComparedNumerically() {
        assertEquals("1.0", UpdateChecker.normalizeVersion("v1.0"))
        assertEquals("1.2.3", UpdateChecker.normalizeVersion(" V1.2.3-beta.1+build7 "))
        assertEquals("2.0", UpdateChecker.normalizeVersion("2.0"))

        assertTrue(UpdateChecker.isNewer("1.0.1", "1.0"))
        assertTrue(UpdateChecker.isNewer("1.1", "1.0"))
        assertTrue(UpdateChecker.isNewer("v1.10.0", "1.9.9"))
        assertTrue(UpdateChecker.isNewer("2.0", "1.99.99"))
        assertTrue(UpdateChecker.isNewer("1.0.0.1", "1.0"))

        assertFalse(UpdateChecker.isNewer("1.0", "1.0"))
        assertFalse(UpdateChecker.isNewer("v1.0.0", "1.0"))
        assertFalse(UpdateChecker.isNewer("0.9.9", "1.0"))
        assertFalse(UpdateChecker.isNewer("1.0-beta", "1.0"))
        assertFalse(UpdateChecker.isNewer("", "1.0"))
        assertFalse(UpdateChecker.isNewer("abc", "1.0"))

        assertEquals(0, UpdateChecker.compareVersions("1.0", "1.0.0"))
        assertTrue(UpdateChecker.compareVersions("1.2", "1.10") < 0)
        assertTrue(UpdateChecker.compareVersions("1.10", "1.2") > 0)
    }

    @Test
    fun releaseJsonIsParsedWithApkAsset() {
        val info = UpdateChecker.parseRelease(
            """
            {
              "tag_name": "v1.1",
              "name": "МоеМеню 1.1",
              "body": "Что нового:\n• Проверка обновлений\n• Мелкие улучшения",
              "html_url": "https://github.com/sekant555-sys/moemenyu/releases/tag/v1.1",
              "draft": false,
              "prerelease": false,
              "assets": [
                {"name": "checksums.txt", "browser_download_url": "https://github.com/sekant555-sys/moemenyu/releases/download/v1.1/checksums.txt"},
                {"name": "MoeMenu-1.1.apk", "size": 123456, "digest": "sha256:0123456789ABCDEF0123456789ABCDEF0123456789ABCDEF0123456789ABCDEF", "browser_download_url": "https://github.com/sekant555-sys/moemenyu/releases/download/v1.1/MoeMenu-1.1.apk"}
              ]
            }
            """.trimIndent()
        )
        assertNotNull(info)
        info!!
        assertEquals("1.1", info.version)
        assertEquals("v1.1", info.tagName)
        assertEquals("МоеМеню 1.1", info.title)
        assertEquals("https://github.com/sekant555-sys/moemenyu/releases/download/v1.1/MoeMenu-1.1.apk", info.downloadUrl)
        assertEquals("https://github.com/sekant555-sys/moemenyu/releases/download/v1.1/MoeMenu-1.1.apk", info.apkUrl)
        assertEquals(123456L, info.apkSize)
        assertEquals("0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef", info.apkSha256)
        assertEquals("https://github.com/sekant555-sys/moemenyu/releases/tag/v1.1", info.releaseUrl)
        assertTrue(info.notes.contains("Проверка обновлений"))
        assertTrue(UpdateChecker.isNewer(info.version, "1.0"))
    }

    @Test
    fun releaseWithoutApkFallsBackToReleasePage() {
        val info = UpdateChecker.parseRelease(
            """
            {
              "tag_name": "1.2",
              "html_url": "https://github.com/sekant555-sys/moemenyu/releases/tag/1.2",
              "assets": [{"name": "source.zip", "browser_download_url": "https://example.com/source.zip"}]
            }
            """.trimIndent()
        )
        assertNotNull(info)
        assertEquals("1.2", info!!.version)
        assertEquals("https://github.com/sekant555-sys/moemenyu/releases/tag/1.2", info.downloadUrl)
        assertNull(info.apkUrl)
        assertNull(info.apkSize)
        assertNull(info.apkSha256)
        assertEquals("МоеМеню 1.2", info.title)
        assertEquals("", info.notes)
    }

    @Test
    fun draftsPrereleasesAndBrokenPayloadsAreIgnored() {
        assertNull(UpdateChecker.parseRelease("""{"tag_name":"v2.0","draft":true}"""))
        assertNull(UpdateChecker.parseRelease("""{"tag_name":"v2.0","prerelease":true}"""))
        assertNull(UpdateChecker.parseRelease("""{"name":"no tag"}"""))
        assertNull(UpdateChecker.parseRelease("""{"tag_name":""}"""))
        assertNull(UpdateChecker.parseRelease("not a json"))
        assertNull(UpdateChecker.parseRelease(""))
    }

    @Test
    fun releaseNotesAreShownAsPlainText() {
        val raw = "**Что умеет**\n- Пункт один\n* Пункт два\n## Заголовок\n`код` и __важно__\n\n  Хвост  "
        assertEquals(
            "Что умеет\n• Пункт один\n• Пункт два\nЗаголовок\nкод и важно\nХвост",
            UpdateChecker.plainNotes(raw),
        )
        assertEquals("", UpdateChecker.plainNotes("  \n "))
        assertEquals("Обычный текст", UpdateChecker.plainNotes("Обычный текст"))
    }

    @Test
    fun updateEndpointsPointToTheProject() {
        assertEquals("https://api.github.com/repos/sekant555-sys/moemenyu/releases/latest", UpdateChecker.RELEASES_LATEST_URL)
        assertEquals("https://github.com/sekant555-sys/moemenyu/releases/latest", UpdateChecker.RELEASES_PAGE_URL)
        assertTrue(UpdateChecker.RELEASES_PAGE_URL.startsWith("https://github.com/"))
    }
}
