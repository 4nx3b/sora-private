// SettingsGroup.kt

package com.mochyy.mochymusic.ui.component

import com.mochyy.mochymusic.ui.theme.Space
import com.mochyy.mochymusic.ui.theme.Radius
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.ui.motion.columnFold
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.layout.onPlaced
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mochyy.mochymusic.ui.theme.LookTheme
import com.mochyy.mochymusic.ui.theme.RoundedCornerShape

enum class SettingsGroupStyle {

    Classic,

    Grouped,
}

@Composable
fun SettingsGroup(
    title: String? = null,
    items: List<SettingsItem>,
    style: SettingsGroupStyle = SettingsGroupStyle.Classic,
) {
    // inside a settings page each group leans back as it slides under the top bar
    val fold = LocalSettingsScroll.current
    val clearTopPx = with(androidx.compose.ui.platform.LocalDensity.current) { fold?.clearTop?.toPx() ?: 0f }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (fold != null) Modifier.columnFold(fold.state, clearTopPx) else Modifier)
    ) {

        title?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.labelLarge,
                // the measured Muzo grey on a dark palette, the theme's accent otherwise
                color = com.mochyy.mochymusic.ui.screens.settings.muzostyle.muzoOr(com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSettingsTokens.Secondary, MaterialTheme.colorScheme.primary),
                modifier = Modifier.padding(bottom = Space.s, top = Space.s)
            )
        }

        when (style) {
            SettingsGroupStyle.Classic -> ClassicItems(items)
            SettingsGroupStyle.Grouped -> GroupedItems(items)
        }
    }
}

@Composable
private fun ClassicItems(items: List<SettingsItem>) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        val visibleItems = items.filter { it.isVisible }
        items.forEach { item ->
            AnimatedVisibility(
                visible = item.isVisible,
                enter = expandVertically(animationSpec = tween(300)) + fadeIn(animationSpec = tween(300)),
                exit = shrinkVertically(animationSpec = tween(300)) + fadeOut(animationSpec = tween(300))
            ) {

                val shape = RoundedCornerShape(com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSettingsTokens.GroupRadius)

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = Space.s),
                    shape = shape,
                    colors = CardDefaults.cardColors(
                        containerColor = com.mochyy.mochymusic.ui.screens.settings.muzostyle.muzoOr(com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSettingsTokens.Group, LookTheme.cardFill(com.mochyy.mochymusic.ui.screens.search.SearchColors.Field))
                    ),
                    border = LookTheme.border,
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    SettingsItemRow(item = item, style = SettingsGroupStyle.Classic)
                }
            }
        }
    }
}

private class ItemCluster(
    val parent: SettingsItem,
    val subs: MutableList<SettingsItem> = mutableListOf(),
)

private fun clusterItems(items: List<SettingsItem>): List<ItemCluster> {
    val clusters = mutableListOf<ItemCluster>()
    items.forEach { item ->
        if (item.isSubOption && clusters.isNotEmpty()) {
            clusters.last().subs += item
        } else {
            clusters += ItemCluster(item)
        }
    }
    return clusters
}

@Composable
private fun GroupedItems(items: List<SettingsItem>) {
    val clusters = clusterItems(items)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSettingsTokens.GroupRadius),
        colors = CardDefaults.cardColors(
            containerColor = com.mochyy.mochymusic.ui.screens.settings.muzostyle.muzoOr(com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSettingsTokens.Group, LookTheme.cardFill(com.mochyy.mochymusic.ui.screens.search.SearchColors.Field))
        ),
        border = LookTheme.border,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(vertical = 6.dp)) {
            clusters.forEach { cluster ->
                AnimatedVisibility(
                    visible = cluster.parent.isVisible,
                    enter = expandVertically(animationSpec = tween(300)) + fadeIn(animationSpec = tween(300)),
                    exit = shrinkVertically(animationSpec = tween(300)) + fadeOut(animationSpec = tween(300))
                ) {
                    ClusterRows(cluster)
                }
            }
        }
    }
}

