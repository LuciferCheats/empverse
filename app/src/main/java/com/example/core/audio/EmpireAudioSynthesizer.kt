package com.example.core.audio

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh

enum class MusicTrack {
    MAIN_MENU,
    CITY_EXPLORATION,
    BUSINESS_MANAGEMENT,
    HEADQUARTERS,
    CELEBRATION
}

enum class AudioBus {
    MUSIC,
    CITY_AMBIENCE,
    BUSINESS_AMBIENCE,
    INTERFACE,
    ACHIEVEMENT,
    CINEMATIC
}

enum class SoundEffect(val bus: AudioBus) {
    // Interface sounds
    TAP(AudioBus.INTERFACE),
    SELECT(AudioBus.INTERFACE),
    TAB_SWITCH(AudioBus.INTERFACE),
    SCREEN_TRANSITION(AudioBus.INTERFACE),
    PURCHASE_SUCCESS(AudioBus.INTERFACE),
    INSUFFICIENT_FUNDS(AudioBus.INTERFACE),
    REVENUE_COLLECT(AudioBus.INTERFACE),
    NOTIFICATION(AudioBus.INTERFACE),

    // Achievement & progression sounds
    LEVEL_UP(AudioBus.ACHIEVEMENT),
    ACHIEVEMENT(AudioBus.ACHIEVEMENT),

    // Cinematic sound effects
    CINEMATIC_INTRO_WHOOSH(AudioBus.CINEMATIC),
    CINEMATIC_BUSINESS_OPEN(AudioBus.CINEMATIC),
    CINEMATIC_HQ_TRANSFORM(AudioBus.CINEMATIC),
    CINEMATIC_ACHIEVEMENT_BOOM(AudioBus.CINEMATIC),
    CINEMATIC_DISMISS(AudioBus.CINEMATIC)
}

data class AudioVolumeState(
    val masterVolume: Float = 0.90f,
    val musicVolume: Float = 0.48f,
    val cityAmbienceVolume: Float = 0.45f,
    val businessAmbienceVolume: Float = 0.45f,
    val sfxVolume: Float = 0.78f,
    val cinematicVolume: Float = 0.85f,
    val isMuted: Boolean = false
) {
    fun effectiveGainFor(bus: AudioBus): Float {
        if (isMuted) return 0f
        val master = masterVolume.coerceIn(0f, 1f)
        val channel = when (bus) {
            AudioBus.MUSIC -> musicVolume
            AudioBus.CITY_AMBIENCE -> cityAmbienceVolume
            AudioBus.BUSINESS_AMBIENCE -> businessAmbienceVolume
            AudioBus.INTERFACE, AudioBus.ACHIEVEMENT -> sfxVolume
            AudioBus.CINEMATIC -> cinematicVolume
        }.coerceIn(0f, 1f)
        return master * channel
    }
}

data class AudioSceneContext(
    val musicTrack: MusicTrack = MusicTrack.MAIN_MENU,
    val cityAmbienceWeight: Float = 0.25f,
    val businessAmbienceWeight: Float = 0.10f,
    val activeCityId: String = "dubai",
    val timeOfDay: Float = 0.78f,
    val businessCount: Int = 0
)

/**
 * Pure-Kotlin real-time procedural multi-bus audio synthesizer & crossfading mixer.
 * Mixes 3 continuous buses (Background Music, City Ambience, Business Ambience) at 22,050 Hz
 * with equal-power track crossfades, exponential slider/context smoothing, and automatic ducking.
 * Zero per-sample heap allocations.
 */
class EmpireAmbientMixer(val sampleRate: Int = 22050) {

    @Volatile var volumes: AudioVolumeState = AudioVolumeState()
    @Volatile var sceneContext: AudioSceneContext = AudioSceneContext()

    private var currentTrack: MusicTrack = MusicTrack.MAIN_MENU
    private var previousTrack: MusicTrack = MusicTrack.MAIN_MENU
    private var trackCrossfade: Float = 1.0f // 1.0 = fully on currentTrack

