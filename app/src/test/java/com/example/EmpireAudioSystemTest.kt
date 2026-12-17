package com.example

import com.example.core.audio.AudioBus
import com.example.core.audio.AudioSceneContext
import com.example.core.audio.AudioVolumeState
import com.example.core.audio.EmpireAmbientMixer
import com.example.core.audio.EmpireSfxSynthesizer
import com.example.core.audio.MusicTrack
import com.example.core.audio.SoundEffect
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EmpireAudioSystemTest {

    @Test
    fun `AudioVolumeState computes independent channel gains and respects mute`() {
        val state = AudioVolumeState(
            masterVolume = 0.8f,
            musicVolume = 0.5f,
            cityAmbienceVolume = 0.25f,
            businessAmbienceVolume = 0.75f,
            sfxVolume = 0.9f,
            cinematicVolume = 1.0f,
            isMuted = false
        )

        assertEquals(0.40f, state.effectiveGainFor(AudioBus.MUSIC), 0.001f)
        assertEquals(0.20f, state.effectiveGainFor(AudioBus.CITY_AMBIENCE), 0.001f)
        assertEquals(0.60f, state.effectiveGainFor(AudioBus.BUSINESS_AMBIENCE), 0.001f)
        assertEquals(0.72f, state.effectiveGainFor(AudioBus.INTERFACE), 0.001f)
        assertEquals(0.72f, state.effectiveGainFor(AudioBus.ACHIEVEMENT), 0.001f)
        assertEquals(0.80f, state.effectiveGainFor(AudioBus.CINEMATIC), 0.001f)

        val muted = state.copy(isMuted = true)
        AudioBus.entries.forEach { bus ->
            assertEquals(0f, muted.effectiveGainFor(bus), 0.0001f)
        }
    }

    @Test
    fun `EmpireAmbientMixer crossfades tracks smoothly and renders music, city, and business layers`() {
        val mixer = EmpireAmbientMixer(sampleRate = 22050)
        val block = ShortArray(2048)

        // 1. Verify Music-only rendering produces non-zero PCM
        mixer.volumes = AudioVolumeState(
            masterVolume = 1f,
            musicVolume = 0.8f,
            cityAmbienceVolume = 0f,
            businessAmbienceVolume = 0f
        )
        mixer.sceneContext = AudioSceneContext(musicTrack = MusicTrack.MAIN_MENU, cityAmbienceWeight = 0f, businessAmbienceWeight = 0f)
        repeat(4) { mixer.renderBlock(block) }
        assertTrue(block.maxOf { abs(it.toInt()) } > 200)

        // 2. Verify track transition crossfades smoothly from 0 -> 1 over ~1.25s
        mixer.requestTrack(MusicTrack.CITY_EXPLORATION)
        assertEquals(0f, mixer.currentCrossfadeProgress(), 0.001f)
        mixer.renderBlock(block)
        val midProgress = mixer.currentCrossfadeProgress()
        assertTrue(midProgress > 0.05f && midProgress < 0.95f)
        repeat(20) { mixer.renderBlock(block) }
        assertEquals(1.0f, mixer.currentCrossfadeProgress(), 0.001f)
        assertEquals(MusicTrack.CITY_EXPLORATION, mixer.currentTrackState())

        // 3. Verify City Ambience isolated layer produces audible audio
        mixer.resetSmoothingForSilence()
        mixer.volumes = AudioVolumeState(
            masterVolume = 1f,
            musicVolume = 0f,
            cityAmbienceVolume = 0.85f,
            businessAmbienceVolume = 0f
        )
        mixer.sceneContext = AudioSceneContext(
            musicTrack = MusicTrack.CITY_EXPLORATION,
            cityAmbienceWeight = 1.0f,
            businessAmbienceWeight = 0f,
            activeCityId = "tokyo",
            timeOfDay = 0.85f
        )
        repeat(4) { mixer.renderBlock(block) }
        assertTrue(block.maxOf { abs(it.toInt()) } > 150)

        // 4. Verify Business Ambience isolated layer produces audible audio
        mixer.resetSmoothingForSilence()
        mixer.volumes = AudioVolumeState(
            masterVolume = 1f,
            musicVolume = 0f,
            cityAmbienceVolume = 0f,
            businessAmbienceVolume = 0.85f
        )
        mixer.sceneContext = AudioSceneContext(
            musicTrack = MusicTrack.BUSINESS_MANAGEMENT,
            cityAmbienceWeight = 0f,
            businessAmbienceWeight = 1.0f,
            businessCount = 5
        )
        repeat(4) { mixer.renderBlock(block) }
        assertTrue(block.maxOf { abs(it.toInt()) } > 120)
    }

    @Test
    fun `EmpireAmbientMixer smooth ducking dips and recovers cleanly`() {
        val mixer = EmpireAmbientMixer(sampleRate = 22050)
        val block = ShortArray(2048)

        mixer.renderBlock(block)
        assertEquals(1.0f, mixer.currentSmoothedGains()[4], 0.01f)

        mixer.triggerDuck(durationSeconds = 0.4f)
        repeat(3) { mixer.renderBlock(block) }
        val duckedGain = mixer.currentSmoothedGains()[4]
        assertTrue("Expected ducked gain < 0.75, got $duckedGain", duckedGain < 0.75f)

        repeat(20) { mixer.renderBlock(block) }
        val recoveredGain = mixer.currentSmoothedGains()[4]
        assertTrue("Expected recovered gain > 0.95, got $recoveredGain", recoveredGain > 0.95f)
    }

    @Test
    fun `EmpireSfxSynthesizer generates valid non-empty buffers for every sound effect and empty on zero gain`() {
        SoundEffect.entries.forEach { effect ->
            val pcm = EmpireSfxSynthesizer.synthesizeEffect(effect, gain = 0.8f)
            assertTrue("Expected non-empty PCM for $effect", pcm.isNotEmpty())
            assertTrue("Expected audible peak for $effect", pcm.maxOf { abs(it.toInt()) } > 100)

            val silent = EmpireSfxSynthesizer.synthesizeEffect(effect, gain = 0f)
            assertEquals(0, silent.size)
        }
    }
}
