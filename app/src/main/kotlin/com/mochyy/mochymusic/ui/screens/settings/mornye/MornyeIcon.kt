// MornyeIcon.kt
// One Cupertino glyph drawn the way Flutter's Icon draws it (the glyph at the requested size,
// in its em box, centred in the slot), the glyph and its code points taken from Mornye's own
// icon mapping (lib/theme/mornye_icons.dart + cupertino_icons), the face the bundled
// res/raw/mornye_cupertino_icons.ttf.
//
// The glyph is read as the outline the face's own glyf table defines — parsed by
// [MornyeGlyphFont], scaled from the face's units per em, and centred by its ink in the slot —
// so whatever the face's bearings are, the glyph lands where Flutter's Icon (height: 1.0,
// Centre) puts it: dead centre of the square the caller asked for, drawn as the exact outline
// the face carries.

package com.mochyy.mochymusic.ui.screens.settings.mornye

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp

/**
 * One Cupertino glyph at [size], tinted [tint]: the way Mornye draws its icons — the glyph's
 * own outline, scaled from the face's em to [size] and centred by its ink in that square
 * (Flutter's Icon, whose height: 1.0 line and Centre wrap place the em box exactly there).
 */
@Composable
fun MornyeIcon(
    glyph: String,
    size: Dp,
    tint: Color,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    val context = LocalContext.current
    val outline = MornyeGlyphFont.outline(context, glyph)
    // the slot as a Dp captured under a name the DrawScope's own `size` cannot shadow
    val glyphSlot = size
    Box(
        modifier
            .size(size)
            .semantics { this.contentDescription = contentDescription ?: "" }
            .drawWithCache {
                val path = outline?.let { buildGlyphPath(it, glyphSlot.toPx()) } ?: Path()
                onDrawBehind {
                    if (!path.isEmpty) drawPath(path, tint)
                }
            },
    )
}

/** the outline scaled from the face's units per em to [slotPx], its ink centred in the slot */
private fun buildGlyphPath(outline: MornyeGlyphFont.Outline, slotPx: Float): Path {
    val scale = slotPx / outline.upem
    val inkWidth = (outline.right - outline.left) * scale
    val inkHeight = (outline.top - outline.bottom) * scale
    // the ink centred in the square: the box the face states, translated to the slot's centre
    val dx = (slotPx - inkWidth) / 2f - outline.left * scale
    // y flips: the face's axis runs up, the canvas's runs down — the ink's top edge lands at
    // the slot's top, its height drawn downwards
    val dy = (slotPx - inkHeight) / 2f + outline.top * scale
    val path = Path()
    for (contour in outline.contours) {
        emitContour(contour, scale, dx, dy, path)
    }
    return path
}

/** one contour: TrueType's on/off points as quadratic curves, ends joined back to the start */
private fun emitContour(
    contour: MornyeGlyphFont.Contour,
    scale: Float,
    dx: Float,
    dy: Float,
    path: Path,
) {
    val pts = contour.pts
    val n = pts.size
    if (n < 2) return
    // the first on-curve point starts the contour; an all-off-curve contour starts at the
    // implied on-curve midpoint of its last and first points instead
    val firstOn = pts.indexOfFirst { it.on }
    val start = if (firstOn == -1) {
        MornyeGlyphFont.Pt((pts[n - 1].x + pts[0].x) / 2f, (pts[n - 1].y + pts[0].y) / 2f, true)
    } else {
        pts[firstOn]
    }
    path.moveTo(start.x * scale + dx, dy - start.y * scale)
    val startIndex = if (firstOn == -1) 0 else firstOn
    var i = if (firstOn == -1) 0 else firstOn + 1
    var guard = 0
    while (guard++ < 2 * n + 4) {
        val p = pts[i]
        val nextIndex = (i + 1) % n
        val next = pts[nextIndex]
        if (p.on) {
            path.lineTo(p.x * scale + dx, dy - p.y * scale)
            if (nextIndex == startIndex) break
            i = nextIndex
        } else {
            if (next.on) {
                // an off-curve point between two on-curve points: one quadratic through it
                path.quadraticBezierTo(
                    p.x * scale + dx, dy - p.y * scale,
                    next.x * scale + dx, dy - next.y * scale,
                )
                if (nextIndex == startIndex) break
                i = nextIndex
            } else {
                // two off-curve points in a row: the on-curve point they share is implied at
                // their midpoint, and the curve stops there
                path.quadraticBezierTo(
                    p.x * scale + dx, dy - p.y * scale,
                    (p.x + next.x) / 2f * scale + dx, dy - (p.y + next.y) / 2f * scale,
                )
                i = nextIndex
                // an all-off-curve contour: once the wrap lands back on its start, every
                // point has had its curve and the contour is closed
                if (firstOn == -1 && i == startIndex) break
            }
        }
    }
    path.close()
}
