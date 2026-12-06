// Frosted glass for the app chrome, a native port of wessamlauf/homeassistant-frosted-glass-themes (MIT,
// (c) 2025 Wessam Lauf): backdrop blur plus saturate and brightness, a translucent tint and a thin light edge.
// Independent of the acrylic material: no import from ui.chrome.acrylic or dev.chrisbanes.haze.

package com.mochyy.mochymusic.ui.chrome.frosted

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.mochyy.mochymusic.ui.component.liquid.LocalAppBackdrop

/** one spec for every bar, so the nav bar and the mini player always match */
data class FrostedSpec(
    val blurDp: Float,
    val saturation: Float,
    val brightness: Float,
    val tint: Float,
    val edge: Float,
)

/** a light, bright frosted pane with a 1 px light edge; no shadow inside the clip (that drew dark corners before) */
@Composable
fun Modifier.frostedChrome(shape: Shape, spec: FrostedSpec): Modifier {
    val surface = MaterialTheme.colorScheme.surface
    val edge = Color.White.copy(alpha = spec.edge.coerceIn(0f, 1f))
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
        // no saturate/brightness chain before Android 12: a near-opaque tint plus the edge
        return this.background(surface.copy(alpha = maxOf(spec.tint, 0.85f)), shape).border(1.dp, edge, shape)
    }
    val backdrop = LocalAppBackdrop.current
    // an opaque base under the backdrop (as acrylic does): it shows until the app content has been recorded once,
    // then the blurred content covers it, so the bar is never see-through on the first frames
    return this.background(surface, shape).drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            colorControls(brightness = spec.brightness, saturation = spec.saturation)
            blur(spec.blurDp.dp.toPx())
        },
        highlight = null,
        shadow = null,
        onDrawSurface = {
            drawRect(color = surface.copy(alpha = spec.tint.coerceIn(0f, 1f)), size = size)
            if (spec.edge > 0f) {
                drawOutline(shape.createOutline(size, layoutDirection, this), color = edge, style = Stroke(width = 1.dp.toPx()))
            }
        },
    )
}
