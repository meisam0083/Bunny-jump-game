package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight procedural chiptune sound synthesizer using pre-rendered PCM buffers.
 * Single dedicated playback executor prevents sound stacking/doubling on restart.
 */
class ChiptuneAudioEngine(initialMuted: Boolean = false) {
    private val sampleRate = 22050
    private val muted = AtomicBoolean(initialMuted)
    private val released = AtomicBoolean(false)
    private val activeTrack = AtomicReference<AudioTrack?>(null)
    private val executor = Executors.newSingleThreadExecutor()

    private val jumpPcm by lazy { synthJump() }
    private val landPcm by lazy { synthLand() }
    private val springPcm by lazy { synthSpring() }
    private val coinPcm by lazy { synthCoin() }
    private val carrotPcm by lazy { synthCarrot() }
    private val squashPcm by lazy { synthSquash() }
    private val defeatPcm by lazy { synthDefeat() }
    private val newBestPcm by lazy { synthNewBest() }
    private val stagePcm by lazy { synthStageUp() }
    private val flapWarnPcm by lazy { synthFlapWarn() }

    private var lastJumpTimeMs = 0L
    private var lastLandTimeMs = 0L
    private var lastWarnTimeMs = 0L

    fun isMuted(): Boolean = muted.get()

    fun setMuted(value: Boolean) {
        muted.set(value)
        if (value) {
            stopCurrent()
        }
    }

    fun playJump() {
        val now = System.currentTimeMillis()
        if (now - lastJumpTimeMs < 55L) return
        lastJumpTimeMs = now
        play(jumpPcm, priority = false)
    }

    fun playLand() {
        val now = System.currentTimeMillis()
        if (now - lastLandTimeMs < 55L) return
        lastLandTimeMs = now
        play(landPcm, priority = false)
    }

    fun playSpring() = play(springPcm, priority = true)
    fun playCoin() = play(coinPcm, priority = false)
    fun playCarrot() = play(carrotPcm, priority = false)
    fun playSquash() = play(squashPcm, priority = true)
    fun playDefeat() = play(defeatPcm, priority = true)
    fun playNewBest() = play(newBestPcm, priority = true)
    fun playStageUp() = play(stagePcm, priority = false)

    fun playBirdWarning() {
        val now = System.currentTimeMillis()
        if (now - lastWarnTimeMs < 240L) return
        lastWarnTimeMs = now
        play(flapWarnPcm, priority = false)
    }

    fun stopCurrent() {
        activeTrack.getAndSet(null)?.let { track ->
            runCatching {
                track.pause()
                track.flush()
                track.stop()
                track.release()
            }
        }
    }

    fun release() {
        if (released.getAndSet(true)) return
        stopCurrent()
        executor.shutdownNow()
    }

    private fun play(pcm: ShortArray, priority: Boolean) {
        if (muted.get() || released.get()) return
        runCatching {
            executor.execute {
                if (muted.get() || released.get()) return@execute
                if (priority) {
                    stopCurrent()
                } else {
                    // Cleanly replace any old clip to prevent stacking/crackling
                    stopCurrent()
                }
                val byteSize = pcm.size * 2
                val track = runCatching {
                    AudioTrack.Builder()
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
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .setBufferSizeInBytes(byteSize)
                        .build()
                }.getOrNull() ?: return@execute

                activeTrack.set(track)
                runCatching {
                    track.write(pcm, 0, pcm.size)
                    track.play()
                }
            }
        }
    }

