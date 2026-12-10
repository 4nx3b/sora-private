// MornyeScroll.kt
// The scroll physics of the Mornye style, ported one to one from
// https://github.com/mornyeapp/Mornye (lib/theme/app_scroll_physics.dart,
// AndroidGlideScrollPhysics): "The bounce at both ends of a list, with Android's own glide
// between them."
//
//  - While a finger drags past an end, the content follows the finger one to one (Flutter's
//    BouncingScrollPhysics puts the offset out of range without resistance) — no rubber band.
//  - On release, or after a fling reaches an end, the offset returns on the BouncingScrollPhysics
//    spring: SpringDescription.withDampingRatio(mass: 0.5, stiffness: 100, ratio: 1.1) — the
//    quiet single-return glide [MornyeMotion.bounceBack] carries as dampingRatio 1.1, stiffness 200
//    (mass 1 at the same natural frequency).
//  - A fling itself keeps Android's own glide (Compose's spline decay): it decays until it hits
//    the end, and the speed it still has there enters the bounce — the reference's _GlideThenBounce.
//
// The kit owns its effect so the bounce shows on every page regardless of the app's motion flags.

package com.mochyy.mochymusic.ui.screens.settings.mornye

import androidx.compose.animation.core.animate
import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

/** The bounce's presence threshold: below this many pixels the pull reads as none. */
private const val BounceThresholdPx = 0.5f

/**
 * The Mornye bounce, as one [OverscrollEffect]: the pull this frame (out of range in px, positive
 * when the content sits past the top), paid down and sprung back exactly as the reference does.
 */
internal class MornyeBounceEffect(
    private val scope: CoroutineScope,
) : OverscrollEffect {
    private val pull = mutableFloatStateOf(0f)
    private var settleJob: Job? = null

    override val isInProgress: Boolean
        get() = abs(pull.floatValue) > BounceThresholdPx

    /** The content's displacement in px right now: positive = past the top, negative = past the end. */
    val offset: Float get() = pull.floatValue

    private fun cancelSettle() {
        settleJob?.cancel()
        settleJob = null
    }

    override fun applyToScroll(
        delta: Offset,
        source: NestedScrollSource,
        performScroll: (Offset) -> Offset,
    ): Offset {
        if (source == NestedScrollSource.UserInput) {
            // A finger taking over stops the spring on its way back.
            cancelSettle()
        }
        // A pull returning toward its range pays down first, then the list scrolls again.
        val paid = payDown(delta.y)
        val remaining = delta.copy(y = delta.y - paid)
        val consumed = performScroll(remaining)
        val leftover = remaining - consumed
        var stretched = 0f
        if (source == NestedScrollSource.UserInput && leftover.y != 0f) {
            // Out of range, the content follows the finger one to one.
            pull.floatValue += leftover.y
            stretched = leftover.y
        }
        return Offset(consumed.x, consumed.y + paid + stretched)
    }

    override suspend fun applyToFling(
        velocity: Velocity,
        performFling: suspend (Velocity) -> Velocity,
    ) {
        val consumed = performFling(velocity)
        val leftover = velocity - consumed
        cancelSettle()
        // The spring the reference runs from the end the fling reached: the speed it still had,
        // carried whole into the bounce back.
        settleJob = scope.launch { settle(leftover.y) }
    }

    /** Returns how much of [delta] paid down the pull toward its range. */
    private fun payDown(delta: Float): Float {
        val current = pull.floatValue
        if (current == 0f || delta == 0f || sign(current) == sign(delta)) return 0f
        val target = current + delta
        val next = if (sign(target) != sign(current)) 0f else target
        pull.floatValue = next
        return next - current
    }

    private suspend fun settle(leftoverVelocity: Float) {
        if (pull.floatValue == 0f && leftoverVelocity == 0f) return
        animate(
            initialValue = pull.floatValue,
            targetValue = 0f,
            initialVelocity = leftoverVelocity,
            animationSpec = androidx.compose.animation.core.spring(
                dampingRatio = 1.1f,
                stiffness = 200f,
                visibilityThreshold = BounceThresholdPx / 2f,
            ),
        ) { value, _ ->
            pull.floatValue = value
        }
        if (pull.floatValue != 0f) pull.floatValue = 0f
    }

    override val node: DelegatableNode =
        MornyeBounceNode({ pull.floatValue }, {
            cancelSettle()
            pull.floatValue = 0f
        })
}

private class MornyeBounceNode(
    private val offset: () -> Float,
    private val onDetachFromHierarchy: () -> Unit,
) : Modifier.Node(), LayoutModifierNode {
    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints,
    ): MeasureResult {
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) {
            placeable.placeWithLayer(0, 0) {
                translationY = offset()
            }
        }
    }

    override fun onDetach() {
        super.onDetach()
        onDetachFromHierarchy()
    }
}

/**
 * A scrollable column of a Mornye settings page: the list scrolls with Android's glide, and past
 * either end it follows the finger and springs back on the reference's BouncingScrollPhysics
 * spring. Use in place of a bare `verticalScroll`.
 */
class MornyeScrollState internal constructor(
    internal val scrollState: ScrollState,
    internal val bounce: MornyeBounceEffect,
)

@Composable
fun rememberMornyeScrollState(): MornyeScrollState {
    val scope = rememberCoroutineScope()
    val scrollState = androidx.compose.foundation.rememberScrollState()
    return remember(scope, scrollState) {
        MornyeScrollState(scrollState, MornyeBounceEffect(scope))
    }
}

/** [Modifier.verticalScroll] with the Mornye bounce at both ends. */
fun Modifier.mornyeVerticalScroll(state: MornyeScrollState): Modifier =
    this.then(
        Modifier.verticalScroll(
            state.scrollState,
            overscrollEffect = state.bounce,
        )
    )
