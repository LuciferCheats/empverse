package com.example.features.intro

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.core.graphics.DubaiCity3DView
import com.example.core.graphics.GlobalEarth3DView
import com.example.core.models.GraphicsQuality
import com.example.data.firebase.onGoogleSignInClicked
import com.example.ui.components.EmpirePrimaryButton
import com.example.ui.components.GlassPanel
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmpireTheme
import com.example.ui.theme.MetallicGold
import com.example.ui.theme.MetallicGoldBright
import com.example.ui.theme.MidnightBlack
import com.example.ui.theme.PlatinumWhite
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

@Composable
fun BrandSplashScreen(
    onFinished: () -> Unit
) {
    val scale = remember { Animatable(0.84f) }
    val alpha = remember { Animatable(0f) }
    val infinite = rememberInfiniteTransition(label = "splashOrbit")
    val orbitAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "orbit"
    )

    LaunchedEffect(Unit) {
        alpha.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
        scale.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
        delay(1250)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF0E1D3A), MidnightBlack),
                    radius = 950f
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(340.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            drawCircle(
                brush = Brush.sweepGradient(
                    listOf(Color.Transparent, CyanHighlight.copy(alpha = 0.7f), MetallicGold.copy(alpha = 0.75f), Color.Transparent)
                ),
                radius = size.minDimension * 0.44f,
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )
            drawCircle(
                brush = Brush.sweepGradient(
                    listOf(MetallicGold.copy(alpha = 0.4f), Color.Transparent, ElectricBlue.copy(alpha = 0.45f), Color.Transparent)
                ),
                radius = size.minDimension * 0.35f,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
            val rad = Math.toRadians(orbitAngle.toDouble())
            val px = center.x + (size.minDimension * 0.44f * kotlin.math.cos(rad)).toFloat()
            val py = center.y + (size.minDimension * 0.44f * kotlin.math.sin(rad)).toFloat()
            drawCircle(color = CyanHighlight, radius = 4.5.dp.toPx(), center = Offset(px, py))

            val innerRad = Math.toRadians((-orbitAngle * 1.35f).toDouble())
            val ix = center.x + (size.minDimension * 0.35f * kotlin.math.cos(innerRad)).toFloat()
            val iy = center.y + (size.minDimension * 0.35f * kotlin.math.sin(innerRad)).toFloat()
            drawCircle(color = MetallicGoldBright, radius = 3.dp.toPx(), center = Offset(ix, iy))
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .scale(scale.value)
                .alpha(alpha.value)
                .padding(horizontal = 32.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(114.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .border(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(listOf(MetallicGoldBright, CyanHighlight, MetallicGold)),
                        shape = RoundedCornerShape(26.dp)
                    )
            ) {
                Image(
                    painter = painterResource(id = R.drawable.empireverse_icon_fg_1797528390399),
                    contentDescription = stringResource(R.string.brand_title),
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(Modifier.height(22.dp))
            Text(
                text = stringResource(R.string.brand_title),
                style = MaterialTheme.typography.displayLarge.copy(letterSpacing = 5.sp),
                color = PlatinumWhite
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.brand_subtitle),
                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 2.6.sp),
                color = MetallicGold
            )
            Spacer(Modifier.height(26.dp))
            Text(
                text = "PRESENTED BY AMBITION",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.4.sp),
                color = EmpireTheme.colors.mutedText
            )
            Spacer(Modifier.height(10.dp))
            val shimmerPhase = (orbitAngle % 180f) / 180f
            Surface(
                color = MetallicGold.copy(alpha = 0.14f),
                shape = CircleShape,
                border = BorderStroke(
                    1.2.dp,
                    Brush.horizontalGradient(
                        listOf(
                            MetallicGold.copy(alpha = 0.45f),
                            CyanHighlight.copy(alpha = 0.5f + shimmerPhase * 0.4f),
                            MetallicGoldBright
                        )
                    )
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WorkspacePremium,
                        contentDescription = null,
                        tint = MetallicGoldBright,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "FOUNDED BY ${stringResource(R.string.founder_name).uppercase()}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.6.sp
                        ),
                        color = MetallicGoldBright
                    )
                }
            }
        }
    }
}