    // Smooth gain states (ramped per sample/block so transitions & slider drags never pop)
    private var smoothMaster = 0f
    private var smoothMusicGain = 0f
    private var smoothCityGain = 0f
    private var smoothBizGain = 0f
    private var duckRemainingSamples = 0
    private var smoothDuck = 1f

    // Track timing & harmonic phases (pre-allocated)
    private var totalSamples = 0L
    private val voicePhasesA = DoubleArray(4)
    private val voicePhasesB = DoubleArray(4)
    private var subPhase = 0.0
    private var arpPhase = 0.0

    // Deterministic noise & filter state for city/business ambience
    private var rngState: Int = 0x5A17C0DE
    private var lowPassWind = 0.0
    private var bandPassPrev = 0.0
    private var bandPassOut = 0.0
    private var chatterEnv = 0.0
    private var chimePhase = 0.0
    private var tickerEnv = 0.0
    private var tickerPhase = 0.0
    private var lastTickerBeat = -1L

    fun requestTrack(track: MusicTrack) {
        if (sceneContext.musicTrack != track) {
            sceneContext = sceneContext.copy(musicTrack = track)
        }
        if (track == currentTrack) return
        previousTrack = currentTrack
        currentTrack = track
        trackCrossfade = 0f
    }

    fun triggerDuck(durationSeconds: Float = 1.6f) {
        val targetSamples = (durationSeconds.coerceIn(0.3f, 5.0f) * sampleRate).toInt()
        if (targetSamples > duckRemainingSamples) {
            duckRemainingSamples = targetSamples
        }
    }

    fun resetSmoothingForSilence() {
        smoothMaster = 0f
        smoothMusicGain = 0f
        smoothCityGain = 0f
        smoothBizGain = 0f
    }

    fun currentSmoothedGains(): FloatArray =
        floatArrayOf(smoothMaster, smoothMusicGain, smoothCityGain, smoothBizGain, smoothDuck)

    fun currentTrackState(): MusicTrack = currentTrack

    fun currentCrossfadeProgress(): Float = trackCrossfade

    fun renderBlock(outBuffer: ShortArray, sampleCount: Int = outBuffer.size) {
        val v = volumes
        val ctx = sceneContext
        if (ctx.musicTrack != currentTrack) {
            requestTrack(ctx.musicTrack)
        }

        val targetMaster = if (v.isMuted) 0f else v.masterVolume.coerceIn(0f, 1f)
        val targetMusic = v.musicVolume.coerceIn(0f, 1f)
        val targetCity = v.cityAmbienceVolume.coerceIn(0f, 1f) * ctx.cityAmbienceWeight.coerceIn(0f, 1f)
        val targetBiz = v.businessAmbienceVolume.coerceIn(0f, 1f) * ctx.businessAmbienceWeight.coerceIn(0f, 1f)

        val gainStep = 1f - exp((-1.0 / (sampleRate * 0.14))).toFloat()
        val fadeStep = 1f / (sampleRate * 1.25f) // 1.25s equal-power crossfade
        val cityProfile = cityAcousticParams(ctx.activeCityId, ctx.timeOfDay)

        for (i in 0 until sampleCount) {
            smoothMaster += (targetMaster - smoothMaster) * gainStep
            smoothMusicGain += (targetMusic - smoothMusicGain) * gainStep
            smoothCityGain += (targetCity - smoothCityGain) * gainStep
            smoothBizGain += (targetBiz - smoothBizGain) * gainStep

            val duckTarget = if (duckRemainingSamples > 0) {
                duckRemainingSamples--
                0.56f
            } else {
                1.0f
            }
            smoothDuck += (duckTarget - smoothDuck) * gainStep

            if (trackCrossfade < 1f) {
                trackCrossfade = (trackCrossfade + fadeStep).coerceAtMost(1f)
            }

            // 1. Background Music Layer (equal-power crossfade between previous & current progression)
            val musicSample = if (smoothMusicGain > 0.001f) {
                synthesizeMusicSample(cityProfile.nightFactor)
            } else {
                0.0
            }

            // 2. City Ambience Layer (harbor breeze + urban hum + skyline shimmer chimes)
            val citySample = if (smoothCityGain > 0.001f) {
                synthesizeCityAmbienceSample(cityProfile)
            } else {
                0.0
            }

            // 3. Business Ambience Layer (executive office warmth + trading floor chatter + register ticks)
            val bizSample = if (smoothBizGain > 0.001f) {
                synthesizeBusinessAmbienceSample(ctx.businessCount)
            } else {
                0.0
            }

            val rawMix = (
                musicSample * smoothMusicGain * 0.34 +
                    citySample * smoothCityGain * 0.30 +
                    bizSample * smoothBizGain * 0.26
                ) * smoothMaster * smoothDuck

            // Soft tanh limiter prevents clipping while keeping warm headroom
            val limited = tanh(rawMix * 1.25)
            outBuffer[i] = (limited * Short.MAX_VALUE)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()

            totalSamples++
        }
    }

