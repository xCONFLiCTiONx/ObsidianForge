package cc.xconflictionx.obsidianforge.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import cc.xconflictionx.obsidianforge.model.SoundSettings
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure Kotlin real-time PCM audio synthesizer for Obsidian Forge.
 * Starts MUTED by default and produces zero audio until unmuted by the user.
 */
class SoundEngine {
    private val sampleRate = 22050
    private val sfxExecutor = Executors.newSingleThreadExecutor()
    private val ambientRunning = AtomicBoolean(false)
    private var ambientThread: Thread? = null

    @Volatile
    private var settings: SoundSettings = SoundSettings(isMuted = true)

    @Volatile
    private var isAppActive: Boolean = true

    fun updateSettings(newSettings: SoundSettings) {
        val prevMuted = settings.isMuted
        val prevAmbient = settings.ambientVolume
        settings = newSettings

        val shouldRunAmbient = !newSettings.isMuted &&
            newSettings.masterVolume > 0.01f &&
            newSettings.ambientVolume > 0.01f &&
            isAppActive

        if (shouldRunAmbient && !ambientRunning.get()) {
            startAmbientLoop()
        } else if (!shouldRunAmbient && ambientRunning.get()) {
            stopAmbientLoop()
        } else if (prevMuted != newSettings.isMuted || prevAmbient != newSettings.ambientVolume) {
            // Running loop reads settings dynamically on each buffer chunk
        }
    }

    fun onResume() {
        isAppActive = true
        updateSettings(settings)
    }

    fun onPause() {
        isAppActive = false
        stopAmbientLoop()
    }

    fun release() {
        isAppActive = false
        stopAmbientLoop()
        sfxExecutor.shutdownNow()
    }

    private fun effectiveSfxGain(): Float {
        val s = settings
        if (s.isMuted) return 0f
        return (s.masterVolume * s.sfxVolume).coerceIn(0f, 1f)
    }

    fun playStrike(isCrit: Boolean) {
        val gain = effectiveSfxGain()
        if (gain <= 0.005f) return
        sfxExecutor.execute {
            val durationSec = if (isCrit) 0.16 else 0.095
            val count = (sampleRate * durationSec).toInt()
            val samples = ShortArray(count)
            val baseFreq = if (isCrit) 740.0 else (340.0 + Random.nextDouble(-35.0, 35.0))
            val overtone = if (isCrit) 1480.0 else baseFreq * 2.15
            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                val env = exp(-t * if (isCrit) 22.0 else 36.0)
                val clickNoise = (Random.nextDouble() * 2.0 - 1.0) * exp(-t * 95.0) * 0.45
                val tone = sin(2.0 * PI * baseFreq * t) * 0.65 +
                    sin(2.0 * PI * overtone * t) * 0.35
                val sample = (tone * env + clickNoise) * gain * 0.52
                samples[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
            }
            playPcm(samples)
        }
    }

    fun playVeinShatter() {
        val gain = effectiveSfxGain()
        if (gain <= 0.005f) return
        sfxExecutor.execute {
            val durationSec = 0.42
            val count = (sampleRate * durationSec).toInt()
            val samples = ShortArray(count)
            val freqs = doubleArrayOf(220.0, 440.0, 659.25, 880.0)
            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                val thud = sin(2.0 * PI * (110.0 - 55.0 * t) * t) * exp(-t * 12.0) * 0.6
                var chime = 0.0
                for (n in freqs.indices) {
                    val onset = n * 0.045
                    if (t >= onset) {
                        val dt = t - onset
                        chime += sin(2.0 * PI * freqs[n] * dt) * exp(-dt * 10.5) * 0.22
                    }
                }
                val crumble = (Random.nextDouble() * 2.0 - 1.0) * exp(-t * 16.0) * 0.25
                val sample = (thud + chime + crumble) * gain * 0.62
                samples[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
            }
            playPcm(samples)
        }
    }

    fun playForgeRelic() {
        val gain = effectiveSfxGain()
        if (gain <= 0.005f) return
        sfxExecutor.execute {
            val durationSec = 0.78
            val count = (sampleRate * durationSec).toInt()
            val samples = ShortArray(count)
            val chord = doubleArrayOf(261.63, 329.63, 392.00, 523.25, 659.25)
            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                // Heavy metallic anvil strike at t=0
                val anvil = (sin(2.0 * PI * 587.33 * t) + 0.5 * sin(2.0 * PI * 1174.66 * t)) *
                    exp(-t * 14.0) * 0.45
                // Warm rising harmonic chord
                var harmonic = 0.0
                for (n in chord.indices) {
                    val onset = 0.06 + n * 0.055
                    if (t >= onset) {
                        val dt = t - onset
                        harmonic += sin(2.0 * PI * chord[n] * dt) * exp(-dt * 3.8) * 0.22
                    }
                }
                val sample = (anvil + harmonic) * gain * 0.65
                samples[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
            }
            playPcm(samples)
        }
    }

