package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaPlayer
import android.os.Build
import android.util.Log
import androidx.annotation.RawRes
import com.example.R
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

private const val TAG = "AhaVoicePlayer"
private const val ENVELOPE_BUCKET_MS = 20

enum class AhaVoiceLine(val label: String, @RawRes val resId: Int) {
    OPEN("Khai mạc!", R.raw.vo_aha_open),
    TEASE("Trêu đùa", R.raw.vo_aha_tease),
    CHEER("Cổ vũ!", R.raw.vo_aha_cheer),
    REWARD("Thưởng lớn", R.raw.vo_aha_reward),
    STORY("Cười thả ga", R.raw.vo_aha_laugh_story),
    SHY("Ngại ngùng", R.raw.vo_aha_shy),
    GASP("Đỏ mặt!", R.raw.vo_aha_blush_gasp),
    SOFT("Hoài niệm", R.raw.vo_aha_idle_soft)
}

data class VoiceSyncSample(
    val line: AhaVoiceLine?,
    val isPlaying: Boolean,
    val energy: Float,
    val progressFraction: Float
)

/**
 * Leak-free MediaPlayer + real-time 50Hz audio waveform envelope sampler for Aeon•Aha.
 * Decodes normalized PCM vocal amplitude envelopes once in the background so animation frames
 * can sample exact syllable peaks at 120fps without allocations or runtime permissions.
 */