    private fun synthesizeMusicSample(nightFactor: Float): Double {
        val barSamples = (sampleRate * 3.2).toInt().coerceAtLeast(1)
        val chordIdx = ((totalSamples / barSamples) % 4L).toInt()
        val posInBar = (totalSamples % barSamples).toDouble() / barSamples.toDouble()
        // Gentle breathing swell per bar
        val barEnv = 0.68 + 0.32 * sin(PI * posInBar)

        val currGain = sin(trackCrossfade * PI * 0.5)
        val currSig = sampleChordVoices(currentTrack, chordIdx, posInBar, voicePhasesA)

        val mixSig = if (trackCrossfade < 0.999f) {
            val prevGain = cos(trackCrossfade * PI * 0.5)
            val prevSig = sampleChordVoices(previousTrack, chordIdx, posInBar, voicePhasesB)
            currSig * currGain + prevSig * prevGain
        } else {
            currSig
        }

        // Subtle crystalline arpeggio shimmer on beats 0..3
        val chord = chordFrequencies(currentTrack, chordIdx)
        val arpIdx = ((totalSamples / (barSamples / 4)) % 4L).toInt()
        val arpPos = (totalSamples % (barSamples / 4)).toDouble() / (barSamples / 4).toDouble()
        val arpFreq = chord[arpIdx] * 2.0
        arpPhase = (arpPhase + (2.0 * PI * arpFreq / sampleRate)) % (2.0 * PI)
        val arpEnv = exp(-4.8 * arpPos) * (0.28 + 0.14 * (1f - nightFactor))
        val arpTone = sin(arpPhase) * arpEnv

        return (mixSig * barEnv + arpTone * 0.32)
    }

    private fun sampleChordVoices(
        track: MusicTrack,
        chordIdx: Int,
        posInBar: Double,
        phases: DoubleArray
    ): Double {
        val freqs = chordFrequencies(track, chordIdx)
        var sum = 0.0
        for (v in 0 until 4) {
            val f = freqs[v]
            phases[v] = (phases[v] + (2.0 * PI * f / sampleRate)) % (2.0 * PI)
            // Warm fundamental + gentle octave/third harmonic
            val osc = sin(phases[v]) * 0.80 + sin(phases[v] * 2.0) * 0.14 + sin(phases[v] * 0.5) * 0.06
            sum += osc
        }
        val bassFreq = freqs[0] * 0.5
        subPhase = (subPhase + (2.0 * PI * bassFreq / sampleRate)) % (2.0 * PI)
        val subEnv = 0.85 - 0.25 * posInBar
        val bass = sin(subPhase) * 0.42 * subEnv
        return (sum * 0.24) + bass
    }

    private data class CityAcousticParams(
        val droneHz: Double,
        val waveIntensity: Double,
        val urbanDensity: Double,
        val nightFactor: Float
    )

