package com.mochyy.mochymusic.ui.screens.muzo

import com.mochyy.mochymusic.ui.theme.Space
import com.mochyy.mochymusic.ui.theme.Radius
import androidx.compose.material3.MaterialTheme
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.composed
import com.mochyy.mochymusic.ui.design.rememberCalmMotion
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.mochyy.mochymusic.LocalPlayerAwareWindowInsets
import com.mochyy.mochymusic.R

object MuzoColors {
    val LogWarn = Color(0xFFFFD60A)
    val LogError = Color(0xFFFF6961)
    val Surface: Color get() = com.mochyy.mochymusic.ui.theme.ActivePalette.current.surface
    val Raised: Color get() = com.mochyy.mochymusic.ui.theme.ActivePalette.current.raised
    val Field: Color get() = com.mochyy.mochymusic.ui.theme.ActivePalette.current.field
    val Track: Color get() = com.mochyy.mochymusic.ui.theme.ActivePalette.current.track
    val Scrim = Color(0x99000000)
    val Selected: Color get() = com.mochyy.mochymusic.ui.theme.ActivePalette.current.selected
    val Text: Color get() = com.mochyy.mochymusic.ui.theme.ActivePalette.current.text
    val Muted: Color get() = com.mochyy.mochymusic.ui.theme.ActivePalette.current.muted
    val Divider: Color get() = com.mochyy.mochymusic.ui.theme.ActivePalette.current.divider
    val OnPrimary = Color.Black
    val Danger = Color(0xFFFF8A80)
}

val MuzoGutter = 16.dp
val MuzoMaxWidth = 600.dp

/** one motion language for the Muzo profile screens: short, eased, no bounce or overshoot */
internal object MuzoMotion {
    const val Press = 100
    const val State = 200
    const val Expand = 240
    const val Enter = 220
    // the brief's tokens: fast 150 ms, base 300 ms, 40 ms stagger, ease cubic-bezier(0.22, 1, 0.36, 1)
    const val Fast = 150
    const val Base = 300
    const val Stagger = 40
    val Ease = androidx.compose.animation.core.CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
}

/** a tween of ms on the brief's ease, or an instant snap when motion is turned down */
@Composable
internal fun <T> muzoEase(ms: Int = MuzoMotion.Base, delay: Int = 0): FiniteAnimationSpec<T> =
    if (rememberCalmMotion()) snap() else tween(ms, delayMillis = delay, easing = MuzoMotion.Ease)

/** a FastOutSlowIn tween of ms, or an instant snap when the user turned motion down (rememberCalmMotion) */
@Composable
internal fun <T> muzoTween(ms: Int): FiniteAnimationSpec<T> =
    if (rememberCalmMotion()) snap() else tween(ms, easing = FastOutSlowInEasing)

/** scales to 0.96 while pressed (100 ms); no scaling when motion is calm */
internal fun Modifier.muzoPress(source: MutableInteractionSource): Modifier = composed {
    val calm = rememberCalmMotion()
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed && !calm) 0.96f else 1f,
        tween(MuzoMotion.Press, easing = FastOutSlowInEasing),
        label = "muzoPress",
    )
    graphicsLayer { scaleX = scale; scaleY = scale }
}

/** the Threads-style profile palette as raw ARGB, so the contrast test needs no Compose */
internal object MuzoThreadsArgb {
    const val Surface = 0xFF101010L
    const val Raised = 0xFF1E1E1EL
    // thin dividers only (about 1.6:1, like Threads); borders of controls use ControlOutline
    const val Outline = 0xFF333638L
    // button and field borders: at least 3:1 against the surface
    const val ControlOutline = 0xFF6B6E70L
    const val Text = 0xFFF3F5F7L
    const val Muted = 0xFF999999L
    const val Accent = 0xFFFFFFFFL
    const val Danger = 0xFFFF3040L
}

/** Threads-style tokens for the Muzo profile, edit-profile and sign-in screens; screens use these, never literals */
object MuzoThreads {
    val Surface = Color(MuzoThreadsArgb.Surface)
    val Raised = Color(MuzoThreadsArgb.Raised)
    val Outline = Color(MuzoThreadsArgb.Outline)
    val ControlOutline = Color(MuzoThreadsArgb.ControlOutline)
    val Text = Color(MuzoThreadsArgb.Text)
    val Muted = Color(MuzoThreadsArgb.Muted)
    val Accent = Color(MuzoThreadsArgb.Accent)
    val OnAccent = Color(MuzoThreadsArgb.Surface)
    val Danger = Color(MuzoThreadsArgb.Danger)

