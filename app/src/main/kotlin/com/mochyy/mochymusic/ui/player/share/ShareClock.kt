package com.mochyy.mochymusic.ui.player.share

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import kotlin.math.abs

/** drift past this snaps (a seek, or the window starting over) */
internal const val ShareClockSnapMs = 40.0
/** how much of a smaller drift is taken in each frame */
internal const val ShareClockEase = 0.1
/** the report not moving for this long means the song is paused */
private const val StillAfterNanos = 150_000_000L

/** one ticker step: snap a big drift, ease a small one in (ArchiveTune's LyricsEnhanced ticker pattern) */
internal fun shareClockStep(predictedMs: Double, reportedMs: Double, snapMs: Double = ShareClockSnapMs, ease: Double = ShareClockEase): Double {
    val drift = reportedMs - predictedMs
    return if (abs(drift) > snapMs) reportedMs else predictedMs + drift * ease
}

/**
 * The share preview's position, anchored to frame time: each frame moves on by the real frame gap and is pulled
 * gently toward the preview player's coarse report, so the playhead glides at the display's rate instead of
 * stepping with each report.
 */
internal class ShareClock {
    private var positionMs = Double.NaN
    private var lastFrameNanos = 0L
    private var lastReported = Long.MIN_VALUE
    private var reportMovedNanos = 0L

    fun reset() {
        positionMs = Double.NaN
        lastReported = Long.MIN_VALUE
    }

    fun next(frameNanos: Long, reportedMs: Long): Long {
        if (reportedMs != lastReported) {
            lastReported = reportedMs
            reportMovedNanos = frameNanos
        }
        if (positionMs.isNaN()) {
            positionMs = reportedMs.toDouble()
            lastFrameNanos = frameNanos
            return reportedMs
        }
        val playing = frameNanos - reportMovedNanos < StillAfterNanos
        val predicted = if (playing) positionMs + (frameNanos - lastFrameNanos) / 1_000_000.0 else positionMs
        positionMs = shareClockStep(predicted, reportedMs.toDouble())
        lastFrameNanos = frameNanos
        return positionMs.toLong()
    }
}

private fun Context.findActivity(): Activity? {
    var c: Context? = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

/** while the share is up, asks for the fastest mode at the current screen size; puts the previous mode back after */
@Suppress("DEPRECATION")
@Composable
internal fun HighRefreshWhileShown() {
    val view = LocalView.current
    DisposableEffect(view) {
        val window = view.context.findActivity()?.window
        val previous = window?.attributes?.preferredDisplayModeId
        if (window != null) {
            runCatching {
                val display = window.windowManager.defaultDisplay
                val current = display.mode
                val fastest = display.supportedModes
                    .filter { it.physicalWidth == current.physicalWidth && it.physicalHeight == current.physicalHeight }
                    .maxByOrNull { it.refreshRate }
                if (fastest != null) {
                    val params = window.attributes
                    params.preferredDisplayModeId = fastest.modeId
                    window.attributes = params
                }
            }
        }
        onDispose {
            if (window != null && previous != null) {
                val params = window.attributes
                params.preferredDisplayModeId = previous
                window.attributes = params
            }
        }
    }
}
