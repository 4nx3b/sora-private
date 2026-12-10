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
    // drawn by the Mornye port (MornyeSettingsPage): same parameters, provides the style and the search scroll
    com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeSettingsPage(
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
}

/** a section heading in the gap above a group: secondary colour, sentence case as written */
@Composable
internal fun MuzoSectionHeading(text: String) {
    // drawn by the Mornye port (settings_group.dart SettingsSectionHeader)
    com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeSectionHeader(text)
}

/** one rounded group of rows with hairline dividers inset past the icon */
@Composable
internal fun MuzoGroup(rows: List<@Composable () -> Unit>, modifier: Modifier = Modifier) {
    // drawn by the Mornye port (settings_group.dart SettingsGroup); rows draw their own dividers
    com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeSettingsGroup(rows, modifier)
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
    // not from Mornye's source: the theme's text colour at 12%
    val color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface
    return Modifier
        .bringIntoViewRequester(requester)
        .onPlaced { placement.coords = it }
        .drawBehind { if (alpha.value > 0.01f) drawRect(color.copy(alpha = 0.12f * alpha.value)) }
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
    // drawn by the Mornye port (settings_group.dart SettingsItem); the search highlight stays around the row
    val hasValue = !value.isNullOrBlank()
    val trailing: (@Composable () -> Unit)? = when {
        hasValue -> ({
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(value!!, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant, style = androidx.compose.material3.MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (showChevron) {
                    Spacer(Modifier.width(com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeSettingsTokens.TrailingGap))
                    com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeIcon(com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeIcons.ChevronRight, tint = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant, size = com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeSettingsTokens.RowChevronSize)
                }
            }
        })
        !showChevron -> ({})
        else -> null
    }
    Box(Modifier.fillMaxWidth().then(if (searchKey != null) muzoHighlight(searchKey) else Modifier)) {
        com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeSettingsItem(
            title = title,
            onClick = onClick,
            icon = icon,
            subtitle = description,
            trailing = trailing,
            enabled = enabled,
        )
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
    // drawn by the Mornye port (settings_group.dart SettingsSwitchItem, app_switch.dart); search highlight kept
    Box(Modifier.fillMaxWidth().then(if (searchKey != null) muzoHighlight(searchKey) else Modifier)) {
        com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeSwitchItem(
            title = title,
            checked = checked,
            onCheckedChange = onCheckedChange,
            icon = icon,
            subtitle = description,
            enabled = enabled,
        )
    }
}

/** a highlighted note inside the page, like Integrations' Last.fm 'Leaving soon' card */
/** a footer note under a group */
/** the search field at the bottom of the settings home */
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
    Box(Modifier.fillMaxWidth().then(if (searchKey != null) muzoHighlight(searchKey) else Modifier)) {
        com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeSliderRow(title = title, value = value, onValueChange = onValueChange, valueRange = valueRange, valueText = valueText, description = description, steps = steps)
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
    Box(Modifier.fillMaxWidth().then(if (searchKey != null) muzoHighlight(searchKey) else Modifier)) {
        com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeChoiceRow(title = title, selected = selected, onClick = onClick, icon = icon, description = description, enabled = enabled)
    }
}
