// MornyeMotion.kt
// The Apple-style springs of the Mornye style, ported one to one from
// https://github.com/mornyeapp/Mornye (lib/theme/app_motion.dart, MornyeMotion): each spring is
// named the way SwiftUI's spring(duration:bounce:) names it, by the time its motion reads as
// done and by its bounce. Flutter's SpringDescription.withDurationAndBounce(duration, bounce)
// maps to Compose as dampingRatio = 1 - bounce and a stiffness of mass 1 that keeps the same
// natural frequency (omega = 2*pi*k' with Flutter's mass/stiffness pair, k = omega^2).

package com.mochyy.mochymusic.ui.screens.settings.mornye

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring

/** The Mornye springs, resolved as Compose spring specs. */
object MornyeMotion {
    /** Small controls: a press, a check, a chip. 250 ms, no bounce. */
    val fast: SpringSpec<Float> = spring(dampingRatio = 1f, stiffness = 256f)

    /** Content that moves or resizes: rows, panels, a selection. 350 ms, no bounce. */
    val standard: SpringSpec<Float> = spring(dampingRatio = 1f, stiffness = 131f)

    /** Full-screen surfaces. 500 ms, no bounce. */
    val slow: SpringSpec<Float> = spring(dampingRatio = 1f, stiffness = 64f)

    /** A control with a physical feel that lands with a slight bounce: a switch thumb. 350 ms, bounce 0.15. */
    val snappy: SpringSpec<Float> = spring(dampingRatio = 0.85f, stiffness = 131f)

    /** A selection carried to another slot, as in a segmented control. 480 ms, bounce 0.15. */
    val carry: SpringSpec<Float> = spring(dampingRatio = 0.85f, stiffness = 70f)

    /** A full-screen surface dragged shut: lands a few points past its place and returns. 500 ms, bounce 0.22. */
    val landing: SpringSpec<Float> = spring(dampingRatio = 0.78f, stiffness = 64f)

    /** Tactile Liquid Glass press and release. 300 ms, bounce 0.25. */
    val glassPress: SpringSpec<Float> = spring(dampingRatio = 0.75f, stiffness = 110f)

    /** Liquid Glass surface morph. 480 ms, bounce 0.22. */
    val glassMorph: SpringSpec<Float> = spring(dampingRatio = 0.78f, stiffness = 70f)

    /** Opacity and colour of small controls: 150 ms, no bounce. */
    val effectsFast: SpringSpec<Float> = spring(dampingRatio = 1f, stiffness = 711f)

    /** Opacity and colour of content: 250 ms, no bounce. */
    val effects: SpringSpec<Float> = spring(dampingRatio = 1f, stiffness = 256f)

    /**
     * The bounce-back of a list pulled past its end, as Flutter's BouncingScrollPhysics runs it:
     * SpringDescription.withDampingRatio(mass: 0.5, stiffness: 100, ratio: 1.1). With mass 1 the
     * same natural frequency is k = omega^2 = 100 / 0.5 = 200, and the damping ratio stays 1.1,
     * so the settle is the quiet single-return glide the reference shows.
     */
    val bounceBack: SpringSpec<Float> = spring(dampingRatio = 1.1f, stiffness = 200f)
}
