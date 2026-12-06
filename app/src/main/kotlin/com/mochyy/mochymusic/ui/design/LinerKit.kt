package com.mochyy.mochymusic.ui.design

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import coil3.compose.AsyncImage
import com.mochyy.mochymusic.ui.theme.ActivePalette
import com.mochyy.mochymusic.ui.theme.Radius
import com.mochyy.mochymusic.ui.theme.ScreenPadding
import com.mochyy.mochymusic.ui.theme.Size
import com.mochyy.mochymusic.ui.theme.Space

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    seeAllLabel: String? = null,
    onSeeAll: (() -> Unit)? = null,
    start: androidx.compose.ui.unit.Dp = ScreenPadding,
    end: androidx.compose.ui.unit.Dp = Space.s,
    top: androidx.compose.ui.unit.Dp = Space.xxl,
    bottom: androidx.compose.ui.unit.Dp = Space.s,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(start = start, end = end, top = top, bottom = bottom),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            color = ActivePalette.current.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (seeAllLabel != null && onSeeAll != null) {
            TextActionButton(seeAllLabel, onSeeAll)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrackRow(
    cover: Any?,
    title: String,
    meta: String?,
    // null: the row has nothing to open, so it doesn't react to taps (no press effect that does nothing)
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    showDivider: Boolean = true,
    contentPadding: androidx.compose.ui.unit.Dp = ScreenPadding,
    onLongClickLabel: String? = null,
    coverPlaceholder: (@Composable () -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val palette = ActivePalette.current
    val source = remember { MutableInteractionSource() }
    Column(modifier.fillMaxWidth().pressScale(source)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Size.trackRow)
                .combinedClickable(
                    interactionSource = source,
                    indication = androidx.compose.foundation.LocalIndication.current,
                    enabled = onClick != null || onLongClick != null,
                    onClick = onClick ?: {},
                    onLongClick = onLongClick,
                    onLongClickLabel = onLongClickLabel,
                )
                .padding(start = contentPadding, end = Space.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.m),
        ) {
            Box(
                Modifier
                    .size(Size.trackCover)
                    .clip(RoundedCornerShape(Radius.cover))
                    .background(palette.field),
            ) {
                coverPlaceholder?.invoke()
                AsyncImage(
                    model = cover,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!meta.isNullOrBlank()) {
                    Text(
                        meta,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                        color = palette.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            trailing()
        }
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(start = contentPadding + Size.trackCover + Space.m),
                thickness = Size.hairline,
                color = palette.divider,
            )
        }
    }
}

@Composable
fun TextActionButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val source = remember { MutableInteractionSource() }
    TextButton(
        onClick = onClick,
        interactionSource = source,
        modifier = modifier.heightIn(min = Size.target).pressScale(source),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = ActivePalette.current.accent)
    }
}

@Composable
private fun Modifier.pressScale(source: MutableInteractionSource): Modifier {
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, tween(100), label = "press")
    return this.scale(scale)
}
