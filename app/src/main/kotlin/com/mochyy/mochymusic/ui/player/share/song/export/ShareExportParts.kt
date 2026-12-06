// ShareExportParts.kt

package com.mochyy.mochymusic.ui.player.share.song.export

import android.media.MediaCodecList
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.compose.runtime.MutableLongState
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.exoplayer.drm.DrmSessionManagerProvider
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.math.min

// the song comes in and goes out softly instead of starting and stopping mid-note
private const val FadeInMs = 250L
private const val FadeOutMs = 700L

// what this phone's h264 encoders can take; videos encode on their side, so 9:16 is asked as 16:9
internal object ShareEncoders {
    private val cache = HashMap<Pair<ShareQuality, Int>, Boolean>()

    @Synchronized
    fun canEncode(quality: ShareQuality, fps: Int): Boolean = cache.getOrPut(quality to fps) {
        runCatching {
            MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos.any { info ->
                info.isEncoder && info.supportedTypes.any { it.equals(MimeTypes.VIDEO_H264, ignoreCase = true) } &&
                    runCatching {
                        // an audio-only or odd codec has no video capabilities; it just can't encode this
                        val video = info.getCapabilitiesForType(MimeTypes.VIDEO_H264).videoCapabilities ?: return@runCatching false
                        video.areSizeAndRateSupported(quality.height, quality.width, fps.toDouble()) ||
                            video.areSizeAndRateSupported(quality.width, quality.height, fps.toDouble())
                    }.getOrDefault(false)
            }
        }.getOrDefault(false)
    }

    // 4k when the phone can encode it at all, the smoothest frame rate it can manage at that size
    fun bestVideoQuality(): ShareQuality = if (canEncode(ShareQuality.UltraHd, 30)) ShareQuality.UltraHd else ShareQuality.FullHd

    fun frameRateFor(quality: ShareQuality): Int = if (canEncode(quality, 60)) 60 else 30

    fun bitrateFor(quality: ShareQuality, fps: Int): Int = when (quality) {
        ShareQuality.UltraHd -> shareBitrate(fps, 45_000_000, 60_000_000, 90_000_000)
        ShareQuality.FullHd -> shareBitrate(fps, 14_000_000, 20_000_000, 30_000_000)
    }
}

/**
 * The bitrate for any frame rate: exactly [at30]/[at60]/[at120] at those rates, straight lines in between, never
 * below [at30] (a low rate never loses quality) and rising in proportion above 120.
 */
internal fun shareBitrate(fps: Int, at30: Int, at60: Int, at120: Int): Int = when {
    fps <= 30 -> at30
    fps <= 60 -> at30 + ((at60 - at30).toLong() * (fps - 30) / 30).toInt()
    fps <= 120 -> at60 + ((at120 - at60).toLong() * (fps - 60) / 60).toInt()
    else -> (at120.toLong() * fps / 120).toInt()
}

/** the frame rates the send page offers */
internal val ShareFrameRates = listOf(24, 30, 60, 120)

/** how many frames a window of [lengthMs] needs at [fps]; rounds up so the window's last moment gets a frame */
internal fun exportFrameCount(lengthMs: Long, fps: Int): Long =
    ((lengthMs.coerceAtLeast(0L) * fps + 999L) / 1000L).coerceAtLeast(1L)

/** the window time a frame at [presentationTimeUs] shows, kept inside a window of [lengthMs] */
internal fun exportPlayheadMs(presentationTimeUs: Long, lengthMs: Long): Long =
    (presentationTimeUs / 1000L).coerceIn(0L, (lengthMs - 1L).coerceAtLeast(0L))

/** when frame [index] is shown at [fps], in microseconds */
internal fun exportFrameTimeUs(index: Long, fps: Int): Long = index * 1_000_000L / fps

// the song through the app's own stream lookup and cache, every video through plain http
internal class ShareMediaSources(
    private val songId: String,
    private val song: MediaSource.Factory,
    private val web: MediaSource.Factory,
) : MediaSource.Factory {
    override fun setDrmSessionManagerProvider(drmSessionManagerProvider: DrmSessionManagerProvider): MediaSource.Factory = apply {
        song.setDrmSessionManagerProvider(drmSessionManagerProvider)
        web.setDrmSessionManagerProvider(drmSessionManagerProvider)
    }

    override fun setLoadErrorHandlingPolicy(loadErrorHandlingPolicy: LoadErrorHandlingPolicy): MediaSource.Factory = apply {
        song.setLoadErrorHandlingPolicy(loadErrorHandlingPolicy)
        web.setLoadErrorHandlingPolicy(loadErrorHandlingPolicy)
    }

    override fun getSupportedTypes(): IntArray = (song.supportedTypes.toSet() + web.supportedTypes.toSet()).toIntArray()

    override fun createMediaSource(mediaItem: MediaItem): MediaSource =
        if (mediaItem.mediaId == songId) song.createMediaSource(mediaItem) else web.createMediaSource(mediaItem)
}

