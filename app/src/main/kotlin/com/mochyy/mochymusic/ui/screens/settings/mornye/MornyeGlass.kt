// MornyeGlass.kt
// The Liquid Glass material of the Mornye style, ported one to one from
// https://github.com/mornyeapp/Mornye (lib/widgets/mornye_chrome.dart, MornyeGlass):
//
//  - The tint: over the opaque settings sheet the reference keeps the glass tint and rim without
//    a backdrop pass ("Groups scroll over the opaque page color, where a backdrop pass filters a
//    flat color; keep the glass tint and rim without it") — the navigation glass tints black at
//    0.45 dark / white at 0.55 light, the panel glass the container tier at its own opacity.
//  - The rim (_MornyeGlassRim): a 0.5dp contact edge at black 50% (dark), and the illuminated
//    0.6dp top-to-bottom gradient — white 25% at the very top, white 5% under it, black 4% at the
//    middle, white 5% again and white 15% at the very bottom.
//  - The shadow (MornyeGlass.ownShadows): black at 0.14 (dark) / 0.08 (light), blur radius 8,
//    offset (0, 2), drawn outside the shape.
//
// A press swells the surface with the glass press spring (300 ms, bounce 0.25), the reference's
// MornyeGlassPress.

package com.mochyy.mochymusic.ui.screens.settings.mornye

import android.graphics.BlurMaskFilter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The glass material of the Mornye style, drawn over the opaque settings surfaces. */
object MornyeGlass {
    /**
     * The sheet-header disc's tint, as the reference's _SheetGlassButton draws it
     * (MornyeGlass.navigation with tintColor black, tintOpacity 0.45): the tint blends down to
     * black at ~59% in dark, a TRANSLUCENT glass — the sheet and the rows scrolling under the
     * disc show through it, exactly the glassy read the reference has over its opaque pages.
     */
    fun navigationTint(dark: Boolean): Color =
        if (dark) Color.Black.copy(alpha = 0.59f) else Color.White.copy(alpha = 0.55f)

    /** The search pill's tint: the container tier at its navigation opacity, ~0.67 over the sheet. */
    fun fieldTint(dark: Boolean): Color =
        if (dark) MornyePaletteActive.group.copy(alpha = 0.67f) else Color(0xFFEEEFF2).copy(alpha = 0.88f)

    /** The panel tint at the reference's standard opacity (strong 0.80 / plain 0.60, *0.82 dark). */
    fun panelTint(dark: Boolean, strong: Boolean = false): Color {
        val base = if (dark) MornyeThemeState.softDarkColor(0xFF3A3A3C, 0xFF222226) else Color.White
        return base.copy(alpha = if (dark) (if (strong) 0.80f else 0.60f) * 0.82f else 0.88f)
    }

    /** The shadow the reference draws around a whole glass surface. */
    fun shadowColor(dark: Boolean): Color = Color.Black.copy(alpha = if (dark) 0.14f else 0.08f)

    /** The contact edge: 0.5dp black at 50% dark / 16% light. */
    fun contactColor(dark: Boolean): Color = Color.Black.copy(alpha = if (dark) 0.5f else 0.16f)
}

/**
 * The glass fill, rim and shadow of one Mornye glass surface, drawn behind the content it wraps:
 * [radius] rounds the shape exactly as the reference's glass does. Attach before any clip.
 */
fun Modifier.mornyeGlass(
    radius: Dp,
    fill: Color,
    dark: Boolean = true,
    shadow: Boolean = false,
): Modifier = composed {
    val contact = MornyeGlass.contactColor(dark)
    val shadowColor = MornyeGlass.shadowColor(dark)
    drawBehind {
        val r = radius.toPx()
        if (shadow) {
            // The reference's outer shadow: blur 8, offset (0, 2), drawn outside the shape.
            val paint = Paint().asFrameworkPaint().apply {
                isAntiAlias = true
                color = shadowColor.toArgb()
                style = android.graphics.Paint.Style.FILL
                maskFilter = BlurMaskFilter(
                    8.dp.toPx(),
                    BlurMaskFilter.Blur.NORMAL,
                )
            }
            drawContext.canvas.nativeCanvas.drawRoundRect(
                0f,
                2.dp.toPx(),
                size.width,
                size.height + 2.dp.toPx(),
                r,
                r,
                paint,
            )
        }
        drawRoundRect(color = fill, cornerRadius = CornerRadius(r, r))
        // the contact edge
        drawRoundRect(
            color = contact,
            cornerRadius = CornerRadius(r, r),
            style = Stroke(width = 0.5.dp.toPx()),
        )
        // the illuminated rim: the reference's five stops down the shape
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.42f),
                    Color.White.copy(alpha = 0.10f),
                    Color.Black.copy(alpha = 0.04f),
                    Color.White.copy(alpha = 0.10f),
                    Color.White.copy(alpha = 0.22f),
                ),
                startY = 0f,
                endY = size.height,
            ),
            cornerRadius = CornerRadius(r, r),
            style = Stroke(width = 0.6.dp.toPx()),
        )
        // the bright hairline the reference's glass fields show along their very top edge
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF525254), Color(0xFF525254).copy(alpha = 0f)),
                startY = 0f,
                endY = 2.dp.toPx(),
            ),
            cornerRadius = CornerRadius(r, r),
            style = Stroke(width = 0.5.dp.toPx()),
        )
    }
}

/**
 * The 44pt round glass control of the functional layer (MornyePageSheetHeader._SheetGlassButton,
 * under MornyeGlassPress): a translucent glass disc over the sheet, its glyph white (dark) at 22,
 * pressed with the glass press spring — the control SWELLS as the reference's liquid glass does
 * (a swell of 10% of the disc, up to the reference's 5pt cap) and carries a soft light at the
 * finger, as _GlassLightPainter draws it.
 */
@Composable
fun MornyeGlassDiscButton(
    glyph: String,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    dark: Boolean = true,
    size: Dp = 44.dp,
    glyphSize: Dp = 22.dp,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    // the slot as a Dp captured under a name the DrawScope's own `size` cannot shadow
    val discDp = size
    // the press swells the disc with the glass press spring (300 ms, bounce 0.25): the
    // reference's _deformation grows the control by a fixed swell in points (2..5, about 10% of
    // a 44pt disc), it never shrinks it
    val scale by animateFloatAsState(
        targetValue = if (pressed) 1.10f else 1f,
        animationSpec = MornyeMotion.glassPress,
        label = "mornyeGlassPress",
    )
    Box(
        modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .mornyeGlass(
                radius = size / 2,
                fill = MornyeGlass.navigationTint(dark),
                dark = dark,
                // the reference's own shadow around a glass surface standing alone
                shadow = true,
            )
            // the soft light at the finger while the disc is held (_GlassLightPainter)
            .drawWithCache {
                val r = (discDp / 2).toPx()
                onDrawWithContent {
                    drawContent()
                    if (pressed) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.14f),
                                    Color.White.copy(alpha = 0f),
                                ),
                                center = center,
                                radius = r,
                            ),
                            radius = r,
                            center = center,
                        )
                    }
                }
            }
            .clickable(
                interactionSource = interaction,
                role = Role.Button,
                onClick = onClick,
            ),
        // the glyph centred in the disc, as the reference's IconButton centres its icon —
        // a bare Box parks its content at the top-start corner, which read as the glyph
        // shoved up and to the left of the glass
        contentAlignment = Alignment.Center,
    ) {
        MornyeIcon(
            glyph = glyph,
            size = glyphSize,
            tint = if (dark) Color.White else Color.Black,
            contentDescription = contentDescription,
        )
    }
}