@Composable
private fun ClusterRows(cluster: ItemCluster) {
    val hasVisibleSubs = cluster.subs.any { it.isVisible }

    val pillAlpha by animateFloatAsState(
        targetValue = if (hasVisibleSubs) 1f else 0f,
        animationSpec = tween(300),
        label = "pillAlpha"
    )
    val pillInset by animateDpAsState(
        targetValue = if (hasVisibleSubs) 6.dp else 0.dp,
        animationSpec = tween(300),
        label = "pillInset"
    )

    // Expanded sub-menu background slightly brighter than accent surface, or pure outline under a look theme
    val pillColor = LookTheme.cardFill(Color(0xFF282830)).copy(alpha = pillAlpha)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = pillInset, vertical = pillInset / 2)
            .clip(RoundedCornerShape(22.dp))
            .background(pillColor)
    ) {
        Column {
            SettingsItemRow(item = cluster.parent, style = SettingsGroupStyle.Grouped)
            cluster.subs.forEach { sub ->
                AnimatedVisibility(
                    visible = sub.isVisible,
                    enter = expandVertically(animationSpec = tween(300)) + fadeIn(animationSpec = tween(300)),
                    exit = shrinkVertically(animationSpec = tween(300)) + fadeOut(animationSpec = tween(300))
                ) {
                    SettingsItemRow(item = sub, style = SettingsGroupStyle.Grouped)
                }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun SettingsItemRow(
    item: SettingsItem,
    style: SettingsGroupStyle,
) {
    // a row arrived at from search or a related link claims the request once, scrolls into view and flashes
    val key = item.highlightKey
    val requester = remember { androidx.compose.foundation.relocation.BringIntoViewRequester() }
    val settingsScroll = LocalSettingsScroll.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    val placement = remember { SettingsPlacement() }
    androidx.compose.runtime.LaunchedEffect(key) {
        if (key == null) return@LaunchedEffect
        // watched, not keyed on: clearing the request restarted the effect, so the row never scrolled and stayed lit
        androidx.compose.runtime.snapshotFlow { SettingsHighlight.pending }.collect { pending ->
            if (pending != key) return@collect
            SettingsHighlight.pending = null
            SettingsHighlight.active = key
            // let the page finish opening first, or it scrolls while still sliding in
            kotlinx.coroutines.delay(320)
            val target = placement.coords
            if (settingsScroll != null && target != null) settingsScroll.reveal(target, density) else requester.bringIntoView()
            kotlinx.coroutines.delay(2400)
            if (SettingsHighlight.active == key) SettingsHighlight.active = null
        }
    }

    val rowHaptics = rememberSettingsHaptics()
    val isFlashing = key != null && SettingsHighlight.active == key
    val highlightAlpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isFlashing) 1f else 0f,
        animationSpec = androidx.compose.animation.core.tween(durationMillis = 450),
        label = "settingsHighlight",
    )
    val highlightColor = MaterialTheme.colorScheme.primary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .bringIntoViewRequester(requester)
            .onPlaced { placement.coords = it }
            .drawBehind {
                if (highlightAlpha > 0.01f) {
                    drawRect(color = highlightColor.copy(alpha = 0.22f * highlightAlpha))
                }
            }
            .combinedClickable(
                enabled = item.enabled && (item.onClick != null || item.descriptionText != null),
                onClick = { if (item.onClick != null) rowHaptics.tap(); item.onClick?.invoke() },
                // holding a row shows its whole description, since the line under it is cut to one
                onLongClick = (item.detail ?: item.descriptionText)?.let { full ->
                    { TopToaster.show(full, iconRes = R.drawable.info) }
                },
            )
            .heightIn(min = com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSettingsTokens.RowHeight)
            .padding(horizontal = 20.dp, vertical = com.mochyy.mochymusic.ui.screens.settings.sora.RowVerticalPaddingDp.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {

        item.icon?.let { icon ->
            // a plain 24 dp icon in the text colour, like the reference rows (no tinted circle behind it)
            // the measured Muzo icon grey (raised to 3:1) on a dark palette, the theme's text colour otherwise
            val iconTint = if (!item.enabled) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f) else com.mochyy.mochymusic.ui.screens.settings.muzostyle.muzoOr(com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSettingsTokens.Icon, MaterialTheme.colorScheme.onSurface)
            Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                if (item.showBadge) {
                    BadgedBox(badge = { Badge(containerColor = MaterialTheme.colorScheme.error) }) {
                        SettingsRowIcon(icon, item.tintIcon, iconTint)
                    }
                } else {
                    SettingsRowIcon(icon, item.tintIcon, iconTint)
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
        }

        Column(
            modifier = Modifier.weight(1f)
        ) {

            val titleBaseStyle = if (style == SettingsGroupStyle.Grouped) {
                MaterialTheme.typography.bodyLarge
            } else {
                MaterialTheme.typography.titleMedium
            }
            val titleColor = when {
                !item.enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                else -> com.mochyy.mochymusic.ui.screens.settings.muzostyle.muzoOr(com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSettingsTokens.Text, MaterialTheme.colorScheme.onSurface)
            }
            ProvideTextStyle(titleBaseStyle.copy(color = titleColor, fontSize = com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSettingsTokens.RowTitle)) {
                item.title()
            }

            val descColor = if (!item.enabled) {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            } else {
                com.mochyy.mochymusic.ui.screens.settings.muzostyle.muzoOr(com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSettingsTokens.Secondary, MaterialTheme.colorScheme.onSurfaceVariant)
            }

            if (item.descriptionText != null) {
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = item.descriptionText,
                    style = MaterialTheme.typography.bodySmall,
                    color = descColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else if (item.descriptionText == null) {
                item.description?.let { desc ->
                    Spacer(modifier = Modifier.height(2.dp))
                    ProvideTextStyle(
                        MaterialTheme.typography.bodySmall.copy(color = descColor)
                    ) {

                        desc()
                    }
                }
            }
        }

        item.trailingContent?.let { trailing ->
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

data class SettingsItem(
    val icon: Painter? = null,
    val title: @Composable () -> Unit,
    val description: (@Composable () -> Unit)? = null,

    // a live value under the title, like the picked language or a signed-in account
    val descriptionText: String? = null,
    // the whole description for the hold-to-read toast, when the one-line version cuts it
    val detail: String? = null,
    val trailingContent: (@Composable () -> Unit)? = null,
    val showBadge: Boolean = false,
    val isHighlighted: Boolean = false,
    val tintIcon: Boolean = true,
    val iconShape: Shape? = null,
    val enabled: Boolean = true,
    val isVisible: Boolean = true,
    val isSubOption: Boolean = false,
    /** Identifier used by settings search to flash this row when the user arrives from a result. */
    val highlightKey: String? = null,
    // the title as shown in the app's language, so a page's own search finds it in any language
    val searchText: String? = null,
    val onClick: (() -> Unit)? = null,
    // a page link that shows a little screen of its page: drawn as a preview card above the section's rows
    val preview: (@Composable androidx.compose.foundation.layout.BoxScope.() -> Unit)? = null,
    val previewCategory: String? = null,
)

// the row's leading glyph: tinted vector icons at 24 dp, or a picture (avatar, artwork) clipped round
@Composable
private fun SettingsRowIcon(icon: Painter, tint: Boolean, color: Color) {
    if (tint) {
        Icon(painter = icon, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
    } else {
        Image(
            painter = icon,
            contentDescription = null,
            modifier = Modifier.size(24.dp).clip(com.mochyy.mochymusic.ui.theme.CircleShape),
            contentScale = ContentScale.Crop,
        )
    }
}

/**
 * SettingsItem rows drawn as one muzostyle group: a section heading, then a single 20 dp rounded card holding the same
 * rows (search keys, hold-to-read toasts, badges, trailing controls, sub-option clusters and show/hide animation all
 * kept, through ClusterRows). Same signature as SettingsGroup, so calls swap by name. Muzo colours only on a dark palette.
 */
@Composable
fun MuzoItemsGroup(
    title: String? = null,
    items: List<SettingsItem>,
    @Suppress("UNUSED_PARAMETER") style: SettingsGroupStyle = SettingsGroupStyle.Grouped,
) {
    val t = com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSettingsTokens
    val fold = LocalSettingsScroll.current
    val clearTopPx = with(androidx.compose.ui.platform.LocalDensity.current) { fold?.clearTop?.toPx() ?: 0f }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (fold != null) Modifier.columnFold(fold.state, clearTopPx) else Modifier)
    ) {
        title?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = t.SectionHeading),
                color = com.mochyy.mochymusic.ui.screens.settings.muzostyle.muzoOr(t.Secondary, MaterialTheme.colorScheme.primary),
                modifier = Modifier.padding(start = 16.dp, top = 24.dp, bottom = 8.dp),
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(t.GroupRadius))
                .background(com.mochyy.mochymusic.ui.screens.settings.muzostyle.muzoOr(t.Group, LookTheme.cardFill(com.mochyy.mochymusic.ui.screens.search.SearchColors.Field)))
                .padding(vertical = 6.dp)
        ) {
            clusterItems(items).forEach { cluster ->
                AnimatedVisibility(
                    visible = cluster.parent.isVisible,
                    enter = expandVertically(animationSpec = tween(300)) + fadeIn(animationSpec = tween(300)),
                    exit = shrinkVertically(animationSpec = tween(300)) + fadeOut(animationSpec = tween(300))
                ) {
                    ClusterRows(cluster)
                }
            }
        }
    }
}
