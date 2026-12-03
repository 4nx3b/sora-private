package com.mochyy.mochymusic.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import coil3.compose.AsyncImage
import com.mochyy.mochymusic.ui.theme.ActivePalette
import com.mochyy.mochymusic.ui.theme.Radius
import com.mochyy.mochymusic.ui.theme.ScreenPadding
import com.mochyy.mochymusic.ui.theme.Size
import com.mochyy.mochymusic.ui.theme.Space

@Composable
fun ArtworkBand(
    imageUrl: String?,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    height: Dp = Size.bandHeight,
    scrollProvider: () -> Float = { 0f },
    actions: @Composable RowScope.() -> Unit = {},
) {
    val palette = ActivePalette.current
    val base = MaterialTheme.colorScheme.background
    Box(modifier.fillMaxWidth().height(height).clipToBounds()) {
        Box(Modifier.matchParentSize().background(palette.field))
        AsyncImage(
            model = imageUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize().graphicsLayer {
                val scrolled = scrollProvider()
                translationY = scrolled * 0.5f
                alpha = (1f - scrolled / size.height.coerceAtLeast(1f)).coerceIn(0f, 1f)
            },
        )
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    0f to Color.Transparent,
                    0.6f to base.copy(alpha = 0.6f),
                    1f to base,
                ),
            ),
        )
        Column(
            Modifier.align(Alignment.BottomStart).padding(start = ScreenPadding, end = ScreenPadding, bottom = Space.l),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.displaySmall,
                color = palette.text,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Row(Modifier.align(Alignment.TopEnd).padding(Space.xs), verticalAlignment = Alignment.CenterVertically, content = actions)
    }
}

@Composable
fun BandIconButton(icon: Painter, contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(onClick = onClick, modifier = modifier.size(Size.target)) {
        Icon(icon, contentDescription = contentDescription, tint = ActivePalette.current.text)
    }
}

@Composable
fun EditorialHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val palette = ActivePalette.current
    Column(modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = ScreenPadding, end = Space.xs, top = Space.xl),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.displaySmall,
                    color = palette.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            actions()
        }
        HorizontalDivider(Modifier.padding(top = Space.l), thickness = Size.hairline, color = palette.divider)
    }
}

@Composable
fun ListShelf(
    title: String,
    modifier: Modifier = Modifier,
    seeAllLabel: String? = null,
    onSeeAll: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxWidth()) {
        SectionHeader(title = title, seeAllLabel = seeAllLabel, onSeeAll = onSeeAll)
        content()
    }
}

@Composable
fun <T> TwoUpGrid(
    items: List<T>,
    keyOf: (T) -> Any,
    modifier: Modifier = Modifier,
    columns: Int = 2,
    horizontalPadding: Dp = ScreenPadding,
    cell: @Composable (T) -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = horizontalPadding),
        verticalArrangement = Arrangement.spacedBy(Space.l),
    ) {
        items.chunked(columns.coerceAtLeast(1)).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                row.forEach { item ->
                    Box(Modifier.weight(1f)) {
                        key(keyOf(item)) { cell(item) }
                    }
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
fun TwoUpCell(
    imageUrl: String?,
    title: String,
    meta: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = ActivePalette.current
    Column(modifier.fillMaxWidth().clickable(onClick = onClick)) {
        AsyncImage(
            model = imageUrl,
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(Radius.cover))
                .background(palette.field),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = palette.text,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = Space.s),
        )
        if (meta != null) {
            Text(
                text = meta,
                style = MaterialTheme.typography.bodySmall,
                color = palette.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun SettingsGroup(
    title: String?,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = ScreenPadding,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = ActivePalette.current
    Column(modifier.fillMaxWidth().padding(horizontal = horizontalPadding)) {
        if (title != null) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = palette.muted,
                modifier = Modifier.padding(start = Space.xs, top = Space.xl, bottom = Space.s),
            )
        } else {
            Spacer(Modifier.height(Space.l))
        }
        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(Radius.m)).background(palette.field),
            content = content,
        )
    }
}

@Composable
fun SettingsRow(
    icon: Painter,
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    onClick: (() -> Unit)? = null,
    showDivider: Boolean = true,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val palette = ActivePalette.current
    Column(modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Size.settingsRow)
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(horizontal = Space.l, vertical = Space.s),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.m),
        ) {
            Box(
                modifier = Modifier.size(Size.iconCircle).clip(CircleShape).background(palette.raised),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = palette.text, modifier = Modifier.size(Size.settingsIcon))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (summary != null) {
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall,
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
                modifier = Modifier.padding(start = Space.l + Size.iconCircle + Space.m),
                thickness = Size.hairline,
                color = palette.divider,
            )
        }
    }
}