    val ButtonRadius = 10.dp
    val CardRadius = 16.dp
    // Muzo profile controls are full pills: 44 dp tall, fully round (inside 48 dp touch targets)
    val PillHeight = 44.dp
    val PillShape = RoundedCornerShape(percent = 50)
    val Avatar = 84.dp

    val Name = androidx.compose.ui.text.TextStyle(fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold, color = Text)
    val Handle = androidx.compose.ui.text.TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Normal, color = Muted)
    val Body = androidx.compose.ui.text.TextStyle(fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.Normal, color = Text)
    val Button = androidx.compose.ui.text.TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Text)
    val Tab = androidx.compose.ui.text.TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    val Label = androidx.compose.ui.text.TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Text)
}

@Composable
fun MuzoPage(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Box(modifier.fillMaxSize().background(MuzoColors.Surface), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = MuzoMaxWidth).fillMaxSize(), content = content)
    }
}

@Composable
fun MuzoRoundIconButton(
    icon: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = 48.dp,
    iconSize: Dp = 20.dp,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(MuzoColors.Raised)
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = contentDescription, onClick = onClick)
            .graphicsLayer { alpha = if (enabled) 1f else 0.45f },
    ) {
        Icon(painterResource(icon), contentDescription = contentDescription, tint = MuzoColors.Text, modifier = Modifier.size(iconSize))
    }
}

@Composable
fun MuzoPillButton(
    text: String,
    primary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    horizontalPadding: Dp = 24.dp,
) {
    val source = remember { MutableInteractionSource() }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .heightIn(min = 48.dp)
            .muzoPress(source)
            .clip(RoundedCornerShape(percent = 50))
            .background(if (primary) MuzoColors.Text else MuzoColors.Raised)
            .clickable(source, androidx.compose.foundation.LocalIndication.current, enabled = enabled, role = Role.Button, onClick = onClick)
            .graphicsLayer { alpha = if (enabled) 1f else 0.45f }
            .padding(horizontal = horizontalPadding, vertical = 10.dp),
    ) {
        Text(
            text,
            color = if (primary) MuzoColors.OnPrimary else MuzoColors.Text,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
fun MuzoSegmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(percent = 50))
            .background(MuzoColors.Raised)
            .padding(3.dp),
    ) {
        val segment = maxWidth / options.size
        val offset by animateDpAsState(segment * selected, tween(220, easing = FastOutSlowInEasing), label = "segment")
        Box(
            Modifier
                .offset(x = offset)
                .width(segment)
                .fillMaxHeight()
                .clip(RoundedCornerShape(percent = 50))
                .background(MuzoColors.Selected),
        )
        Row(Modifier.fillMaxSize()) {
            options.forEachIndexed { index, label ->
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(percent = 50))
                        .clickable(role = Role.Tab) { onSelect(index) },
                ) {
                    Text(label, color = MuzoColors.Text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
fun MuzoAvatar(url: String?, size: Dp, modifier: Modifier = Modifier) {
    Box(modifier.size(size).clip(CircleShape).background(MuzoColors.Raised), contentAlignment = Alignment.Center) {
        if (url.isNullOrBlank()) {
            Icon(painterResource(R.drawable.person), contentDescription = null, tint = MuzoColors.Muted, modifier = Modifier.size(size / 2))
        } else {
            AsyncImage(model = url, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
fun MuzoArt(url: String?, size: Dp, modifier: Modifier = Modifier) {
    Box(modifier.size(size).clip(RoundedCornerShape(Radius.s)).background(MuzoColors.Raised), contentAlignment = Alignment.Center) {
        if (url.isNullOrBlank()) {
            Icon(painterResource(R.drawable.music_note), contentDescription = null, tint = MuzoColors.Muted, modifier = Modifier.size(size / 3))
        } else {
            AsyncImage(model = url, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
fun MuzoNote(text: String, modifier: Modifier = Modifier, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
    androidx.compose.foundation.layout.Column(modifier.padding(horizontal = MuzoGutter, vertical = Space.xl)) {
        Text(text, color = MuzoColors.Muted, style = MaterialTheme.typography.bodyLarge)
        if (actionLabel != null && onAction != null) {
            androidx.compose.material3.TextButton(onClick = onAction, modifier = Modifier.padding(top = Space.s)) {
                Text(actionLabel, style = MaterialTheme.typography.labelLarge, color = MuzoColors.Text)
            }
        }
    }
}

@Composable
fun muzoBottomPadding(): PaddingValues =
    PaddingValues(bottom = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding() + 16.dp)
