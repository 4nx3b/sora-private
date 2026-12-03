package com.mochyy.mochymusic.ui.screens.muzo

import com.mochyy.mochymusic.ui.theme.Space
import com.mochyy.mochymusic.ui.theme.Radius
import androidx.compose.material3.MaterialTheme
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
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
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(percent = 50))
            .background(if (primary) MuzoColors.Text else MuzoColors.Raised)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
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