    private fun cityAcousticParams(cityId: String, timeOfDay: Float): CityAcousticParams {
        val nightFactor = if (timeOfDay > 0.5f) ((timeOfDay - 0.5f) * 2f).coerceIn(0f, 1f)
        else ((0.5f - timeOfDay) * 2f).coerceIn(0f, 1f)

        return when (cityId) {
            "mumbai" -> CityAcousticParams(73.42, 0.72, 0.75, nightFactor)
            "london" -> CityAcousticParams(65.41, 0.45, 0.82, nightFactor)
            "new_york" -> CityAcousticParams(82.41, 0.35, 0.92, nightFactor)
            "singapore" -> CityAcousticParams(77.78, 0.80, 0.68, nightFactor)
            "tokyo" -> CityAcousticParams(87.31, 0.32, 0.95, nightFactor)
            else -> CityAcousticParams(69.30, 0.88, 0.62, nightFactor) // dubai waterfront marina
        }
    }

    private fun synthesizeCityAmbienceSample(params: CityAcousticParams): Double {
        val tSec = totalSamples.toDouble() / sampleRate.toDouble()
        val white = nextNoise()

        // Waterfront wave wind LFO (~0.14 Hz swell)
        val waveLfo = 0.45 + 0.55 * (0.5 + 0.5 * sin(2.0 * PI * 0.14 * tSec))
        val windCutoff = 0.04 + 0.06 * waveLfo * params.waveIntensity
        lowPassWind += (white - lowPassWind) * windCutoff

        // Distant urban air texture
        val urbanTone = sin(2.0 * PI * params.droneHz * tSec) * (0.14 + 0.12 * params.urbanDensity) +
            sin(2.0 * PI * params.droneHz * 1.5 * tSec) * 0.05

        // Soft skyline chime shimmer
        val chimeCycle = (tSec * 0.35) % 1.0
        val chimeEnv = exp(-6.0 * chimeCycle) * 0.14
        val chimeHz = if ((tSec.toInt() % 2) == 0) 523.25 else 659.25
        chimePhase = (chimePhase + (2.0 * PI * chimeHz / sampleRate)) % (2.0 * PI)
        val chime = sin(chimePhase) * chimeEnv

        return (lowPassWind * (0.75 + 0.45 * params.waveIntensity) * waveLfo + urbanTone + chime)
    }

    private fun synthesizeBusinessAmbienceSample(businessCount: Int): Double {
        val tSec = totalSamples.toDouble() / sampleRate.toDouble()
        val white = nextNoise()

        // Band-limited gentle office / cafe / trading floor chatter murmur
        val hp = white - bandPassPrev
        bandPassPrev = white
        bandPassOut = bandPassOut * 0.84 + hp * 0.16

        val murmurMod = 0.5 + 0.5 * sin(2.0 * PI * 0.42 * tSec) * cos(2.0 * PI * 0.19 * tSec)
        chatterEnv += (murmurMod - chatterEnv) * 0.002
        val intensityScale = (0.45 + (businessCount.coerceAtMost(8) * 0.08))

        // Crisp subtle financial ticker / espresso counter rhythmic pings every ~1.4s
        val beatIdx = (tSec / 1.4).toLong()
        if (beatIdx != lastTickerBeat) {
            lastTickerBeat = beatIdx
            tickerEnv = 0.25 + (businessCount.coerceAtMost(6) * 0.04)
        }
        tickerEnv *= 0.9985
        val tickHz = if ((beatIdx % 2L) == 0L) 1180.0 else 1480.0
        tickerPhase = (tickerPhase + (2.0 * PI * tickHz / sampleRate)) % (2.0 * PI)
        val tick = sin(tickerPhase) * tickerEnv * 0.45

        // Warm office acoustic room tone
        val roomWarmth = sin(2.0 * PI * 110.0 * tSec) * 0.05

        return (bandPassOut * chatterEnv * 0.72 * intensityScale + tick + roomWarmth)
    }

    private fun nextNoise(): Double {
        rngState = (rngState * 1664525) + 1013904223
        val signed = rngState.toDouble() / Int.MAX_VALUE.toDouble()
        return signed.coerceIn(-1.0, 1.0)
    }

