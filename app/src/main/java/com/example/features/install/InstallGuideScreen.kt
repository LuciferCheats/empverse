package com.example.features.install

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.SecurityUpdateGood
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.core.install.ApkDistributionHelper
import com.example.core.install.ApkLinkResolution
import com.example.core.install.ApkSourceMode
import com.example.core.install.LocalApkServer
import com.example.core.install.QrMatrix
import com.example.core.install.UrlReachabilityResult
import com.example.ui.components.AmbientBackdrop
import com.example.ui.components.EmpirePrimaryButton
import com.example.ui.components.GlassPanel
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.DividerSubtle
import com.example.ui.theme.EmpireTheme
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MetallicGold
import com.example.ui.theme.MetallicGoldBright
import com.example.ui.theme.MidnightBlack
import com.example.ui.theme.PlatinumWhite
import com.example.ui.theme.ProfitEmerald
import kotlinx.coroutines.launch

@Composable
fun InstallGuideScreen(
    onBack: () -> Unit,
    onActionFeedback: () -> Unit = {}
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    val appVersion = remember {
        try {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            info.versionName ?: BuildConfig.VERSION_NAME
        } catch (_: Exception) {
            BuildConfig.VERSION_NAME
        }
    }

    val localApkServer = remember(appVersion) {
        LocalApkServer(context, "empireverse-v$appVersion.apk")
    }
    DisposableEffect(localApkServer) {
        onDispose { localApkServer.stop() }
    }

    var selectedMode by remember { mutableStateOf(ApkSourceMode.THIS_DEVICE) }
    var deviceServerUrl by remember { mutableStateOf<String?>(null) }
    var deviceServerError by remember { mutableStateOf<String?>(null) }

    // Never pre-fill a fictional GitHub URL that causes 404 Not Found.
    var directUrlInput by remember { mutableStateOf("") }
    var githubOwner by remember { mutableStateOf("") }
    var githubRepo by remember { mutableStateOf("") }
    var githubTag by remember { mutableStateOf("v$appVersion") }
    var githubUseLatest by remember { mutableStateOf(true) }
    var githubAsset by remember { mutableStateOf("empireverse-v$appVersion.apk") }

    var lanIp by remember { mutableStateOf(ApkDistributionHelper.detectSuggestedLanIp()) }
    var lanPort by remember { mutableStateOf("8080") }
    var lanFilename by remember { mutableStateOf("app-debug.apk") }

    var actionFeedback by remember { mutableStateOf<String?>(null) }
    var linkCheckResult by remember { mutableStateOf<UrlReachabilityResult?>(null) }
    var isCheckingLink by remember { mutableStateOf(false) }
    var showTroubleshoot by remember { mutableStateOf(false) }

    val resolution = remember(
        selectedMode,
        deviceServerUrl,
        deviceServerError,
        directUrlInput,
        githubOwner,
        githubRepo,
        githubTag,
        githubUseLatest,
        githubAsset,
        lanIp,
        lanPort,
        lanFilename
    ) {
        when (selectedMode) {
            ApkSourceMode.THIS_DEVICE -> {
                val active = deviceServerUrl
                when {
                    active != null -> ApkLinkResolution(
                        url = active,
                        isValid = true,
                        validationMessage = "On-device Wi-Fi server running! Scan the QR code from another phone on the same Wi-Fi.",
                        isHttps = false
                    )
                    deviceServerError != null -> ApkLinkResolution(
                        url = "",
                        isValid = false,
                        validationMessage = deviceServerError!!
                    )
                    else -> ApkLinkResolution(
                        url = "",
                        isValid = false,
                        validationMessage = "Tap 'Share Installed APK File' or 'Start Phone Wi-Fi QR Server' below."
                    )
                }
            }
            ApkSourceMode.DIRECT_URL -> ApkDistributionHelper.generateDirectMirrorUrl(directUrlInput)
            ApkSourceMode.GITHUB_RELEASE -> ApkDistributionHelper.generateGitHubReleaseUrl(
                owner = githubOwner,
                repo = githubRepo,
                tag = githubTag,
                useLatestRelease = githubUseLatest,
                assetFileName = githubAsset
            )
            ApkSourceMode.WIFI_LAN -> ApkDistributionHelper.generateWifiLanUrl(
                hostIp = lanIp,
                portText = lanPort,
                assetFileName = lanFilename
            )
        }
    }

    val qrMatrix = remember(resolution.url, resolution.isValid) {
        if (resolution.isValid) ApkDistributionHelper.encodeQrMatrix(resolution.url) else null
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = CyanHighlight,
        unfocusedBorderColor = EmpireTheme.colors.glassBorder,
        focusedTextColor = PlatinumWhite,
        unfocusedTextColor = PlatinumWhite,
        focusedLabelColor = CyanHighlight,
        unfocusedLabelColor = EmpireTheme.colors.mutedText,
        focusedPlaceholderColor = EmpireTheme.colors.mutedText.copy(alpha = 0.7f),
        unfocusedPlaceholderColor = EmpireTheme.colors.mutedText.copy(alpha = 0.7f)
    )

    Box(modifier = Modifier.fillMaxSize()) {
        AmbientBackdrop(primaryGlow = CyanHighlight, secondaryGlow = MetallicGold)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("install_guide_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = PlatinumWhite
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Install Without USB",
                        style = MaterialTheme.typography.titleLarge,
                        color = PlatinumWhite
                    )
                    Text(
                        text = "Wireless APK Share, Wi-Fi QR & Link Generator",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanHighlight
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Card 0: Quick AI Studio APK Notice
                GlassPanel(
                    accentColor = MetallicGoldBright.copy(alpha = 0.45f),
                    modifier = Modifier
                        .widthIn(max = 620.dp)
                        .fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MetallicGoldBright,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "How to get the APK file without USB",
                                style = MaterialTheme.typography.titleSmall,
                                color = MetallicGoldBright
                            )
                            Text(
                                text = "In AI Studio, open the Settings menu (top-right) and generate/download the APK file, OR share it directly from an already-installed phone below. No default GitHub URL is needed.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = EmpireTheme.colors.silverText
                            )
                        }
                    }
                }

                // Card 1: Mode Selector & Wireless Distribution
                GlassPanel(
                    accentColor = CyanHighlight.copy(alpha = 0.5f),
                    modifier = Modifier
                        .widthIn(max = 620.dp)
                        .fillMaxWidth()
                ) {
                    SectionHeader(
                        title = "APK Distribution & Link Generator",
                        subtitle = selectedMode.subtitle,
                        icon = Icons.Rounded.Link,
                        accent = CyanHighlight
                    )
                    Spacer(Modifier.height(12.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ApkSourceMode.entries.chunked(2).forEach { rowModes ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowModes.forEach { mode ->
                                    val selected = selectedMode == mode
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            onActionFeedback()
                                            selectedMode = mode
                                            actionFeedback = null
                                            linkCheckResult = null
                                        },
                                        label = {
                                            Text(
                                                text = mode.label,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = CyanHighlight.copy(alpha = 0.22f),
                                            selectedLabelColor = CyanHighlight,
                                            labelColor = EmpireTheme.colors.silverText
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("install_mode_${mode.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    when (selectedMode) {
                        ApkSourceMode.THIS_DEVICE -> {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                EmpirePrimaryButton(
                                    text = "Share Installed APK File",
                                    icon = Icons.Rounded.Share,
                                    onClick = {
                                        onActionFeedback()
                                        scope.launch {
                                            val result = LocalApkServer.createShareApkIntent(context, appVersion)
                                            result.onSuccess { chooserIntent ->
                                                try {
                                                    context.startActivity(chooserIntent)
                                                    actionFeedback = "Opened share sheet with EmpireVerse APK file."
                                                } catch (_: Exception) {
                                                    actionFeedback = "No sharing app found on this device."
                                                }
                                            }.onFailure { err ->
                                                actionFeedback = err.message ?: "Unable to export APK file here."
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("install_share_apk_file_button")
                                )

                                OutlinedButton(
                                    onClick = {
                                        onActionFeedback()
                                        if (deviceServerUrl != null) {
                                            localApkServer.stop()
                                            deviceServerUrl = null
                                            deviceServerError = null
                                            actionFeedback = "On-device Wi-Fi server stopped."
                                        } else {
                                            localApkServer.start()
                                                .onSuccess { url ->
                                                    deviceServerUrl = url
                                                    deviceServerError = null
                                                    actionFeedback = "Hosting APK on local Wi-Fi. Scan QR on another phone!"
                                                }
                                                .onFailure { err ->
                                                    deviceServerUrl = null
                                                    deviceServerError = err.message ?: "Unable to start local Wi-Fi server."
                                                    actionFeedback = deviceServerError
                                                }
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (deviceServerUrl != null) ProfitEmerald else CyanHighlight.copy(alpha = 0.65f)
                                    ),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = if (deviceServerUrl != null) ProfitEmerald else CyanHighlight
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 50.dp)
                                        .testTag("install_toggle_device_server_button")
                                ) {
                                    Icon(
                                        imageVector = if (deviceServerUrl != null) Icons.Rounded.Wifi else Icons.Rounded.PhoneAndroid,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (deviceServerUrl != null) "Stop Phone Wi-Fi QR Server" else "Start Phone Wi-Fi QR Server",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        ApkSourceMode.DIRECT_URL -> {
                            OutlinedTextField(
                                value = directUrlInput,
                                onValueChange = {
                                    directUrlInput = it
                                    actionFeedback = null
                                    linkCheckResult = null
                                },
                                label = { Text("Direct APK or Google Drive Share URL") },
                                placeholder = { Text("https://drive.google.com/file/d/.../view") },
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("install_direct_url_input")
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Google Drive links auto-convert to direct download",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmpireTheme.colors.mutedText,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = {
                                        onActionFeedback()
                                        directUrlInput = ""
                                        linkCheckResult = null
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Clear", color = EmpireTheme.colors.mutedText)
                                }
                            }
                        }

                        ApkSourceMode.GITHUB_RELEASE -> {
                            Surface(
                                color = Color(0xFF0A1324),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Important: GitHub returns 404 Not Found unless you push this project to your own public GitHub repo and upload the .apk file under GitHub Releases.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MetallicGoldBright,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = githubOwner,
                                    onValueChange = {
                                        githubOwner = it
                                        linkCheckResult = null
                                    },
                                    label = { Text("Your GitHub Username") },
                                    placeholder = { Text("e.g. sujalthakkar") },
                                    singleLine = true,
                                    colors = fieldColors,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("install_github_owner_input")
                                )
                                OutlinedTextField(
                                    value = githubRepo,
                                    onValueChange = {
                                        githubRepo = it
                                        linkCheckResult = null
                                    },
                                    label = { Text("Your Repository") },
                                    placeholder = { Text("e.g. empireverse") },
                                    singleLine = true,
                                    colors = fieldColors,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("install_github_repo_input")
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Use Latest Release Alias",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = PlatinumWhite
                                )
                                Switch(
                                    checked = githubUseLatest,
                                    onCheckedChange = {
                                        githubUseLatest = it
                                        linkCheckResult = null
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = MidnightBlack,
                                        checkedTrackColor = CyanHighlight
                                    ),
                                    modifier = Modifier.testTag("install_github_latest_switch")
                                )
                            }
                            if (!githubUseLatest) {
                                Spacer(Modifier.height(6.dp))
                                OutlinedTextField(
                                    value = githubTag,
                                    onValueChange = {
                                        githubTag = it
                                        linkCheckResult = null
                                    },
                                    label = { Text("Release Tag (e.g. v$appVersion)") },
                                    singleLine = true,
                                    colors = fieldColors,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("install_github_tag_input")
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = githubAsset,
                                onValueChange = {
                                    githubAsset = it
                                    linkCheckResult = null
                                },
                                label = { Text("Exact Uploaded APK Filename") },
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("install_github_asset_input")
                            )
                        }

                        ApkSourceMode.WIFI_LAN -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = lanIp,
                                    onValueChange = { lanIp = it },
                                    label = { Text("Computer Wi-Fi IP") },
                                    singleLine = true,
                                    colors = fieldColors,
                                    modifier = Modifier
                                        .weight(1.4f)
                                        .testTag("install_lan_ip_input")
                                )
                                OutlinedTextField(
                                    value = lanPort,
                                    onValueChange = { lanPort = it },
                                    label = { Text("Port") },
                                    singleLine = true,
                                    colors = fieldColors,
                                    modifier = Modifier
                                        .weight(0.8f)
                                        .testTag("install_lan_port_input")
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = lanFilename,
                                onValueChange = { lanFilename = it },
                                label = { Text("APK Filename in Folder") },
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("install_lan_file_input")
                            )
                            Spacer(Modifier.height(10.dp))
                            val safePort = lanPort.trim().toIntOrNull()?.takeIf { it in 1..65535 } ?: 8080
                            val hostCmd = "python3 -m http.server $safePort"
                            Surface(
                                color = Color(0xFF070C17),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Terminal,
                                            contentDescription = null,
                                            tint = MetallicGoldBright,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                "Run on PC inside APK folder:",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = EmpireTheme.colors.mutedText
                                            )
                                            Text(
                                                text = hostCmd,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                                                color = MetallicGoldBright
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            onActionFeedback()
                                            clipboard.setText(AnnotatedString(hostCmd))
                                            actionFeedback = "PC server command copied to clipboard."
                                        },
                                        modifier = Modifier.testTag("install_copy_cmd_button")
                                    ) {
                                        Icon(
                                            Icons.Rounded.ContentCopy,
                                            contentDescription = "Copy server command",
                                            tint = CyanHighlight,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Live generated URL readout & validation badge
                    Surface(
                        color = Color(0xFF080E1B),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.dp,
                            if (resolution.isValid) ProfitEmerald.copy(alpha = 0.5f) else EmpireTheme.colors.glassBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (resolution.isValid) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = if (resolution.isValid) ProfitEmerald else MetallicGoldBright,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = resolution.validationMessage,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (resolution.isValid) ProfitEmerald else EmpireTheme.colors.silverText
                                )
                            }
                            if (resolution.url.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = resolution.url,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 12.sp
                                    ),
                                    color = PlatinumWhite,
                                    modifier = Modifier.testTag("install_resolved_url_text")
                                )
                            }
                        }
                    }

                    if (resolution.isValid) {
                        Spacer(Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            EmpirePrimaryButton(
                                text = "Copy Link",
                                icon = Icons.Rounded.ContentCopy,
                                enabled = resolution.isValid,
                                onClick = {
                                    onActionFeedback()
                                    clipboard.setText(AnnotatedString(resolution.url))
                                    actionFeedback = "Direct APK download link copied."
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("install_copy_link_button")
                            )
                            OutlinedButton(
                                onClick = {
                                    onActionFeedback()
                                    val shareBody = ApkDistributionHelper.buildShareMessage(resolution.url, appVersion)
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "EmpireVerse APK Download (v$appVersion)")
                                        putExtra(Intent.EXTRA_TEXT, shareBody)
                                    }
                                    try {
                                        context.startActivity(Intent.createChooser(sendIntent, "Share EmpireVerse APK Link"))
                                        actionFeedback = "Opened wireless share sheet."
                                    } catch (_: Exception) {
                                        clipboard.setText(AnnotatedString(shareBody))
                                        actionFeedback = "Install message copied to clipboard."
                                    }
                                },
                                enabled = resolution.isValid,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.65f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MetallicGoldBright),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("install_share_link_button")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Share", fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onActionFeedback()
                                    val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(resolution.url))
                                    try {
                                        context.startActivity(viewIntent)
                                        actionFeedback = "Opening APK download link in browser."
                                    } catch (_: Exception) {
                                        actionFeedback = "No browser found to open link; copy or scan the QR code."
                                    }
                                },
                                enabled = resolution.isValid,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, CyanHighlight.copy(alpha = 0.55f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = CyanHighlight),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("install_open_link_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Open Browser", fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }

                            if (selectedMode == ApkSourceMode.DIRECT_URL || selectedMode == ApkSourceMode.GITHUB_RELEASE) {
                                OutlinedButton(
                                    onClick = {
                                        onActionFeedback()
                                        if (!isCheckingLink) {
                                            isCheckingLink = true
                                            linkCheckResult = null
                                            scope.launch {
                                                linkCheckResult = ApkDistributionHelper.probeApkUrl(resolution.url)
                                                isCheckingLink = false
                                            }
                                        }
                                    },
                                    enabled = !isCheckingLink,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, ProfitEmerald.copy(alpha = 0.55f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ProfitEmerald),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("install_verify_link_button")
                                ) {
                                    if (isCheckingLink) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = ProfitEmerald
                                        )
                                    } else {
                                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Text("Check 200/404", fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }

                    if (linkCheckResult != null) {
                        val check = linkCheckResult!!
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            color = Color(0xFF070C17),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.dp,
                                if (check.isReachable) ProfitEmerald.copy(alpha = 0.6f) else EmpireTheme.colors.loss.copy(alpha = 0.7f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = check.message,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (check.isReachable) ProfitEmerald else EmpireTheme.colors.loss,
                                modifier = Modifier
                                    .padding(10.dp)
                                    .testTag("install_link_check_result")
                            )
                        }
                    }

                    if (actionFeedback != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = actionFeedback ?: "",
                            style = MaterialTheme.typography.labelMedium,
                            color = MetallicGoldBright,
                            modifier = Modifier.testTag("install_action_feedback")
                        )
                    }
                }

                // Card 2: Live Scannable QR Code
                GlassPanel(
                    accentColor = MetallicGoldBright.copy(alpha = 0.65f),
                    modifier = Modifier
                        .widthIn(max = 620.dp)
                        .fillMaxWidth()
                        .testTag("install_qr_panel")
                ) {
                    SectionHeader(
                        title = "Scannable Install QR Code",
                        subtitle = "Point another Android phone's camera or Google Lens to download",
                        icon = Icons.Rounded.QrCode2,
                        accent = MetallicGoldBright
                    )
                    Spacer(Modifier.height(16.dp))

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (qrMatrix != null) {
                            Surface(
                                color = Color.White,
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(2.dp, MetallicGoldBright),
                                shadowElevation = 8.dp,
                                modifier = Modifier.size(216.dp)
                            ) {
                                QrCodeCanvas(
                                    matrix = qrMatrix,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(12.dp)
                                        .testTag("install_qr_canvas")
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "EmpireVerse v$appVersion • ${BuildConfig.APPLICATION_ID}",
                                style = MaterialTheme.typography.labelMedium,
                                color = CyanHighlight,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "No USB cable or developer mode required on the receiving phone.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = EmpireTheme.colors.silverText,
                                textAlign = TextAlign.Center
                            )
                        } else {
                            Surface(
                                color = Color(0xFF0A1222),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, CyanHighlight.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        Icons.Rounded.QrCode2,
                                        contentDescription = null,
                                        tint = EmpireTheme.colors.mutedText,
                                        modifier = Modifier.size(44.dp)
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = "Start the Phone Wi-Fi QR Server or enter your real APK / Google Drive / GitHub Release URL above to generate a live QR code.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = EmpireTheme.colors.silverText,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.testTag("install_qr_invalid_notice")
                                    )
                                }
                            }
                        }
                    }
                }

                // Card 3: Step-by-Step Wireless Installation Guide
                GlassPanel(
                    accentColor = ProfitEmerald.copy(alpha = 0.45f),
                    modifier = Modifier
                        .widthIn(max = 620.dp)
                        .fillMaxWidth()
                ) {
                    SectionHeader(
                        title = "Step-by-Step No-USB Setup",
                        subtitle = "Install on any Android 7.0+ phone wirelessly",
                        icon = Icons.Rounded.SecurityUpdateGood,
                        accent = ProfitEmerald
                    )
                    Spacer(Modifier.height(14.dp))

                    InstallGuideStep(
                        stepNumber = 1,
                        title = "Get or Host the APK",
                        description = "Download the APK from AI Studio's Settings menu (or upload it to Google Drive / your own GitHub Release), OR tap 'Share Installed APK File' on a phone that already has EmpireVerse installed.",
                        icon = Icons.Rounded.CloudDownload,
                        accent = CyanHighlight
                    )
                    Spacer(Modifier.height(10.dp))
                    InstallGuideStep(
                        stepNumber = 2,
                        title = "Scan the QR Code or Open Link",
                        description = "Point your phone's Camera app at the live QR code above, or use Quick Share / Google Drive / WhatsApp to open the .apk on your phone.",
                        icon = Icons.Rounded.QrCodeScanner,
                        accent = MetallicGoldBright
                    )
                    Spacer(Modifier.height(10.dp))
                    InstallGuideStep(
                        stepNumber = 3,
                        title = "Allow Unknown Apps Once",
                        description = "Tap the downloaded .apk file. If Android warns about unknown apps, tap Settings and enable 'Allow from this source' for Chrome or Files.",
                        icon = Icons.Rounded.SecurityUpdateGood,
                        accent = ProfitEmerald
                    )
                    Spacer(Modifier.height(10.dp))
                    InstallGuideStep(
                        stepNumber = 4,
                        title = "Confirm Install & Play",
                        description = "Tap Install and launch EmpireVerse from your home screen. Zero USB cable or USB debugging needed.",
                        icon = Icons.Rounded.CheckCircle,
                        accent = CyanHighlight
                    )
                }

                // Card 4: Quick Troubleshooting Accordion
                GlassPanel(
                    modifier = Modifier
                        .widthIn(max = 620.dp)
                        .fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                onActionFeedback()
                                showTroubleshoot = !showTroubleshoot
                            }
                            .padding(vertical = 4.dp)
                            .testTag("install_troubleshoot_toggle"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Wifi, contentDescription = null, tint = MetallicGoldBright, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Text("Wireless Install & 404 Troubleshooting", style = MaterialTheme.typography.titleMedium, color = PlatinumWhite)
                        }
                        Icon(
                            imageVector = if (showTroubleshoot) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = "Toggle troubleshooting tips",
                            tint = CyanHighlight
                        )
                    }

                    AnimatedVisibility(visible = showTroubleshoot) {
                        Column(
                            modifier = Modifier.padding(top = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HorizontalDivider(color = DividerSubtle)
                            TroubleshootTip(
                                title = "GitHub shows 404 Not Found?",
                                detail = "A GitHub Release URL only works after you push the code to your own public GitHub repository, create a Release tag, and attach the compiled .apk file to it. Otherwise use This Device / Share or Google Drive."
                            )
                            TroubleshootTip(
                                title = "Google Drive shows a webpage instead of downloading?",
                                detail = "Paste the Drive share URL into Direct URL mode—EmpireVerse automatically converts it to a direct uc?export=download link."
                            )
                            TroubleshootTip(
                                title = "Wi-Fi QR server says emulator network or won't connect?",
                                detail = "Emulators use a virtual 10.0.2.x subnet that phones cannot reach over Wi-Fi. Download the APK from AI Studio Settings instead, or run the Phone Wi-Fi QR Server on a physical phone."
                            )
                            TroubleshootTip(
                                title = "Android says 'App not installed as package conflicts'?",
                                detail = "Uninstall any older build signed with a different keystore before installing the newly downloaded APK."
                            )
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun QrCodeCanvas(
    matrix: QrMatrix,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val count = matrix.size
        if (count <= 0) return@Canvas
        val cellSize = size.minDimension / count.toFloat()
        val moduleDrawSize = Size(cellSize + 0.5f, cellSize + 0.5f)
        val darkColor = Color(0xFF070D1A)

        drawRect(Color.White)
        for (row in 0 until count) {
            val top = row * cellSize
            for (col in 0 until count) {
                if (matrix.isDark(row, col)) {
                    drawRect(
                        color = darkColor,
                        topLeft = Offset(col * cellSize, top),
                        size = moduleDrawSize
                    )
                }
            }
        }
    }
}

@Composable
private fun InstallGuideStep(
    stepNumber: Int,
    title: String,
    description: String,
    icon: ImageVector,
    accent: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(DeepNavy.copy(alpha = 0.6f))
            .border(1.dp, accent.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.16f))
                .border(1.dp, accent.copy(alpha = 0.5f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "STEP $stepNumber • $title",
                style = MaterialTheme.typography.titleMedium,
                color = PlatinumWhite
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = EmpireTheme.colors.silverText
            )
        }
    }
}

@Composable
private fun TroubleshootTip(
    title: String,
    detail: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = CyanHighlight)
        Text(detail, style = MaterialTheme.typography.bodyMedium, color = EmpireTheme.colors.silverText)
    }
}
