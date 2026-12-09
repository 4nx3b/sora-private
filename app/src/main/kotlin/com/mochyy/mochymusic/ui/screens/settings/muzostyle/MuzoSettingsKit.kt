// MuzoSettingsKit.kt
// The Muzo-style settings kit: a one-to-one recreation of the user's Muzo app settings screenshots, built only from
// MuzoSettingsTokens (measured values). It deliberately does not use Sora's SettingsGroup / SubSettingsScaffold look.

package com.mochyy.mochymusic.ui.screens.settings.muzostyle

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.layout.onPlaced
import androidx.compose.foundation.relocation.bringIntoViewRequester
import com.mochyy.mochymusic.ui.component.reveal
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mochyy.mochymusic.LocalPlayerAwareWindowInsets
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSettingsTokens as T

/** a whole settings page: back arrow and page name, optional large title and explainer, then the content */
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
) {
    val bottom = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding()
    val scrollState = rememberScrollState()
    // the header scrolls with the page, so a highlighted row only needs to clear the status bar
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val settingsScroll = androidx.compose.runtime.remember(scrollState, statusTop) {
        com.mochyy.mochymusic.ui.component.SettingsScroll(scrollState, statusTop + 8.dp)
    }
    Column(
        modifier
            .fillMaxSize()
            .background(T.Page)
            .windowInsetsPadding(WindowInsets.statusBars)
            .verticalScroll(scrollState),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 4.dp),
        ) {
            if (onBack != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(role = Role.Button, onClick = onBack),
                ) {
                    Icon(painterResource(R.drawable.arrow_back), contentDescription = null, tint = T.Text, modifier = Modifier.size(24.dp))
                }
            }
            if (backLabel != null) {
                Text(backLabel, color = T.Secondary, style = TextStyle(fontSize = T.RowValue), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(end = 8.dp))
            }
            Text(title, color = T.Text, style = TextStyle(fontSize = T.RowTitle, fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (titleBadge != null) {
                Spacer(Modifier.width(8.dp))
                titleBadge()
            }
        }
        if (largeTitle != null) {
            Text(
                largeTitle,
                color = T.Text,
                style = TextStyle(fontSize = T.LargeTitle, fontWeight = FontWeight.Bold),
                modifier = Modifier.padding(horizontal = T.GroupInset).padding(top = 8.dp),
            )
        }
        if (explainer != null) {
            Text(
                explainer,
                color = T.Secondary,
                style = TextStyle(fontSize = T.RowValue),
                modifier = Modifier.padding(horizontal = T.GroupInset).padding(top = 8.dp, bottom = 8.dp),
            )
        }
        if (searchBar != null) {
            Box(Modifier.fillMaxWidth().padding(vertical = 8.dp)) { searchBar() }
        }
        // the scroll the settings-search highlight reveals rows in, as SubSettingsScaffold provides it
        androidx.compose.runtime.CompositionLocalProvider(com.mochyy.mochymusic.ui.component.LocalSettingsScroll provides settingsScroll) {
            content()
        }
        Spacer(Modifier.height(bottom + 16.dp))
    }
}

/** a section heading in the gap above a group: secondary colour, sentence case as written */
@Composable
internal fun MuzoSectionHeading(text: String) {
    Text(
        text,
        color = T.Secondary,
        style = TextStyle(fontSize = T.SectionHeading, fontWeight = FontWeight.Medium),
        modifier = Modifier.padding(start = T.GroupInset + 16.dp, end = T.GroupInset, top = 24.dp, bottom = 8.dp),
    )
}