    companion object {
        fun chordFrequencies(track: MusicTrack, step: Int): DoubleArray {
            val s = step.mod(4)
            return when (track) {
                MusicTrack.MAIN_MENU -> when (s) {
                    0 -> doubleArrayOf(146.83, 220.00, 261.63, 329.63) // Dm9
                    1 -> doubleArrayOf(174.61, 220.00, 261.63, 329.63) // Fmaj7
                    2 -> doubleArrayOf(116.54, 174.61, 220.00, 293.66) // Bbmaj7
                    else -> doubleArrayOf(110.00, 164.81, 220.00, 277.18) // A7sus->A
                }
                MusicTrack.CITY_EXPLORATION -> when (s) {
                    0 -> doubleArrayOf(130.81, 196.00, 246.94, 293.66) // Cmaj9
                    1 -> doubleArrayOf(196.00, 246.94, 293.66, 369.99) // Gmaj7
                    2 -> doubleArrayOf(174.61, 261.63, 329.63, 392.00) // Fmaj9
                    else -> doubleArrayOf(164.81, 246.94, 293.66, 392.00) // Em7
                }
                MusicTrack.BUSINESS_MANAGEMENT -> when (s) {
                    0 -> doubleArrayOf(146.83, 220.00, 261.63, 349.23) // Dm7
                    1 -> doubleArrayOf(196.00, 246.94, 293.66, 349.23) // G7
                    2 -> doubleArrayOf(130.81, 196.00, 246.94, 329.63) // Cmaj7
                    else -> doubleArrayOf(110.00, 164.81, 220.00, 293.66) // Asus4
                }
                MusicTrack.HEADQUARTERS -> when (s) {
                    0 -> doubleArrayOf(110.00, 164.81, 207.65, 277.18) // Amaj7
                    1 -> doubleArrayOf(164.81, 207.65, 246.94, 329.63) // E6
                    2 -> doubleArrayOf(185.00, 220.00, 277.18, 369.99) // F#m7
                    else -> doubleArrayOf(146.83, 220.00, 277.18, 329.63) // Dmaj9
                }
                MusicTrack.CELEBRATION -> when (s) {
                    0 -> doubleArrayOf(196.00, 246.94, 293.66, 369.99) // Gmaj7
                    1 -> doubleArrayOf(185.00, 220.00, 293.66, 392.00) // D/F#
                    2 -> doubleArrayOf(164.81, 246.94, 293.66, 369.99) // Em9
                    else -> doubleArrayOf(130.81, 196.00, 246.94, 329.63) // Cmaj7
                }
            }
        }
    }
}

/**
 * Pure-Kotlin PCM waveform generator for Interface, Achievement, and Cinematic sound effects.
 */
object EmpireSfxSynthesizer {

