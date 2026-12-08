/*
 * Ported from Glasmio (https://github.com/NEORUAA/Glasmio),
 * glasmio-glass/src/main/java/io/github/neoruaa/glasmio/glass/LiquidMenuMorphMotion.kt
 * (LiquidMenuSpringSpec, LiquidMenuSpring and GlassExpansionSpring).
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
 * Changes for Sora: package, internal visibility, RestrictTo annotations removed. The maths is unchanged.
 */

package com.mochyy.mochymusic.ui.screens.profile.motion

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

internal val GlassExpansionSpring = PopupSpringSpec(0.7f, 0.5f)

internal data class PopupSpringSpec(val dampingRatio: Float, val response: Float) {
    val omega = (2.0 * PI / response).toFloat()
    val alpha = dampingRatio * omega
    val frequency = if (dampingRatio >= 0.9999f) 0f else omega * sqrt(1f - dampingRatio * dampingRatio)
}

/** Closed-form damped oscillator; integrating a long frame never injects numerical energy. */
internal class PopupSpring(
    private val valueTolerance: Float = 0.2f,
    private val velocityTolerance: Float = 3f,
) {
    var value = 0f
        private set
    var velocity = 0f
        private set
    private var destination = 0f
    private var spec = PopupSpringSpec(1f, 0.3f)
    val isSettled: Boolean get() = abs(value - destination) < valueTolerance && abs(velocity) < velocityTolerance

    fun reset(value: Float) {
        this.value = value
        destination = value
        velocity = 0f
    }

    fun target(value: Float, spec: PopupSpringSpec) {
        destination = value
        this.spec = spec
    }

    fun finish() {
        value = destination
        velocity = 0f
    }

    fun advance(seconds: Float, snapWhenSettled: Boolean = true) {
        val omega = spec.omega
        val displacement = value - destination
        val alpha = spec.alpha
        val decay = exp(-alpha * seconds)
        if (spec.dampingRatio >= 0.9999f) {
            val coefficient = velocity + omega * displacement
            val nextDisplacement = decay * (displacement + coefficient * seconds)
            velocity = decay * (velocity - omega * coefficient * seconds)
            value = destination + nextDisplacement
        } else {
            val frequency = spec.frequency
            val cosine = cos(frequency * seconds)
            val sine = sin(frequency * seconds)
            val coefficient = (velocity + alpha * displacement) / frequency
            val nextDisplacement = decay * (displacement * cosine + coefficient * sine)
            velocity = decay * (
                -alpha * (displacement * cosine + coefficient * sine) +
                    frequency * (-displacement * sine + coefficient * cosine)
                )
            value = destination + nextDisplacement
        }
        if (snapWhenSettled && isSettled) finish()
    }
}
