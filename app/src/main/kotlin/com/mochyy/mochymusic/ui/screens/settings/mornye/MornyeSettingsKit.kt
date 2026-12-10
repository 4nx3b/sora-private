// MornyeSettingsKit.kt
// The Mornye settings kit, ported one to one from https://github.com/mornyeapp/Mornye:
//  - MornyePageSheet (lib/widgets/mornye_page_sheet.dart): a settings page rises over black as a
//    rounded-top sheet, 10dp under the status bar, 38dp top corners, filled #1c1c1e.
//  - MornyePageSheetHeader: a pinned row, top 16 / bottom 12, a 44dp glass back disc with a 22dp
//    arrow at 16dp from the edge, the page name centered, 17sp w600.
//  - SettingsGroup (lib/widgets/settings_group.dart): one rounded 28dp surface of the sheet's
//    group fill #2c2c2e, rows parted by hairlines of outlineVariant.
//  - SettingsItem / SettingsSwitchItem: 20dp sides, 16dp tall rows (switch rows 12dp), bodyLarge
//    titles, bodySmall/bodyMedium subtitles in onSurfaceVariant 2dp under the title, a forward
//    chevron on links, a SettingsChoiceMark check on choices.
//  - MornyeSegmentedControl + MornyeSelectionPill: the 56dp pill of segments with the sliding
//    selected segment.
// Every value is measured from the Mornye sources and re-measured against the user's screenshot.

package com.mochyy.mochymusic.ui.screens.settings.mornye

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mochyy.mochymusic.LocalPlayerAwareWindowInsets
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeSettingsTokens as T

// the dimple fill of a sheet's 44dp back disc, as the glass draws it over the dark sheet
internal val MornyeBackDisc = Color(0xFF2B2B2D)

/**
 * A whole settings subpage as Mornye shows one: a rounded-top sheet rising over black from just
 * under the status bar, a pinned header with the glass back disc and the centered page name, then
 * the page's groups. The sheet scrolls its own content under the pinned header.
 */
@Composable
fun MornyeSettingsPage(
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    largeTitle: String? = null,
    explainer: String? = null,
    backLabel: String? = null,
    searchBar: (@Composable () -> Unit)? = null,
    titleBadge: (@Composable () -> Unit)? = null,
    /** an outside scroll state to drive (a preview that hides when scrolled past); null makes its own */
    scrollState: ScrollState? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottom = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding()
    val scrollState = scrollState ?: rememberScrollState()
    // the header scrolls with the page, so a highlighted row only needs to clear the status bar
    val settingsScroll = remember(scrollState, statusTop) {
        com.mochyy.mochymusic.ui.component.SettingsScroll(scrollState, statusTop + 8.dp)
    }

    Column(
        modifier
            .fillMaxSize()
            .background(T.Scrim)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(top = T.SheetTopGap),
    ) {
        // the sheet itself: rounded top corners over the black behind it
        Column(
            Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(topStart = T.SheetRadius, topEnd = T.SheetRadius))
                .background(T.Sheet)
                .verticalScroll(scrollState),
        ) {
            MornyeSheetHeader(title = title, onBack = onBack, badge = titleBadge)
            if (searchBar != null) {
                searchBar()
            }
            CompositionLocalProvider(
                com.mochyy.mochymusic.ui.component.LocalSettingsScroll provides settingsScroll,
            ) {
                if (largeTitle != null) {
                    Text(
                        largeTitle,
                        color = T.Text,
                        style = TextStyle(fontSize = T.LargeTitle, fontWeight = FontWeight.Bold, fontFamily = MornyeFontFamily),
                        modifier = Modifier.padding(start = T.GroupInset, top = 8.dp),
                    )
                }
                if (explainer != null) {
                    Text(
                        explainer,
                        color = T.Secondary,
                        style = TextStyle(fontSize = T.RowSubtitleMedium, fontFamily = MornyeFontFamily),
                        modifier = Modifier.padding(horizontal = T.GroupInset, vertical = 8.dp),
                    )
                }
                content()
            }
            Spacer(Modifier.height(bottom + 16.dp))
        }
    }
}

/** the pinned sheet header: a 44dp glass back disc, the page name centered, 17sp w600 */
@Composable
private fun MornyeSheetHeader(title: String, onBack: (() -> Unit)?, badge: (@Composable () -> Unit)?) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = T.SheetHeaderButton + T.SheetHeaderTop + T.SheetHeaderBottom)
            .padding(start = T.GroupInset, end = T.GroupInset, top = T.SheetHeaderTop, bottom = T.SheetHeaderBottom),
    ) {
        if (onBack != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(T.SheetHeaderButton)
                    .clip(CircleShape)
                    .background(MornyeBackDisc)
                    .clickable(role = Role.Button, onClick = onBack),
            ) {
                Icon(
                    painter = painterResource(R.drawable.arrow_back),
                    contentDescription = null,
                    tint = T.Text,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Text(
                title,
                color = T.Text,
                style = TextStyle(fontSize = T.SheetTitle, fontWeight = T.SheetTitleWeight, fontFamily = MornyeFontFamily),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        // the far side of the header balances the back disc's 44dp
        Box(Modifier.size(T.SheetHeaderButton)) { badge?.invoke() }
    }
}

/** a section heading as Mornye writes one: bodyLarge semibold in the secondary colour */
@Composable
fun MornyeSectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        color = T.Secondary,
        style = TextStyle(fontSize = T.SectionHeading, fontWeight = FontWeight.W600, fontFamily = MornyeFontFamily),
        modifier = modifier.padding(start = T.SectionStart, end = T.GroupInset, top = T.SectionTop, bottom = T.SectionBottom),
    )
}

