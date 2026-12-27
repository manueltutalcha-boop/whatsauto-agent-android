package com.whatsauto.agent.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class GitHubUpdateCheckerTest {

    private lateinit var checker: GitHubUpdateChecker

    @Before
    fun setUp() {
        checker = GitHubUpdateChecker()
    }

    @Test
    fun compareSemanticVersions_handlesMajorMinorPatchAndPrefixes() {
        assertTrue(checker.isNewerVersion("v1.1.0", "1.0.0"))
        assertTrue(checker.isNewerVersion("v1.10.0", "1.2.0"))
        assertTrue(checker.isNewerVersion("2.0.0", "1.9.9"))
        assertTrue(checker.isNewerVersion("1.1.1", "1.1.0"))

        assertFalse(checker.isNewerVersion("v1.1.0", "1.1.0"))
        assertFalse(checker.isNewerVersion("1.0.9", "1.1.0"))
        assertFalse(checker.isNewerVersion("v0.9.5", "1.0.0"))
        assertEquals(0, checker.compareSemanticVersions("V1.2.0", "1.2"))
    }

    @Test
    fun parseReleaseJson_extractsApkAssetAndMetadata() {
        val sampleJson = """
            {
              "tag_name": "v1.2.0",
              "body": "- Soporte para llamadas perdidas\n- Mejoras de seguridad",
              "html_url": "https://github.com/manueltutalcha-boop/whatsauto-agent-android/releases/tag/v1.2.0",
              "assets": [
                {
                  "name": "checksums.txt",
                  "browser_download_url": "https://example.com/checksums.txt"
                },
                {
                  "name": "MC-AutoAgent-v1.2.0.apk",
                  "browser_download_url": "https://example.com/MC-AutoAgent-v1.2.0.apk"
                }
              ]
            }
        """.trimIndent()

        val parsed = checker.parseReleaseJson(sampleJson)
        assertNotNull(parsed)
        assertEquals("v1.2.0", parsed!!.tagName)
        assertEquals("1.2.0", parsed.versionName)
        assertTrue(parsed.releaseNotes.contains("llamadas perdidas"))
        assertEquals("https://example.com/MC-AutoAgent-v1.2.0.apk", parsed.apkDownloadUrl)
    }

    @Test
    fun parseReleaseJson_returnsNullApkWhenOnlyNonApkAssetsExist() {
        val sampleJson = """
            {
              "tag_name": "v1.3.0",
              "body": "",
              "html_url": "https://github.com/manueltutalcha-boop/whatsauto-agent-android/releases/tag/v1.3.0",
              "assets": []
            }
        """.trimIndent()

        val parsed = checker.parseReleaseJson(sampleJson)
        assertNotNull(parsed)
        assertNull(parsed!!.apkDownloadUrl)
        assertTrue(parsed.releaseNotes.isNotBlank())
    }
}
