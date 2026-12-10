/*
 * Ported from Glasmio (https://github.com/NEORUAA/Glasmio),
 * glasmio-glass/src/main/java/io/github/neoruaa/glasmio/glass/LiquidMenuMorphMotion.kt (LiquidMenuMorphMotion).
 *
 * Copyright 2026 NEORUAA
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * Changes for Sora: only the geometry and content channels are kept (x, y, width, height, radius, incoming
 * scale, kick, content) with the original springs, delays and correction; the lens, portal, smoothing,
 * source-lobe and blur channels, which need Glasmio's glass renderer, and the point-grid rounding are
 * removed. Geometry uses a plain MorphRect and the caller supplies frame time, so the motion is pure Kotlin.
 */

package com.mochyy.mochymusic.ui.screens.profile.motion

internal data class MorphRect(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
    val centerX: Float get() = (left + right) / 2f
    val centerY: Float get() = (top + bottom) / 2f
    val minDimension: Float get() = minOf(width, height)
    val isValid: Boolean get() = left.isFinite() && top.isFinite() && right.isFinite() && bottom.isFinite() && width > 0f && height > 0f
}

internal data class PopupMorphFrame(
    val bounds: MorphRect,
    val radiusX: Float,
    val radiusY: Float,
    val contentProgress: Float,
)

internal class PopupMorphMotion {
    var initialized = false
        private set
    var expanded = false
        private set
    var frame = PopupMorphFrame(MorphRect(0f, 0f, 1f, 1f), 0f, 0f, 0f)
        private set

    private var source = MorphRect(0f, 0f, 1f, 1f)
    private var destination = MorphRect(0f, 0f, 1f, 1f)
    private var destinationRadius = 0f
    private var density = 1f
    private var elapsed = 0f
    private var correctionApplied = false
    private var closingKickReleased = false

    private val x = PopupSpring()
    private val y = PopupSpring()
    private val width = PopupSpring()
    private val height = PopupSpring()
    private val radiusX = PopupSpring()
    private val radiusY = PopupSpring()
    private val incomingScale = PopupSpring(0.0005f, 0.01f)
    private val kick = PopupSpring()
    private val content = PopupSpring(0.001f, 0.01f)
    private val channels = listOf(x, y, width, height, radiusX, radiusY, incomingScale, kick, content)

    /** source = the avatar's bounds, target = the card's resting bounds, both in the same coordinates */
    fun initialize(source: MorphRect, target: MorphRect, targetRadius: Float, density: Float = 1f) {
        require(source.isValid && target.isValid)
        require(targetRadius.isFinite() && targetRadius >= 0f && density.isFinite() && density > 0f)
        this.source = source
        destination = target
        destinationRadius = targetRadius.coerceAtMost(target.minDimension / 2f)
        this.density = density
        x.reset(source.centerX)
        y.reset(source.centerY)
        width.reset(target.width)
        height.reset(target.width)
        radiusX.reset(target.width / 2f)
        radiusY.reset(target.width / 2f)
        incomingScale.reset(initialDiameter() / target.width)
        kick.reset(0f)
        content.reset(0f)
        expanded = false
        elapsed = 0f
        correctionApplied = false
        closingKickReleased = false
        initialized = true
        frame = calculateFrame()
    }

    /** Retarget every live channel; values and velocities carry over, so an interrupted open closes smoothly. */
    fun retarget(expanded: Boolean) {
        if (!initialized) return
        this.expanded = expanded
        elapsed = 0f
        correctionApplied = false
        closingKickReleased = false
        if (expanded) {
            x.target(destination.centerX, EjectSpring)
            y.target(destination.centerY, EjectSpring)
            width.target(destination.width, EjectSpring)
            height.target(destination.height, EjectSpring)
            // overrounded at first; the correction settles the corners to the card radius
            radiusX.target(destination.width, EjectSpring)
            radiusY.target(destination.width, EjectSpring)
            incomingScale.target(1f, EjectSpring)
            kick.target(kickAmount(-80f), KickSpring)
            content.target(1f, EjectSpring)
        } else {
            x.target(source.centerX, CollapseSpring)
            y.target(source.centerY, GlassExpansionSpring)
            width.target(destination.width, AbsorbSpring)
            height.target(destination.width, AbsorbSpring)
            incomingScale.target(initialDiameter() / destination.width, AbsorbSpring)
            radiusX.target(destination.width / 2f, AbsorbSpring)
            radiusY.target(destination.width / 2f, AbsorbSpring)
            kick.target(kickAmount(-80f), KickSpring)
            content.target(0f, AbsorbSpring)
        }
        frame = calculateFrame()
    }