/**
 * One settings group: a single 28dp rounded surface of the sheet's group fill. The rows inside
 * draw their own hairlines with [MornyeRowDivider]; the group adds none of its own.
 */
@Composable
fun MornyeSettingsGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = T.GroupInset, vertical = T.GroupVerticalMargin)
            .clip(RoundedCornerShape(T.GroupRadius))
            .background(T.Group),
    ) {
        content()
    }
}

/** the hairline a Mornye group parts its rows with, inset 20dp at both ends */
@Composable
fun MornyeRowDivider(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .padding(start = T.RowPaddingH, end = T.RowPaddingH)
            .height(1.dp)
            .background(T.Divider),
    )
}

/** the sheet header's 44dp glass back disc with its 22dp arrow, for pages that draw their own header */
@Composable
fun MornyeBackDiscButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(T.SheetHeaderButton)
            .clip(CircleShape)
            .background(MornyeBackDisc)
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Icon(
            painter = painterResource(R.drawable.arrow_back),
            contentDescription = null,
            tint = T.Text,
            modifier = Modifier.size(22.dp),
        )
    }
}

/** the trailing forward chevron of a page row: 24dp, the secondary colour */
@Composable
fun MornyeChevron() {
    Icon(
        painter = painterResource(R.drawable.chevron_right_px),
        contentDescription = null,
        tint = T.Secondary,
        modifier = Modifier.size(T.ChevronSize),
    )
}

/** the check a selected choice row carries, else an empty 24dp slot (SettingsChoiceMark) */
@Composable
fun MornyeChoiceMark(selected: Boolean) {
    if (selected) {
        Icon(
            painter = painterResource(R.drawable.check),
            contentDescription = null,
            tint = T.Check,
            modifier = Modifier.size(T.ChoiceMarkSize),
        )
    } else {
        Spacer(Modifier.size(T.ChoiceMarkSize))
    }
}

/**
 * A row of Mornye choice chips (lib/widgets/settings_group.dart's SettingsChoiceChip): each an equal chip of
 * the group's fill with its label centred, the selected one the lighter fill (#3a3a3c) with a semibold
 * label. One line of chips divides the width evenly; more wrap into a grid.
 */
@Composable
fun MornyeChoiceChips(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val columns = options.size.coerceAtMost(3)
    // chips wrap by row of `columns`, so every chip keeps the width of its slot
    val rows = options.chunked(columns)
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = T.GroupInset),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                row.forEach { label ->
                    val index = options.indexOf(label)
                    val selected = index == selectedIndex
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = T.ChoiceChipHeight)
                            .clip(RoundedCornerShape(T.ChoiceChipRadius))
                            .background(if (selected && enabled) T.ChoiceChipSelected else T.Group)
                            .clickable(enabled = enabled, role = Role.Button) { onSelect(index) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            label,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            color = if (selected && enabled) T.Text else T.Secondary,
                            style = TextStyle(
                                fontSize = T.RowSubtitleMedium,
                                fontWeight = if (selected) FontWeight.W600 else FontWeight.W400,
                                fontFamily = MornyeFontFamily,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                // a short last row keeps its chips at the same slot width
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/**
 * The Mornye segmented control: a 56dp pill of equal segments on a dim fill, the selected segment
 * a lighter pill that slides between slots, its label semibold.
 */
@Composable
fun MornyeSegmentedControl(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val count = labels.size.coerceAtLeast(1)
    // the pill slides between slots, as MornyeSelectionPill carries it
    val slide by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = tween(durationMillis = 250),
        label = "mornyeSegment",
    )
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .height(T.SegmentHeight)
            .clip(RoundedCornerShape(T.SegmentRadius))
            .background(Color(0xFF232325))
            .padding(T.SegmentPadding),
    ) {
        val slotWidth = maxWidth / count
        // the selected segment: a lighter pill the width of its slot, placed by the sliding fraction
        Box(
            Modifier
                .offset(x = slotWidth * slide)
                .width(slotWidth)
                .fillMaxHeight()
                .clip(RoundedCornerShape(T.SegmentSelectedRadius))
                .background(Color(0xFF3E3E40)),
        )
        Row(Modifier.fillMaxSize()) {
            labels.forEachIndexed { index, label ->
                val selected = index == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(enabled = enabled, role = Role.Button) {
                            if (index != selectedIndex) onSelect(index)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        color = T.Text,
                        style = TextStyle(
                            fontSize = T.SegmentLabel,
                            fontWeight = if (selected) FontWeight.W600 else FontWeight.W400,
                            fontFamily = MornyeFontFamily,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