    private fun synthJump(): ShortArray {
        val n = (sampleRate * 0.13).toInt()
        val buf = ShortArray(n)
        var phase = 0.0
        for (i in 0 until n) {
            val t = i.toDouble() / n
            val freq = 260.0 + 460.0 * t * t.coerceAtMost(1.0)
            phase += freq / sampleRate
            val env = (1.0 - t) * (1.0 - t * 0.3)
            val square = if ((phase % 1.0) < 0.45) 0.55 else -0.55
            val tri = 2.0 * kotlin.math.abs(2.0 * (phase % 1.0) - 1.0) - 1.0
            val sample = (square * 0.4 + tri * 0.6) * env * 0.42
            buf[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return buf
    }

    private fun synthLand(): ShortArray {
        val n = (sampleRate * 0.065).toInt()
        val buf = ShortArray(n)
        var phase = 0.0
        val rng = Random(7)
        for (i in 0 until n) {
            val t = i.toDouble() / n
            val freq = 140.0 - 75.0 * t
            phase += freq / sampleRate
            val env = (1.0 - t) * (1.0 - t)
            val body = sin(2.0 * PI * phase)
            val thump = (rng.nextDouble() * 2.0 - 1.0) * 0.2
            buf[i] = ((body * 0.8 + thump) * env * 0.32 * Short.MAX_VALUE).toInt()
                .coerceIn(-32767, 32767).toShort()
        }
        return buf
    }

    private fun synthSpring(): ShortArray {
        val n = (sampleRate * 0.28).toInt()
        val buf = ShortArray(n)
        var phase = 0.0
        for (i in 0 until n) {
            val t = i.toDouble() / n
            val wob = sin(2.0 * PI * 26.0 * t) * (1.0 - t) * 140.0
            val freq = 240.0 + 760.0 * t + wob
            phase += freq / sampleRate
            val env = (1.0 - t * 0.85)
            val wave = if ((phase % 1.0) < 0.38) 0.7 else -0.7
            val tri = 2.0 * kotlin.math.abs(2.0 * (phase % 1.0) - 1.0) - 1.0
            buf[i] = ((wave * 0.45 + tri * 0.55) * env * 0.40 * Short.MAX_VALUE).toInt()
                .coerceIn(-32767, 32767).toShort()
        }
        return buf
    }

    private fun synthCoin(): ShortArray = synthNotes(
        listOf(987.77 to 0.055, 1318.51 to 0.11),
        volume = 0.34,
        duty = 0.5
    )

    private fun synthCarrot(): ShortArray = synthNotes(
        listOf(587.33 to 0.05, 783.99 to 0.05, 1046.50 to 0.11),
        volume = 0.34,
        duty = 0.4
    )

    private fun synthSquash(): ShortArray {
        val n = (sampleRate * 0.18).toInt()
        val buf = ShortArray(n)
        var phase = 0.0
        val rng = Random(42)
        for (i in 0 until n) {
            val t = i.toDouble() / n
            val env = (1.0 - t).let { it * it * 1.1 }.coerceAtMost(1.0)
            val freq = if (t < 0.35) 360.0 - 200.0 * (t / 0.35) else 260.0 + 520.0 * ((t - 0.35) / 0.65)
            phase += freq / sampleRate
            val pop = if ((phase % 1.0) < 0.5) 0.6 else -0.6
            val feather = if (t < 0.45) (rng.nextDouble() * 2.0 - 1.0) * (1.0 - t / 0.45) * 0.65 else 0.0
            buf[i] = ((pop * 0.65 + feather) * env * 0.42 * Short.MAX_VALUE).toInt()
                .coerceIn(-32767, 32767).toShort()
        }
        return buf
    }

    private fun synthDefeat(): ShortArray = synthNotes(
        listOf(440.0 to 0.11, 392.0 to 0.11, 329.63 to 0.13, 246.94 to 0.28),
        volume = 0.35,
        duty = 0.5
    )

    private fun synthNewBest(): ShortArray = synthNotes(
        listOf(523.25 to 0.07, 659.25 to 0.07, 783.99 to 0.07, 1046.50 to 0.18),
        volume = 0.35,
        duty = 0.45
    )

    private fun synthStageUp(): ShortArray = synthNotes(
        listOf(392.0 to 0.06, 523.25 to 0.06, 659.25 to 0.12),
        volume = 0.28,
        duty = 0.35
    )

    private fun synthFlapWarn(): ShortArray {
        val n = (sampleRate * 0.05).toInt()
        val buf = ShortArray(n)
        var phase = 0.0
        for (i in 0 until n) {
            val t = i.toDouble() / n
            val freq = 620.0 - 160.0 * t
            phase += freq / sampleRate
            val env = (1.0 - t) * 0.6
            val wave = if ((phase % 1.0) < 0.25) 0.5 else -0.5
            buf[i] = (wave * env * 0.22 * Short.MAX_VALUE).toInt()
                .coerceIn(-32767, 32767).toShort()
        }
        return buf
    }

    private fun synthNotes(
        notes: List<Pair<Double, Double>>,
        volume: Double,
        duty: Double
    ): ShortArray {
        val total = notes.sumOf { (sampleRate * it.second).toInt() }
        val buf = ShortArray(total)
        var idx = 0
        var phase = 0.0
        for ((freq, dur) in notes) {
            val len = (sampleRate * dur).toInt()
            for (i in 0 until len) {
                val t = i.toDouble() / len
                phase += freq / sampleRate
                val env = (1.0 - t * 0.65).coerceAtLeast(0.05) * (if (i < 35) i / 35.0 else 1.0)
                val wave = if ((phase % 1.0) < duty) 0.7 else -0.7
                val tri = 2.0 * kotlin.math.abs(2.0 * (phase % 1.0) - 1.0) - 1.0
                buf[idx++] = ((wave * 0.55 + tri * 0.45) * env * volume * Short.MAX_VALUE).toInt()
                    .coerceIn(-32767, 32767).toShort()
            }
        }
        return buf
    }
}
