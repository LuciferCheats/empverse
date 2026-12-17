package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.audio.AudioSceneContext
import com.example.core.audio.MusicTrack
import com.example.core.audio.SoundEffect
import com.example.core.models.EmpireGameState
import com.example.core.models.GameSettings
import com.example.core.models.OfflineEarningsSummary
import com.example.data.firebase.attemptAutoSignIn
import com.example.data.firebase.authStateFlow
import com.example.data.firebase.signOutFromCloud
import com.example.features.about.AboutAmbitionScreen
import com.example.features.about.LegalPolicyScreen
import com.example.features.business.BusinessesScreen
import com.example.features.empire.DubaiCityExplorerScreen
import com.example.features.empire.EmpireHqAndStaffScreen
import com.example.features.empire.HomeDashboardScreen
import com.example.features.finance.FinanceAndWorldScreen
import com.example.features.install.InstallGuideScreen
import com.example.features.intro.AccountSetupScreen
import com.example.features.intro.BrandSplashScreen
import com.example.features.intro.CinematicLoadingScreen
import com.example.features.intro.IntroCinematicScreen
import com.example.features.menu.MainMenuScreen
import com.example.features.profile.AchievementsScreen
import com.example.features.profile.LeaderboardsScreen
import com.example.features.profile.ProfileScreen
import com.example.features.profile.SettingsScreen
import com.example.game.EmpireViewModel
import com.example.game.UiBannerNotice
import com.example.ui.components.EmpireCinematicOverlay
import com.example.ui.components.EmpirePrimaryButton
import com.example.ui.components.GlassPanel
import com.example.ui.components.MetricPill
import com.example.ui.components.formatCurrency
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmpireTheme
import com.example.ui.theme.EmpireVerseTheme
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MetallicGold
import com.example.ui.theme.MetallicGoldBright
import com.example.ui.theme.MidnightBlack
import com.example.ui.theme.PlatinumWhite
import com.example.ui.theme.ProfitEmerald
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class AppScreenRoute {
    SPLASH,
    LOADING,
    ACCOUNT,
    INTRO,
    MAIN_MENU,
    GAME_HUB,
    SETTINGS,
    ABOUT,
    ACHIEVEMENTS,
    LEADERBOARDS,
    INSTALL_GUIDE,
    PRIVACY,
    TERMS
}

enum class HubTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Home", Icons.Rounded.Home, Icons.Outlined.Home),
    EMPIRE("Empire", Icons.Rounded.Apartment, Icons.Outlined.Apartment),
    BUSINESSES("Business", Icons.Rounded.Storefront, Icons.Outlined.Storefront),
    CITY("City", Icons.Rounded.LocationCity, Icons.Outlined.LocationCity),
    FINANCE("Finance", Icons.Rounded.AccountBalance, Icons.Outlined.AccountBalance),
    PROFILE("Profile", Icons.Rounded.Person, Icons.Outlined.Person)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EmpireVerseTheme {
                EmpireVerseRoot()
            }
        }
    }
}

@Composable
fun EmpireVerseRoot() {
    val context = LocalContext.current
    val app = context.applicationContext as EmpireVerseApplication
    val currentUser by Firebase.auth.authStateFlow().collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)
    val credentialManager = remember { CredentialManager.create(context) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {},
            onUnauthenticated = {},
            scope = scope
        )
    }

    val uid = currentUser?.uid
    val sessionKey = uid ?: "guest"

    key(sessionKey) {
        val viewModel: EmpireViewModel = viewModel(
            key = sessionKey,
            factory = viewModelFactory {
                initializer {
                    val application = checkNotNull(this[APPLICATION_KEY]) as EmpireVerseApplication
                    EmpireViewModel(
                        saveDao = application.database.empireSaveDao(),
                        settingsStore = application.settingsStore,
                        soundEngine = application.soundEngine,
                        cloudRepo = application.cloudRepository,
                        currentUserId = uid
                    )
                }
            }
        )

        EmpireAppContent(
            viewModel = viewModel,
            userEmail = currentUser?.email,
            isSignedIn = currentUser != null,
            onDeleteCloudAccount = {
                if (uid != null) {
                    scope.launch {
                        app.cloudRepository.deleteAccountData(uid)
                        signOutFromCloud(credentialManager, scope)
                    }
                }
            }
        )
    }
}

