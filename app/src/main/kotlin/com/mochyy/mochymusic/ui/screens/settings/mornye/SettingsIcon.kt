// SettingsIcon.kt
// Settings rows ask for an icon by Sora drawable id; settingsIcon() answers with the matching Mornye Cupertino glyph
// (lib/theme/mornye_icons.dart mornyeIconFor maps Material roles to CupertinoIcons the same way), drawn from
// res/font/mornye_cupertino_icons.ttf by Android's font engine. Ids with no icon meaning (brand logos, the app mark,
// artwork) keep their own image.

package com.mochyy.mochymusic.ui.screens.settings.mornye

import androidx.annotation.DrawableRes
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineHeightStyle
import com.mochyy.mochymusic.R

/** The Mornye glyph for a settings icon drawable, or the drawable itself when it is a logo or artwork. */
@Composable
fun settingsIcon(@DrawableRes id: Int): Painter {
    val codePoint = SoraToMornyeGlyph[id] ?: return painterResource(id)
    val measurer = rememberTextMeasurer()
    val fallback = LocalContentColor.current
    return remember(codePoint, measurer, fallback) { MornyeGlyphPainter(mornyeGlyph(codePoint), measurer, fallback) }
}

/** One glyph filling the smaller side of its slot, centred; tinted by Icon's colour filter when there is one. */
private class MornyeGlyphPainter(
    private val glyph: String,
    private val measurer: TextMeasurer,
    private val color: Color,
) : Painter() {
    private var filter: ColorFilter? = null

    override val intrinsicSize: Size get() = Size.Unspecified

    override fun applyColorFilter(colorFilter: ColorFilter?): Boolean {
        filter = colorFilter
        return true
    }

    override fun DrawScope.onDraw() {
        val side = size.minDimension
        if (side <= 0f) return
        val fontSize = side.toDp().toSp()
        val layout = measurer.measure(
            text = AnnotatedString(glyph),
            style = TextStyle(
                fontFamily = MornyeIconFamily,
                fontSize = fontSize,
                lineHeight = fontSize,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
                lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
            ),
            softWrap = false,
            maxLines = 1,
        )
        val topLeft = Offset((size.width - layout.size.width) / 2f, (size.height - layout.size.height) / 2f)
        val f = filter
        if (f == null) {
            drawText(layout, color = color, topLeft = topLeft)
        } else {
            drawIntoCanvas { canvas ->
                canvas.saveLayer(Rect(Offset.Zero, size), Paint().apply { colorFilter = f })
                drawText(layout, color = Color.Black, topLeft = topLeft)
                canvas.restore()
            }
        }
    }
}

