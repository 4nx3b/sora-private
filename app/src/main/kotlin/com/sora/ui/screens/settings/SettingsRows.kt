// the pieces app behaviour, playback and now playing build their rows from

package com.sora.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.sora.ui.screens.gesture.highlightTarget
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.sora.R
import com.sora.ui.screens.settings.mornye.MornyeSwitch
import com.sora.ui.component.MuzoItemsGroup
import com.sora.ui.component.SettingsGroupStyle
import com.sora.ui.component.SettingsItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.text.TextStyle
import com.sora.ui.theme.Space
import androidx.compose.ui.res.stringResource

// a section's title (if it has one) and its grouped rows, left out whole when the search hides every row
@Composable
internal fun SettingsSection(title: String?, items: List<SettingsItem>) {
    if (items.isEmpty()) return
    if (title != null) {
        // the Mornye section header: bodyLarge w600 in the secondary colour, its start at the
        // rows' own text start (32dp) and 16dp from the sheet's right edge — never the screen border
        Text(
            text = title,
            style = TextStyle(
                fontSize = com.sora.ui.screens.settings.mornye.MornyeSettingsTokens.SectionHeading,
                fontWeight = com.sora.ui.screens.settings.mornye.MornyeSettingsTokens.SectionWeight,
                fontFamily = com.sora.ui.screens.settings.mornye.MornyeFontFamily,
            ),
            color = com.sora.ui.screens.settings.mornye.MornyeSettingsTokens.Secondary,
            modifier = Modifier.padding(
                start = com.sora.ui.screens.settings.mornye.MornyeSettingsTokens.SectionStart,
                end = com.sora.ui.screens.settings.mornye.MornyeSettingsTokens.GroupInset,
                top = Space.xl,
                bottom = Space.s,
            ),
        )
    }
    val runs = mutableListOf<List<SettingsItem>>()
    items.forEach { item ->
        val last = runs.lastOrNull()
        if (item.preview == null && last != null && last.first().preview == null) runs[runs.lastIndex] = last + item
        else runs += listOf(item)
    }
    runs.forEachIndexed { i, run ->
        val card = run.first()
        val end = i == runs.lastIndex
        if (card.preview == null) {
            MuzoItemsGroup(style = SettingsGroupStyle.Grouped, items = run)
            Spacer(Modifier.height(if (end) 18.dp else 12.dp))
        } else if (card.isVisible) {
            com.sora.ui.screens.gesture.PreviewCard(
                category = card.previewCategory ?: card.descriptionText.orEmpty(),
                title = card.searchText.orEmpty(),
                onClick = { card.onClick?.invoke() },
                modifier = (card.highlightKey?.let { Modifier.highlightTarget(listOf(it)) } ?: Modifier)
                    .padding(horizontal = com.sora.ui.screens.settings.mornye.MornyeSettingsTokens.GroupInset),
                preview = card.preview,
            )
            Spacer(Modifier.height(if (end) 18.dp else 12.dp))
        }
    }
}

internal fun List<SettingsItem>.matching(query: String): List<SettingsItem> {
    if (query.isBlank()) return this
    return filter {
        it.highlightKey?.contains(query, ignoreCase = true) == true ||
            it.searchText?.contains(query, ignoreCase = true) == true ||
            it.descriptionText?.contains(query, ignoreCase = true) == true
    }
}

// a row title with its value on the right, for the rows with a slider under them
@Composable
internal fun ValueTitle(title: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(title)
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

// one switch row: key is the english name search results point at, subOptionOf tucks it under a parent that's on
internal fun switchItem(
    key: String,
    title: String,
    icon: Painter,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subOptionOf: Boolean? = null,
    visible: Boolean = true,
    description: String? = null,
) = SettingsItem(
    title = { Text(title) },
    highlightKey = key,
    searchText = title,
    descriptionText = description,
    icon = icon,
    iconShape = CircleShape,
    isVisible = visible && subOptionOf != false,
    isSubOption = subOptionOf != null,
    isSwitchRow = true,
    onClick = { onCheckedChange(!checked) },
    trailingContent = {
        MornyeSwitch(checked = checked, onCheckedChange = onCheckedChange, enabled = subOptionOf != false)
    },
)

// a row that opens another page, with the little arrow on the right and the page's current value under the title
internal fun linkItem(
    key: String,
    title: String,
    icon: Painter,
    value: String? = null,
    description: String? = null,
    onClick: () -> Unit,
    visible: Boolean = true,
    isSubOption: Boolean = false,
    category: String? = null,
    preview: (@Composable androidx.compose.foundation.layout.BoxScope.() -> Unit)? = null,
) = SettingsItem(
    title = { Text(title) },
    highlightKey = key,
    searchText = title,
    descriptionText = description ?: value,
    icon = icon,
    iconShape = CircleShape,
    isVisible = visible,
    isSubOption = isSubOption,
    onClick = onClick,
    preview = preview,
    previewCategory = category,
)

// the pages that build their own trailing arrow can still use the glyph
@Composable
internal fun NextArrow() {
    Icon(
        painter = com.sora.ui.screens.settings.mornye.settingsIcon(R.drawable.navigate_next),
        contentDescription = null,
        tint = Color.White.copy(alpha = 0.5f),
        modifier = Modifier.size(20.dp),
    )
}

// Neiro's "download only on Wi-Fi": the row, with the BLOCKING badge while it is holding a metered network
@Composable
internal fun wifiOnlyItem(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    blocking: Boolean,
): SettingsItem {
    val title = stringResource(R.string.storage_download_wifi_only)
    val description = stringResource(
        if (blocking) R.string.storage_download_wifi_only_blocking else R.string.storage_download_wifi_only_desc,
    )
    return SettingsItem(
        title = { Text(title) },
        highlightKey = "Download only on Wi-Fi",
        searchText = title,
        descriptionText = description,
        icon = com.sora.ui.screens.settings.mornye.settingsIcon(R.drawable.wifi),
        iconShape = CircleShape,
        isSwitchRow = true,
        onClick = { onCheckedChange(!checked) },
        trailingContent = {
            MornyeSwitch(checked = checked, onCheckedChange = onCheckedChange)
        },
    )
}

// Neiro's external downloader: off, it's a switch; on, it names the app and opens its editor
@Composable
internal fun externalDownloaderItem(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    packageName: String,
    onEdit: () -> Unit,
): SettingsItem {
    val title = stringResource(R.string.storage_external_downloader)
    val noPackage = stringResource(R.string.storage_external_downloader_no_package)
    val desc = stringResource(R.string.storage_external_downloader_desc)
    return SettingsItem(
        title = { Text(title) },
        highlightKey = "External downloader",
        searchText = title,
        descriptionText = when {
            !checked -> desc
            packageName.isBlank() -> noPackage
            else -> packageName
        },
        icon = com.sora.ui.screens.settings.mornye.settingsIcon(R.drawable.download),
        iconShape = CircleShape,
        onClick = { if (checked) onEdit() else onCheckedChange(true) },
        trailingContent = {
            if (checked) {
                androidx.compose.material3.TextButton(onClick = onEdit) {
                    Text(stringResource(R.string.edit))
                }
            } else {
                MornyeSwitch(checked = false, onCheckedChange = onCheckedChange)
            }
        },
    )
}
