// the six quick categories the profile sheet's settings page lists, with the artwork each one's
// tile carries; the tile-layout editor that lived here went with the Mornye settings home

package com.sora.ui.screens.settings.sora

import androidx.compose.runtime.Composable
import com.sora.R
import com.sora.ui.screens.settings.PlaybackSettingsRoute
import com.sora.ui.screens.settings.integrations.IntegrationsRoute
import com.sora.ui.screens.settings.layout.SettingsCatalog
import com.sora.ui.screens.settings.previews.AppBehaviourCategoryPreview
import com.sora.ui.screens.settings.previews.AudioLabCategoryPreview
import com.sora.ui.screens.settings.previews.CustomisationCategoryPreview
import com.sora.ui.screens.settings.previews.IntegrationsCategoryPreview
import com.sora.ui.screens.settings.previews.PlaybackCategoryPreview
import com.sora.ui.screens.settings.previews.StorageCategoryPreview

internal class SettingsTileSpec(
    val id: String,
    val title: Int,
    val summary: Int,
    val route: String,
    val art: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
)

internal val SettingsTileSpecs: Map<String, SettingsTileSpec> = listOf(
    SettingsTileSpec(SettingsCatalog.AudioLab, R.string.settings_audio_lab_category, R.string.sora_tile_audio_lab, "audio_lab") { AudioLabCategoryPreview() },
    SettingsTileSpec(SettingsCatalog.Playback, R.string.settings_playback_category, R.string.sora_tile_playback, PlaybackSettingsRoute) { PlaybackCategoryPreview() },
    SettingsTileSpec(SettingsCatalog.Behaviour, R.string.settings_app_behaviour, R.string.sora_tile_behaviour, "general_settings") { AppBehaviourCategoryPreview() },
    SettingsTileSpec(SettingsCatalog.Customisation, R.string.settings_customisation_category, R.string.sora_tile_customisation, "customisation_settings") { CustomisationCategoryPreview() },
    SettingsTileSpec(SettingsCatalog.Storage, R.string.storage, R.string.sora_tile_storage, "storage_settings") { StorageCategoryPreview() },
    SettingsTileSpec(SettingsCatalog.Integrations, R.string.integrations, R.string.sora_tile_integrations, IntegrationsRoute) { IntegrationsCategoryPreview() },
).associateBy { it.id }
