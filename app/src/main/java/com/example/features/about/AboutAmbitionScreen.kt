package com.example.features.about

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.ui.components.AmbientBackdrop
import com.example.ui.components.GlassPanel
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.DividerSubtle
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmpireTheme
import com.example.ui.theme.MetallicGold
import com.example.ui.theme.MetallicGoldBright
import com.example.ui.theme.MidnightBlack
import com.example.ui.theme.PlatinumWhite
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AboutAmbitionScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val appVersion = remember {
        try {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            info.versionName ?: BuildConfig.VERSION_NAME
        } catch (_: Exception) {
            BuildConfig.VERSION_NAME
        }
    }

    val logoAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.90f) }
    LaunchedEffect(Unit) {
        logoAlpha.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
        logoScale.animateTo(1f, tween(750, easing = FastOutSlowInEasing))
    }

    val infinite = rememberInfiniteTransition(label = "aboutGlow")
    val glowShift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(6000, easing = LinearEasing), RepeatMode.Reverse),
        label = "glowShift"
    )

    val particleSeeds = remember {
        listOf(
            Offset(0.18f, 0.14f), Offset(0.82f, 0.18f), Offset(0.12f, 0.52f),
            Offset(0.88f, 0.62f), Offset(0.25f, 0.84f), Offset(0.75f, 0.88f)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightBlack)
    ) {
        // Subtle animated blue & gold gradient aura + drifting particles
        Canvas(modifier = Modifier.fillMaxSize()) {
            val auraCenter = Offset(size.width * (0.35f + glowShift * 0.3f), size.height * 0.22f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(ElectricBlue.copy(alpha = 0.24f), CyanHighlight.copy(alpha = 0.08f), Color.Transparent),
                    center = auraCenter,
                    radius = size.width * 0.85f
                ),
                center = auraCenter,
                radius = size.width * 0.85f
            )
            particleSeeds.forEachIndexed { idx, pt ->
                val drift = sin(glowShift * Math.PI * 2 + idx).toFloat() * 8.dp.toPx()
                drawCircle(
                    color = if (idx % 2 == 0) MetallicGold.copy(alpha = 0.35f) else CyanHighlight.copy(alpha = 0.30f),
                    radius = 2.2.dp.toPx(),
                    center = Offset(size.width * pt.x, size.height * pt.y + drift)
                )
            }
        }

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
                    modifier = Modifier.testTag("about_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = PlatinumWhite
                    )
                }
                Text(
                    text = "About AMBITION",
                    style = MaterialTheme.typography.titleLarge,
                    color = PlatinumWhite
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Exact uploaded AMBITION logo preserved cleanly against dark midnight surface
                Box(
                    modifier = Modifier
                        .scale(logoScale.value)
                        .alpha(logoAlpha.value)
                        .widthIn(max = 240.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xFF07090D))
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ambition_logo),
                        contentDescription = "AMBITION Official Logo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(164.dp)
                    )
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.developer_name),
                    style = MaterialTheme.typography.displayMedium.copy(letterSpacing = 5.sp),
                    color = PlatinumWhite
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.developer_tagline),
                    style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic),
                    color = CyanHighlight,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(22.dp))

                // Ultra-Highlighted Animated Founder Tribute Spotlight for Mr. Sujal Thakkar
                FounderSpotlightCard(
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .testTag("founder_spotlight_card")
                )

                Spacer(Modifier.height(18.dp))

                GlassPanel(
                    accentColor = MetallicGold.copy(alpha = 0.45f),
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.brand_title),
                            style = MaterialTheme.typography.displayMedium.copy(letterSpacing = 3.5.sp),
                            color = PlatinumWhite
                        )
                        Text(
                            text = stringResource(R.string.brand_subtitle),
                            style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 2.sp),
                            color = MetallicGold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.brand_tagline),
                            style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                            color = EmpireTheme.colors.silverText
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider(color = DividerSubtle)
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.about_official_copy),
                        style = MaterialTheme.typography.bodyLarge,
                        color = EmpireTheme.colors.silverText
                    )
                }

                Spacer(Modifier.height(16.dp))

                GlassPanel(
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                ) {
                    Text(
                        text = "Credits & Release Information",
                        style = MaterialTheme.typography.titleMedium,
                        color = MetallicGold
                    )
                    Spacer(Modifier.height(12.dp))
                    CreditRow("Founder of AMBITION", stringResource(R.string.founder_name), highlighted = true)
                    CreditRow("Created & Developed by", "AMBITION")
                    CreditRow("Game Title", "EMPIREVERSE")
                    CreditRow("Genre", "Business Tycoon & Empire Simulator")
                    CreditRow("Platform", "Android")
                    CreditRow("Version", appVersion)
                    CreditRow("Copyright", stringResource(R.string.about_copyright))
                }

                Spacer(Modifier.height(28.dp))
            }
        }
    }
}

