package com.example

import com.example.core.install.ApkDistributionHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ApkDistributionHelperTest {

    @Test
    fun `encodeQrMatrix produces deterministic finder-patterned matrix and rejects blank input`() {
        assertNull(ApkDistributionHelper.encodeQrMatrix(""))
        assertNull(ApkDistributionHelper.encodeQrMatrix("   "))

        val url = "https://github.com/ambition-studio/empireverse/releases/latest/download/empireverse-v1.0.apk"
        val matrix = ApkDistributionHelper.encodeQrMatrix(url)
        assertNotNull(matrix)
        assertTrue(matrix!!.size >= 21)

        // Quiet zone margin = 1 means top-left 7x7 finder pattern sits at (1..7, 1..7)
        assertFalse(matrix.isDark(0, 0))
        assertTrue(matrix.isDark(1, 1))
        assertTrue(matrix.isDark(7, 7))
        assertTrue(matrix.isDark(4, 4)) // Finder center dark module
        assertFalse(matrix.isDark(2, 2)) // Finder inner white ring

        // Determinism & sensitivity to payload difference
        assertEquals(matrix, ApkDistributionHelper.encodeQrMatrix(url))
        val differentMatrix = ApkDistributionHelper.encodeQrMatrix("$url?v=2")
        assertNotNull(differentMatrix)
        assertNotEquals(matrix, differentMatrix)
    }

    @Test
    fun `generateDirectMirrorUrl validates urls and converts google drive links`() {
        val blank = ApkDistributionHelper.generateDirectMirrorUrl("   ")
        assertFalse(blank.isValid)

        val invalidScheme = ApkDistributionHelper.generateDirectMirrorUrl("ftp://example.com/app.apk")
        assertFalse(invalidScheme.isValid)

        val validHttps = ApkDistributionHelper.generateDirectMirrorUrl("https://cdn.example.com/builds/empire.apk")
        assertTrue(validHttps.isValid)
        assertTrue(validHttps.isHttps)
        assertFalse(validHttps.wasConvertedFromDrive)
        assertEquals("https://cdn.example.com/builds/empire.apk", validHttps.url)

        val driveShare = ApkDistributionHelper.generateDirectMirrorUrl(
            "https://drive.google.com/file/d/1AbCdEfGhIjKlMnOpQrStUvWxYz/view?usp=sharing"
        )
        assertTrue(driveShare.isValid)
        assertTrue(driveShare.wasConvertedFromDrive)
        assertEquals(
            "https://drive.google.com/uc?export=download&id=1AbCdEfGhIjKlMnOpQrStUvWxYz",
            driveShare.url
        )

        val driveOpen = ApkDistributionHelper.generateDirectMirrorUrl(
            "https://drive.google.com/open?id=999_File-Id"
        )
        assertTrue(driveOpen.isValid)
        assertTrue(driveOpen.wasConvertedFromDrive)
        assertEquals("https://drive.google.com/uc?export=download&id=999_File-Id", driveOpen.url)
    }

    @Test
    fun `generateGitHubReleaseUrl handles latest alias, version tag, and apk suffix`() {
        val missingOwner = ApkDistributionHelper.generateGitHubReleaseUrl("", "repo", "v1.0", true, "app.apk")
        assertFalse(missingOwner.isValid)

        val latest = ApkDistributionHelper.generateGitHubReleaseUrl(
            owner = "ambition-studio",
            repo = "empireverse",
            tag = "v1.0",
            useLatestRelease = true,
            assetFileName = "empireverse-release"
        )
        assertTrue(latest.isValid)
        assertTrue(latest.isHttps)
        assertEquals(
            "https://github.com/ambition-studio/empireverse/releases/latest/download/empireverse-release.apk",
            latest.url
        )

        val missingTag = ApkDistributionHelper.generateGitHubReleaseUrl(
            owner = "ambition-studio",
            repo = "empireverse",
            tag = "",
            useLatestRelease = false,
            assetFileName = "app.apk"
        )
        assertFalse(missingTag.isValid)

        val tagged = ApkDistributionHelper.generateGitHubReleaseUrl(
            owner = "ambition-studio",
            repo = "empireverse",
            tag = "v2.4.0",
            useLatestRelease = false,
            assetFileName = "empireverse-v2.4.apk"
        )
        assertTrue(tagged.isValid)
        assertEquals(
            "https://github.com/ambition-studio/empireverse/releases/download/v2.4.0/empireverse-v2.4.apk",
            tagged.url
        )
    }

    @Test
    fun `generateWifiLanUrl validates host and port boundaries`() {
        val badPortLow = ApkDistributionHelper.generateWifiLanUrl("192.168.1.10", "0", "app-debug.apk")
        assertFalse(badPortLow.isValid)

        val badPortHigh = ApkDistributionHelper.generateWifiLanUrl("192.168.1.10", "70000", "app-debug.apk")
        assertFalse(badPortHigh.isValid)

        val badHost = ApkDistributionHelper.generateWifiLanUrl("", "8080", "app-debug.apk")
        assertFalse(badHost.isValid)

        val validLan = ApkDistributionHelper.generateWifiLanUrl("192.168.1.42", "8080", "app debug")
        assertTrue(validLan.isValid)
        assertFalse(validLan.isHttps)
        assertEquals("http://192.168.1.42:8080/app-debug.apk", validLan.url)
    }

    @Test
    fun `buildShareMessage includes direct url and wireless instructions`() {
        val url = "https://cdn.example.com/builds/empireverse.apk"
        val message = ApkDistributionHelper.buildShareMessage(url, "1.0")
        assertTrue(message.contains(url))
        assertTrue(message.contains("v1.0"))
        assertTrue(message.contains("No USB Needed"))
    }

    @Test
    fun `interpretHttpStatus detects GitHub 404 and valid 200 responses`() {
        val ok = ApkDistributionHelper.interpretHttpStatus(200, "github.com")
        assertTrue(ok.isReachable)
        assertEquals(200, ok.statusCode)

        val gh404 = ApkDistributionHelper.interpretHttpStatus(404, "github.com")
        assertFalse(gh404.isReachable)
        assertEquals(404, gh404.statusCode)
        assertTrue(gh404.message.contains("GitHub 404 Not Found"))

        val private403 = ApkDistributionHelper.interpretHttpStatus(403, "drive.google.com")
        assertFalse(private403.isReachable)
        assertEquals(403, private403.statusCode)
    }
}