class AhaVoicePlayer(
    private val context: Context,
    private val onPlayingChanged: (Boolean) -> Unit
) {
    @Volatile
    private var mediaPlayer: MediaPlayer? = null

    @Volatile
    private var preparedReady: Boolean = false

    @Volatile
    private var currentLine: AhaVoiceLine? = null

    @Volatile
    private var durationMs: Int = 1

    private val envelopeCache = ConcurrentHashMap<AhaVoiceLine, FloatArray>()
    private val executor = Executors.newSingleThreadExecutor()

    init {
        preloadEnvelopesAsync()
    }

    private fun preloadEnvelopesAsync() {
        executor.execute {
            for (line in AhaVoiceLine.entries) {
                if (!envelopeCache.containsKey(line)) {
                    extractEnvelope(line)?.let { env ->
                        envelopeCache[line] = env
                    }
                }
            }
        }
    }

    fun play(line: AhaVoiceLine) {
        stopInternal(notifyIdle = false)
        currentLine = line
        try {
            val afd = context.resources.openRawResourceFd(line.resId) ?: run {
                currentLine = null
                onPlayingChanged(false)
                return
            }
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                setOnCompletionListener {
                    stopInternal(notifyIdle = true)
                }
                setOnErrorListener { _, what, extra ->
                    Log.w(TAG, "Voice playback error for ${line.name}: what=$what extra=$extra")
                    stopInternal(notifyIdle = true)
                    true
                }
                setOnPreparedListener { mp ->
                    try {
                        durationMs = mp.duration.coerceAtLeast(1)
                        preparedReady = true
                        mp.start()
                        onPlayingChanged(true)
                    } catch (e: Exception) {
                        Log.w(TAG, "Voice start failed", e)
                        stopInternal(notifyIdle = true)
                    }
                }
                prepareAsync()
            }
            mediaPlayer = player
        } catch (e: Exception) {
            Log.w(TAG, "Failed to play voice line ${line.name}", e)
            stopInternal(notifyIdle = true)
        }
    }

    /**
     * Lock-free 60/120fps sampler called inside `withFrameNanos`.
     * Returns live normalized vocal amplitude (`0f..1f`) and playback progress (`0f..1f`)
     * directly from the `.ogg` audio waveform.
     */
    fun sampleLiveSync(fallbackTimeSec: Float): VoiceSyncSample {
        val player = mediaPlayer
        val line = currentLine
        if (player == null || !preparedReady || line == null) {
            return VoiceSyncSample(line = null, isPlaying = false, energy = 0f, progressFraction = 0f)
        }
        val posMs = try {
            if (!player.isPlaying) {
                return VoiceSyncSample(line = null, isPlaying = false, energy = 0f, progressFraction = 0f)
            }
            player.currentPosition.coerceAtLeast(0)
        } catch (_: IllegalStateException) {
            return VoiceSyncSample(line = null, isPlaying = false, energy = 0f, progressFraction = 0f)
        }

        val dur = durationMs.coerceAtLeast(1)
        val frac = (posMs.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
        val env = envelopeCache[line]
        val energy = if (env != null && env.isNotEmpty()) {
            val exactIdx = (posMs.toFloat() / ENVELOPE_BUCKET_MS.toFloat())
                .coerceIn(0f, (env.size - 1).toFloat())
            val i0 = exactIdx.toInt()
            val i1 = (i0 + 1).coerceAtMost(env.size - 1)
            val t = exactIdx - i0
            (env[i0] * (1f - t) + env[i1] * t).coerceIn(0f, 1f)
        } else {
            // Natural fallback cadence before background decode finishes (~10ms)
            (0.45f + 0.45f * abs(sin(fallbackTimeSec * 9.5f))).coerceIn(0f, 1f)
        }
        return VoiceSyncSample(
            line = line,
            isPlaying = true,
            energy = energy,
            progressFraction = frac
        )
    }

    fun stop() {
        stopInternal(notifyIdle = true)
    }

    fun release() {
        stopInternal(notifyIdle = true)
        runCatching { executor.shutdownNow() }
    }

    private fun stopInternal(notifyIdle: Boolean) {
        preparedReady = false
        currentLine = null
        val current = mediaPlayer
        mediaPlayer = null
        if (current != null) {
            runCatching {
                current.setOnCompletionListener(null)
                current.setOnErrorListener(null)
                current.setOnPreparedListener(null)
                if (current.isPlaying) {
                    current.stop()
                }
                current.release()
            }
        }
        if (notifyIdle) {
            onPlayingChanged(false)
        }
    }

    private fun extractEnvelope(line: AhaVoiceLine): FloatArray? {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        return try {
            val afd = context.resources.openRawResourceFd(line.resId) ?: return null
            afd.use {
                extractor.setDataSource(it.fileDescriptor, it.startOffset, it.length)
            }
            var audioTrack = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrack = i
                    format = fmt
                    break
                }
            }
            if (audioTrack < 0 || format == null) return null
            extractor.selectTrack(audioTrack)

            val mime = format.getString(MediaFormat.KEY_MIME) ?: return null
            var sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(8000)
            var channelCount = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceIn(1, 2)

            codec = MediaCodec.createDecoderByType(mime).apply {
                configure(format, null, null, 0)
                start()
            }

            val buckets = ArrayList<Float>(300)
            var samplesPerBucket = ((sampleRate * channelCount * ENVELOPE_BUCKET_MS) / 1000).coerceAtLeast(1)
            var bucketSumSq = 0.0
            var bucketCount = 0

            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false

            while (!outputDone) {
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(5_000)
                    if (inIdx >= 0) {
                        val buf = codec.getInputBuffer(inIdx)
                        if (buf != null) {
                            val size = extractor.readSampleData(buf, 0)
                            if (size < 0) {
                                codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                codec.queueInputBuffer(inIdx, 0, size, extractor.sampleTime, 0)
                                extractor.advance()
                            }
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(info, 5_000)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val outFmt = codec.outputFormat
                        if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            sampleRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(8000)
                        }
                        if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            channelCount = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceIn(1, 2)
                        }
                        samplesPerBucket = ((sampleRate * channelCount * ENVELOPE_BUCKET_MS) / 1000).coerceAtLeast(1)
                    }
                    outIdx >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        val isFloatPcm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
                            codec.outputFormat.containsKey(MediaFormat.KEY_PCM_ENCODING)
                        ) {
                            codec.outputFormat.getInteger(MediaFormat.KEY_PCM_ENCODING) == AudioFormat.ENCODING_PCM_FLOAT
                        } else {
                            false
                        }
                        if (outBuf != null && info.size > 0) {
                            outBuf.position(info.offset)
                            outBuf.limit(info.offset + info.size)
                            outBuf.order(ByteOrder.LITTLE_ENDIAN)
                            if (isFloatPcm) {
                                val fBuf = outBuf.asFloatBuffer()
                                while (fBuf.hasRemaining()) {
                                    val s = fBuf.get().toDouble()
                                    bucketSumSq += s * s
                                    bucketCount++
                                    if (bucketCount >= samplesPerBucket) {
                                        buckets.add(sqrt(bucketSumSq / bucketCount).toFloat())
                                        bucketSumSq = 0.0
                                        bucketCount = 0
                                    }
                                }
                            } else {
                                val sBuf = outBuf.asShortBuffer()
                                while (sBuf.hasRemaining()) {
                                    val s = sBuf.get() / 32768.0
                                    bucketSumSq += s * s
                                    bucketCount++
                                    if (bucketCount >= samplesPerBucket) {
                                        buckets.add(sqrt(bucketSumSq / bucketCount).toFloat())
                                        bucketSumSq = 0.0
                                        bucketCount = 0
                                    }
                                }
                            }
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                }
            }
            if (bucketCount > 0) {
                buckets.add(sqrt(bucketSumSq / bucketCount).toFloat())
            }
            if (buckets.isEmpty()) return null

            // Peak-normalize cleanly with gentle dynamic compression so soft whispers & loud laughs both animate expressively
            var maxRms = 0.05f
            for (v in buckets) {
                if (v > maxRms) maxRms = v
            }
            val result = FloatArray(buckets.size)
            for (i in buckets.indices) {
                val norm = (buckets[i] / maxRms).coerceIn(0f, 1f)
                result[i] = max(0f, sqrt(norm) * 0.92f)
            }
            result
        } catch (e: Throwable) {
            Log.w(TAG, "Envelope decode skipped for ${line.name}", e)
            null
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }
}
