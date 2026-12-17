package com.example.core.install

import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.URI
import java.net.URL
import java.util.Locale

enum class ApkSourceMode(val label: String, val subtitle: String) {
    THIS_DEVICE("This Device / Share", "Send or host the installed APK wirelessly — no GitHub needed"),
    DIRECT_URL("Direct URL", "Paste or convert any Google Drive / cloud APK link"),
    GITHUB_RELEASE("GitHub Release", "Point to your own GitHub repository release APK"),
    WIFI_LAN("PC Wi-Fi Server", "Install from a computer over local Wi-Fi")
}

class QrMatrix(
    val size: Int,
    private val modules: BooleanArray
) {
    fun isDark(row: Int, col: Int): Boolean {
        if (row !in 0 until size || col !in 0 until size) return false
        return modules[row * size + col]
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is QrMatrix) return false
        return size == other.size && modules.contentEquals(other.modules)
    }

    override fun hashCode(): Int {
        return 31 * size + modules.contentHashCode()
    }
}

data class ApkLinkResolution(
    val url: String,
    val isValid: Boolean,
    val validationMessage: String,
    val isHttps: Boolean = false,
    val wasConvertedFromDrive: Boolean = false
)

data class UrlReachabilityResult(
    val isReachable: Boolean,
    val statusCode: Int?,
    val message: String
)

object ApkDistributionHelper {

    private val slugRegex = Regex("^[A-Za-z0-9._-]+$")
    private val hostRegex = Regex("^[A-Za-z0-9.-]+$")
    private val driveFilePathRegex = Regex("""https?://drive\.google\.com/file/d/([A-Za-z0-9_-]+)""")
    private val driveOpenIdRegex = Regex("""https?://drive\.google\.com/(?:open|uc)\?.*id=([A-Za-z0-9_-]+)""")

