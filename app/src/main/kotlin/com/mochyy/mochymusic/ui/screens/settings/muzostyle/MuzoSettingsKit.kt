// MuzoSettingsKit.kt
// The settings kit for every subpage, drawn in the Mornye style ported one to one from
// https://github.com/mornyeapp/Mornye (see ui/screens/settings/mornye/MornyeSettingsKit.kt for the
// ported values): a rounded-top sheet over black, a pinned header with the glass back disc and the
// centered page name, inset groups of hairline-parted rows, Google Sans Flex text, the wide-oval
// Mornye switch and the sliding segmented control. The Muzo row APIs keep their signatures so the
// pages that build on them stay untouched.

package com.mochyy.mochymusic.ui.screens.settings.muzostyle

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.onPlaced
import androidx.compose.foundation.relocation.bringIntoViewRequester
import com.mochyy.mochymusic.ui.component.reveal
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeChoiceMark
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeChevron
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeFontFamily
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeIcon
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeRowDivider
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeSectionHeader
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeSettingsPage
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeSettingsGroup
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeSwitch
import com.mochyy.mochymusic.ui.screens.settings.mornye.mornyeGlyph
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeSettingsTokens as MT
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSettingsTokens as T

/** a whole settings page: the Mornye sheet — back disc and centered name, then the content */
@Composable
internal fun MuzoSettingsPage(
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    largeTitle: String? = null,
    explainer: String? = null,
    /** the page this one sits under, written beside the back arrow ("‹ Customisation") */
    backLabel: String? = null,
    /** an optional search field under the title and explainer (the pages that had SubSettingsScaffold's searchBar) */
    searchBar: (@Composable () -> Unit)? = null,
    /** a small mark beside the page name, like a beta tag (SubSettingsScaffold's titleBadge) */
    titleBadge: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) = MornyeSettingsPage(
    title = title,
    onBack = onBack,
    modifier = modifier,
    largeTitle = largeTitle,
    explainer = explainer,
    backLabel = backLabel,
    searchBar = searchBar,
    titleBadge = titleBadge,
    content = content,
)

/** a section heading in the gap above a group: secondary colour, sentence case as written */
@Composable
internal fun MuzoSectionHeading(text: String) = MornyeSectionHeader(text)

/**
 * one rounded group of rows with hairline dividers inset past the icon: rows that carry a
 * leading glyph or icon pass [iconInset] so their dividers clear it, as Mornye's
 * rowIconDividerIndent does
 */
@Composable
internal fun MuzoGroup(rows: List<@Composable () -> Unit>, modifier: Modifier = Modifier, iconInset: Boolean = false) {
    MornyeSettingsGroup(modifier = modifier) {
        rows.forEachIndexed { i, row ->
            row()
            if (i < rows.lastIndex) MornyeRowDivider(iconInset = iconInset)
        }
    }
}

/**
 * the settings-search flash the old rows had: the row whose title matches SettingsHighlight.pending claims it, scrolls
 * into view and fades a soft highlight in and out (same 320 ms / 2400 ms timing as SettingsGroup's rows)
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun muzoHighlight(key: String): Modifier {
    val requester = androidx.compose.runtime.remember { androidx.compose.foundation.relocation.BringIntoViewRequester() }
    val placement = androidx.compose.runtime.remember { com.mochyy.mochymusic.ui.component.SettingsPlacement() }
    val settingsScroll = com.mochyy.mochymusic.ui.component.LocalSettingsScroll.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    androidx.compose.runtime.LaunchedEffect(key) {
        androidx.compose.runtime.snapshotFlow { com.mochyy.mochymusic.ui.component.SettingsHighlight.pending }.collect { pending ->
            if (pending != key) return@collect
            com.mochyy.mochymusic.ui.component.SettingsHighlight.pending = null
            com.mochyy.mochymusic.ui.component.SettingsHighlight.active = key
            kotlinx.coroutines.delay(320)
            val target = placement.coords
            if (settingsScroll != null && target != null) settingsScroll.reveal(target, density) else requester.bringIntoView()
            kotlinx.coroutines.delay(2400)
            if (com.mochyy.mochymusic.ui.component.SettingsHighlight.active == key) com.mochyy.mochymusic.ui.component.SettingsHighlight.active = null
        }
    }
    val alpha = androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (com.mochyy.mochymusic.ui.component.SettingsHighlight.active == key) 1f else 0f,
        animationSpec = androidx.compose.animation.core.tween(durationMillis = 450),
        label = "muzoHighlight",
    )
    val color = T.Text
    return Modifier
        .bringIntoViewRequester(requester)
        .onPlaced { placement.coords = it }
        .drawBehind { if (alpha.value > 0.01f) drawRect(color.copy(alpha = 0.12f * alpha.value)) }
}

/**
 * The row's leading glyph: a Cupertino symbol of the Mornye face when the row names one
 * (SettingsItem's AppIcon slot, 24dp in the secondary colour), else the drawable the page
 * carries, drawn the same 24dp in the same tone — the icon every row's title reads beside,
 * 12dp before it, exactly as the reference's own rows carry theirs.
 */
