// MuzoSettingsKit.kt — the settings rows the pages build on, drawn in the original Mochy design
// language: the Grouped card, the round icon holders, Inter headings and the Mochy switch. Same
// signatures the pages already call, so nothing outside this file changes. The Audio Lab keeps the
// Mornye kit (ui/screens/settings/mornye) for its own pages; the tokens stay for the lab's graphs.

package com.sora.ui.screens.settings.muzostyle

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sora.R
import com.sora.ui.component.reveal
import androidx.compose.foundation.relocation.bringIntoViewRequester
import com.sora.ui.theme.CircleShape
import com.sora.ui.theme.InterFontFamily
import com.sora.ui.theme.LookTheme
import com.sora.ui.screens.search.SearchColors

/** a whole settings page: the Mochy scaffold — the collapsing title, back disc and morphing search field */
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
    com.sora.ui.component.SubSettingsScaffold(
        title = title,
        onBack = onBack ?: {},
        modifier = modifier,
        searchBar = searchBar,
        backLabel = backLabel,
        titleBadge = titleBadge,
    ) {
        if (!largeTitle.isNullOrBlank()) {
            Text(
                text = largeTitle,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                color = Color.White,
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }
        if (!explainer.isNullOrBlank()) {
            Text(
                text = explainer,
                fontFamily = InterFontFamily,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = Color.White.copy(alpha = 0.6f),
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 14.dp),
            )
        }
        content()
    }
}

/** a section heading: Inter bold, white, the rows' own inset */
@Composable
internal fun MuzoSectionHeading(text: String) {
    Text(
        text = text,
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        color = Color.White,
        modifier = Modifier.padding(bottom = 10.dp, start = 4.dp),
    )
}

/**
 * one rounded group of rows in the original Mochy Grouped style: a 28dp card of the search field
 * fill; the rows inside carry their own padding, as SettingsGroup's rows always have
 */
@Composable
internal fun MuzoGroup(rows: List<@Composable () -> Unit>, modifier: Modifier = Modifier, iconInset: Boolean = false) {
    androidx.compose.material3.Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = LookTheme.cardFill(SearchColors.Field)
        ),
        border = LookTheme.border,
        elevation = androidx.compose.material3.CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(modifier = Modifier.padding(vertical = 6.dp)) {
            rows.forEach { it() }
        }
    }
}