    fun encodeQrMatrix(content: String): QrMatrix? {
        val payload = content.trim()
        if (payload.isEmpty()) return null
        return try {
            val hints = mapOf(
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.MARGIN to 1
            )
            val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, 0, 0, hints)
            val side = maxOf(matrix.width, matrix.height)
            val modules = BooleanArray(side * side)
            for (y in 0 until matrix.height) {
                for (x in 0 until matrix.width) {
                    modules[y * side + x] = matrix.get(x, y)
                }
            }
            QrMatrix(size = side, modules = modules)
        } catch (_: Exception) {
            null
        }
    }

    fun convertGoogleDriveShareToDirectDownload(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        val pathMatch = driveFilePathRegex.find(trimmed)
        val idMatch = pathMatch ?: driveOpenIdRegex.find(trimmed)
        val fileId = idMatch?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() } ?: return null
        return "https://drive.google.com/uc?export=download&id=$fileId"
    }

    fun generateDirectMirrorUrl(rawInput: String): ApkLinkResolution {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            return ApkLinkResolution(
                url = "",
                isValid = false,
                validationMessage = "Enter a direct APK download URL starting with https:// or http://"
            )
        }

        val driveConverted = convertGoogleDriveShareToDirectDownload(trimmed)
        val normalized = driveConverted ?: trimmed
        val uri = parseSafeHttpUri(normalized)
            ?: return ApkLinkResolution(
                url = normalized,
                isValid = false,
                validationMessage = "Invalid URL. Must include http:// or https:// and a valid host."
            )

        val isHttps = uri.scheme.equals("https", ignoreCase = true)
        val endsWithApk = (uri.path ?: "").lowercase(Locale.US).endsWith(".apk") || driveConverted != null
        val message = when {
            driveConverted != null -> "Converted Google Drive link to a direct APK download URL."
            isHttps && endsWithApk -> "Verified HTTPS direct APK download link ready to scan."
            isHttps -> "Valid HTTPS download link ready to scan."
            else -> "Valid HTTP link (for public mirrors, HTTPS is recommended)."
        }

        return ApkLinkResolution(
            url = uri.toASCIIString(),
            isValid = true,
            validationMessage = message,
            isHttps = isHttps,
            wasConvertedFromDrive = driveConverted != null
        )
    }

    fun generateGitHubReleaseUrl(
        owner: String,
        repo: String,
        tag: String,
        useLatestRelease: Boolean,
        assetFileName: String
    ): ApkLinkResolution {
        val cleanOwner = owner.trim()
        val cleanRepo = repo.trim()
        val cleanTag = tag.trim()
        val cleanAsset = normalizeApkFilename(assetFileName)

        if (!slugRegex.matches(cleanOwner)) {
            return ApkLinkResolution(
                url = "",
                isValid = false,
                validationMessage = "Enter a valid GitHub username or organization."
            )
        }
        if (!slugRegex.matches(cleanRepo)) {
            return ApkLinkResolution(
                url = "",
                isValid = false,
                validationMessage = "Enter a valid GitHub repository name."
            )
        }
        if (!useLatestRelease && cleanTag.isEmpty()) {
            return ApkLinkResolution(
                url = "",
                isValid = false,
                validationMessage = "Enter a release tag (for example: v1.0) or select Latest."
            )
        }

        val url = if (useLatestRelease) {
            "https://github.com/$cleanOwner/$cleanRepo/releases/latest/download/$cleanAsset"
        } else {
            "https://github.com/$cleanOwner/$cleanRepo/releases/download/$cleanTag/$cleanAsset"
        }
        val uri = parseSafeHttpUri(url)
            ?: return ApkLinkResolution(
                url = url,
                isValid = false,
                validationMessage = "Could not build a valid GitHub release URL."
            )

        return ApkLinkResolution(
            url = uri.toASCIIString(),
            isValid = true,
            validationMessage = "GitHub direct APK release URL generated.",
            isHttps = true
        )
    }

    fun generateWifiLanUrl(
        hostIp: String,
        portText: String,
        assetFileName: String
    ): ApkLinkResolution {
        val cleanHost = hostIp.trim()
        val port = portText.trim().toIntOrNull()
        val cleanAsset = normalizeApkFilename(assetFileName)

        if (cleanHost.isEmpty() || !hostRegex.matches(cleanHost)) {
            return ApkLinkResolution(
                url = "",
                isValid = false,
                validationMessage = "Enter your computer's local Wi-Fi IP (e.g. 192.168.1.10)."
            )
        }
        if (port == null || port !in 1..65535) {
            return ApkLinkResolution(
                url = "",
                isValid = false,
                validationMessage = "Port must be between 1 and 65535 (default: 8080)."
            )
        }

        val url = "http://$cleanHost:$port/$cleanAsset"
        val uri = parseSafeHttpUri(url)
            ?: return ApkLinkResolution(
                url = url,
                isValid = false,
                validationMessage = "Invalid local Wi-Fi server URL."
            )

        return ApkLinkResolution(
            url = uri.toASCIIString(),
            isValid = true,
            validationMessage = "Local Wi-Fi APK server link ready. Keep both devices on the same Wi-Fi.",
            isHttps = false
        )
    }

    fun normalizeApkFilename(rawName: String, fallback: String = "empireverse-v1.0.apk"): String {
        val cleaned = rawName.trim().replace(" ", "-")
        if (cleaned.isEmpty()) return fallback
        return if (cleaned.lowercase(Locale.US).endsWith(".apk")) cleaned else "$cleaned.apk"
    }

    fun detectSuggestedLanIp(): String {
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return "192.168.1.10"
            for (iface in interfaces) {
                if (!iface.isUp || iface.isLoopback) continue
                val addrs = iface.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                        val ip = addr.hostAddress ?: continue
                        val lastDot = ip.lastIndexOf('.')
                        if (lastDot > 0) {
                            return ip.substring(0, lastDot) + ".10"
                        }
                    }
                }
            }
            "192.168.1.10"
        } catch (_: Exception) {
            "192.168.1.10"
        }
    }

    fun buildShareMessage(apkUrl: String, versionName: String): String {
        return buildString {
            appendLine("Install EmpireVerse (v$versionName) on Android — No USB Needed:")
            appendLine(apkUrl)
            appendLine()
            appendLine("Steps:")
            appendLine("1. Open the link above in Chrome on your Android device.")
            appendLine("2. Tap the downloaded APK file.")
            appendLine("3. Enable 'Allow from this source' if prompted, then tap Install.")
        }.trim()
    }

    suspend fun probeApkUrl(rawUrl: String): UrlReachabilityResult = withContext(Dispatchers.IO) {
        val uri = parseSafeHttpUri(rawUrl.trim())
            ?: return@withContext UrlReachabilityResult(
                isReachable = false,
                statusCode = null,
                message = "Invalid URL format."
            )

        var conn: HttpURLConnection? = null
        try {
            conn = (URL(uri.toASCIIString()).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 5_000
                readTimeout = 5_000
                requestMethod = "HEAD"
            }
            val code = conn.responseCode
            interpretHttpStatus(code, uri.host ?: "")
        } catch (e: Exception) {
            UrlReachabilityResult(
                isReachable = false,
                statusCode = null,
                message = "Could not reach host (${e.javaClass.simpleName}). Check your internet or Wi-Fi connection."
            )
        } finally {
            conn?.disconnect()
        }
    }

    internal fun interpretHttpStatus(statusCode: Int, host: String): UrlReachabilityResult {
        val isGitHub = host.contains("github.com", ignoreCase = true)
        return when {
            statusCode in 200..299 -> UrlReachabilityResult(
                isReachable = true,
                statusCode = statusCode,
                message = "HTTP $statusCode OK — APK download link is live and ready to scan!"
            )
            statusCode == 404 && isGitHub -> UrlReachabilityResult(
                isReachable = false,
                statusCode = 404,
                message = "GitHub 404 Not Found: Either the repo is private, no Release exists yet, or the .apk filename does not match your Release asset."
            )
            statusCode == 404 -> UrlReachabilityResult(
                isReachable = false,
                statusCode = 404,
                message = "HTTP 404 Not Found: No APK file exists at this URL."
            )
            statusCode == 403 || statusCode == 401 -> UrlReachabilityResult(
                isReachable = false,
                statusCode = statusCode,
                message = "HTTP $statusCode Access Denied: Make sure the GitHub repo or Google Drive file is set to Public."
            )
            statusCode == 405 -> UrlReachabilityResult(
                isReachable = true,
                statusCode = statusCode,
                message = "Host responded (HTTP 405 on HEAD). Try opening the link in Chrome to verify download."
            )
            else -> UrlReachabilityResult(
                isReachable = false,
                statusCode = statusCode,
                message = "Server returned HTTP $statusCode. Verify the file URL before scanning."
            )
        }
    }

    private fun parseSafeHttpUri(raw: String): URI? {
        return try {
            val uri = URI(raw)
            val scheme = uri.scheme?.lowercase(Locale.US)
            val host = uri.host
            if ((scheme == "http" || scheme == "https") && !host.isNullOrBlank()) uri else null
        } catch (_: Exception) {
            null
        }
    }
}
