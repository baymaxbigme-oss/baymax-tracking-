package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.model.AmbientType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

class AmbientAudioEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var playbackJob: Job? = null
    private var bellJob: Job? = null

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    @Volatile private var currentType: AmbientType = AmbientType.BROWN
    @Volatile private var currentVolume: Float = 0.45f
    @Volatile private var currentTone: Float = 0.60f

    fun updateParams(type: AmbientType, volumePercent: Int, tonePercent: Int) {
        val typeChanged = currentType != type
        currentType = type
        currentVolume = (volumePercent.coerceIn(0, 100) / 100f)
        currentTone = (tonePercent.coerceIn(10, 100) / 100f)
        if (typeChanged && _isPlaying.value) {
            start()
        }
    }

    fun toggle() {
        if (_isPlaying.value) stop() else start()
    }

    fun start() {
        stop()
        _isPlaying.value = true
        playbackJob = scope.launch {
            val sampleRate = 44100
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Exception) {
                _isPlaying.value = false
                return@launch
            }

            val framesPerWrite = 1024
            val pcm = ShortArray(framesPerWrite * 2)
            var lastBrown = 0.0
            var b0 = 0.0
            var b1 = 0.0
            var b2 = 0.0
            var lpLeft = 0.0
            var lpRight = 0.0
            var phaseL = 0.0
            var phaseR = 0.0
            val rand = Random(System.currentTimeMillis())

            try {
                track.play()
                while (isActive) {
                    val vol = currentVolume * 0.42
                    // 1-pole low-pass alpha mapped from tone (250Hz .. 3450Hz)
                    val cutoffHz = 250.0 + currentTone * 3200.0
                    val rc = 1.0 / (2.0 * PI * cutoffHz)
                    val dt = 1.0 / sampleRate
                    val alpha = dt / (rc + dt)

                    for (i in 0 until framesPerWrite) {
                        val sampleL: Double
                        val sampleR: Double
                        when (currentType) {
                            AmbientType.BROWN -> {
                                val w = rand.nextDouble() * 2.0 - 1.0
                                lastBrown = (lastBrown + 0.02 * w) / 1.02
                                val v = lastBrown * 2.6
                                sampleL = v
                                sampleR = v
                            }
                            AmbientType.PINK -> {
                                val w = rand.nextDouble() * 2.0 - 1.0
                                b0 = 0.99765 * b0 + w * 0.0990460
                                b1 = 0.96300 * b1 + w * 0.2965164
                                b2 = 0.57000 * b2 + w * 1.0526913
                                val v = (b0 + b1 + b2 + w * 0.1848) * 0.22
                                sampleL = v
                                sampleR = v
                            }
                            AmbientType.CAFE -> {
                                val w = (rand.nextDouble() * 2.0 - 1.0) * 0.28
                                sampleL = w
                                sampleR = w * 0.92
                            }
                            AmbientType.BINAURAL -> {
                                sampleL = sin(phaseL) * 0.55
                                sampleR = sin(phaseR) * 0.55
                                phaseL += 2.0 * PI * 200.0 / sampleRate
                                phaseR += 2.0 * PI * 210.0 / sampleRate
                                if (phaseL > 2.0 * PI) phaseL -= 2.0 * PI
                                if (phaseR > 2.0 * PI) phaseR -= 2.0 * PI
                            }
                        }

                        lpLeft += alpha * (sampleL - lpLeft)
                        lpRight += alpha * (sampleR - lpRight)

                        val outL = (lpLeft * vol * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                        val outR = (lpRight * vol * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                        pcm[i * 2] = outL
                        pcm[i * 2 + 1] = outR
                    }
                    track.write(pcm, 0, pcm.size)
                }
            } catch (_: Exception) {
            } finally {
                try {
                    track.pause()
                    track.flush()
                    track.stop()
                    track.release()
                } catch (_: Exception) {
                }
            }
        }
    }

    fun stop() {
        playbackJob?.cancel()
        playbackJob = null
        _isPlaying.value = false
    }

    fun playMeditationBell() {
        bellJob?.cancel()
        bellJob = scope.launch {
            val sampleRate = 44100
            val durationSec = 2.1
            val totalSamples = (sampleRate * durationSec).toInt()
            val pcm = ShortArray(totalSamples)
            for (i in 0 until totalSamples) {
                val t = i.toDouble() / sampleRate
                val attack = (t / 0.03).coerceAtMost(1.0)
                val decay = exp(-2.4 * t)
                val wave = (sin(2.0 * PI * 528.0 * t) * 0.7 + sin(2.0 * PI * 1056.0 * t) * 0.2) * attack * decay
                pcm[i] = (wave * 0.35 * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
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
            } catch (_: Exception) {
                return@launch
            }
            try {
                track.write(pcm, 0, pcm.size)
                track.play()
                kotlinx.coroutines.delay(2200)
            } catch (_: Exception) {
            } finally {
                try {
                    track.stop()
                    track.release()
                } catch (_: Exception) {
                }
            }
        }
    }

    fun release() {
        stop()
        bellJob?.cancel()
        scope.cancel()
    }
}
