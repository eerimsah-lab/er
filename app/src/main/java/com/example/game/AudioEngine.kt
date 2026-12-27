package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Real-time procedural PCM audio synthesizer for zero-dependency tactile FPS audio:
 * Unique weapon reports, reload slide rack, shell clink, crystal headshot chime,
 * slide whoosh, footsteps, explosions, valve steam hiss, and warm ambient sanctuary drone.
 */
class AudioEngine {
    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile var masterVolume: Float = 0.85f
    @Volatile var ambientEnabled: Boolean = true
    @Volatile private var ambientRunning = false
    private var ambientTrack: AudioTrack? = null

    private val cachedSfx = mutableMapOf<String, ShortArray>()

    init {
        scope.launch {
            prebake()
        }
    }

    private fun prebake() {
        cachedSfx["shot_SIYAH_9"] = synthShot(dur = 0.20f, baseFreq = 165f, noiseAmt = 0.72f, decay = 20f, metallic = 0.35f)
        cachedSfx["shot_KREMA_12"] = synthShot(dur = 0.36f, baseFreq = 92f, noiseAmt = 0.95f, decay = 11f, metallic = 0.18f)
        cachedSfx["shot_BAL_V4"] = synthShot(dur = 0.17f, baseFreq = 140f, noiseAmt = 0.78f, decay = 24f, metallic = 0.42f)
        cachedSfx["shot_KEHRIBAR"] = synthShot(dur = 0.42f, baseFreq = 260f, noiseAmt = 0.55f, decay = 8f, metallic = 0.85f, laser = true)
        cachedSfx["dry_fire"] = synthClick(freq = 1200f, dur = 0.045f)
        cachedSfx["reload"] = synthReload()
        cachedSfx["hit"] = synthTone(freq = 280f, endFreq = 140f, dur = 0.08f, gain = 0.45f)
        cachedSfx["headshot"] = synthHeadshot()
        cachedSfx["kill"] = synthTone(freq = 520f, endFreq = 880f, dur = 0.14f, gain = 0.5f)
        cachedSfx["slide"] = synthSlide()
        cachedSfx["step"] = synthStep()
        cachedSfx["land"] = synthTone(freq = 95f, endFreq = 42f, dur = 0.12f, gain = 0.42f)
        cachedSfx["explosion"] = synthExplosion()
        cachedSfx["damage"] = synthTone(freq = 120f, endFreq = 48f, dur = 0.18f, gain = 0.65f)
        cachedSfx["valve"] = synthValve()
        cachedSfx["pickup"] = synthChime(listOf(523f, 659f, 784f))
        cachedSfx["switch"] = synthClick(freq = 760f, dur = 0.06f)
        cachedSfx["victory"] = synthChime(listOf(293.66f, 369.99f, 440f, 587.33f, 739.99f), noteDur = 0.20f)
    }

    fun playWeaponShot(weapon: WeaponId) = playCached("shot_${weapon.name}", 0.92f)
    fun playDryFire() = playCached("dry_fire", 0.6f)
    fun playReload() = playCached("reload", 0.72f)
    fun playHit(headshot: Boolean, killed: Boolean) {
        if (headshot) playCached("headshot", 0.95f) else playCached("hit", 0.58f)
        if (killed && !headshot) playCached("kill", 0.52f)
    }
    fun playSlide() = playCached("slide", 0.68f)
    fun playStep() = playCached("step", 0.28f)
    fun playLand() = playCached("land", 0.45f)
    fun playExplosion() = playCached("explosion", 0.95f)
    fun playDamage() = playCached("damage", 0.8f)
    fun playValve() = playCached("valve", 0.78f)
    fun playPickup() = playCached("pickup", 0.68f)
    fun playWeaponSwitch() = playCached("switch", 0.5f)
    fun playVictory() = playCached("victory", 0.82f)

    private fun playCached(key: String, gain: Float) {
        val vol = (masterVolume * gain).coerceIn(0f, 1f)
        if (vol <= 0.01f) return
        val pcm = cachedSfx[key] ?: return
        scope.launch {
            try {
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
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.setVolume(vol)
                track.play()
                Thread.sleep((pcm.size * 1000L / sampleRate) + 40L)
                track.stop()
                track.release()
            } catch (_: Throwable) {
                // Safe silent guard on headless emulators
            }
        }
    }