@Composable
internal fun EmpireAppContent(
    viewModel: EmpireViewModel,
    userEmail: String?,
    isSignedIn: Boolean,
    onDeleteCloudAccount: () -> Unit,
    initialRoute: AppScreenRoute = AppScreenRoute.SPLASH
) {
    val context = LocalContext.current
    val app = context.applicationContext as EmpireVerseApplication

    val gameState by viewModel.gameState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val bannerNotice by viewModel.bannerNotice.collectAsStateWithLifecycle()
    val cinematicQueue by viewModel.cinematicQueue.collectAsStateWithLifecycle()
    val cloudStatus by viewModel.cloudSyncStatus.collectAsStateWithLifecycle()
    val isLoaded by viewModel.isLoaded.collectAsStateWithLifecycle()

    var currentRoute by remember { mutableStateOf(initialRoute) }
    val routeBackStack = remember { mutableStateListOf<AppScreenRoute>() }
    var selectedTab by remember { mutableStateOf(HubTab.HOME) }
    var selectedBusinessId by remember { mutableStateOf<String?>(null) }
    var financeInitialSubTab by remember { mutableIntStateOf(0) }
    var financeNavNonce by remember { mutableIntStateOf(0) }
    var guestModeChosen by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current

    fun navigateTo(route: AppScreenRoute) {
        if (route == currentRoute) return
        routeBackStack.add(currentRoute)
        currentRoute = route
        viewModel.playSound(
            if (route == AppScreenRoute.INTRO) SoundEffect.CINEMATIC_INTRO_WHOOSH
            else SoundEffect.SCREEN_TRANSITION
        )
    }

    fun navigateRoot(route: AppScreenRoute) {
        routeBackStack.clear()
        currentRoute = route
        viewModel.playSound(
            if (route == AppScreenRoute.INTRO) SoundEffect.CINEMATIC_INTRO_WHOOSH
            else SoundEffect.SCREEN_TRANSITION
        )
    }

    fun popBackStack(fallback: AppScreenRoute = AppScreenRoute.MAIN_MENU) {
        viewModel.playSound(SoundEffect.SCREEN_TRANSITION)
        currentRoute = if (routeBackStack.isNotEmpty()) {
            routeBackStack.removeAt(routeBackStack.lastIndex)
        } else {
            fallback
        }
    }

    // Lifecycle-aware audio & simulation pause/resume so backgrounded sessions save battery and accrue offline time
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    app.soundEngine.onHostResume()
                    viewModel.setHostActive(true)
                }
                Lifecycle.Event.ON_PAUSE -> {
                    app.soundEngine.onHostPause()
                    viewModel.setHostActive(false)
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.setHostActive(false)
            app.soundEngine.stopMusic()
        }
    }

    // Smooth multi-bus audio transitions (music track + city ambience + business ambience weights)
    LaunchedEffect(
        currentRoute,
        selectedTab,
        gameState.activeCityId,
        gameState.timeOfDay,
        gameState.businesses.size
    ) {
        val track = when (currentRoute) {
            AppScreenRoute.MAIN_MENU, AppScreenRoute.ACCOUNT, AppScreenRoute.INTRO -> MusicTrack.MAIN_MENU
            AppScreenRoute.ACHIEVEMENTS -> MusicTrack.CELEBRATION
            AppScreenRoute.GAME_HUB -> when (selectedTab) {
                HubTab.CITY -> MusicTrack.CITY_EXPLORATION
                HubTab.EMPIRE -> MusicTrack.HEADQUARTERS
                HubTab.BUSINESSES, HubTab.FINANCE -> MusicTrack.BUSINESS_MANAGEMENT
                else -> MusicTrack.MAIN_MENU
            }
            else -> MusicTrack.MAIN_MENU
        }
        val cityWeight = when (currentRoute) {
            AppScreenRoute.SPLASH, AppScreenRoute.LOADING -> 0f
            AppScreenRoute.INTRO -> 0.80f
            AppScreenRoute.GAME_HUB -> when (selectedTab) {
                HubTab.CITY -> 1.0f
                HubTab.HOME -> 0.42f
                HubTab.EMPIRE -> 0.30f
                HubTab.BUSINESSES, HubTab.FINANCE -> 0.22f
                HubTab.PROFILE -> 0.18f
            }
            AppScreenRoute.MAIN_MENU -> 0.32f
            else -> 0.14f
        }
        val businessWeight = when (currentRoute) {
            AppScreenRoute.SPLASH, AppScreenRoute.LOADING, AppScreenRoute.ACCOUNT, AppScreenRoute.INTRO -> 0f
            AppScreenRoute.GAME_HUB -> when (selectedTab) {
                HubTab.BUSINESSES, HubTab.FINANCE -> 1.0f
                HubTab.EMPIRE -> 0.72f
                HubTab.HOME -> 0.48f
                HubTab.CITY -> 0.22f
                HubTab.PROFILE -> 0.20f
            }
            else -> 0.12f
        }
        app.soundEngine.updateSceneContext(
            AudioSceneContext(
                musicTrack = track,
                cityAmbienceWeight = cityWeight,
                businessAmbienceWeight = businessWeight,
                activeCityId = gameState.activeCityId,
                timeOfDay = gameState.timeOfDay,
                businessCount = gameState.businesses.size
            )
        )
    }

    // Play cinematic audio cue whenever a new fullscreen scene starts
    val activeCinematic = cinematicQueue.firstOrNull()
    LaunchedEffect(activeCinematic?.id, currentRoute) {
        if (activeCinematic != null && (currentRoute == AppScreenRoute.GAME_HUB || currentRoute == AppScreenRoute.MAIN_MENU)) {
            val sfx = when (activeCinematic) {
                is com.example.ui.components.CinematicEvent.BusinessOpening -> SoundEffect.CINEMATIC_BUSINESS_OPEN
                is com.example.ui.components.CinematicEvent.HqTransformation -> SoundEffect.CINEMATIC_HQ_TRANSFORM
                is com.example.ui.components.CinematicEvent.AchievementUnlocked -> SoundEffect.CINEMATIC_ACHIEVEMENT_BOOM
            }
            viewModel.playSound(sfx)
        }
    }

    // Auto-dismiss transient toast banner
    LaunchedEffect(bannerNotice) {
        if (bannerNotice != null) {
            delay(3600)
            viewModel.dismissBanner()
        }
    }

    // Hardware Back navigation for secondary screens & overlays
    val isSecondaryRoute = currentRoute in setOf(
        AppScreenRoute.SETTINGS,
        AppScreenRoute.ABOUT,
        AppScreenRoute.ACHIEVEMENTS,
        AppScreenRoute.LEADERBOARDS,
        AppScreenRoute.INSTALL_GUIDE,
        AppScreenRoute.PRIVACY,
        AppScreenRoute.TERMS,
        AppScreenRoute.GAME_HUB
    )
    BackHandler(enabled = isSecondaryRoute) {
        when (currentRoute) {
            AppScreenRoute.GAME_HUB -> {
                if (selectedBusinessId != null) {
                    selectedBusinessId = null
                } else if (selectedTab != HubTab.HOME) {
                    selectedTab = HubTab.HOME
                    viewModel.playSound(SoundEffect.TAB_SWITCH)
                } else {
                    navigateRoot(AppScreenRoute.MAIN_MENU)
                }
            }
            else -> popBackStack()
        }
    }

    val isCinematicVisible = activeCinematic != null &&
        (currentRoute == AppScreenRoute.GAME_HUB || currentRoute == AppScreenRoute.MAIN_MENU)
    BackHandler(enabled = isCinematicVisible) {
        viewModel.playSound(SoundEffect.CINEMATIC_DISMISS)
        viewModel.dismissCinematic()
    }

    Box(modifier = Modifier.fillMaxSize().background(MidnightBlack)) {
        AnimatedContent(
            targetState = currentRoute,
            transitionSpec = {
                val isDetailForward = targetState in setOf(
                    AppScreenRoute.SETTINGS,
                    AppScreenRoute.ABOUT,
                    AppScreenRoute.ACHIEVEMENTS,
                    AppScreenRoute.LEADERBOARDS,
                    AppScreenRoute.INSTALL_GUIDE,
                    AppScreenRoute.PRIVACY,
                    AppScreenRoute.TERMS
                )
                val isDetailBack = initialState in setOf(
                    AppScreenRoute.SETTINGS,
                    AppScreenRoute.ABOUT,
                    AppScreenRoute.ACHIEVEMENTS,
                    AppScreenRoute.LEADERBOARDS,
                    AppScreenRoute.INSTALL_GUIDE,
                    AppScreenRoute.PRIVACY,
                    AppScreenRoute.TERMS
                ) && !isDetailForward

                when {
                    isDetailForward -> (
                        slideInHorizontally(tween(300, easing = FastOutSlowInEasing)) { it / 4 } +
                            fadeIn(tween(260))
                        ) togetherWith (
                        slideOutHorizontally(tween(240, easing = FastOutSlowInEasing)) { -it / 8 } +
                            fadeOut(tween(180))
                        )
                    isDetailBack -> (
                        slideInHorizontally(tween(300, easing = FastOutSlowInEasing)) { -it / 5 } +
                            fadeIn(tween(260))
                        ) togetherWith (
                        slideOutHorizontally(tween(240, easing = FastOutSlowInEasing)) { it / 4 } +
                            fadeOut(tween(180))
                        )
                    else -> (
                        fadeIn(tween(320, easing = FastOutSlowInEasing)) +
                            scaleIn(initialScale = 0.94f, animationSpec = tween(320, easing = FastOutSlowInEasing))
                        ) togetherWith (
                        fadeOut(tween(200)) +
                            scaleOut(targetScale = 1.03f, animationSpec = tween(200))
                        )
                }
            },
            label = "routeTransition"
        ) { route ->
            when (route) {
                AppScreenRoute.SPLASH -> BrandSplashScreen(
                    onFinished = { currentRoute = AppScreenRoute.LOADING }
                )

                AppScreenRoute.LOADING -> CinematicLoadingScreen(
                    isEngineReady = isLoaded,
                    onLoaded = {
                        val dest = when {
                            isSignedIn || guestModeChosen || settings.onboardingCompleted -> {
                                if (settings.onboardingCompleted) AppScreenRoute.MAIN_MENU else AppScreenRoute.INTRO
                            }
                            else -> AppScreenRoute.ACCOUNT
                        }
                        routeBackStack.clear()
                        currentRoute = dest
                    }
                )

                AppScreenRoute.ACCOUNT -> AccountSetupScreen(
                    isSignedIn = isSignedIn,
                    userEmail = userEmail,
                    onContinueAsGuest = {
                        guestModeChosen = true
                        val dest = if (settings.onboardingCompleted) AppScreenRoute.MAIN_MENU else AppScreenRoute.INTRO
                        navigateRoot(dest)
                    },
                    onGoogleSignInSuccess = {
                        val dest = if (settings.onboardingCompleted) AppScreenRoute.MAIN_MENU else AppScreenRoute.INTRO
                        navigateRoot(dest)
                    },
                    onOpenLegal = { isPrivacy ->
                        navigateTo(if (isPrivacy) AppScreenRoute.PRIVACY else AppScreenRoute.TERMS)
                    }
                )

                AppScreenRoute.INTRO -> IntroCinematicScreen(
                    initialCeoName = gameState.ceoName,
                    initialCompanyName = gameState.companyName,
                    onFinishIntro = { ceo, comp ->
                        viewModel.updateCompanyIdentity(ceo, comp)
                        viewModel.completeTutorial()
                        selectedTab = HubTab.HOME
                        navigateRoot(AppScreenRoute.GAME_HUB)
                    }
                )

                AppScreenRoute.MAIN_MENU -> MainMenuScreen(
                    gameState = gameState,
                    settings = settings,
                    onContinueEmpire = {
                        selectedTab = HubTab.HOME
                        navigateTo(AppScreenRoute.GAME_HUB)
                    },
                    onNewGameConfirmed = {
                        viewModel.resetEmpire()
                        selectedTab = HubTab.HOME
                        selectedBusinessId = null
                        navigateTo(AppScreenRoute.GAME_HUB)
                    },
                    onOpenMyEmpire = {
                        selectedTab = HubTab.EMPIRE
                        navigateTo(AppScreenRoute.GAME_HUB)
                    },
                    onOpenGlobalMap = {
                        selectedTab = HubTab.FINANCE
                        financeInitialSubTab = 4
                        financeNavNonce++
                        navigateTo(AppScreenRoute.GAME_HUB)
                    },
                    onOpenAchievements = { navigateTo(AppScreenRoute.ACHIEVEMENTS) },
                    onOpenLeaderboards = { navigateTo(AppScreenRoute.LEADERBOARDS) },
                    onOpenSettings = { navigateTo(AppScreenRoute.SETTINGS) },
                    onOpenAbout = { navigateTo(AppScreenRoute.ABOUT) },
                    onOpenInstallGuide = { navigateTo(AppScreenRoute.INSTALL_GUIDE) }
                )

                AppScreenRoute.GAME_HUB -> GameHubScaffold(
                    gameState = gameState,
                    settings = settings,
                    selectedTab = selectedTab,
                    onSelectTab = {
                        if (selectedTab != it) {
                            viewModel.playSound(SoundEffect.TAB_SWITCH)
                        } else {
                            viewModel.playUiTap()
                        }
                        selectedTab = it
                        if (it != HubTab.BUSINESSES) selectedBusinessId = null
                    },
                    onBackToMenu = { navigateRoot(AppScreenRoute.MAIN_MENU) },
                    selectedBusinessId = selectedBusinessId,
                    onSelectBusinessId = { selectedBusinessId = it },
                    financeInitialSubTab = financeInitialSubTab,
                    financeNavNonce = financeNavNonce,
                    onOpenGlobalMap = {
                        financeInitialSubTab = 4
                        financeNavNonce++
                        selectedTab = HubTab.FINANCE
                        viewModel.playSound(SoundEffect.TAB_SWITCH)
                    },
                    userEmail = userEmail,
                    cloudSyncStatus = cloudStatus,
                    viewModel = viewModel,
                    onOpenSettings = { navigateTo(AppScreenRoute.SETTINGS) },
                    onOpenAbout = { navigateTo(AppScreenRoute.ABOUT) },
                    onOpenAchievements = { navigateTo(AppScreenRoute.ACHIEVEMENTS) },
                    onOpenLeaderboards = { navigateTo(AppScreenRoute.LEADERBOARDS) },
                    onOpenInstallGuide = { navigateTo(AppScreenRoute.INSTALL_GUIDE) }
                )

                AppScreenRoute.ABOUT -> AboutAmbitionScreen(
                    onBack = { popBackStack() }
                )

                AppScreenRoute.SETTINGS -> SettingsScreen(
                    settings = settings,
                    userEmail = userEmail,
                    cloudSyncStatus = cloudStatus,
                    onUpdateSettings = viewModel::updateSettings,
                    onSetQuality = viewModel::setGraphicsQuality,
                    onTestAudio = viewModel::playSound,
                    onResetGame = viewModel::resetEmpire,
                    onDeleteCloudAccount = {
                        onDeleteCloudAccount()
                        navigateRoot(AppScreenRoute.ACCOUNT)
                    },
                    onOpenAbout = { navigateTo(AppScreenRoute.ABOUT) },
                    onOpenLegal = { isPrivacy ->
                        navigateTo(if (isPrivacy) AppScreenRoute.PRIVACY else AppScreenRoute.TERMS)
                    },
                    onBack = { popBackStack() },
                    onOpenInstallGuide = { navigateTo(AppScreenRoute.INSTALL_GUIDE) }
                )

                AppScreenRoute.ACHIEVEMENTS -> AchievementsScreen(
                    gameState = gameState,
                    onBack = { popBackStack() }
                )

                AppScreenRoute.LEADERBOARDS -> LeaderboardsScreen(
                    gameState = gameState,
                    onBack = { popBackStack() }
                )

                AppScreenRoute.INSTALL_GUIDE -> InstallGuideScreen(
                    onBack = { popBackStack() },
                    onActionFeedback = viewModel::playUiTap
                )

                AppScreenRoute.PRIVACY -> LegalPolicyScreen(
                    isPrivacyPolicy = true,
                    onBack = { popBackStack(fallback = AppScreenRoute.ACCOUNT) }
                )

                AppScreenRoute.TERMS -> LegalPolicyScreen(
                    isPrivacyPolicy = false,
                    onBack = { popBackStack(fallback = AppScreenRoute.ACCOUNT) }
                )
            }
        }

        // Top Floating Notification Toast
        AnimatedVisibility(
            visible = bannerNotice != null && currentRoute != AppScreenRoute.SPLASH,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            bannerNotice?.let { notice ->
                NoticeBannerCard(notice = notice, onDismiss = viewModel::dismissBanner)
            }
        }

        // Welcome Back CEO Offline Earnings Modal
        gameState.pendingOfflineSummary?.let { summary ->
            if (currentRoute == AppScreenRoute.GAME_HUB || currentRoute == AppScreenRoute.MAIN_MENU) {
                OfflineEarningsDialog(
                    summary = summary,
                    onCollect = viewModel::collectOfflineEarnings
                )
            }
        }

        // Fullscreen Business Opening, HQ Transformation & Achievement Cinematics
        if (currentRoute == AppScreenRoute.GAME_HUB || currentRoute == AppScreenRoute.MAIN_MENU) {
            EmpireCinematicOverlay(
                event = cinematicQueue.firstOrNull(),
                hasQueuedMore = cinematicQueue.size > 1,
                onDismiss = {
                    viewModel.playSound(SoundEffect.CINEMATIC_DISMISS)
                    viewModel.dismissCinematic()
                },
                onSkipAll = {
                    viewModel.playSound(SoundEffect.CINEMATIC_DISMISS)
                    viewModel.clearCinematics()
                }
            )
        }
    }
}

