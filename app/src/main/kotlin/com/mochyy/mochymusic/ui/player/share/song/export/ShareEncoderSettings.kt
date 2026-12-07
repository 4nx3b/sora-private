// ShareEncoderSettings.kt
// Steady-quality encoder settings for long share exports, and an honest support answer for a size and frame rate.
// Media3 1.7.1's VideoEncoderSettings takes VBR or CBR only, a keyframe interval, and performance parameters;
// its profile/level is ignored for H.264 with DefaultEncoderFactory, so none is asked for here.

package com.mochyy.mochymusic.ui.player.share.song.export

import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.os.Build

/** how sure this phone is about encoding a size at a frame rate */
internal enum class ShareSupport { Confirmed, Unconfirmed, Impossible }

/**
 * Confirmed when the encoder says it takes the size at this rate; Unconfirmed when it takes the size at some rate
 * but won't promise this one (common on MediaTek for 4K 120, which can still encode it slower than real time);
 * Impossible when no encoder takes the size at all.
 */
internal fun shareSupportOf(sizeSupported: Boolean, sizeAndRateSupported: Boolean): ShareSupport = when {
    sizeAndRateSupported -> ShareSupport.Confirmed
    sizeSupported -> ShareSupport.Unconfirmed
    else -> ShareSupport.Impossible
}

/** a keyframe every second at 60 fps and up, every 2 s below: keeps rate control from drifting on long encodes */
internal fun shareIFrameIntervalSeconds(fps: Int): Float = if (fps >= 60) 1f else 2f

/**
 * CBR when the encoder takes it (steady quality for the whole song), else VBR. At 4K above 60 fps VBR is kept on
 * purpose: CBR would hold the encoder at ~90 Mbps for the whole song, which heats a phone faster (more throttling, not
 * less) and inflates the file; Media3 1.7.1 offers no constant-quality mode in between.
 */
internal fun shareBitrateMode(cbrSupported: Boolean, width: Int = 0, fps: Int = 0): Int =
    if (cbrSupported && !(width >= 2160 && fps > 60)) MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_CBR
    else MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_VBR

/** what the phone's encoders answer for a type, size and rate; cached, since MediaCodecList is slow */
internal object ShareEncoderCaps {
    private data class Key(val mime: String, val width: Int, val height: Int, val fps: Int)
    private class Answer(val support: ShareSupport, val cbr: Boolean)
    private val cache = HashMap<Key, Answer>()

    fun support(mime: String, width: Int, height: Int, fps: Int): ShareSupport = answer(mime, width, height, fps).support

    fun cbr(mime: String, width: Int, height: Int, fps: Int): Boolean = answer(mime, width, height, fps).cbr

    @Synchronized
    private fun answer(mime: String, width: Int, height: Int, fps: Int): Answer = cache.getOrPut(Key(mime, width, height, fps)) {
        var sizeOk = false
        var rateOk = false
        var cbr = false
        runCatching {
            for (info in MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos) {
                if (!info.isEncoder || info.supportedTypes.none { it.equals(mime, ignoreCase = true) }) continue
                val caps = runCatching { info.getCapabilitiesForType(mime) }.getOrNull() ?: continue
                val video = caps.videoCapabilities ?: continue
                // videos encode on their side, so 9:16 is asked both ways
                val size = video.isSizeSupported(width, height) || video.isSizeSupported(height, width)
                if (!size) continue
                sizeOk = true
                val rate = video.areSizeAndRateSupported(width, height, fps.toDouble()) ||
                    video.areSizeAndRateSupported(height, width, fps.toDouble()) ||
                    performancePointCovers(video, width, height, fps)
                if (rate) rateOk = true
                if (caps.encoderCapabilities?.isBitrateModeSupported(MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_CBR) == true) cbr = true
            }
        }
        Answer(shareSupportOf(sizeOk, rateOk), cbr)
    }

    private fun performancePointCovers(video: MediaCodecInfo.VideoCapabilities, width: Int, height: Int, fps: Int): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        val wanted = MediaCodecInfo.VideoCapabilities.PerformancePoint(width, height, fps)
        val wantedTurned = MediaCodecInfo.VideoCapabilities.PerformancePoint(height, width, fps)
        return video.supportedPerformancePoints.orEmpty().any { it.covers(wanted) || it.covers(wantedTurned) }
    }
}

/** whether to offer [quality] at [fps] at all: yes unless no H.264 encoder takes the size (an unconfirmed rate stays offered) */
internal fun shareMayEncode(quality: ShareQuality, fps: Int): Boolean =
    ShareEncoderCaps.support(androidx.media3.common.MimeTypes.VIDEO_H264, quality.width, quality.height, fps) != ShareSupport.Impossible

/** the encoder promised this size and rate */
internal fun shareConfirmed(quality: ShareQuality, fps: Int): Boolean =
    ShareEncoderCaps.support(androidx.media3.common.MimeTypes.VIDEO_H264, quality.width, quality.height, fps) == ShareSupport.Confirmed

/** the phone ran hot during an export (THERMAL_STATUS_SEVERE or above); the send page shows a note */
internal object ShareThermal {
    val hot = androidx.compose.runtime.mutableStateOf(false)

    /** starts listening; call the returned function when the export ends, fails or is cancelled */
    fun watch(context: android.content.Context): () -> Unit {
        hot.value = false
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return {}
        val power = context.getSystemService(android.os.PowerManager::class.java) ?: return {}
        val listener = android.os.PowerManager.OnThermalStatusChangedListener { status ->
            if (status >= android.os.PowerManager.THERMAL_STATUS_SEVERE) hot.value = true
        }
        runCatching { power.addThermalStatusListener(listener) }
        return { runCatching { power.removeThermalStatusListener(listener) } }
    }
}