@Composable
fun CinematicLoadingScreen(
    isEngineReady: Boolean,
    onLoaded: () -> Unit
) {
    var progress by remember { mutableFloatStateOf(0.08f) }
    val messages = remember {
        listOf(
            "Preparing Your Empire...",
            "Connecting Global Markets...",
            "Analyzing Business Opportunities...",
            "Building Your Future...",
            "Preparing Your Headquarters..."
        )
    }

    LaunchedEffect(isEngineReady) {
        val steps = 20
        for (i in 1..steps) {
            delay(85)
            val target = (i / steps.toFloat()).coerceAtMost(if (isEngineReady) 1f else 0.90f)
            progress = target
        }
        while (!isEngineReady) {
            delay(80)
        }
        progress = 1f
        delay(240)
        onLoaded()
    }

    val msgIndex = ((progress * messages.size).toInt()).coerceIn(0, messages.lastIndex)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightBlack)
    ) {
        GlobalEarth3DView(
            unlockedCityIds = setOf("dubai"),
            activeCityId = "dubai",
            autoRotate = true,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle atmospheric vignette
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MidnightBlack.copy(alpha = 0.72f),
                            Color.Transparent,
                            MidnightBlack.copy(alpha = 0.88f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.brand_title),
                    style = MaterialTheme.typography.displayMedium.copy(letterSpacing = 4.sp),
                    color = PlatinumWhite
                )
                Text(
                    text = stringResource(R.string.brand_tagline),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MetallicGold
                )
            }

            GlassPanel(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = messages[msgIndex],
                        style = MaterialTheme.typography.titleMedium,
                        color = PlatinumWhite
                    )
                    Text(
                        text = "${(progress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = CyanHighlight
                    )
                }
                Spacer(Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(CircleShape),
                    color = CyanHighlight,
                    trackColor = Color(0xFF1A2844),
                    strokeCap = StrokeCap.Round
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "AMBITION ENGINE • REAL-TIME 3D & GLOBAL ECONOMY",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmpireTheme.colors.mutedText
                )
            }
        }
    }
}

@Composable
fun AccountSetupScreen(
    isSignedIn: Boolean,
    userEmail: String?,
    onContinueAsGuest: () -> Unit,
    onGoogleSignInSuccess: () -> Unit,
    onOpenLegal: (isPrivacy: Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var isSigningIn by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightBlack)
    ) {
        Image(
            painter = painterResource(id = R.drawable.empireverse_cover),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.28f)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MidnightBlack.copy(alpha = 0.65f),
                            Color(0xE6060910),
                            MidnightBlack
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(1.5.dp, MetallicGoldBright.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.empireverse_icon_fg_1797528390399),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.brand_title),
                style = MaterialTheme.typography.displayLarge,
                color = PlatinumWhite
            )
            Text(
                text = stringResource(R.string.brand_subtitle),
                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 2.2.sp),
                color = MetallicGoldBright
            )
            Spacer(Modifier.height(26.dp))

            GlassPanel(
                accentColor = CyanHighlight.copy(alpha = 0.55f),
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
            ) {
                Text(
                    text = "Executive Access",
                    style = MaterialTheme.typography.headlineMedium,
                    color = PlatinumWhite
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (isSignedIn) {
                        "Signed in as ${userEmail ?: "Google Executive"}. Cloud Save is active."
                    } else {
                        "Sync your global empire across devices with Google Sign-In, or start immediately as a Guest."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = EmpireTheme.colors.silverText
                )
                Spacer(Modifier.height(18.dp))

                if (isSignedIn) {
                    EmpirePrimaryButton(
                        text = "Enter EmpireVerse",
                        icon = Icons.Rounded.RocketLaunch,
                        goldStyle = true,
                        onClick = onGoogleSignInSuccess,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("enter_empire_button")
                    )
                } else {
                    Button(
                        onClick = {
                            errorMessage = null
                            isSigningIn = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isSigningIn = false
                                    onGoogleSignInSuccess()
                                },
                                onAuthError = { msg ->
                                    isSigningIn = false
                                    errorMessage = msg
                                },
                                scope = scope,
                                onAuthCancelled = { isSigningIn = false }
                            )
                        },
                        enabled = !isSigningIn,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricBlue,
                            contentColor = PlatinumWhite
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("google_signin_button")
                    ) {
                        if (isSigningIn) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = PlatinumWhite,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Rounded.AccountCircle, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Sign in with Google", fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    OutlinedButton(
                        onClick = onContinueAsGuest,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MetallicGold),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("continue_guest_button")
                    ) {
                        Icon(Icons.Rounded.Business, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Play as Guest (Offline Save)", fontWeight = FontWeight.SemiBold)
                    }
                }

                if (errorMessage != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = errorMessage ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = EmpireTheme.colors.loss
                    )
                }

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    TextButton(
                        onClick = { onOpenLegal(true) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("account_privacy_button")
                    ) {
                        Text("Privacy Policy", color = CyanHighlight)
                    }
                    TextButton(
                        onClick = { onOpenLegal(false) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("account_terms_button")
                    ) {
                        Text("Terms & Conditions", color = CyanHighlight)
                    }
                }
            }
        }
    }
}