// hands the gl thread each frame of the card, drawn on the main thread for exactly that moment
internal class ExportFrames(
    private val frames: OffscreenFrames,
    private val playhead: MutableLongState,
    private val startMs: Long,
    private val job: ShareExportJob,
    private val totalFrames: Long,
    private val lengthMs: Long = Long.MAX_VALUE,
) {
    private val main = Handler(Looper.getMainLooper())
    private var lastPtsUs = -1L
    private var drawn = 0L
    private var failed = 0
    private var firstDrawNanos = 0L
    private var lastDrawNanos = 0L

    // called on the gl thread; waits in short steps so a cancel always gets through
    fun frameAt(presentationTimeUs: Long): FrameImage? {
        if (job.cancelled) return null
        val done = CountDownLatch(1)
        var result: FrameImage? = null
        main.post {
            frames.scope.launch(start = CoroutineStart.UNDISPATCHED) {
                result = runCatching { draw(presentationTimeUs) }
                    .onFailure {
                        if (failed == 0) Log.e("SongShare", "Couldn't draw the share's frame at $presentationTimeUs us", it)
                        failed++
                    }
                    // the frame before stands in, so the card stays in the video instead of blinking out
                    .getOrElse { frames.lastFrame }
                done.countDown()
            }
        }
        while (!done.await(100, TimeUnit.MILLISECONDS)) {
            if (job.cancelled) return null
        }
        return result
    }

    // how fast frames were drawn, so an export's time can be measured before the pipeline is changed
    fun summary(): String {
        val seconds = (lastDrawNanos - firstDrawNanos) / 1e9
        val rate = if (seconds > 0.0) drawn / seconds else 0.0
        val perFrameMs = if (drawn > 0) seconds * 1000.0 / drawn else 0.0
        return "handed over $drawn frames, $failed failed to draw, %.1f frames/s drawn, %.1f ms per frame".format(rate, perFrameMs)
    }

    private suspend fun draw(presentationTimeUs: Long): FrameImage {
        val stepMs = if (lastPtsUs < 0L) 0.0 else (presentationTimeUs - lastPtsUs) / 1000.0
        lastPtsUs = presentationTimeUs
        if (firstDrawNanos == 0L) firstDrawNanos = System.nanoTime()
        // never past the window's last moment, so the final frames always show the picked range
        playhead.longValue = startMs + exportPlayheadMs(presentationTimeUs, lengthMs)
        frames.advance(stepMs)
        val frame = frames.capture()
        lastDrawNanos = System.nanoTime()
        drawn++
        job.progress = min(1f, drawn.toFloat() / totalFrames)
        return frame
    }
}

// a short fade at both ends of the clip, so the song doesn't start or stop mid-note
internal class ShareAudioFade(private val lengthMs: Long) : BaseAudioProcessor() {
    private var sampleRate = 0
    private var channels = 0
    private var encoding = C.ENCODING_INVALID
    private var frame = 0L

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT && inputAudioFormat.encoding != C.ENCODING_PCM_FLOAT) {
            throw AudioProcessor.UnhandledAudioFormatException(inputAudioFormat)
        }
        sampleRate = inputAudioFormat.sampleRate
        channels = inputAudioFormat.channelCount
        encoding = inputAudioFormat.encoding
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val input = inputBuffer.order(ByteOrder.nativeOrder())
        val sampleBytes = if (encoding == C.ENCODING_PCM_FLOAT) 4 else 2
        val frameBytes = sampleBytes * channels.coerceAtLeast(1)
        val frames = input.remaining() / frameBytes
        val output = replaceOutputBuffer(frames * frameBytes)
        val fadeIn = (sampleRate * FadeInMs / 1000L).coerceAtLeast(1L)
        val fadeOut = (sampleRate * FadeOutMs / 1000L).coerceAtLeast(1L)
        val total = sampleRate * lengthMs / 1000L
        repeat(frames) {
            val gain = minOf(1f, frame.toFloat() / fadeIn, (total - frame).toFloat() / fadeOut).coerceIn(0f, 1f)
            repeat(channels) {
                if (encoding == C.ENCODING_PCM_FLOAT) {
                    output.putFloat(input.float * gain)
                } else {
                    output.putShort((input.short * gain).toInt().toShort())
                }
            }
            frame++
        }
        input.position(input.limit())
        output.flip()
    }

    override fun onFlush() {
        frame = 0L
    }
}