    fun playUpgrade() {
        val gain = effectiveSfxGain()
        if (gain <= 0.005f) return
        sfxExecutor.execute {
            val durationSec = 0.24
            val count = (sampleRate * durationSec).toInt()
            val samples = ShortArray(count)
            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                val f = if (t < 0.09) 440.0 else 659.25
                val localT = if (t < 0.09) t else t - 0.09
                val env = exp(-localT * 18.0)
                val sample = sin(2.0 * PI * f * localT) * env * gain * 0.45
                samples[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
            }
            playPcm(samples)
        }
    }

    fun playMarketSale() {
        val gain = effectiveSfxGain()
        if (gain <= 0.005f) return
        sfxExecutor.execute {
            val durationSec = 0.30
            val count = (sampleRate * durationSec).toInt()
            val samples = ShortArray(count)
            val notes = doubleArrayOf(587.33, 880.0, 1174.66)
            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                var tone = 0.0
                for (n in notes.indices) {
                    val onset = n * 0.055
                    if (t >= onset) {
                        val dt = t - onset
                        tone += sin(2.0 * PI * notes[n] * dt) * exp(-dt * 14.0) * 0.32
                    }
                }
                val sample = tone * gain * 0.55
                samples[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
            }
            playPcm(samples)
        }
    }

    fun playOverdrive() {
        val gain = effectiveSfxGain()
        if (gain <= 0.005f) return
        sfxExecutor.execute {
            val durationSec = 0.45
            val count = (sampleRate * durationSec).toInt()
            val samples = ShortArray(count)
            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                val freq = 180.0 + 720.0 * (t / durationSec)
                val env = (1.0 - exp(-t * 25.0)) * exp(-t * 4.5)
                val sample = (sin(2.0 * PI * freq * t) * 0.7 + sin(2.0 * PI * freq * 1.5 * t) * 0.3) * env * gain * 0.5
                samples[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
            }
            playPcm(samples)
        }
    }

    fun playTestChime() {
        playForgeRelic()
    }

    private fun playPcm(samples: ShortArray) {
        try {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val bufferBytes = maxOf(minBuf, samples.size * 2)
            val track = AudioTrack.Builder()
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
                .setBufferSizeInBytes(bufferBytes)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(samples, 0, samples.size)
            track.play()
            val sleepMs = ((samples.size.toDouble() / sampleRate) * 1000.0).toLong() + 40L
            Thread.sleep(sleepMs)
            track.stop()
            track.release()
        } catch (_: Throwable) {
            // Audio device unavailable or interrupted; fail silently
        }
    }

    private fun startAmbientLoop() {
        if (!ambientRunning.compareAndSet(false, true)) return
        ambientThread = Thread {
            var track: AudioTrack? = null
            try {
                val chunkSamples = sampleRate / 5 // 200ms chunks
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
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
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(maxOf(minBuf, chunkSamples * 4))
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                track.play()
                val buf = ShortArray(chunkSamples)
                var phase1 = 0.0
                var phase2 = 0.0
                var lfoPhase = 0.0
                val step1 = 2.0 * PI * 55.0 / sampleRate
                val step2 = 2.0 * PI * 82.41 / sampleRate
                val lfoStep = 2.0 * PI * 0.18 / sampleRate

                while (ambientRunning.get() && !Thread.currentThread().isInterrupted) {
                    val s = settings
                    val gain = if (s.isMuted || !isAppActive) {
                        0f
                    } else {
                        (s.masterVolume * s.ambientVolume * 0.22f).coerceIn(0f, 0.25f)
                    }
                    for (i in 0 until chunkSamples) {
                        val swell = 0.7 + 0.3 * sin(lfoPhase)
                        val wave = (sin(phase1) * 0.65 + sin(phase2) * 0.35) * swell * gain
                        buf[i] = (wave.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
                        phase1 += step1
                        phase2 += step2
                        lfoPhase += lfoStep
                    }
                    if (phase1 > 2.0 * PI) phase1 %= (2.0 * PI)
                    if (phase2 > 2.0 * PI) phase2 %= (2.0 * PI)
                    if (lfoPhase > 2.0 * PI) lfoPhase %= (2.0 * PI)
                    track.write(buf, 0, chunkSamples)
                }
            } catch (_: Throwable) {
                // Ignore audio interruption
            } finally {
                try {
                    track?.stop()
                    track?.release()
                } catch (_: Throwable) {
                }
                ambientRunning.set(false)
            }
        }.apply {
            name = "ObsidianForge-Ambient"
            isDaemon = true
            start()
        }
    }

    private fun stopAmbientLoop() {
        ambientRunning.set(false)
        ambientThread?.interrupt()
        ambientThread = null
    }
}
