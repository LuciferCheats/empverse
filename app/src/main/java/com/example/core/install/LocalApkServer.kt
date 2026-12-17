package com.example.core.install

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedReader
import java.io.File
import java.io.FileInputStream
import java.io.InputStreamReader
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket

data class DeviceNetworkStatus(
    val wifiIp: String?,
    val isEmulatorSubnet: Boolean
)

/**
 * Serves the currently installed APK over local Wi-Fi HTTP and prepares a FileProvider URI
 * so users can install or share the app wirelessly without GitHub, USB cables, or storage permissions.
 */
class LocalApkServer(
    private val context: Context,
    private val apkDownloadName: String = "empireverse.apk"
) {
    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null
    private var scope: CoroutineScope? = null

    @Volatile
    var activePort: Int = 0
        private set

    @Volatile
    var activeUrl: String? = null
        private set

    val isRunning: Boolean
        get() = serverSocket?.isClosed == false && activeUrl != null

    fun start(): Result<String> {
        if (isRunning) {
            return Result.success(activeUrl!!)
        }
        val sourceFile = locateInstalledApkFile(context)
            ?: return Result.failure(IllegalStateException("Installed APK file could not be accessed on this device."))

        val network = detectDeviceWifiIp()
        val bindIp = network.wifiIp
            ?: return Result.failure(
                IllegalStateException(
                    if (network.isEmulatorSubnet) {
                        "Running inside an emulator network (10.0.2.x). Export the APK from AI Studio Settings instead."
                    } else {
                        "Connect to Wi-Fi or turn on a mobile hotspot to host the APK wirelessly."
                    }
                )
            )

        return try {
            val socket = try {
                ServerSocket(8765)
            } catch (_: Exception) {
                ServerSocket(0)
            }
            serverSocket = socket
            activePort = socket.localPort
            val url = "http://$bindIp:$activePort/$apkDownloadName"
            activeUrl = url

            val serverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
            scope = serverScope
            acceptJob = serverScope.launch {
                while (isActive && !socket.isClosed) {
                    val client = try {
                        socket.accept()
                    } catch (_: Exception) {
                        break
                    }
                    launch {
                        handleClient(client, sourceFile, apkDownloadName)
                    }
                }
            }
            Result.success(url)
        } catch (e: Exception) {
            stop()
            Result.failure(e)
        }
    }

    fun stop() {
        activeUrl = null
        activePort = 0
        acceptJob?.cancel()
        acceptJob = null
        try {
            serverSocket?.close()
        } catch (_: Exception) {
        }
        serverSocket = null
        scope?.cancel()
        scope = null
    }

    private fun handleClient(client: Socket, apkFile: File, fileName: String) {
        try {
            client.soTimeout = 15_000
            val reader = BufferedReader(InputStreamReader(client.getInputStream()))
            val requestLine = reader.readLine().orEmpty()
            while (true) {
                val header = reader.readLine() ?: break
                if (header.isEmpty()) break
            }
            val path = requestLine.split(" ").getOrNull(1).orEmpty()
            val output = client.getOutputStream()

            if (path.contains("favicon.ico")) {
                output.write("HTTP/1.1 404 Not Found\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".toByteArray())
                output.flush()
                return
            }

            val isHead = requestLine.startsWith("HEAD", ignoreCase = true)
            val length = apkFile.length()
            val headers = buildString {
                append("HTTP/1.1 200 OK\r\n")
                append("Content-Type: application/vnd.android.package-archive\r\n")
                append("Content-Disposition: attachment; filename=\"$fileName\"\r\n")
                append("Content-Length: $length\r\n")
                append("Connection: close\r\n\r\n")
            }
            output.write(headers.toByteArray(Charsets.UTF_8))

            if (!isHead) {
                BufferedInputStream(FileInputStream(apkFile)).use { input ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                    }
                }
            }
            output.flush()
        } catch (_: Exception) {
        } finally {
            try {
                client.close()
            } catch (_: Exception) {
            }
        }
    }

    companion object {
        fun locateInstalledApkFile(context: Context): File? {
            val sourcePath = context.applicationInfo?.sourceDir ?: return null
            val file = File(sourcePath)
            return if (file.exists() && file.canRead()) file else null
        }

        fun detectDeviceWifiIp(): DeviceNetworkStatus {
            var sawEmulatorSubnet = false
            return try {
                val interfaces = NetworkInterface.getNetworkInterfaces()
                    ?: return DeviceNetworkStatus(null, false)
                for (iface in interfaces) {
                    if (!iface.isUp || iface.isLoopback) continue
                    val addrs = iface.inetAddresses
                    while (addrs.hasMoreElements()) {
                        val addr = addrs.nextElement()
                        if (addr is Inet4Address && !addr.isLoopbackAddress) {
                            val host = addr.hostAddress ?: continue
                            if (host.startsWith("10.0.2.")) {
                                sawEmulatorSubnet = true
                                continue
                            }
                            if (addr.isSiteLocalAddress) {
                                return DeviceNetworkStatus(wifiIp = host, isEmulatorSubnet = false)
                            }
                        }
                    }
                }
                DeviceNetworkStatus(wifiIp = null, isEmulatorSubnet = sawEmulatorSubnet)
            } catch (_: Exception) {
                DeviceNetworkStatus(wifiIp = null, isEmulatorSubnet = sawEmulatorSubnet)
            }
        }

        suspend fun createShareApkIntent(context: Context, versionName: String): Result<Intent> =
            withContext(Dispatchers.IO) {
                val sourceApk = locateInstalledApkFile(context)
                    ?: return@withContext Result.failure(
                        IllegalStateException("APK binary is unavailable in this environment. Export from AI Studio Settings instead.")
                    )

                try {
                    val shareDir = File(context.cacheDir, "shared_apk").apply { mkdirs() }
                    val targetFile = File(shareDir, "empireverse-v$versionName.apk")
                    if (!targetFile.exists() || targetFile.length() != sourceApk.length()) {
                        sourceApk.copyTo(targetFile, overwrite = true)
                    }
                    val authority = "${context.packageName}.fileprovider"
                    val uri: Uri = FileProvider.getUriForFile(context, authority, targetFile)
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/vnd.android.package-archive"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_SUBJECT, "EmpireVerse v$versionName Installer (APK)")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    Result.success(Intent.createChooser(sendIntent, "Send EmpireVerse APK Without USB"))
                } catch (e: Exception) {
                    Result.failure(e)
                }
            }
    }
}
