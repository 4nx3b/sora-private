// MornyeIcon.kt
// One Cupertino glyph drawn the way Flutter's Icon draws it (a RichText of the glyph at the
// requested size, in the em box, centred): the glyphs and their code points come from
// Mornye's own icon mapping (lib/theme/mornye_icons.dart + cupertino_icons), the face is the
// bundled res/font/mornye_cupertino_icons.ttf.
//
// The drawing places the glyph's own ink — the filled outline of the character, measured from
// the laid-out text — exactly centred in the size slot, so whatever the face's ascent, descent
// or side bearings are, the glyph lands where Flutter's Icon (height: 1.0, Center) puts it:
// dead centre of the square the caller asked for.

package com.mochyy.mochymusic.ui.screens.settings.mornye

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.toSp

/**
 * One Cupertino glyph at [size], tinted [tint]: the way Mornye draws its icons — the glyph's ink,
 * the filled outline of the character itself, centred in a [size]-square slot (Flutter's Icon,
 * whose height: 1.0 line and Centre wrap place the em box exactly there).
 */
@Composable
fun MornyeIcon(
    glyph: String,
    size: Dp,
    tint: Color,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    weight: FontWeight = FontWeight.Normal,
) {
    val textMeasurer = rememberTextMeasurer()
    val fontSize = with(LocalDensity.current) { size.toSp() }
    // the slot as a Dp captured under a name the DrawScope's own `size` cannot shadow
    val glyphSlot = size
    Box(
        modifier
            .size(size)
            .semantics { this.contentDescription = contentDescription ?: "" }
            .drawWithCache {
                val slot = glyphSlot.toPx()
                val layout = textMeasurer.measure(
                    AnnotatedString(glyph),
                    style = TextStyle(
                        fontFamily = MornyeIconFont,
                        fontSize = fontSize,
                        fontWeight = weight,
                        color = tint,
                        platformStyle = androidx.compose.ui.text.PlatformTextStyle(
                            includeFontPadding = false,
                        ),
                    ),
                )
                // the glyph's ink: the filled outline of the laid-out character
                val ink: Path? = runCatching {
                    if (glyph.isNotEmpty()) layout.getPathForRange(0, glyph.length) else null
                }.getOrNull()
                val bounds = android.graphics.RectF()
                val hasInk = ink != null && runCatching {
                    ink.asAndroidPath().computeBounds(bounds, true)
                    !bounds.isEmpty
                }.getOrDefault(false)
                if (hasInk && ink != null) {
                    // centre the ink's own bounds in the slot, wherever the face's bearings
                    // put them inside the em box
                    val dx = (slot - bounds.width()) / 2f - bounds.left
                    val dy = (slot - bounds.height()) / 2f - bounds.top
                    onDrawBehind {
                        translate(dx, dy) { drawPath(ink, tint) }
                    }
                } else {
                    // no measurable ink (a space, or a face that drew nothing): the laid-out
                    // text itself, centred the ordinary way
                    val w = layout.size.width
                    val h = layout.size.height
                    val dx = (slot - w) / 2f
                    val dy = (slot - h) / 2f
                    onDrawBehind {
                        translate(dx, dy) { drawText(layout) }
                    }
                }
            },
    )
}