@Composable
fun FounderSpotlightCard(
    modifier: Modifier = Modifier
) {
    val enterScale = remember { Animatable(0.92f) }
    val enterAlpha = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        enterAlpha.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
        enterScale.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
    }

    val infinite = rememberInfiniteTransition(label = "founderSpotlight")
    val sweepAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "sweepAngle"
    )
    val shimmerProgress by infinite.animateFloat(
        initialValue = -0.4f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "shimmerProgress"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )

    val animatedNameBrush = Brush.linearGradient(
        colors = listOf(
            MetallicGold,
            MetallicGoldBright,
            PlatinumWhite,
            CyanHighlight,
            MetallicGoldBright,
            MetallicGold
        ),
        start = Offset(shimmerProgress * 600f - 240f, 0f),
        end = Offset(shimmerProgress * 600f + 220f, 120f)
    )

    val shape = RoundedCornerShape(24.dp)

    Box(
        modifier = modifier
            .scale(enterScale.value)
            .alpha(enterAlpha.value)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF141E36),
                        Color(0xFF0A101E),
                        Color(0xFF13192D)
                    )
                )
            )
    ) {
        // Animated rotating golden-cyan border aura, radial glow, light sweep, and orbiting starlight
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f

            // Pulsing golden/cyan core aura behind founder name
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        MetallicGold.copy(alpha = 0.24f * (pulse / 1.07f)),
                        ElectricBlue.copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = w * 0.58f * pulse
                ),
                center = Offset(cx, cy),
                radius = w * 0.58f * pulse
            )

            // Diagonal metallic light sheen sweep across the card
            val sweepX = w * shimmerProgress
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        MetallicGoldBright.copy(alpha = 0.12f),
                        CyanHighlight.copy(alpha = 0.09f),
                        Color.Transparent
                    ),
                    start = Offset(sweepX - w * 0.25f, 0f),
                    end = Offset(sweepX + w * 0.25f, h)
                )
            )

            // Orbiting starlight sparkles around the card
            for (i in 0 until 6) {
                val angleRad = Math.toRadians((sweepAngle + i * 60f).toDouble())
                val px = cx + (w * 0.42f * cos(angleRad)).toFloat()
                val py = cy + (h * 0.36f * sin(angleRad)).toFloat()
                val starColor = if (i % 2 == 0) MetallicGoldBright else CyanHighlight
                drawCircle(
                    color = starColor.copy(alpha = 0.65f),
                    radius = if (i % 2 == 0) 2.5.dp.toPx() else 2.dp.toPx(),
                    center = Offset(px, py)
                )
            }

            // Rotating sweep gradient border highlight
            val corner = 24.dp.toPx()
            rotate(degrees = sweepAngle, pivot = Offset(cx, cy)) {
                drawRoundRect(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            MetallicGold.copy(alpha = 0.25f),
                            MetallicGoldBright,
                            PlatinumWhite,
                            CyanHighlight,
                            MetallicGold.copy(alpha = 0.25f)
                        ),
                        center = Offset(cx, cy)
                    ),
                    cornerRadius = CornerRadius(corner, corner),
                    style = Stroke(width = 2.6.dp.toPx())
                )
            }
        }

        // Crisp inner bevel border + elevated tribute content
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.2.dp, MetallicGold.copy(alpha = 0.55f), shape)
                .padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Animated Crown / Prestige Crest
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = CyanHighlight,
                    modifier = Modifier
                        .size(18.dp)
                        .scale(pulse)
                )
                Surface(
                    color = MetallicGold.copy(alpha = 0.16f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, MetallicGoldBright.copy(alpha = 0.75f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WorkspacePremium,
                            contentDescription = null,
                            tint = MetallicGoldBright,
                            modifier = Modifier
                                .size(18.dp)
                                .scale(pulse)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.founder_title),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 2.2.sp
                            ),
                            color = MetallicGoldBright
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = CyanHighlight,
                    modifier = Modifier
                        .size(18.dp)
                        .scale(pulse)
                )
            }

            Spacer(Modifier.height(14.dp))

            // Animated shimmering gradient headline for Mr. Sujal Thakkar
            Text(
                text = stringResource(R.string.founder_name),
                style = MaterialTheme.typography.displayMedium.copy(
                    brush = animatedNameBrush,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.6.sp
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.scale(0.98f + (pulse - 0.94f) * 0.25f)
            )

            Spacer(Modifier.height(8.dp))

            // Glowing animated accent divider
            Box(
                modifier = Modifier
                    .width(180.dp)
                    .height(2.5.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                MetallicGoldBright,
                                CyanHighlight,
                                MetallicGoldBright,
                                Color.Transparent
                            )
                        )
                    )
            )

            Spacer(Modifier.height(10.dp))

            Text(
                text = stringResource(R.string.founder_tribute),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontStyle = FontStyle.Italic
                ),
                color = PlatinumWhite.copy(alpha = 0.92f),
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(5) { idx ->
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = if (idx == 2) CyanHighlight else MetallicGoldBright,
                        modifier = Modifier
                            .size(if (idx == 2) 17.dp else 13.dp)
                            .scale(if (idx == 2) pulse else 1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun CreditRow(label: String, value: String, highlighted: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (highlighted) {
                    Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(MetallicGold.copy(alpha = 0.16f), CyanHighlight.copy(alpha = 0.08f))
                            )
                        )
                        .border(1.dp, MetallicGold.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                } else {
                    Modifier.padding(vertical = 6.dp)
                }
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = if (highlighted) MetallicGoldBright else EmpireTheme.colors.mutedText
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (highlighted) FontWeight.ExtraBold else FontWeight.SemiBold
            ),
            color = if (highlighted) MetallicGoldBright else PlatinumWhite,
            textAlign = TextAlign.End
        )
    }
}