@Composable
fun IntroCinematicScreen(
    initialCeoName: String,
    initialCompanyName: String,
    onFinishIntro: (ceoName: String, companyName: String) -> Unit
) {
    var ceoName by remember { mutableStateOf(initialCeoName) }
    var companyName by remember { mutableStateOf(initialCompanyName) }
    var beatIndex by remember { mutableIntStateOf(0) }
    val cardAlpha = remember { Animatable(0f) }
    val cardOffsetY = remember { Animatable(28f) }

    val skylineBeats = remember {
        listOf(
            "DUBAI MARINA • 2026" to "Your waterfront desk overlooks a trillion-dollar skyline.",
            "GLOBAL EXPANSION • 6 CITIES" to "Scale from one storefront to a six-nation conglomerate.",
            "BUILD AN EMPIRE • OWN THE WORLD" to "Architect your corporate tower and conquer the markets."
        )
    }

    LaunchedEffect(Unit) {
        cardAlpha.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
        cardOffsetY.animateTo(0f, tween(520, easing = FastOutSlowInEasing))
    }

    LaunchedEffect(Unit) {
        while (isActive) {
            delay(3400L)
            beatIndex = (beatIndex + 1) % skylineBeats.size
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightBlack)
    ) {
        DubaiCity3DView(
            hqLevel = 3,
            businesses = emptyList(),
            selectedPlotId = null,
            timeOfDay = 0.80f,
            graphicsQuality = GraphicsQuality.HIGH,
            cameraSensitivity = 1f,
            cinematicOrbit = true,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MidnightBlack.copy(alpha = 0.60f),
                            Color(0x55060910),
                            MidnightBlack.copy(alpha = 0.94f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color(0x8810192D),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CyanHighlight.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Public, contentDescription = null, tint = CyanHighlight, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("DUBAI • CHAPTER I", style = MaterialTheme.typography.labelSmall, color = PlatinumWhite)
                        }
                    }
                    TextButton(
                        onClick = { onFinishIntro(ceoName, companyName) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("skip_intro_button")
                    ) {
                        Text("Skip Intro", color = MetallicGold)
                    }
                }

                AnimatedContent(
                    targetState = skylineBeats[beatIndex],
                    transitionSpec = {
                        (fadeIn(tween(380)) + slideInVertically(tween(380)) { it / 3 }) togetherWith
                            fadeOut(tween(240))
                    },
                    label = "introSkylineBeat"
                ) { (tag, caption) ->
                    Column(modifier = Modifier.padding(top = 4.dp)) {
                        Text(
                            text = tag,
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.8.sp),
                            color = MetallicGoldBright
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = caption,
                            style = MaterialTheme.typography.titleMedium,
                            color = PlatinumWhite.copy(alpha = 0.92f)
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            GlassPanel(
                accentColor = MetallicGold.copy(alpha = 0.55f),
                modifier = Modifier
                    .widthIn(max = 500.dp)
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = cardAlpha.value
                        translationY = cardOffsetY.value
                    }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.5.dp)
                            .height(54.dp)
                            .clip(CircleShape)
                            .background(Brush.verticalGradient(listOf(MetallicGoldBright, CyanHighlight)))
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "\"${stringResource(R.string.intro_narrative)}\"",
                        style = MaterialTheme.typography.titleLarge.copy(lineHeight = 26.sp),
                        color = PlatinumWhite,
                        textAlign = TextAlign.Start
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Starting Capital: $25,000 • Office: Marina Co-Work Suite 4B",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MetallicGoldBright
                )
                Spacer(Modifier.height(16.dp))

                OutlinedTextField(
                    value = ceoName,
                    onValueChange = { ceoName = it.take(40) },
                    label = { Text("Your Executive Name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanHighlight,
                        unfocusedBorderColor = EmpireTheme.colors.glassBorder,
                        focusedTextColor = PlatinumWhite,
                        unfocusedTextColor = PlatinumWhite
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = companyName,
                    onValueChange = { companyName = it.take(50) },
                    label = { Text("Company / Conglomerate Name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MetallicGold,
                        unfocusedBorderColor = EmpireTheme.colors.glassBorder,
                        focusedTextColor = PlatinumWhite,
                        unfocusedTextColor = PlatinumWhite
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(16.dp))
                EmpirePrimaryButton(
                    text = "Launch Your Empire",
                    icon = Icons.Rounded.RocketLaunch,
                    goldStyle = true,
                    onClick = { onFinishIntro(ceoName, companyName) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("launch_empire_button")
                )
            }
        }
    }
}