@Composable
private fun MuzoRowIcon(glyph: Int?, icon: Int?) {
    if (glyph != null) {
        MornyeIcon(
            glyph = mornyeGlyph(glyph),
            size = 24.dp,
            tint = T.Secondary,
        )
    } else if (icon != null) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = T.Secondary,
            modifier = Modifier.size(24.dp),
        )
    }
}

/** the row's title and description column, as Mornye draws it: bodyLarge title, bodySmall note */
@Composable
private fun RowText(
    title: String,
    description: String?,
    modifier: Modifier,
    subtitleSize: androidx.compose.ui.unit.TextUnit = MT.RowSubtitle,
    glyph: Int? = null,
    icon: Int? = null,
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        if (glyph != null || icon != null) {
            MuzoRowIcon(glyph = glyph, icon = icon)
            Spacer(Modifier.width(MT.RowIconGap))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
        Text(
            title,
            color = T.Text,
            style = TextStyle(fontSize = T.RowTitle, fontWeight = MT.RowTitleWeight, fontFamily = MornyeFontFamily),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (!description.isNullOrBlank()) {
            Spacer(Modifier.height(MT.SubtitleGap))
            Text(
                description,
                color = T.Secondary,
                style = TextStyle(fontSize = subtitleSize, fontWeight = MT.RowSubtitleWeight, fontFamily = MornyeFontFamily),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
        }
    }
}

/** glyph or drawable icon, title, optional description, then a trailing value and a chevron */
@Composable
internal fun MuzoRow(
    title: String,
    onClick: () -> Unit,
    icon: Int? = null,
    glyph: Int? = null,
    description: String? = null,
    value: String? = null,
    showChevron: Boolean = true,
    enabled: Boolean = true,
    /** the settings-search key this row answers to; null (most rows) means no highlight machinery at all */
    searchKey: String? = null,
) {
    val interaction = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = MT.RowMinHeight)
            .then(if (searchKey != null) muzoHighlight(searchKey) else Modifier)
            .drawBehind { if (pressed) drawRect(color = T.Text.copy(alpha = 0.10f)) }
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = MT.RowPaddingH, vertical = MT.RowPaddingV),
    ) {
        RowText(title, description, Modifier.weight(1f), glyph = glyph, icon = icon)
        if (!value.isNullOrBlank()) {
            Text(
                value,
                color = T.Secondary,
                style = TextStyle(fontSize = T.RowValue, fontWeight = MT.RowValueWeight, fontFamily = MornyeFontFamily),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        if (showChevron) {
            Spacer(Modifier.width(MT.SwitchGap))
            MornyeChevron()
        }
    }
}

/** glyph or drawable icon, title, optional description and the wide-oval Mornye switch */
@Composable
internal fun MuzoSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: Int? = null,
    glyph: Int? = null,
    description: String? = null,
    enabled: Boolean = true,
    /** the settings-search key this row answers to; null (most rows) means no highlight machinery at all */
    searchKey: String? = null,
) {
    val interaction = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = MT.RowMinHeight)
            .then(if (searchKey != null) muzoHighlight(searchKey) else Modifier)
            .drawBehind { if (pressed) drawRect(color = T.Text.copy(alpha = 0.10f)) }
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Switch) { onCheckedChange(!checked) }
            .padding(horizontal = MT.RowPaddingH, vertical = MT.RowPaddingVCompact),
    ) {
        RowText(title, description, Modifier.weight(1f), MT.RowSubtitleMedium, glyph = glyph, icon = icon)
        Spacer(Modifier.width(MT.SwitchGap))
        MornyeSwitch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}