/** one rounded group of rows with hairline dividers inset past the icon */
@Composable
internal fun MuzoGroup(rows: List<@Composable () -> Unit>, modifier: Modifier = Modifier) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = T.GroupInset, vertical = 6.dp)
            .clip(RoundedCornerShape(T.GroupRadius))
            .background(T.Group),
    ) {
        rows.forEachIndexed { i, row ->
            row()
            if (i < rows.lastIndex) {
                Box(Modifier.fillMaxWidth().padding(start = T.DividerStart).height(T.DividerThickness).background(T.Divider))
            }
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

@Composable
private fun RowLead(icon: Int?) {
    if (icon != null) {
        Spacer(Modifier.width(T.IconStart))
        Icon(painterResource(icon), contentDescription = null, tint = T.Text, modifier = Modifier.size(T.IconSize))
        Spacer(Modifier.width(T.TitleStart - T.IconStart - T.IconSize))
    } else {
        Spacer(Modifier.width(T.IconStart))
    }
}

@Composable
private fun RowText(title: String, description: String?, modifier: Modifier) {
    Column(modifier.padding(vertical = 8.dp), verticalArrangement = Arrangement.Center) {
        Text(title, color = T.Text, style = TextStyle(fontSize = T.RowTitle, fontWeight = FontWeight.Medium), maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (!description.isNullOrBlank()) {
            Text(description, color = T.Secondary, style = TextStyle(fontSize = T.SectionHeading), maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** icon, title, optional description, then a trailing value and a chevron */
@Composable
internal fun MuzoRow(
    title: String,
    onClick: () -> Unit,
    icon: Int? = null,
    description: String? = null,
    value: String? = null,
    showChevron: Boolean = true,
    enabled: Boolean = true,
    /** the settings-search key this row answers to; null (most rows) means no highlight machinery at all */
    searchKey: String? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (searchKey != null) muzoHighlight(searchKey) else Modifier)
            .heightIn(min = T.RowHeight)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
    ) {
        RowLead(icon)
        RowText(title, description, Modifier.weight(1f))
        if (!value.isNullOrBlank()) {
            Text(value, color = T.Secondary, style = TextStyle(fontSize = T.RowValue), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 8.dp))
        }
        if (showChevron) {
            Icon(painterResource(R.drawable.chevron_right_px), contentDescription = null, tint = T.Icon, modifier = Modifier.padding(start = 4.dp).size(18.dp))
        }
        Spacer(Modifier.width(16.dp))
    }
}

/**
 * icon, title, optional description and a switch. The screenshots do not show a distinct on colour (only white), so
 * the on state is a white track with a black thumb; the off track is the sampled #3D3D41 with a 3:1 grey outline.
 */
@Composable
internal fun MuzoSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: Int? = null,
    description: String? = null,
    enabled: Boolean = true,
    /** the settings-search key this row answers to; null (most rows) means no highlight machinery at all */
    searchKey: String? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (searchKey != null) muzoHighlight(searchKey) else Modifier)
            .heightIn(min = T.RowHeight)
            .clickable(enabled = enabled, role = Role.Switch) { onCheckedChange(!checked) },
    ) {
        RowLead(icon)
        RowText(title, description, Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedTrackColor = T.Text,
                checkedThumbColor = T.Page,
                checkedBorderColor = T.Text,
                uncheckedTrackColor = T.SwitchOffTrack,
                uncheckedThumbColor = T.SwitchThumb,
                uncheckedBorderColor = T.Icon,
            ),
            modifier = Modifier.padding(start = 8.dp),
        )
        Spacer(Modifier.width(16.dp))
    }
}

/** a highlighted note inside the page, like Integrations' Last.fm 'Leaving soon' card */
@Composable
internal fun MuzoNoticeCard(text: String) {
    Text(
        text,
        color = T.Text,
        style = TextStyle(fontSize = T.SectionHeading),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = T.GroupInset, vertical = 6.dp)
            .clip(RoundedCornerShape(T.GroupRadius))
            .background(T.Group)
            .border(T.DividerThickness, T.Divider, RoundedCornerShape(T.GroupRadius))
            .padding(16.dp),
    )
}

/** a footer note under a group */
@Composable
internal fun MuzoFooterNote(text: String) {
    Text(
        text,
        color = T.Secondary,
        style = TextStyle(fontSize = T.SectionHeading),
        modifier = Modifier.padding(start = T.GroupInset + 16.dp, end = T.GroupInset + 16.dp, top = 8.dp, bottom = 8.dp),
    )
}

/** the search field at the bottom of the settings home */
@Composable
internal fun MuzoSearchField(value: String, onValueChange: (String) -> Unit, placeholder: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = T.GroupInset, vertical = 12.dp)
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(T.GroupRadius))
            .background(T.Group)
            .padding(horizontal = 16.dp),
    ) {
        Icon(painterResource(R.drawable.search_outline), contentDescription = null, tint = T.Secondary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text(placeholder, color = T.Secondary, style = TextStyle(fontSize = T.RowTitle), maxLines = 1, overflow = TextOverflow.Ellipsis)
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(fontSize = T.RowTitle, color = T.Text),
                cursorBrush = SolidColor(T.Text),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** icon, title, optional description and the current value, with a full-width slider under it */
@Composable
internal fun MuzoSliderRow(
    title: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    valueText: String,
    icon: Int? = null,
    description: String? = null,
    steps: Int = 0,
    /** the settings-search key this row answers to; null means no highlight machinery */
    searchKey: String? = null,
) {
    Column(Modifier.fillMaxWidth().then(if (searchKey != null) muzoHighlight(searchKey) else Modifier).heightIn(min = T.RowHeight).padding(vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp)) {
            RowLead(icon)
            RowText(title, description, Modifier.weight(1f))
            Text(valueText, color = T.Secondary, style = TextStyle(fontSize = T.RowValue), maxLines = 1, modifier = Modifier.padding(start = 8.dp))
            Spacer(Modifier.width(16.dp))
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = T.Text,
                activeTrackColor = T.Text,
                inactiveTrackColor = T.SwitchOffTrack,
                activeTickColor = T.Page,
                inactiveTickColor = T.Icon,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = T.TitleStart, end = 16.dp)
                // announced as an adjustable control with its title and current value
                .semantics { contentDescription = title; stateDescription = valueText },
        )
    }
}

/** one of several choices: icon, title, optional description and a check on the selected one */
@Composable
internal fun MuzoChoiceRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    icon: Int? = null,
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
            .heightIn(min = T.RowHeight)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick),
    ) {
        RowLead(icon)
        RowText(title, description, Modifier.weight(1f))
        if (selected) {
            Icon(painterResource(R.drawable.check), contentDescription = null, tint = T.Text, modifier = Modifier.padding(start = 8.dp).size(22.dp))
        }
        Spacer(Modifier.width(16.dp))
    }
}