@Composable
private fun GameHubScaffold(
    gameState: EmpireGameState,
    settings: GameSettings,
    selectedTab: HubTab,
    onSelectTab: (HubTab) -> Unit,
    onBackToMenu: () -> Unit,
    selectedBusinessId: String?,
    onSelectBusinessId: (String?) -> Unit,
    financeInitialSubTab: Int,
    financeNavNonce: Int,
    onOpenGlobalMap: () -> Unit,
    userEmail: String?,
    cloudSyncStatus: String,
    viewModel: EmpireViewModel,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenLeaderboards: () -> Unit,
    onOpenInstallGuide: () -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 600.dp

        Scaffold(
            containerColor = MidnightBlack,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                EmpireTopHudBar(
                    gameState = gameState,
                    onMenuClick = onBackToMenu
                )
            },
            bottomBar = {
                if (!isWide) {
                    Column(
                        modifier = Modifier.drawBehind {
                            drawLine(
                                brush = Brush.horizontalGradient(
                                    listOf(Color.Transparent, CyanHighlight.copy(alpha = 0.45f), MetallicGold.copy(alpha = 0.35f), Color.Transparent)
                                ),
                                start = Offset(0f, 0f),
                                end = Offset(size.width, 0f),
                                strokeWidth = 1.2.dp.toPx()
                            )
                        }
                    ) {
                        NavigationBar(
                            containerColor = Color(0xF5091120),
                            contentColor = PlatinumWhite,
                            tonalElevation = 0.dp
                        ) {
                            HubTab.entries.forEach { tab ->
                                val selected = selectedTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { onSelectTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                letterSpacing = 0.2.sp
                                            ),
                                            maxLines = 1
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MidnightBlack,
                                        selectedTextColor = CyanHighlight,
                                        indicatorColor = CyanHighlight,
                                        unselectedIconColor = EmpireTheme.colors.mutedText,
                                        unselectedTextColor = EmpireTheme.colors.mutedText
                                    ),
                                    modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isWide) {
                    NavigationRail(
                        containerColor = Color(0xF5091120),
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        HubTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { onSelectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MidnightBlack,
                                    selectedTextColor = CyanHighlight,
                                    indicatorColor = CyanHighlight,
                                    unselectedIconColor = EmpireTheme.colors.mutedText,
                                    unselectedTextColor = EmpireTheme.colors.mutedText
                                ),
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    AnimatedContent(
                        targetState = selectedTab,
                        transitionSpec = {
                            val forward = targetState.ordinal >= initialState.ordinal
                            (
                                slideInHorizontally(tween(250, easing = FastOutSlowInEasing)) { width ->
                                    if (forward) width / 5 else -width / 5
                                } + fadeIn(tween(240))
                                ) togetherWith (
                                slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { width ->
                                    if (forward) -width / 6 else width / 6
                                } + fadeOut(tween(160))
                                )
                        },
                        label = "hubTabTransition"
                    ) { tab ->
                        when (tab) {
                        HubTab.HOME -> HomeDashboardScreen(
                            gameState = gameState,
                            settings = settings,
                            onCollectDividend = viewModel::collectInstantDividend,
                            onOpenBusinesses = { onSelectTab(HubTab.BUSINESSES) },
                            onOpenCity = { onSelectTab(HubTab.CITY) },
                            onOpenEmpireHq = { onSelectTab(HubTab.EMPIRE) },
                            onOpenGlobalMap = onOpenGlobalMap,
                            onCompleteTutorial = viewModel::completeTutorial
                        )
                        HubTab.EMPIRE -> EmpireHqAndStaffScreen(
                            gameState = gameState,
                            onUpgradeHq = viewModel::upgradeHeadquarters,
                            onHireCandidate = viewModel::hireCandidate,
                            onRefreshCandidates = viewModel::refreshCandidates,
                            onAssignEmployee = viewModel::assignEmployee,
                            onTrainEmployee = viewModel::trainEmployee,
                            onRaiseEmployee = viewModel::giveEmployeeRaise,
                            onTerminateEmployee = viewModel::terminateEmployee
                        )
                        HubTab.BUSINESSES -> BusinessesScreen(
                            gameState = gameState,
                            selectedBusinessId = selectedBusinessId,
                            onSelectBusiness = onSelectBusinessId,
                            onEstablishBusiness = viewModel::establishBusiness,
                            onUpgradeBusiness = viewModel::upgradeBusiness,
                            onRestockBusiness = viewModel::restockBusiness,
                            onSetPriceMultiplier = viewModel::setBusinessPriceMultiplier,
                            onToggle24Hours = viewModel::toggleBusiness24Hours,
                            onSellBusiness = viewModel::sellBusiness
                        )
                        HubTab.CITY -> DubaiCityExplorerScreen(
                            gameState = gameState,
                            settings = settings,
                            onSetDayNight = viewModel::setDayNight,
                            onEstablishBusiness = viewModel::establishBusiness,
                            onOpenBusinessDetail = { id ->
                                onSelectBusinessId(id)
                                onSelectTab(HubTab.BUSINESSES)
                            },
                            onOpenHq = { onSelectTab(HubTab.EMPIRE) }
                        )
                        HubTab.FINANCE -> FinanceAndWorldScreen(
                            gameState = gameState,
                            initialSubTab = financeInitialSubTab,
                            navNonce = financeNavNonce,
                            onBuyInvestment = { id -> viewModel.buyInvestment(id) },
                            onSellInvestment = viewModel::sellInvestment,
                            onTakeLoan = viewModel::takeLoan,
                            onRepayLoan = viewModel::repayLoan,
                            onPurchaseProperty = viewModel::purchaseProperty,
                            onPurchaseLuxury = viewModel::purchaseLuxury,
                            onConvertGold = { viewModel.convertGoldToCash() },
                            onAcquireCompetitor = viewModel::acquireCompetitor,
                            onSelectOrUnlockCity = viewModel::unlockOrSelectCity
                        )
                        HubTab.PROFILE -> ProfileScreen(
                            gameState = gameState,
                            userEmail = userEmail,
                            cloudSyncStatus = cloudSyncStatus,
                            onOpenSettings = onOpenSettings,
                            onOpenInstallGuide = onOpenInstallGuide,
                            onOpenAbout = onOpenAbout,
                            onOpenAchievements = onOpenAchievements,
                            onOpenLeaderboards = onOpenLeaderboards,
                            onSyncNow = viewModel::syncCloudManually,
                            onBackToMainMenu = onBackToMenu
                        )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmpireTopHudBar(
    gameState: EmpireGameState,
    onMenuClick: () -> Unit
) {
    val xpFraction = (gameState.xp.toFloat() / gameState.xpForNextLevel.coerceAtLeast(1)).coerceIn(0f, 1f)
    Surface(
        color = Color(0xF2091121),
        modifier = Modifier.drawBehind {
            drawLine(
                brush = Brush.horizontalGradient(
                    listOf(ElectricBlue.copy(alpha = 0.25f), CyanHighlight.copy(alpha = 0.45f), MetallicGold.copy(alpha = 0.35f))
                ),
                start = Offset(0f, size.height),
                end = Offset(size.width, size.height),
                strokeWidth = 1.2.dp.toPx()
            )
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(
                    onClick = onMenuClick,
                    modifier = Modifier.testTag("hud_menu_button")
                ) {
                    Icon(Icons.Rounded.Menu, contentDescription = "Main Menu", tint = PlatinumWhite)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = gameState.companyName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = PlatinumWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Lv.${gameState.level} • ${gameState.activeCityId.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MetallicGoldBright,
                            maxLines = 1
                        )
                        LinearProgressIndicator(
                            progress = { xpFraction },
                            modifier = Modifier.width(42.dp).height(3.dp).clip(CircleShape),
                            color = CyanHighlight,
                            trackColor = Color(0xFF1D2C4A)
                        )
                    }
                }
            }
            Spacer(Modifier.width(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = Color(0x281FD68A),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, ProfitEmerald.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.AttachMoney, contentDescription = null, tint = ProfitEmerald, modifier = Modifier.size(13.dp))
                        Text(
                            text = formatCurrency(gameState.cash, compact = true).removePrefix("$"),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = ProfitEmerald
                        )
                    }
                }
                Surface(
                    color = Color(0x28E6B84B),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MetallicGold.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = MetallicGoldBright, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = "${gameState.gold}",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MetallicGoldBright
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NoticeBannerCard(
    notice: UiBannerNotice,
    onDismiss: () -> Unit
) {
    val accent = if (notice.positive) ProfitEmerald else EmpireTheme.colors.warning
    GlassPanel(
        accentColor = accent,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.18f))
                    .border(1.dp, accent.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Notifications, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(notice.title, style = MaterialTheme.typography.titleMedium, color = PlatinumWhite)
                Text(notice.message, style = MaterialTheme.typography.bodyMedium, color = EmpireTheme.colors.silverText)
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = PlatinumWhite, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun OfflineEarningsDialog(
    summary: OfflineEarningsSummary,
    onCollect: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCollect,
        containerColor = DeepNavy,
        title = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = MetallicGoldBright, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Welcome Back, CEO.",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MetallicGoldBright
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Executive Offline Summary • ${summary.elapsedMinutes} min${if (summary.cappedAtEightHours) " (8h Cap)" else ""}",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanHighlight
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricPill("REVENUE", formatCurrency(summary.grossRevenue, compact = true), ProfitEmerald, modifier = Modifier.weight(1f))
                    MetricPill("EXPENSES", formatCurrency(summary.operatingExpenses, compact = true), EmpireTheme.colors.loss, modifier = Modifier.weight(1f))
                }
                Surface(
                    color = Color(0x2800E5FF),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CyanHighlight.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("NET PROFIT EARNED", style = MaterialTheme.typography.labelSmall, color = CyanHighlight)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = formatCurrency(summary.netProfit.coerceAtLeast(0.0)),
                            style = MaterialTheme.typography.headlineLarge,
                            color = PlatinumWhite
                        )
                    }
                }
                Text(
                    text = "Market Status: ${summary.eventHeadline}",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmpireTheme.colors.mutedText
                )
            }
        },
        confirmButton = {
            EmpirePrimaryButton(
                text = "Collect Earnings",
                goldStyle = true,
                onClick = onCollect,
                modifier = Modifier.fillMaxWidth()
            )
        }
    )
}
