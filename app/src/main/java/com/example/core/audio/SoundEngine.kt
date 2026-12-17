package com.example.core.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.core.models.GameSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Complete multi-bus Android audio engine for EMPIREVERSE.
 * Streams mixed Background Music, City Ambience, and Business Ambience continuously via a single
 * low-latency AudioTrack.MODE_STREAM loop with smooth crossfades & automatic lifecycle pause/resume,
 * while dispatching Interface, Achievement, and Cinematic SFX on dedicated pooled AudioTrack voices.
 */
class SoundEngine(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private val mixer = EmpireAmbientMixer(sampleRate = SAMPLE_RATE)

    private var vibrationEnabled: Boolean = true
    private var isHostActive: Boolean = true
    private var ambientStreamJob: Job? = null
    private var hasAudioFocus: Boolean = false
    private var focusRequest: AudioFocusRequest? = null

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS, AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                hasAudioFocus = false
                stopAmbientStream()
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                hasAudioFocus = true
                if (isHostActive) ensureAmbientStreamRunning()
            }
        }
    }

    fun updateSettings(settings: GameSettings) {
        vibrationEnabled = settings.vibrationEnabled
        val vol = AudioVolumeState(
            masterVolume = settings.masterVolume,
            musicVolume = settings.musicVolume,
            cityAmbienceVolume = settings.cityAmbienceVolume,
            businessAmbienceVolume = settings.businessAmbienceVolume,
            sfxVolume = settings.sfxVolume,
            cinematicVolume = settings.cinematicVolume,
            isMuted = settings.isMuted
        )
        mixer.volumes = vol

        if (settings.isMuted || settings.masterVolume <= 0.01f) {
            // Let stream fade smoothly or stop cleanly when zeroed
            stopAmbientStream()
        } else if (isHostActive) {
            ensureAmbientStreamRunning()
        }
    }

    fun updateSettings(musicVol: Float, sfxVol: Float, muted: Boolean, haptics: Boolean) {
        updateSettings(
            GameSettings(
                musicVolume = musicVol,
                sfxVolume = sfxVol,
                isMuted = muted,
                vibrationEnabled = haptics
            )
        )
    }

    fun updateSceneContext(context: AudioSceneContext) {
        mixer.sceneContext = context
        mixer.requestTrack(context.musicTrack)
        if (!mixer.volumes.isMuted && isHostActive) {
            ensureAmbientStreamRunning()
        }
    }

    fun startMusic(track: MusicTrack) {
        mixer.sceneContext = mixer.sceneContext.copy(musicTrack = track)
        mixer.requestTrack(track)
        if (!mixer.volumes.isMuted && isHostActive) {
            ensureAmbientStreamRunning()
        }
    }

    fun onHostResume() {
        isHostActive = true
        if (!mixer.volumes.isMuted && mixer.volumes.masterVolume > 0.01f) {
            ensureAmbientStreamRunning()
        }
    }

    fun onHostPause() {
        isHostActive = false
        stopAmbientStream()
    }

    fun stopMusic() {
        stopAmbientStream()
    }

    private fun ensureAmbientStreamRunning() {
        if (!isHostActive || mixer.volumes.isMuted) return
        if (ambientStreamJob?.isActive == true) return
        requestFocusIfNeeded()

        ambientStreamJob = scope.launch {
            val block = ShortArray(BLOCK_SAMPLES)
            var track: AudioTrack? = null
            try {
                val minBuf = AudioTrack.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(BLOCK_SAMPLES * 4)

                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                track.play()
                while (isActive && isHostActive && !mixer.volumes.isMuted) {
                    mixer.renderBlock(block, block.size)
                    track.write(block, 0, block.size)
                }
            } catch (_: Exception) {
                // Gracefully skipped on headless/test environments without audio hardware
            } finally {
                mixer.resetSmoothingForSilence()
                try {
                    track?.pause()
                    track?.flush()
                    track?.stop()
                    track?.release()
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun stopAmbientStream() {
        ambientStreamJob?.cancel()
        ambientStreamJob = null
    }

    fun playSfx(effect: SoundEffect) {
        if (vibrationEnabled && effect != SoundEffect.NOTIFICATION && effect != SoundEffect.SCREEN_TRANSITION) {
            triggerHaptic(effect)
        }
        val gain = mixer.volumes.effectiveGainFor(effect.bus)
        if (gain <= 0.01f) return

        // Smoothly duck background music & ambience during major achievements and cinematics
        if (effect.bus == AudioBus.CINEMATIC) {
            mixer.triggerDuck(durationSeconds = 1.85f)
        } else if (effect.bus == AudioBus.ACHIEVEMENT) {
            mixer.triggerDuck(durationSeconds = 1.40f)
        }

        scope.launch {
            val pcm = EmpireSfxSynthesizer.synthesizeEffect(effect, gain, SAMPLE_RATE)
            if (pcm.isNotEmpty()) {
                playOneShotBuffer(pcm, SAMPLE_RATE)
            }
        }
    }

    private fun triggerHaptic(effect: SoundEffect) {
        try {
            val duration = when (effect) {
                SoundEffect.CINEMATIC_HQ_TRANSFORM, SoundEffect.CINEMATIC_BUSINESS_OPEN -> 32L
                SoundEffect.PURCHASE_SUCCESS, SoundEffect.LEVEL_UP, SoundEffect.ACHIEVEMENT,
                SoundEffect.CINEMATIC_ACHIEVEMENT_BOOM -> 24L
                SoundEffect.INSUFFICIENT_FUNDS -> 35L
                SoundEffect.TAB_SWITCH -> 8L
                else -> 10L
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator?.vibrate(
                    VibrationEffect.createOneShot(duration, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                @Suppress("DEPRECATION")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(VibrationEffect.createOneShot(duration, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    vibrator?.vibrate(duration)
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun requestFocusIfNeeded() {
        if (hasAudioFocus || audioManager == null) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setOnAudioFocusChangeListener(focusChangeListener)
                .build()
            focusRequest = req
            hasAudioFocus = audioManager.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }
    }

    private suspend fun playOneShotBuffer(buffer: ShortArray, sampleRate: Int) {
        var track: AudioTrack? = null
        try {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(maxOf(minBuf, buffer.size * 2))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(buffer, 0, buffer.size)
            track.play()
            val durationMs = (buffer.size * 1000L) / sampleRate + 35L
            delay(durationMs)
        } catch (_: Exception) {
            // Safely skipped in headless/Robolectric test environments
        } finally {
            try {
                track?.stop()
                track?.release()
            } catch (_: Exception) {
            }
        }
    }

    fun release() {
        stopAmbientStream()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { audioManager?.abandonAudioFocusRequest(it) }
        }
    }

    companion object {
        const val SAMPLE_RATE = 22050
        private const val BLOCK_SAMPLES = 1024
    }
}
