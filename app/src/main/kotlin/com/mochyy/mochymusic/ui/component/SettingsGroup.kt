// SettingsGroup.kt
// The grouped settings rows, drawn in the Mornye style ported one to one from
// https://github.com/mornyeapp/Mornye (lib/widgets/settings_group.dart): one 28dp rounded group of
// the sheet fill on every dark palette, rows with their leading icons 24dp in the secondary tone,
// bodyLarge titles and bodySmall notes in onSurfaceVariant, hairlines inset past the icon parting
// the rows, a forward chevron on page rows and the wide-oval Mornye switch on switch rows. Search
// keys, hold-to-read toasts, badges, trailing controls, sub-option clusters and show/hide
// animation all stay.

package com.mochyy.mochymusic.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.ui.motion.columnFold
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.layout.onPlaced
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeChevron
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeFontFamily
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeRowDivider
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeSettingsTokens as MT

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
                style = TextStyle(fontSize = MT.SectionHeading, fontWeight = FontWeight.W600, fontFamily = MornyeFontFamily),
                // the section heading's secondary colour
                color = MT.Secondary,
                modifier = Modifier.padding(start = MT.SectionStart, end = MT.GroupInset, top = MT.SectionTop, bottom = MT.SectionBottom)
            )
        }

        MornyeItemsRows(items)
    }
}