    fun synthesizeEffect(effect: SoundEffect, gain: Float, sampleRate: Int = 22050): ShortArray {
        val clampedGain = gain.coerceIn(0f, 1f)
        if (clampedGain <= 0.001f) return ShortArray(0)

        return when (effect) {
            SoundEffect.TAP -> renderSequence(listOf(ToneSpec(760.0, 32, 0.25)), clampedGain, sampleRate)
            SoundEffect.SELECT -> renderSequence(listOf(ToneSpec(587.33, 42), ToneSpec(880.0, 68)), clampedGain, sampleRate)
            SoundEffect.TAB_SWITCH -> renderWhoosh(startHz = 340.0, endHz = 720.0, durationMs = 135, noiseMix = 0.35, gain = clampedGain * 0.72f, sampleRate = sampleRate)
            SoundEffect.SCREEN_TRANSITION -> renderWhoosh(startHz = 260.0, endHz = 590.0, durationMs = 210, noiseMix = 0.42, gain = clampedGain * 0.78f, sampleRate = sampleRate)
            SoundEffect.PURCHASE_SUCCESS -> renderSequence(
                listOf(ToneSpec(523.25, 65), ToneSpec(659.25, 65), ToneSpec(783.99, 80), ToneSpec(1046.50, 170)),
                clampedGain,
                sampleRate
            )
            SoundEffect.INSUFFICIENT_FUNDS -> renderSequence(
                listOf(ToneSpec(220.0, 85, 0.30), ToneSpec(164.81, 135, 0.25)),
                clampedGain,
                sampleRate
            )
            SoundEffect.REVENUE_COLLECT -> renderSequence(
                listOf(ToneSpec(880.0, 48), ToneSpec(1174.66, 60), ToneSpec(1567.98, 135)),
                clampedGain,
                sampleRate
            )
            SoundEffect.NOTIFICATION -> renderSequence(
                listOf(ToneSpec(783.99, 55), ToneSpec(1046.50, 110)),
                clampedGain * 0.85f,
                sampleRate
            )
            SoundEffect.LEVEL_UP -> renderSequence(
                listOf(
                    ToneSpec(440.0, 75),
                    ToneSpec(554.37, 75),
                    ToneSpec(659.25, 85),
                    ToneSpec(880.0, 110),
                    ToneSpec(1108.73, 240)
                ),
                clampedGain,
                sampleRate
            )
            SoundEffect.ACHIEVEMENT -> renderChordFanfare(
                notes = listOf(587.33, 739.99, 880.0, 1174.66, 1479.98),
                durationMs = 540,
                gain = clampedGain,
                sampleRate = sampleRate
            )
            SoundEffect.CINEMATIC_INTRO_WHOOSH -> renderCinematicSwell(
                bassStartHz = 82.0,
                bassEndHz = 44.0,
                chord = doubleArrayOf(220.0, 277.18, 329.63, 440.0),
                durationMs = 760,
                gain = clampedGain,
                sampleRate = sampleRate
            )
            SoundEffect.CINEMATIC_BUSINESS_OPEN -> renderCinematicSwell(
                bassStartHz = 110.0,
                bassEndHz = 55.0,
                chord = doubleArrayOf(261.63, 329.63, 392.00, 523.25),
                durationMs = 680,
                gain = clampedGain,
                sampleRate = sampleRate
            )
            SoundEffect.CINEMATIC_HQ_TRANSFORM -> renderCinematicSwell(
                bassStartHz = 98.0,
                bassEndHz = 49.0,
                chord = doubleArrayOf(293.66, 369.99, 440.00, 587.33),
                durationMs = 820,
                gain = clampedGain,
                sampleRate = sampleRate
            )
            SoundEffect.CINEMATIC_ACHIEVEMENT_BOOM -> renderCinematicSwell(
                bassStartHz = 130.0,
                bassEndHz = 58.0,
                chord = doubleArrayOf(329.63, 415.30, 493.88, 659.25),
                durationMs = 650,
                gain = clampedGain,
                sampleRate = sampleRate
            )
            SoundEffect.CINEMATIC_DISMISS -> renderWhoosh(
                startHz = 540.0,
                endHz = 210.0,
                durationMs = 200,
                noiseMix = 0.48,
                gain = clampedGain * 0.72f,
                sampleRate = sampleRate
            )
        }
    }

    private data class ToneSpec(val freqHz: Double, val durationMs: Int, val harmonicMix: Double = 0.28)