    /** Advance by real seconds, splitting at the timeline actions. Returns true once settled. */
    fun advanceBy(seconds: Float): Boolean {
        if (!initialized) return true
        var remaining = seconds.takeIf { it.isFinite() }?.coerceAtLeast(0f) ?: 0f
        while (remaining > 0f) {
            applyTimelineActions()
            val nextAction = when {
                expanded && !correctionApplied -> CorrectionDelay
                !expanded && !closingKickReleased -> AbsorbEjecteeUnkickDelay
                else -> Float.POSITIVE_INFINITY
            }
            val step = minOf(remaining, (nextAction - elapsed).coerceAtLeast(0f))
            if (step <= 0f) {
                applyTimelineActions()
                continue
            }
            channels.forEach { it.advance(step, snapWhenSettled = expanded) }
            elapsed += step
            remaining -= step
        }
        applyTimelineActions()
        val timelineDone = if (expanded) correctionApplied else closingKickReleased
        val settled = timelineDone && channels.all { it.isSettled }
        if (settled) channels.forEach { it.finish() }
        frame = calculateFrame()
        return settled
    }

    private fun applyTimelineActions() {
        if (expanded) {
            if (!correctionApplied && elapsed + 0.000001f >= CorrectionDelay) {
                correctionApplied = true
                radiusX.target(destinationRadius, CorrectionSpring)
                radiusY.target(destinationRadius, CorrectionSpring)
                kick.target(0f, KickSpring)
            }
        } else if (!closingKickReleased && elapsed + 0.000001f >= AbsorbEjecteeUnkickDelay) {
            closingKickReleased = true
            kick.target(0f, KickSpring)
        }
    }

    private fun initialDiameter(): Float =
        (destination.width * 0.5f * source.height / maxOf(destination.width, destination.height)).coerceAtLeast(1f)

    private fun kickAmount(points: Float): Float {
        val heightPoints = destination.height / density
        val heightFactor = ((heightPoints - 60f) / 140f).coerceIn(0.5f, 1f)
        val anchorY = ((source.centerY - destination.top) / destination.height).coerceIn(0f, 1f)
        return points * density * heightFactor * (2f * anchorY - 1f)
    }

    private fun calculateFrame(): PopupMorphFrame {
        val scaleIn = incomingScale.value.coerceAtLeast(0.001f)
        val w = (width.value * scaleIn).coerceAtLeast(1f)
        val h = (height.value * scaleIn).coerceAtLeast(1f)
        val cy = y.value + kick.value * scaleIn
        val bounds = MorphRect(x.value - w / 2f, cy - h / 2f, x.value + w / 2f, cy + h / 2f)
        return PopupMorphFrame(
            bounds = bounds,
            radiusX = (radiusX.value * scaleIn).coerceIn(0f, w / 2f),
            radiusY = (radiusY.value * scaleIn).coerceIn(0f, h / 2f),
            contentProgress = content.value.coerceIn(0f, 1f),
        )
    }

    private companion object {
        const val GeometrySpeed = 0.7f
        const val CorrectionDelay = 0.1f * GeometrySpeed
        const val AbsorbEjecteeUnkickDelay = 0.1f * GeometrySpeed
        val CollapseSpring = PopupSpringSpec(1f, 0.3f * GeometrySpeed)
        val EjectSpring = PopupSpringSpec(0.75f, 0.5f * GeometrySpeed)
        val CorrectionSpring = EjectSpring
        val KickSpring = PopupSpringSpec(1f, 0.2f * GeometrySpeed)
        val AbsorbSpring = PopupSpringSpec(0.8f, 0.7f * GeometrySpeed)
    }
}