/** a highlighted note inside the page, like Integrations' Last.fm 'Leaving soon' card */
@Composable
internal fun MuzoNoticeCard(text: String) {
    Text(
        text,
        color = T.Text,
        style = TextStyle(fontSize = T.SectionHeading, fontFamily = MornyeFontFamily),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = MT.GroupInset, vertical = 6.dp)
            .clip(RoundedCornerShape(MT.GroupRadius))
            .background(MT.Group)
            .padding(16.dp),
    )
}

/** a footer note under a group */
@Composable
internal fun MuzoFooterNote(text: String) {
    Text(
        text,
        color = T.Secondary,
        style = TextStyle(fontSize = T.SectionHeading, fontFamily = MornyeFontFamily),
        modifier = Modifier.padding(start = MT.SectionStart, end = MT.SectionStart, top = 8.dp, bottom = 8.dp),
    )
}

/** the search field at the bottom of the settings home: the kit's glass pill (AppSearchField) */
@Composable
internal fun MuzoSearchField(value: String, onValueChange: (String) -> Unit, placeholder: String) {
    com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeSearchField(
        query = value,
        onQueryChange = onValueChange,
        hint = placeholder,
    )
}

/** glyph or drawable icon, title, optional description and the current value, with a full-width slider under it */
@Composable
internal fun MuzoSliderRow(
    title: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    valueText: String,
    icon: Int? = null,
    glyph: Int? = null,
    description: String? = null,
    steps: Int = 0,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    /** the settings-search key this row answers to; null means no highlight machinery */
    searchKey: String? = null,
) {
    Column(
        modifier
            .fillMaxWidth()
            .then(if (searchKey != null) muzoHighlight(searchKey) else Modifier)
            .padding(horizontal = MT.RowPaddingH, vertical = MT.RowPaddingVCompact),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp)) {
            RowText(title, description, Modifier.weight(1f), glyph = glyph, icon = icon)
            Text(valueText, color = if (enabled) T.Secondary else T.Secondary.copy(alpha = 0.5f), style = TextStyle(fontSize = T.RowValue, fontWeight = MT.RowValueWeight, fontFamily = MornyeFontFamily), maxLines = 1, modifier = Modifier.padding(start = 8.dp))
        }
        // the iOS 27 slider of the Mornye style: a 6dp track, the accent active part, the white
        // 37x24 capsule thumb (lib/widgets/mornye_slider.dart)
        com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeSlider(
            value = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start)).coerceIn(0f, 1f),
            onValueChange = { fraction -> onValueChange(lerp(valueRange.start, valueRange.endInclusive, fraction)) },
            enabled = enabled,
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = title; stateDescription = valueText },
        )
    }
}

/** one of several choices: glyph or drawable icon, title, optional description and a check on the selected one */
@Composable
internal fun MuzoChoiceRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    icon: Int? = null,
    glyph: Int? = null,
    description: String? = null,
    enabled: Boolean = true,
    /** the settings-search key this row answers to; null means no highlight machinery */
    searchKey: String? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (searchKey != null) muzoHighlight(searchKey) else Modifier)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = MT.RowPaddingH, vertical = MT.RowPaddingV),
    ) {
        RowText(title, description, Modifier.weight(1f), glyph = glyph, icon = icon)
        Spacer(Modifier.width(MT.SwitchGap))
        MornyeChoiceMark(selected = selected)
    }
}