    private fun renderSequence(notes: List<ToneSpec>, gain: Float, sampleRate: Int): ShortArray {
        val total = notes.sumOf { (sampleRate * it.durationMs) / 1000 }
        if (total <= 0) return ShortArray(0)
        val out = ShortArray(total)
        var offset = 0
        for (n in notes) {
            val count = (sampleRate * n.durationMs) / 1000
            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                val env = exp(-4.2 * i / count.coerceAtLeast(1))
                val attack = (i / (count * 0.08 + 1.0)).coerceAtMost(1.0)
                val sig = (sin(2.0 * PI * n.freqHz * t) * (1.0 - n.harmonicMix) +
                    sin(4.0 * PI * n.freqHz * t) * n.harmonicMix) * env * attack
                out[offset + i] = scaleSample(sig * gain * 0.55)
            }
            offset += count
        }
        return out
    }

    private fun renderWhoosh(
        startHz: Double,
        endHz: Double,
        durationMs: Int,
        noiseMix: Double,
        gain: Float,
        sampleRate: Int
    ): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        if (count <= 0) return ShortArray(0)
        val out = ShortArray(count)
        var phase = 0.0
        var seed = 0x13572468
        var smoothNoise = 0.0
        for (i in 0 until count) {
            val p = i.toDouble() / count.toDouble()
            val freq = startHz + (endHz - startHz) * p
            phase = (phase + 2.0 * PI * freq / sampleRate) % (2.0 * PI)
            seed = (seed * 1664525) + 1013904223
            val white = seed.toDouble() / Int.MAX_VALUE.toDouble()
            smoothNoise += (white - smoothNoise) * (0.08 + 0.14 * sin(PI * p))
            val env = sin(PI * p) * exp(-1.2 * p)
            val sig = (sin(phase) * (1.0 - noiseMix) + smoothNoise * noiseMix) * env
            out[i] = scaleSample(sig * gain * 0.52)
        }
        return out
    }

    private fun renderChordFanfare(
        notes: List<Double>,
        durationMs: Int,
        gain: Float,
        sampleRate: Int
    ): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        if (count <= 0) return ShortArray(0)
        val out = ShortArray(count)
        for (i in 0 until count) {
            val p = i.toDouble() / count.toDouble()
            val t = i.toDouble() / sampleRate
            var mix = 0.0
            for (idx in notes.indices) {
                val onset = idx * 0.08
                if (p >= onset) {
                    val localP = (p - onset) / (1.0 - onset).coerceAtLeast(0.05)
                    val env = exp(-3.4 * localP) * (localP * 14.0).coerceAtMost(1.0)
                    mix += (sin(2.0 * PI * notes[idx] * t) * 0.78 + sin(4.0 * PI * notes[idx] * t) * 0.22) * env
                }
            }
            mix /= notes.size.coerceAtLeast(1)
            out[i] = scaleSample(mix * gain * 0.72)
        }
        return out
    }

    private fun renderCinematicSwell(
        bassStartHz: Double,
        bassEndHz: Double,
        chord: DoubleArray,
        durationMs: Int,
        gain: Float,
        sampleRate: Int
    ): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        if (count <= 0) return ShortArray(0)
        val out = ShortArray(count)
        var bassPhase = 0.0
        var seed = 0x7F31A295
        var airSmooth = 0.0

        for (i in 0 until count) {
            val p = i.toDouble() / count.toDouble()
            val t = i.toDouble() / sampleRate

            // Impact + descending sub drop
            val bassFreq = bassStartHz + (bassEndHz - bassStartHz) * (p * 1.6).coerceAtMost(1.0)
            bassPhase = (bassPhase + 2.0 * PI * bassFreq / sampleRate) % (2.0 * PI)
            val bassEnv = exp(-3.2 * p) * (p * 40.0).coerceAtMost(1.0)
            val bass = sin(bassPhase) * bassEnv * 0.65

            // Airy shimmer noise burst at attack
            seed = (seed * 1664525) + 1013904223
            val white = seed.toDouble() / Int.MAX_VALUE.toDouble()
            airSmooth += (white - airSmooth) * 0.14
            val airEnv = sin(PI * (p * 1.4).coerceAtMost(1.0)) * exp(-3.5 * p)
            val air = airSmooth * airEnv * 0.30

            // Orchestral harmonic bloom rising after impact
            val chordAttack = ((p - 0.04) * 5.5).coerceIn(0.0, 1.0)
            val chordDecay = exp(-2.1 * (p - 0.04).coerceAtLeast(0.0))
            var chordMix = 0.0
            for (f in chord) {
                chordMix += sin(2.0 * PI * f * t) * 0.72 + sin(4.0 * PI * f * t) * 0.18
            }
            chordMix /= chord.size.coerceAtLeast(1)

            val total = bass + air + chordMix * chordAttack * chordDecay * 0.65
            out[i] = scaleSample(total * gain * 0.68)
        }
        return out
    }

    private fun scaleSample(sample: Double): Short {
        val soft = tanh(sample * 1.15)
        return (soft * Short.MAX_VALUE)
            .toInt()
            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            .toShort()
    }
}
