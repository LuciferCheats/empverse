package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.models.GameSettings
import com.example.core.models.GraphicsQuality
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "empire_settings")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val MASTER_VOL = floatPreferencesKey("master_vol")
        val MUSIC_VOL = floatPreferencesKey("music_vol")
        val CITY_AMBIENCE_VOL = floatPreferencesKey("city_ambience_vol")
        val BUSINESS_AMBIENCE_VOL = floatPreferencesKey("business_ambience_vol")
        val SFX_VOL = floatPreferencesKey("sfx_vol")
        val CINEMATIC_VOL = floatPreferencesKey("cinematic_vol")
        val MUTED = booleanPreferencesKey("is_muted")
        val GRAPHICS = stringPreferencesKey("graphics_quality")
        val SIXTY_FPS = booleanPreferencesKey("target_60_fps")
        val CAMERA_SENS = floatPreferencesKey("camera_sensitivity")
        val VIBRATION = booleanPreferencesKey("vibration_enabled")
        val NOTIFICATIONS = booleanPreferencesKey("notifications_enabled")
        val LANGUAGE = stringPreferencesKey("language")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_completed")
        val TUTORIAL_DONE = booleanPreferencesKey("tutorial_completed")
    }

    val settingsFlow: Flow<GameSettings> = context.settingsDataStore.data.map { prefs ->
        fromPrefs(prefs)
    }

    suspend fun updateSettings(transform: (GameSettings) -> GameSettings) {
        context.settingsDataStore.edit { prefs ->
            val current = fromPrefs(prefs)
            val next = transform(current)
            prefs[Keys.MASTER_VOL] = next.masterVolume.coerceIn(0f, 1f)
            prefs[Keys.MUSIC_VOL] = next.musicVolume.coerceIn(0f, 1f)
            prefs[Keys.CITY_AMBIENCE_VOL] = next.cityAmbienceVolume.coerceIn(0f, 1f)
            prefs[Keys.BUSINESS_AMBIENCE_VOL] = next.businessAmbienceVolume.coerceIn(0f, 1f)
            prefs[Keys.SFX_VOL] = next.sfxVolume.coerceIn(0f, 1f)
            prefs[Keys.CINEMATIC_VOL] = next.cinematicVolume.coerceIn(0f, 1f)
            prefs[Keys.MUTED] = next.isMuted
            prefs[Keys.GRAPHICS] = next.graphicsQuality.name
            prefs[Keys.SIXTY_FPS] = next.targetSixtyFps
            prefs[Keys.CAMERA_SENS] = next.cameraSensitivity
            prefs[Keys.VIBRATION] = next.vibrationEnabled
            prefs[Keys.NOTIFICATIONS] = next.notificationsEnabled
            prefs[Keys.LANGUAGE] = next.language
            prefs[Keys.ONBOARDING_DONE] = next.onboardingCompleted
            prefs[Keys.TUTORIAL_DONE] = next.tutorialCompleted
        }
    }

    private fun fromPrefs(prefs: Preferences): GameSettings {
        val qualityRaw = prefs[Keys.GRAPHICS] ?: GraphicsQuality.HIGH.name
        val quality = GraphicsQuality.entries.firstOrNull { it.name == qualityRaw } ?: GraphicsQuality.HIGH
        return GameSettings(
            masterVolume = (prefs[Keys.MASTER_VOL] ?: 0.90f).coerceIn(0f, 1f),
            musicVolume = (prefs[Keys.MUSIC_VOL] ?: 0.48f).coerceIn(0f, 1f),
            cityAmbienceVolume = (prefs[Keys.CITY_AMBIENCE_VOL] ?: 0.45f).coerceIn(0f, 1f),
            businessAmbienceVolume = (prefs[Keys.BUSINESS_AMBIENCE_VOL] ?: 0.45f).coerceIn(0f, 1f),
            sfxVolume = (prefs[Keys.SFX_VOL] ?: 0.78f).coerceIn(0f, 1f),
            cinematicVolume = (prefs[Keys.CINEMATIC_VOL] ?: 0.85f).coerceIn(0f, 1f),
            isMuted = prefs[Keys.MUTED] ?: false,
            graphicsQuality = quality,
            targetSixtyFps = prefs[Keys.SIXTY_FPS] ?: true,
            cameraSensitivity = prefs[Keys.CAMERA_SENS] ?: 1.0f,
            vibrationEnabled = prefs[Keys.VIBRATION] ?: true,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS] ?: true,
            language = prefs[Keys.LANGUAGE] ?: "English",
            onboardingCompleted = prefs[Keys.ONBOARDING_DONE] ?: false,
            tutorialCompleted = prefs[Keys.TUTORIAL_DONE] ?: false
        )
    }
}
