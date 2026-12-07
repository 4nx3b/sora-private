// ShareCodecs.kt
// The video codecs a lyrics video can be encoded with, what this phone can actually encode and mux, and the bitrate.

package com.mochyy.mochymusic.ui.player.share.song.export

import android.media.MediaCodecList
import android.os.Build

/** the codecs the send page offers; [efficiency] scales the Auto bitrate (H.264 keeps exactly today's value) */
internal enum class ShareCodec(val mime: String, val efficiency: Float, val label: String) {
    H264(androidx.media3.common.MimeTypes.VIDEO_H264, 1f, "H.264"),
    HEVC(androidx.media3.common.MimeTypes.VIDEO_H265, 0.6f, "H.265"),
    AV1(androidx.media3.common.MimeTypes.VIDEO_AV1, 0.5f, "AV1"),
    VP9(androidx.media3.common.MimeTypes.VIDEO_VP9, 0.6f, "VP9"),
}

/**
 * Whether the MP4 muxer takes this codec's track. A fixed allowlist rather than a Media3 query, so no unverified API:
 * H.264 and H.265 always, AV1 from Android 14, VP9 never (an MP4 export with it fails at the very end).
 */
internal fun shareMuxerTakes(codec: ShareCodec, sdk: Int): Boolean = when (codec) {
    ShareCodec.H264, ShareCodec.HEVC -> true
    ShareCodec.AV1 -> sdk >= 34
    ShareCodec.VP9 -> false
}

/** the Auto bitrate: H.264 returns [h264Bitrate] untouched (byte-identical to before); others scale it within [range] */
internal fun shareAutoBitrate(h264Bitrate: Int, codec: ShareCodec, range: IntRange): Int =
    if (codec == ShareCodec.H264) h264Bitrate else (h264Bitrate * codec.efficiency).toInt().coerceIn(range)

/** a custom bitrate kept inside what the encoder accepts, or Auto when none is set */
internal fun shareEffectiveBitrate(customBps: Int?, autoBps: Int, range: IntRange): Int =
    customBps?.coerceIn(range) ?: autoBps

internal val ShareFallbackBitrateRange = 1_000_000..100_000_000

/** H.265 at 4K is forced on: always offered, never switched back, exported as picked with no encoder fallback */
internal fun forcedHevc4k(codec: ShareCodec, quality: ShareQuality): Boolean =
    codec == ShareCodec.HEVC && quality == ShareQuality.UltraHd

/** whether a codec chip can be picked: H.264 always, H.265 at 4K always, others only when the encoder confirms it */
internal fun codecSelectable(codec: ShareCodec, quality: ShareQuality, encodes: Boolean): Boolean =
    codec == ShareCodec.H264 || forcedHevc4k(codec, quality) || encodes

/** after a quality or fps change: the picked codec while it's still selectable, otherwise H.264 */
internal fun keepCodecOnChange(codec: ShareCodec, quality: ShareQuality, encodes: Boolean): ShareCodec =
    if (codecSelectable(codec, quality, encodes)) codec else ShareCodec.H264

/** what this phone's encoders can do for each codec, asked once per codec, size and rate */
internal object ShareCodecSupport {
    private val cache = HashMap<String, Boolean>()
    private val ranges = HashMap<String, IntRange>()

    private fun videoCaps(codec: ShareCodec) = runCatching {
        MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos
            .filter { info -> info.isEncoder && info.supportedTypes.any { it.equals(codec.mime, ignoreCase = true) } }
            .mapNotNull { info -> runCatching { info.getCapabilitiesForType(codec.mime).videoCapabilities }.getOrNull() }
    }.getOrDefault(emptyList())

    /** an encoder exists for this size and rate (either orientation) and the muxer takes the track */
    fun encodes(codec: ShareCodec, width: Int, height: Int, fps: Int): Boolean = synchronized(cache) {
        cache.getOrPut("${codec.name}:$width:$height:$fps") {
            shareMuxerTakes(codec, Build.VERSION.SDK_INT) && videoCaps(codec).any { caps ->
                runCatching {
                    caps.areSizeAndRateSupported(width, height, fps.toDouble()) ||
                        caps.areSizeAndRateSupported(height, width, fps.toDouble())
                }.getOrDefault(false)
            }
        }
    }

    /** the bitrates the encoder accepts, so the slider never goes past them */
    fun bitrateRange(codec: ShareCodec): IntRange = synchronized(ranges) {
        ranges.getOrPut(codec.name) {
            videoCaps(codec).firstOrNull()?.bitrateRange?.let { it.lower..it.upper } ?: ShareFallbackBitrateRange
        }
    }
}