/**
 * the settings-search flash the rows carry: the row whose title matches SettingsHighlight.pending claims it, scrolls
 * into view and fades a soft highlight in and out (same 320 ms / 2400 ms timing as SettingsGroup's rows)
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun muzoHighlight(key: String): Modifier {
    val requester = androidx.compose.runtime.remember { androidx.compose.foundation.relocation.BringIntoViewRequester() }
    val placement = androidx.compose.runtime.remember { com.sora.ui.component.SettingsPlacement() }
    val settingsScroll = com.sora.ui.component.LocalSettingsScroll.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    androidx.compose.runtime.LaunchedEffect(key) {
        androidx.compose.runtime.snapshotFlow { com.sora.ui.component.SettingsHighlight.pending }.collect { pending ->
            if (pending != key) return@collect
            com.sora.ui.component.SettingsHighlight.pending = null
            com.sora.ui.component.SettingsHighlight.active = key
            kotlinx.coroutines.delay(320)
            val target = placement.coords
            if (settingsScroll != null && target != null) settingsScroll.reveal(target, density) else requester.bringIntoView()
            kotlinx.coroutines.delay(2400)
            if (com.sora.ui.component.SettingsHighlight.active == key) com.sora.ui.component.SettingsHighlight.active = null
        }
    }
    val alpha = androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (com.sora.ui.component.SettingsHighlight.active == key) 1f else 0f,
        animationSpec = androidx.compose.animation.core.tween(durationMillis = 450),
        label = "muzoHighlight",
    )
    return Modifier
        .bringIntoViewRequester(requester)
        .onPlaced { placement.coords = it }
        .drawBehind { if (alpha.value > 0.01f) drawRect(color = Color.White.copy(alpha = 0.08f * alpha.value)) }
}

/** the Mochy icon holder: the round 32dp light disc with the dark icon in it, as SettingsGroup's rows draw theirs */
@Composable
private fun MuzoRowIcon(glyph: Int?, icon: Int?) {
    if (glyph == null && icon == null) return
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(Color(0xFFE5E5EA)),
        contentAlignment = Alignment.Center,
    ) {
        if (glyph != null) {
            // a page that names a Cupertino glyph keeps it, drawn dark in the light disc
            com.sora.ui.screens.settings.mornye.MornyeIcon(
                glyph = com.sora.ui.screens.settings.mornye.mornyeGlyph(glyph),
                size = 16.dp,
                tint = Color(0xFF1C1C1E),
            )
        } else {
            Icon(
                painter = painterResource(icon!!),
                contentDescription = null,
                tint = Color(0xFF1C1C1E),
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

/** the row's title and description column, as Mochy draws it: titleSmall over labelMedium */
@Composable
private fun RowText(
    title: String,
    description: String?,
    modifier: Modifier,
    glyph: Int? = null,
    icon: Int? = null,
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        if (glyph != null || icon != null) {
            MuzoRowIcon(glyph = glyph, icon = icon)
            Spacer(Modifier.width(16.dp))
        }
        Column {
            Text(
                title,
                style = androidx.compose.material3.MaterialTheme.typography.titleSmall,
                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!description.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    description,
                    style = androidx.compose.material3.MaterialTheme.typography.labelMedium,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** icon, title, optional description, then a trailing value and the little arrow on the right */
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
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (searchKey != null) muzoHighlight(searchKey) else Modifier)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
    ) {
        RowText(title, description, Modifier.weight(1f), glyph = glyph, icon = icon)
        if (!value.isNullOrBlank()) {
            Text(
                value,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = Color.White.copy(alpha = 0.70f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        if (showChevron) {
            Spacer(Modifier.width(8.dp))
            NextArrow()
        }
    }
}

/** icon, title, optional description and the Mochy switch */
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
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (searchKey != null) muzoHighlight(searchKey) else Modifier)
            .clickable(enabled = enabled, role = Role.Switch) { onCheckedChange(!checked) }
            .padding(horizontal = 20.dp, vertical = 14.dp),
    ) {
        RowText(title, description, Modifier.weight(1f), glyph = glyph, icon = icon)
        Spacer(Modifier.width(8.dp))
        com.sora.ui.component.AppSwitch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}

/** a highlighted note inside the page, like Integrations' Last.fm 'Leaving soon' card */
@Composable
internal fun MuzoNoticeCard(text: String) {
    Text(
        text,
        style = androidx.compose.material3.MaterialTheme.typography.labelMedium,
        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(LookTheme.cardFill(SearchColors.Field))
            .padding(16.dp),
    )
}

/** a footer note under a group */
@Composable
internal fun MuzoFooterNote(text: String) {
    Text(
        text,
        style = androidx.compose.material3.MaterialTheme.typography.labelMedium,
        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
    )
}

/** the subpage search field, drawn as the Mochy pill (SubSettingsSearchBar) */
@Composable
internal fun MuzoSearchField(value: String, onValueChange: (String) -> Unit, placeholder: String) {
    com.sora.ui.component.SubSettingsSearchBar(
        query = value,
        onQueryChange = onValueChange,
        modifier = Modifier,
    )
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
            .padding(horizontal = 20.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp)) {
            RowText(title, description, Modifier.weight(1f), glyph = glyph, icon = icon)
            Text(
                valueText,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = if (enabled) Color.White.copy(alpha = 0.70f) else Color.White.copy(alpha = 0.38f),
                maxLines = 1,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                activeTrackColor = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                inactiveTrackColor = Color.White.copy(alpha = 0.1f),
            ),
            modifier = Modifier
                .fillMaxWidth()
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
            .padding(horizontal = 20.dp, vertical = 14.dp),
    ) {
        RowText(title, description, Modifier.weight(1f), glyph = glyph, icon = icon)
        Spacer(Modifier.width(8.dp))
        if (selected) {
            Icon(
                painter = painterResource(R.drawable.check),
                contentDescription = null,
                tint = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/** the little arrow a page-opening row carries on its right */
@Composable
private fun NextArrow() {
    Icon(
        painter = painterResource(R.drawable.navigate_next),
        contentDescription = null,
        tint = Color.White.copy(alpha = 0.5f),
        modifier = Modifier.size(20.dp),
    )
}