    fun startAmbient() {
        if (!ambientEnabled || ambientRunning) return
        ambientRunning = true
        scope.launch {
            try {
                val bufSamples = sampleRate * 2
                val pcm = ShortArray(bufSamples)
                for (i in 0 until bufSamples) {
                    val t = i.toFloat() / sampleRate
                    val breath = 0.75f + 0.25f * sin(2f * PI.toFloat() * 0.5f * t)
                    val s = (sin(2f * PI.toFloat() * 73.42f * t) * 0.42f +
                        sin(2f * PI.toFloat() * 110.0f * t) * 0.28f +
                        sin(2f * PI.toFloat() * 146.83f * t) * 0.16f +
                        sin(2f * PI.toFloat() * 220.0f * t) * 0.08f) * breath * 0.18f
                    pcm[i] = (s * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                val track = AudioTrack.Builder()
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
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.setLoopPoints(0, pcm.size, -1)
                track.setVolume((masterVolume * 0.35f).coerceIn(0f, 1f))
                track.play()
                ambientTrack = track
            } catch (_: Throwable) {
                ambientRunning = false
            }
        }
    }

    fun stopAmbient() {
        ambientRunning = false
        try {
            ambientTrack?.stop()
            ambientTrack?.release()
        } catch (_: Throwable) {
        }
        ambientTrack = null
    }

    fun updateAmbientVolume() {
        if (!ambientEnabled) {
            stopAmbient()
            return
        }
        try {
            ambientTrack?.setVolume((masterVolume * 0.35f).coerceIn(0f, 1f))
        } catch (_: Throwable) {
        }
    }

    fun release() {
        stopAmbient()
        scope.cancel()
    }

    private fun synthShot(
        dur: Float,
        baseFreq: Float,
        noiseAmt: Float,
        decay: Float,
        metallic: Float,
        laser: Boolean = false,
    ): ShortArray {
        val n = (sampleRate * dur).toInt()
        val out = ShortArray(n)
        var phase = 0f
        var lp = 0f
        val rng = Random(baseFreq.toInt())
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * decay)
            val freq = if (laser) baseFreq * (1f + 3.2f * exp(-t * 14f)) else baseFreq * (0.4f + 1.8f * exp(-t * 36f))
            phase += 2f * PI.toFloat() * freq / sampleRate
            val body = sin(phase)
            val noise = rng.nextFloat() * 2f - 1f
            lp += 0.35f * (noise - lp)
            val crack = if (t < 0.015f) noise * (1f - t / 0.015f) * 0.9f else 0f
            val ring = sin(2f * PI.toFloat() * (if (laser) 1180f else 680f) * t) * exp(-t * 28f) * metallic
            val sample = (body * 0.7f + lp * noiseAmt + crack + ring * 0.3f) * env * 0.72f
            out[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthClick(freq: Float, dur: Float): ShortArray {
        val n = (sampleRate * dur).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val s = sin(2f * PI.toFloat() * freq * t) * exp(-t * 75f) * 0.55f
            out[i] = (s * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthReload(): ShortArray {
        val n = (sampleRate * 0.42f).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val s1 = if (t in 0.0f..0.06f) sin(2f * PI.toFloat() * 520f * t) * exp(-t * 60f) else 0f
            val s2 = if (t in 0.22f..0.38f) sin(2f * PI.toFloat() * (780f + (t - 0.22f) * 900f) * t) * exp(-(t - 0.22f) * 32f) else 0f
            val s = (s1 + s2) * 0.45f
            out[i] = (s * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthTone(freq: Float, endFreq: Float, dur: Float, gain: Float): ShortArray {
        val n = (sampleRate * dur).toInt()
        val out = ShortArray(n)
        var phase = 0f
        for (i in 0 until n) {
            val frac = i.toFloat() / n
            val f = freq + (endFreq - freq) * frac
            phase += 2f * PI.toFloat() * f / sampleRate
            val env = exp(-frac * 4.5f)
            val s = sin(phase) * env * gain
            out[i] = (s * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthHeadshot(): ShortArray {
        val n = (sampleRate * 0.24f).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 16f)
            val s = (sin(2f * PI.toFloat() * 1480f * t) * 0.55f +
                sin(2f * PI.toFloat() * 2220f * t) * 0.35f +
                sin(2f * PI.toFloat() * 880f * t) * 0.3f) * env * 0.52f
            out[i] = (s * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthSlide(): ShortArray {
        val n = (sampleRate * 0.48f).toInt()
        val out = ShortArray(n)
        var lp = 0f
        val rng = Random(123)
        for (i in 0 until n) {
            val frac = i.toFloat() / n
            val env = sin(frac * PI.toFloat()) * 0.5f
            val noise = rng.nextFloat() * 2f - 1f
            lp += (0.08f + frac * 0.14f) * (noise - lp)
            out[i] = (lp * env * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthStep(): ShortArray {
        val n = (sampleRate * 0.08f).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val s = sin(2f * PI.toFloat() * (110f - t * 650f).coerceAtLeast(45f) * t) * exp(-t * 42f) * 0.4f
            out[i] = (s * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthExplosion(): ShortArray {
        val n = (sampleRate * 0.78f).toInt()
        val out = ShortArray(n)
        var lp = 0f
        val rng = Random(77)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 4.5f)
            val noise = rng.nextFloat() * 2f - 1f
            lp += 0.14f * (noise - lp)
            val sub = sin(2f * PI.toFloat() * (68f * exp(-t * 2.5f) + 28f) * t)
            val s = (lp * 0.85f + sub * 0.75f) * env * 0.78f
            out[i] = (s * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthValve(): ShortArray {
        val n = (sampleRate * 0.65f).toInt()
        val out = ShortArray(n)
        val rng = Random(303)
        var hp = 0f
        var prev = 0f
        for (i in 0 until n) {
            val frac = i.toFloat() / n
            val noise = rng.nextFloat() * 2f - 1f
            hp = 0.85f * (hp + noise - prev)
            prev = noise
            val env = sin(frac * PI.toFloat())
            val clank = if (frac < 0.16f) sin(2f * PI.toFloat() * 440f * i / sampleRate) * exp(-frac * 25f) else 0f
            val s = (hp * 0.25f * env + clank * 0.45f)
            out[i] = (s * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthChime(freqs: List<Float>, noteDur: Float = 0.12f): ShortArray {
        val total = (sampleRate * (freqs.size * noteDur + 0.25f)).toInt()
        val out = ShortArray(total)
        freqs.forEachIndexed { idx, freq ->
            val start = (idx * noteDur * sampleRate).toInt()
            val len = ((noteDur + 0.25f) * sampleRate).toInt()
            for (j in 0 until len) {
                val pos = start + j
                if (pos >= total) break
                val t = j.toFloat() / sampleRate
                val s = sin(2f * PI.toFloat() * freq * t) * exp(-t * 6.5f) * 0.28f
                val v = out[pos] + (s * Short.MAX_VALUE).toInt()
                out[pos] = v.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }
        return out
    }
}