@Composable
fun LegalPolicyScreen(
    isPrivacyPolicy: Boolean,
    onBack: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        AmbientBackdrop()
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
                    modifier = Modifier.testTag("legal_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = PlatinumWhite
                    )
                }
                Text(
                    text = if (isPrivacyPolicy) "Privacy Policy" else "Terms & Conditions",
                    style = MaterialTheme.typography.titleLarge,
                    color = PlatinumWhite
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                GlassPanel(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 620.dp),
                    accentColor = CyanHighlight
                ) {
                    SectionHeader(
                        title = if (isPrivacyPolicy) "Data & Cloud Privacy" else "Simulation Terms",
                        subtitle = "AMBITION Studio • EmpireVerse",
                        icon = if (isPrivacyPolicy) Icons.Rounded.PrivacyTip else Icons.Rounded.Gavel,
                        accent = if (isPrivacyPolicy) CyanHighlight else MetallicGoldBright
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = if (isPrivacyPolicy) {
                            "EMPIREVERSE respects your privacy. Guest empires are stored locally on your device using encrypted application storage. When you voluntarily sign in with Google, your empire progress, businesses, employees, and financial ledger are synced securely to your authenticated Firebase Cloud account so you can restore your empire across devices. You may delete your cloud account data at any time from Settings."
                        } else {
                            "EMPIREVERSE is a fictional business simulation and strategy game created by AMBITION (Founded by Mr. Sujal Thakkar). All in-game currencies (Tycoon Cash and Gold), properties, corporate valuations, investments, and loans are virtual game mechanics with no real-world monetary value. Automated offline progression is bounded to a maximum of 8 hours per session."
                        },
                        style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 24.sp),
                        color = EmpireTheme.colors.silverText
                    )
                }
            }
        }
    }
}