/** Sora settings drawables to Mornye Cupertino glyphs (every name verified in the font with fontTools). */
private val SoraToMornyeGlyph: Map<Int, Int> = mapOf(
    R.drawable.account to MornyeIcons.personCircle,
    R.drawable.add to MornyeIcons.plus,
    R.drawable.album to MornyeIcons.squareStack,
    R.drawable.arrow_back_ios to MornyeIcons.back,
    R.drawable.arrow_downward to MornyeIcons.arrowDown,
    R.drawable.arrow_forward to MornyeIcons.arrowRight,
    R.drawable.arrow_upward to MornyeIcons.arrowUp,
    R.drawable.artist to MornyeIcons.person,
    R.drawable.backup to MornyeIcons.cloudUpload,
    R.drawable.biotech to MornyeIcons.ant,
    R.drawable.bluetooth to MornyeIcons.bluetooth,
    R.drawable.bolt to MornyeIcons.bolt,
    R.drawable.bug_report to MornyeIcons.ant,
    R.drawable.cached to MornyeIcons.arrow2Circlepath,
    R.drawable.cast_connected to MornyeIcons.tv,
    R.drawable.cellular to MornyeIcons.antennaRadiowavesLeftRight,
    R.drawable.check to MornyeIcons.checkmark,
    R.drawable.clear_all to MornyeIcons.trash,
    R.drawable.close to MornyeIcons.xmark,
    R.drawable.cloud to MornyeIcons.cloud,
    R.drawable.connect_people to MornyeIcons.person2,
    R.drawable.content_copy to MornyeIcons.docOnDoc,
    R.drawable.contrast to MornyeIcons.circleLefthalfFill,
    R.drawable.delete to MornyeIcons.trash,
    R.drawable.dns to MornyeIcons.cube,
    R.drawable.download to MornyeIcons.arrowDownToLine,
    R.drawable.drag_handle to MornyeIcons.lineHorizontal3,
    R.drawable.edit to MornyeIcons.pencil,
    R.drawable.equalizer to MornyeIcons.sliderHorizontal3,
    R.drawable.expand_less to MornyeIcons.chevronUp,
    R.drawable.expand_more to MornyeIcons.chevronDown,
    R.drawable.extension to MornyeIcons.cube,
    R.drawable.fast_forward to MornyeIcons.forwardFill,
    R.drawable.favorite to MornyeIcons.heartFill,
    R.drawable.fullscreen to MornyeIcons.arrowDownRightArrowUpLeft,
    R.drawable.graphic_eq to MornyeIcons.waveform,
    R.drawable.grid_view to MornyeIcons.squareGrid2x2,
    R.drawable.group_outlined to MornyeIcons.person3,
    R.drawable.history to MornyeIcons.clock,
    R.drawable.home to MornyeIcons.houseFill,
    R.drawable.home_outlined to MornyeIcons.house,
    R.drawable.ic_chevron_right to MornyeIcons.chevronRight,
    R.drawable.ic_untitled_heart to MornyeIcons.heartFill,
    R.drawable.ic_untitled_heart_unfill to MornyeIcons.heart,
    R.drawable.image to MornyeIcons.photo,
    R.drawable.info to MornyeIcons.infoCircle,
    R.drawable.key to MornyeIcons.lockShield,
    R.drawable.language to MornyeIcons.globe,
    R.drawable.library_add to MornyeIcons.plusCircle,
    R.drawable.library_music to MornyeIcons.musicNoteList,
    R.drawable.linear_scale to MornyeIcons.lineHorizontal3,
    R.drawable.link to MornyeIcons.link,
    R.drawable.lock to MornyeIcons.lock,
    R.drawable.login to MornyeIcons.arrowRight,
    R.drawable.logout to MornyeIcons.arrowLeft,
    R.drawable.lyrics to MornyeIcons.quoteBubble,
    R.drawable.mic to MornyeIcons.mic,
    R.drawable.more_horiz to MornyeIcons.ellipsis,
    R.drawable.more_vert to MornyeIcons.ellipsisVertical,
    R.drawable.music_history to MornyeIcons.clock,
    R.drawable.music_note to MornyeIcons.musicNote,
    R.drawable.navigate_next to MornyeIcons.chevronRight,
    R.drawable.network_node to MornyeIcons.globe,
    R.drawable.network_update to MornyeIcons.arrow2Circlepath,
    R.drawable.palette to MornyeIcons.paintbrush,
    R.drawable.pause to MornyeIcons.pauseFill,
    R.drawable.person to MornyeIcons.person,
    R.drawable.play to MornyeIcons.playFill,
    R.drawable.playlist_add to MornyeIcons.plusCircle,
    R.drawable.playlist_play to MornyeIcons.musicNoteList,
    R.drawable.puzzle to MornyeIcons.cube,
    R.drawable.queue_drag_handle to MornyeIcons.lineHorizontal3,
    R.drawable.queue_music to MornyeIcons.musicNoteList,
    R.drawable.radio to MornyeIcons.antennaRadiowavesLeftRight,
    R.drawable.radio_button_checked to MornyeIcons.checkmarkCircleFill,
    R.drawable.radio_button_unchecked to MornyeIcons.circle,
    R.drawable.refresh to MornyeIcons.arrowClockwise,
    R.drawable.restore to MornyeIcons.arrowCounterclockwise,
    R.drawable.screen_rotation to MornyeIcons.arrowClockwise,
    R.drawable.screenshot to MornyeIcons.photo,
    R.drawable.sd_card to MornyeIcons.folder,
    R.drawable.search_filled to MornyeIcons.search,
    R.drawable.search_outline to MornyeIcons.search,
    R.drawable.security to MornyeIcons.shield,
    R.drawable.settings to MornyeIcons.gear,
    R.drawable.share to MornyeIcons.share,
    R.drawable.shuffle to MornyeIcons.shuffle,
    R.drawable.skip_next to MornyeIcons.forwardFill,
    R.drawable.sliders to MornyeIcons.sliderHorizontal3,
    R.drawable.slow_motion_video to MornyeIcons.timer,
    R.drawable.smartphone to MornyeIcons.devicePhonePortrait,
    R.drawable.solar_eye to MornyeIcons.eye,
    R.drawable.sparks to MornyeIcons.sparkles,
    R.drawable.speed to MornyeIcons.gauge,
    R.drawable.storage to MornyeIcons.tray,
    R.drawable.swipe to MornyeIcons.arrowSwap,
    R.drawable.sync to MornyeIcons.arrow2Circlepath,
    R.drawable.translate to MornyeIcons.globe,
    R.drawable.trending_up to MornyeIcons.chartBar,
    R.drawable.tune to MornyeIcons.sliderHorizontal3,
    R.drawable.undo to MornyeIcons.arrowUturnLeft,
    R.drawable.update to MornyeIcons.arrowClockwise,
)