@Composable
private fun MornyeItemsRows(items: List<SettingsItem>) {
    // the group itself: a single 28dp rounded surface of the sheet's group fill
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = MT.GroupInset, vertical = MT.GroupVerticalMargin)
            .clip(RoundedCornerShape(MT.GroupRadius))
            .background(MT.Group),
    ) {
        val rows = items
        rows.forEachIndexed { index, item ->
            AnimatedVisibility(
                visible = item.isVisible,
                enter = expandVertically(animationSpec = tween(300)) + fadeIn(animationSpec = tween(300)),
                exit = shrinkVertically(animationSpec = tween(300)) + fadeOut(animationSpec = tween(300))
            ) {
                Column {
                    SettingsItemRow(item = item)
                    // the hairline parts a row from the one under it, while both are visible,
                    // inset past a leading icon as the reference's rowIconDividerIndent does
                    val nextVisible = rows.getOrNull(index + 1)?.isVisible == true
                    if (index < rows.lastIndex && nextVisible) {
                        MornyeRowDivider(iconInset = item.icon != null)
                    }
                }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun SettingsItemRow(
    item: SettingsItem,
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
    val highlightColor = MT.Check

    // a switch row sits tighter than a page row, as Mornye's SettingsSwitchItem does
    val vertical = if (item.isSwitchRow) MT.RowPaddingVCompact else MT.RowPaddingV

    // a row whose action cannot run now greys out, as Mornye's SettingsDimmed draws it at half
    val dimmed = Modifier.alpha(if (item.enabled) 1f else 0.5f)

    // the press highlight Mornye's rows take: MornyeTheme.controlFill (onSurface at 0.10 dark)
    val pressInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by pressInteraction.collectIsPressedAsState()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = MT.RowMinHeight)
            .then(dimmed)
            .bringIntoViewRequester(requester)
            .onPlaced { placement.coords = it }
            .drawBehind {
                if (highlightAlpha > 0.01f) {
                    drawRect(color = highlightColor.copy(alpha = 0.12f * highlightAlpha))
                }
                if (pressed) {
                    drawRect(color = MT.Text.copy(alpha = 0.10f))
                }
            }
            .combinedClickable(
                interactionSource = pressInteraction,
                indication = null,
                enabled = item.enabled && (item.onClick != null || item.descriptionText != null),
                onClick = { if (item.onClick != null) rowHaptics.tap(); item.onClick?.invoke() },
                // holding a row shows its whole description, since the line under it is cut to one
                onLongClick = (item.detail ?: item.descriptionText)?.let { full ->
                    { TopToaster.show(full, iconRes = R.drawable.info) }
                },
            )
            .padding(horizontal = MT.RowPaddingH, vertical = vertical),
        verticalAlignment = Alignment.CenterVertically
    ) {

        // the row's leading icon, as the reference's own rows carry beside their titles: 24dp in
        // the secondary tone (tinted over only when the item asks), 12dp before the text — the
        // slot the pages' SettingsItems have always carried, drawn again
        item.icon?.let { icon ->
            Icon(
                painter = icon,
                contentDescription = null,
                tint = if (item.tintIcon) MT.Secondary else androidx.compose.ui.graphics.Color.Unspecified,
                modifier = Modifier.size(24.dp),
            )
            Spacer(modifier = Modifier.width(MT.RowIconGap))
        }

        Column(
            modifier = Modifier.weight(1f)
        ) {
            ProvideTextStyle(
                TextStyle(
                    fontSize = MT.RowTitle,
                    fontWeight = MT.RowTitleWeight,
                    fontFamily = MornyeFontFamily,
                    color = MT.Text,
                )
            ) {
                item.title()
            }

            val descColor = MT.Secondary

            if (item.descriptionText != null) {
                Spacer(modifier = Modifier.height(MT.SubtitleGap))
                Text(
                    text = item.descriptionText,
                    style = TextStyle(
                        fontSize = if (item.isSwitchRow) MT.RowSubtitleMedium else MT.RowSubtitle,
                        fontFamily = MornyeFontFamily,
                    ),
                    color = descColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else if (item.descriptionText == null) {
                item.description?.let { desc ->
                    Spacer(modifier = Modifier.height(MT.SubtitleGap))
                    ProvideTextStyle(
                        TextStyle(
                            fontSize = if (item.isSwitchRow) MT.RowSubtitleMedium else MT.RowSubtitle,
                            fontFamily = MornyeFontFamily,
                            color = descColor,
                        )
                    ) {
                        desc()
                    }
                }
            }
        }

        item.trailingContent?.let { trailing ->
            Spacer(modifier = Modifier.width(MT.SwitchGap))
            trailing()
        } ?: run {
            // a page row with nothing on its right carries the forward chevron
            if (item.onClick != null) {
                Spacer(modifier = Modifier.width(MT.SwitchGap))
                MornyeChevron()
            }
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
    // a switch row takes the tighter Mornye SettingsSwitchItem padding
    val isSwitchRow: Boolean = false,
    /** Identifier used by settings search to flash this row when the user arrives from a result. */
    val highlightKey: String? = null,
    // the title as shown in the app's language, so a page's own search finds it in any language
    val searchText: String? = null,
    val onClick: (() -> Unit)? = null,
    // a page link that shows a little screen of its page: drawn as a preview card above the section's rows
    val preview: (@Composable androidx.compose.foundation.layout.BoxScope.() -> Unit)? = null,
    val previewCategory: String? = null,
)

/**
 * SettingsItem rows drawn as one Mornye group: a section heading, then a single 28dp rounded card
 * of the sheet's group fill holding the same rows (search keys, hold-to-read toasts, badges,
 * trailing controls, sub-option clusters and show/hide animation all kept). Same signature as the
 * old SettingsGroup, so calls swap by name.
 */
@Composable
fun MuzoItemsGroup(
    title: String? = null,
    items: List<SettingsItem>,
    @Suppress("UNUSED_PARAMETER") style: SettingsGroupStyle = SettingsGroupStyle.Grouped,
) {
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
                style = TextStyle(fontSize = MT.SectionHeading, fontWeight = FontWeight.W600, fontFamily = MornyeFontFamily),
                color = MT.Secondary,
                modifier = Modifier.padding(start = MT.SectionStart, end = MT.GroupInset, top = MT.SectionTop, bottom = MT.SectionBottom),
            )
        }
        MornyeItemsRows(items)
    }
}
