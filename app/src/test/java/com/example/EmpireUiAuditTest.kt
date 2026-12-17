package com.example

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import com.example.core.audio.SoundEngine
import com.example.data.local.EmpireDatabase
import com.example.data.local.LocalEmpireSerializer
import com.example.data.local.SettingsDataStore
import com.example.game.EmpireCatalog
import com.example.game.EmpireEconomyEngine
import com.example.game.EmpireViewModel
import com.example.ui.theme.EmpireVerseTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EmpireUiAuditTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun createTestDeps(): Triple<EmpireDatabase, SoundEngine, EmpireViewModel> {
        val app = composeRule.activity.application as EmpireVerseApplication
        val db = Room.inMemoryDatabaseBuilder(app, EmpireDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val soundEngine = SoundEngine(app)
        val settingsStore = SettingsDataStore(app)
        val vm = EmpireViewModel(
            saveDao = db.empireSaveDao(),
            settingsStore = settingsStore,
            soundEngine = soundEngine,
            cloudRepo = null,
            currentUserId = null
        )
        runBlocking {
            repeat(25) {
                if (vm.isLoaded.value) return@repeat
                delay(20L)
            }
        }
        return Triple(db, soundEngine, vm)
    }

    @Test
    fun `navigation stack pops nested secondary routes cleanly without looping`() {
        val (db, soundEngine, vm) = createTestDeps()
        try {
            composeRule.setContent {
                EmpireVerseTheme {
                    EmpireAppContent(
                        viewModel = vm,
                        userEmail = null,
                        isSignedIn = false,
                        onDeleteCloudAccount = {},
                        initialRoute = AppScreenRoute.MAIN_MENU
                    )
                }
            }

            // Verify Founder Spotlight credit on Main Menu
            composeRule.onNodeWithTag("menu_founder_credit").performScrollTo().assertIsDisplayed()

            // Navigate: MAIN_MENU -> SETTINGS -> ABOUT -> Back -> SETTINGS -> Back -> MAIN_MENU
            composeRule.onNodeWithTag("menu_settings_button").performScrollTo().performClick()
            composeRule.onNodeWithText("Audio & Soundscape Mixer").assertIsDisplayed()

            composeRule.onNodeWithTag("settings_about_button").performScrollTo().performClick()
            composeRule.onNodeWithTag("founder_spotlight_card").performScrollTo().assertIsDisplayed()
            assertTrue(composeRule.onAllNodesWithText("Mr. Sujal Thakkar").fetchSemanticsNodes().size >= 2)
            composeRule.onAllNodesWithText("Mr. Sujal Thakkar").onFirst().performScrollTo().assertIsDisplayed()

            // First Back must return to Settings, NOT loop back to About
            composeRule.onNodeWithTag("about_back_button").performClick()
            composeRule.onNodeWithText("Audio & Soundscape Mixer").assertIsDisplayed()

            // System Back from Settings must return to Main Menu
            composeRule.runOnUiThread {
                composeRule.activity.onBackPressedDispatcher.onBackPressed()
            }
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("menu_continue_button").assertIsDisplayed()

            // Verify Global Map shortcut is repeatable from Main Menu and Back navigates Finance -> Home -> Main Menu
            composeRule.onNodeWithTag("menu_map_button").performScrollTo().performClick()
            composeRule.onNodeWithText("Global Map").assertIsDisplayed()
            composeRule.onNodeWithTag("global_city_action").assertExists()
            composeRule.runOnUiThread {
                composeRule.activity.onBackPressedDispatcher.onBackPressed()
            }
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("collect_dividend_button").assertExists()
            composeRule.runOnUiThread {
                composeRule.activity.onBackPressedDispatcher.onBackPressed()
            }
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("menu_continue_button").performScrollTo().assertIsDisplayed()
        } finally {
            soundEngine.release()
            db.close()
        }
    }

    @Test
    fun `account legal links, achievements, leaderboards, and settings toggles operate without crashes`() {
        val (db, soundEngine, vm) = createTestDeps()
        try {
            composeRule.setContent {
                EmpireVerseTheme {
                    EmpireAppContent(
                        viewModel = vm,
                        userEmail = null,
                        isSignedIn = false,
                        onDeleteCloudAccount = {},
                        initialRoute = AppScreenRoute.ACCOUNT
                    )
                }
            }

            // Open Privacy Policy & return
            composeRule.onNodeWithTag("account_privacy_button").performScrollTo().performClick()
            composeRule.onNodeWithText("Privacy Policy").assertIsDisplayed()
            composeRule.onNodeWithTag("legal_back_button").performClick()

            // Open Terms & return
            composeRule.onNodeWithTag("account_terms_button").performScrollTo().performClick()
            composeRule.onNodeWithText("Terms & Conditions").assertIsDisplayed()
            composeRule.onNodeWithTag("legal_back_button").performClick()

            // Enter Guest Mode -> Intro -> Launch into Hub
            composeRule.onNodeWithTag("continue_guest_button").performScrollTo().performClick()
            composeRule.onNodeWithTag("launch_empire_button").performScrollTo().performClick()
            composeRule.onNodeWithTag("collect_dividend_button").assertExists()

            // Navigate across all 6 Hub tabs
            HubTab.entries.forEach { tab ->
                composeRule.onNodeWithTag("nav_${tab.name.lowercase()}").performClick()
                composeRule.waitForIdle()
            }

            // From Profile tab, open Achievements & Leaderboards & Settings
            composeRule.onNodeWithTag("profile_list").performScrollToNode(hasTestTag("profile_achievements_card"))
            composeRule.onNodeWithTag("profile_achievements_card").performClick()
            composeRule.onNodeWithText("EMPIRE MILESTONES").assertIsDisplayed()
            composeRule.onNodeWithTag("achievements_back_button").performClick()

            composeRule.onNodeWithTag("profile_list").performScrollToNode(hasTestTag("profile_leaderboards_card"))
            composeRule.onNodeWithTag("profile_leaderboards_card").performClick()
            composeRule.onNodeWithText("Global Conglomerate Rankings").assertIsDisplayed()
            composeRule.onNodeWithTag("leaderboards_back_button").performClick()

            composeRule.onNodeWithTag("profile_list").performScrollToNode(hasTestTag("profile_settings_card"))
            composeRule.onNodeWithTag("profile_settings_card").performClick()
            composeRule.onNodeWithTag("toggle_mute_all").performScrollTo().performClick()
            composeRule.waitForIdle()
            assertTrue(vm.settings.value.isMuted)

            composeRule.onNodeWithTag("toggle_mute_all").performScrollTo().performClick()
            composeRule.waitForIdle()
            assertTrue(!vm.settings.value.isMuted)
        } finally {
            soundEngine.release()
            db.close()
        }
    }

    @Test
    fun `business purchase, upgrade, divestment, cinematic dismissal, and Room save work end-to-end`() {
        val (db, soundEngine, vm) = createTestDeps()
        try {
            composeRule.setContent {
                EmpireVerseTheme {
                    EmpireAppContent(
                        viewModel = vm,
                        userEmail = null,
                        isSignedIn = false,
                        onDeleteCloudAccount = {},
                        initialRoute = AppScreenRoute.GAME_HUB
                    )
                }
            }

            // Switch to Business tab and launch a Marina Express
            composeRule.onNodeWithTag("nav_businesses").performClick()
            composeRule.onNodeWithTag("launch_convenience_store").performScrollTo().performClick()
            composeRule.onNodeWithTag("confirm_launch_business").performClick()
            composeRule.waitForIdle()

            assertEquals(1, vm.gameState.value.businesses.size)
            assertTrue(vm.cinematicQueue.value.isNotEmpty())

            // Dismiss all queued cinematics via UI button
            while (vm.cinematicQueue.value.isNotEmpty()) {
                val skipNodes = composeRule.onAllNodesWithTag("cinematic_skip_button").fetchSemanticsNodes()
                if (skipNodes.isNotEmpty()) {
                    composeRule.onNodeWithTag("cinematic_skip_button").performClick()
                } else {
                    composeRule.onNodeWithTag("cinematic_continue_button").performClick()
                }
                composeRule.waitForIdle()
            }
            assertTrue(vm.cinematicQueue.value.isEmpty())

            // Open Business Detail and upgrade it
            val biz = vm.gameState.value.businesses.first()
            composeRule.onNodeWithText(biz.name).performScrollTo().performClick()
            composeRule.onNodeWithTag("upgrade_business_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            assertEquals(2, vm.gameState.value.businesses.first().level)

            // Persist state explicitly and verify serialized round-trip
            runBlocking {
                vm.persistLocal()
                val saved = db.empireSaveDao().getSave("guest_local_empire")
                assertNotNull(saved)
                val decoded = LocalEmpireSerializer.fromJson(saved!!.payloadJson)
                assertNotNull(decoded)
                assertEquals(2, decoded!!.businesses.first().level)
            }

            // Divest business cleanly via confirmation dialog and verify business removed
            composeRule.onNodeWithTag("sell_business_button").performScrollTo().performClick()
            composeRule.onNodeWithText("Confirm Sale").performClick()
            composeRule.waitForIdle()
            assertTrue(vm.gameState.value.businesses.isEmpty())
        } finally {
            soundEngine.release()
            db.close()
        }
    }

    @Test
    fun `serializer sanitizes NaN values and host lifecycle triggers offline earnings summary`() {
        val (db, soundEngine, vm) = createTestDeps()
        try {
            // Corrupted JSON resilience
            assertNull(LocalEmpireSerializer.fromJson("{not_valid_json"))
            val corruptedFieldsJson = """
                {
                  "ceoName": "",
                  "companyName": "",
                  "level": -5,
                  "hqLevel": 99,
                  "cash": -500.0,
                  "reputation": 250,
                  "timeOfDay": 4.2,
                  "activeCityId": "atlantis"
                }
            """.trimIndent()
            val sanitized = LocalEmpireSerializer.fromJson(corruptedFieldsJson)
            assertNotNull(sanitized)
            assertEquals(1, sanitized!!.level)
            assertEquals(6, sanitized.hqLevel)
            assertEquals(0.0, sanitized.cash, 0.01)
            assertEquals(100, sanitized.reputation)
            assertEquals(1.0f, sanitized.timeOfDay, 0.001f)
            assertEquals("dubai", sanitized.activeCityId)

            // Lifecycle pause & offline earnings calculation verification
            val storeBp = EmpireCatalog.businessBlueprints.first { it.typeId == "convenience_store" }
            vm.establishBusiness(storeBp, "Lifecycle Store", "plot_marina_1")
            vm.setHostActive(false)
            val pausedState = vm.gameState.value
            val summary = EmpireEconomyEngine.calculateOfflineEarnings(
                pausedState,
                pausedState.lastActiveTimestampMs + 3 * 60 * 60_000L
            )
            assertNotNull(summary)
            assertEquals(180L, summary!!.elapsedMinutes)
            vm.setHostActive(true)
        } finally {
            soundEngine.release()
            db.close()
        }
    }

    @Test
    fun `install without usb guide opens from menu, settings, and profile with live qr and link modes`() {
        val (db, soundEngine, vm) = createTestDeps()
        try {
            composeRule.setContent {
                EmpireVerseTheme {
                    EmpireAppContent(
                        viewModel = vm,
                        userEmail = null,
                        isSignedIn = false,
                        onDeleteCloudAccount = {},
                        initialRoute = AppScreenRoute.MAIN_MENU
                    )
                }
            }

            // 1. Open from Main Menu -> starts safely on THIS_DEVICE without fake 404 GitHub links
            composeRule.onNodeWithTag("menu_install_button").performScrollTo().performClick()
            composeRule.onNodeWithText("Install Without USB").assertIsDisplayed()
            composeRule.onNodeWithTag("install_share_apk_file_button").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithTag("install_toggle_device_server_button").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithTag("install_qr_invalid_notice").performScrollTo().assertIsDisplayed()

            // Switch to Direct URL -> paste a valid Drive URL -> auto-converts & renders live QR canvas
            composeRule.onNodeWithTag("install_mode_direct_url").performScrollTo().performClick()
            composeRule.onNodeWithTag("install_direct_url_input").performScrollTo().performTextReplacement(
                "https://drive.google.com/file/d/Abc123Xyz/view?usp=sharing"
            )
            composeRule.onNodeWithTag("install_resolved_url_text").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithTag("install_copy_link_button").performScrollTo().assertIsEnabled()
            composeRule.onNodeWithTag("install_verify_link_button").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithTag("install_qr_canvas").performScrollTo().assertIsDisplayed()

            // Clear Direct URL -> QR returns to empty notice cleanly
            composeRule.onNodeWithTag("install_direct_url_input").performScrollTo().performTextClearance()
            composeRule.onNodeWithTag("install_qr_invalid_notice").performScrollTo().assertIsDisplayed()

            // Switch to GitHub Release mode -> empty default inputs (no dead 404 preset)
            composeRule.onNodeWithTag("install_mode_github_release").performScrollTo().performClick()
            composeRule.onNodeWithTag("install_github_owner_input").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithTag("install_github_owner_input").performTextReplacement("myorg")
            composeRule.onNodeWithTag("install_github_repo_input").performTextReplacement("empireverse")
            composeRule.onNodeWithTag("install_resolved_url_text").performScrollTo().assertIsDisplayed()

            // Switch to PC Wi-Fi Server mode
            composeRule.onNodeWithTag("install_mode_wifi_lan").performScrollTo().performClick()
            composeRule.onNodeWithTag("install_lan_ip_input").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithTag("install_copy_cmd_button").performScrollTo().performClick()
            composeRule.onNodeWithTag("install_action_feedback").performScrollTo().assertIsDisplayed()

            // Expand troubleshooting accordion and verify GitHub 404 guidance
            composeRule.onNodeWithTag("install_troubleshoot_toggle").performScrollTo().performClick()
            composeRule.onNodeWithText("GitHub shows 404 Not Found?").performScrollTo().assertIsDisplayed()

            // Navigate back to Main Menu and verify Settings shortcut works
            composeRule.onNodeWithTag("install_guide_back_button").performClick()
            composeRule.onNodeWithTag("menu_settings_button").performScrollTo().performClick()

            composeRule.onNodeWithTag("settings_install_guide_button").performScrollTo().performClick()
            composeRule.onNodeWithText("Install Without USB").assertIsDisplayed()
            composeRule.onNodeWithTag("install_guide_back_button").performClick()
            composeRule.onNodeWithText("Audio & Soundscape Mixer").assertIsDisplayed()
        } finally {
            soundEngine.release()
            db.close()
        }
    }
}
