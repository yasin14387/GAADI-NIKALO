package com.example

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * 100% offline procedural PCM sound synthesizer using Android AudioTrack.
 * Generates crisp SFX for every action plus an optional soft music loop (OFF by default).
 * Starts producing audio only after the first user tap and pauses cleanly on app background.
 */
class SoundEngine {
  private val sampleRate = 22050
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

  @Volatile var soundEnabled: Boolean = true
  @Volatile var musicEnabled: Boolean = false
  @Volatile private var unlocked: Boolean = false
  @Volatile private var paused: Boolean = false

  private var musicJob: Job? = null
  private val pentatonic = doubleArrayOf(261.63, 293.66, 329.63, 392.0, 440.0, 523.25, 587.33, 659.25)
  private val melody = intArrayOf(0, 2, 4, 2, 5, 4, 3, 2, 1, 3, 4, 5, 4, 2, 1, 0)

  fun unlock() {
    if (!unlocked) {
      unlocked = true
      syncMusic()
    }
  }

  fun setPaused(isPaused: Boolean) {
    paused = isPaused
    syncMusic()
  }

  fun updateSettings(sound: Boolean, music: Boolean) {
    soundEnabled = sound
    musicEnabled = music
    syncMusic()
  }

  private fun syncMusic() {
    if (unlocked && !paused && musicEnabled) {
      if (musicJob?.isActive != true) {
        musicJob = scope.launch {
          var step = 0
          while (isActive && !paused && musicEnabled) {
            val freq = pentatonic[melody[step % melody.size]]
            val pcm = synthesizeSweep(freq, freq, 220, 0.055, wave = 0)
            playPcm(pcm)
            step++
            delay(340L)
          }
        }
      }
    } else {
      musicJob?.cancel()
      musicJob = null
    }
  }

  fun playTap() = playIfReady {
    playPcm(synthesizeSweep(520.0, 740.0, 65, 0.22, wave = 1))
  }

  fun playCarStart() = playIfReady {
    playPcm(synthesizeSweep(170.0, 360.0, 145, 0.19, wave = 1))
  }

  fun playCarExit() = playIfReady {
    playPcm(synthesizeSweep(380.0, 760.0, 175, 0.20, wave = 0))
  }

  fun playBumpHonk() = playIfReady {
    // Low bump thud + realistic dual-tone car horn
    val thud = synthesizeSweep(130.0, 50.0, 100, 0.32, wave = 0)
    val honk = synthesizeDualTone(392.0, 494.0, 170, 0.20)
    playPcm(mix(thud, honk, offsetMs = 25))
  }

  fun playGateOpen() = playIfReady {
    val notes = doubleArrayOf(523.25, 659.25, 783.99, 1046.5)
    playPcm(synthesizeArpeggio(notes, 90, 0.22))
  }

  fun playTowLift() = playIfReady {
    playPcm(synthesizeSweep(260.0, 880.0, 280, 0.22, wave = 0))
  }

  fun playHint() = playIfReady {
    val notes = doubleArrayOf(880.0, 1174.66, 1567.98)
    playPcm(synthesizeArpeggio(notes, 75, 0.20))
  }

  fun playCoin() = playIfReady {
    val notes = doubleArrayOf(987.77, 1318.51, 1760.0)
    playPcm(synthesizeArpeggio(notes, 65, 0.20))
  }

  fun playWin() = playIfReady {
    val notes = doubleArrayOf(523.25, 659.25, 783.99, 1046.5, 1318.51)
    playPcm(synthesizeArpeggio(notes, 100, 0.24))
  }

  fun playLose() = playIfReady {
    val notes = doubleArrayOf(392.0, 349.23, 311.13, 261.63)
    playPcm(synthesizeArpeggio(notes, 120, 0.22))
  }

  private fun playIfReady(block: () -> Unit) {
    if (!unlocked || paused || !soundEnabled) return
    scope.launch {
      try {
        block()
      } catch (_err: Exception) {
        // Ignore audio hardware failures gracefully
      }
    }
  }

  private fun synthesizeSweep(
    startFreq: Double,
    endFreq: Double,
    durationMs: Int,
    gain: Double,
    wave: Int, // 0 = sine, 1 = triangle
  ): ShortArray {
    val count = (sampleRate * durationMs) / 1000
    val out = ShortArray(count)
    var phase = 0.0
    for (i in 0 until count) {
      val t = i.toDouble() / count
      val freq = startFreq + (endFreq - startFreq) * t
      phase += 2.0 * PI * freq / sampleRate
      val sample = if (wave == 1) {
        val norm = (phase / (2.0 * PI)) % 1.0
        1.0 - 4.0 * kotlin.math.abs(norm - 0.5)
      } else {
        sin(phase)
      }
      val attack = (i.toDouble() / (sampleRate * 0.012)).coerceAtMost(1.0)
      val env = attack * exp(-3.4 * t)
      out[i] = (sample * env * gain * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
    }
    return out
  }

  private fun synthesizeDualTone(f1: Double, f2: Double, durationMs: Int, gain: Double): ShortArray {
    val count = (sampleRate * durationMs) / 1000
    val out = ShortArray(count)
    for (i in 0 until count) {
      val t = i.toDouble() / count
      val s1 = sin(2.0 * PI * f1 * i / sampleRate)
      val s2 = sin(2.0 * PI * f2 * i / sampleRate)
      val harmonic = 0.35 * sin(4.0 * PI * f1 * i / sampleRate)
      val env = (i.toDouble() / 180.0).coerceAtMost(1.0) * (1.0 - t * 0.65)
      val v = ((s1 + s2 + harmonic) / 2.35) * env * gain
      out[i] = (v * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
    }
    return out
  }

  private fun synthesizeArpeggio(freqs: DoubleArray, noteMs: Int, gain: Double): ShortArray {
    val noteSamples = (sampleRate * noteMs) / 1000
    val total = noteSamples * freqs.size + (sampleRate * 90) / 1000
    val out = ShortArray(total)
    for (n in freqs.indices) {
      val seg = synthesizeSweep(freqs[n], freqs[n] * 1.01, noteMs + 70, gain, wave = 1)
      val offset = n * noteSamples
      for (i in seg.indices) {
        val idx = offset + i
        if (idx < out.size) {
          out[idx] = (out[idx] + seg[i]).coerceIn(-32767, 32767).toShort()
        }
      }
    }
    return out
  }

  private fun mix(a: ShortArray, b: ShortArray, offsetMs: Int): ShortArray {
    val offset = (sampleRate * offsetMs) / 1000
    val out = ShortArray(maxOf(a.size, offset + b.size))
    for (i in a.indices) out[i] = a[i]
    for (i in b.indices) {
      val idx = offset + i
      out[idx] = (out[idx] + b[i]).coerceIn(-32767, 32767).toShort()
    }
    return out
  }

  private fun playPcm(pcm: ShortArray) {
    if (pcm.isEmpty()) return
    val bytes = pcm.size * 2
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
      .setBufferSizeInBytes(bytes)
      .setTransferMode(AudioTrack.MODE_STATIC)
      .build()

    try {
      track.write(pcm, 0, pcm.size)
      track.play()
      val waitMs = (pcm.size * 1000L) / sampleRate + 40L
      Thread.sleep(waitMs)
    } catch (_err: Exception) {
      // Ignore interruption or audio track disposal
    } finally {
      try {
        track.stop()
      } catch (_err: Exception) {
      }
      track.release()
    }
  }

  fun release() {
    musicJob?.cancel()
    musicJob = null
  }
}
