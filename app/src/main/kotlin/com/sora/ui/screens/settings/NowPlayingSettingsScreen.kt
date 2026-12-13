package com.sora.ui.screens.settings

import com.sora.ui.theme.Space
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.sora.R
import com.sora.constants.CanvasBestQualityKey
import com.sora.constants.CanvasThumbnailAnimationKey
import com.sora.constants.CanvasWifiOnlyKey
import com.sora.constants.DisableVideoAutoplayKey
import com.sora.constants.KeepCanvasesKey
import com.sora.constants.IslandLyricsLeadKey
import com.sora.constants.NotificationLyricsKey
import com.sora.constants.LyricsHighBloomKey
import com.sora.constants.LyricsSoftLightKey
import com.sora.constants.LyricsMotionStyle
import com.sora.constants.LyricsMotionStyleKey
import com.sora.constants.LyricsRomanizeAsMainKey
import com.sora.constants.PlayVideoBackgroundKey
import com.sora.constants.ShowFormatBadgeKey
import com.sora.constants.ShowFormatSampleRateKey
import com.sora.constants.StudioForVideosKey
import com.sora.constants.SyncLyricsToVideoKey
import com.sora.constants.VideoQuality
import com.sora.constants.VideoQualityKey
import com.sora.constants.YouTubeCaptionTranslationKey
import com.sora.constants.YtVideoBackgroundLyricsSyncKey
import com.sora.floating.rememberFloatingLyricsSwitch
import com.sora.playback.islandLyricsSupported
import com.sora.playback.rememberIslandLyricsSwitch
import com.sora.ui.component.LocalZoomOutOverlayState
import com.sora.ui.screens.settings.showLyricsSourcesSheet
import com.sora.ui.screens.settings.appmanager.showSlotSheet
import com.sora.ui.component.DefaultPlayerSeekBarSlider
import com.sora.ui.component.SettingsHighlight
import com.sora.ui.component.SettingsItem
import com.sora.ui.component.SubSettingsSearchBar
import com.sora.ui.player.SoftLightSupported
import com.sora.ui.player.forgetKeptCanvases
import com.sora.ui.theme.CircleShape
import com.sora.utils.hyperIslandProtocol
import com.sora.utils.rememberEnumPreference
import com.sora.utils.rememberPreference
import kotlinx.coroutines.launch

const val NowPlayingSettingsRoute = "now_playing_settings"

// what customize answers to when a search or the related row asks for its top bar card
const val TopBarHighlightKey = "Top Bar on player"

// the same for its bottom bar card
const val BottomBarHighlightKey = "Bottom Bar on player"

// settings > now playing: what the open player shows around the song, its badge, lyrics, videos and canvas
@Composable
fun NowPlayingSettingsScreen(navController: NavController) {
    var query by remember { mutableStateOf("") }
    var showCanvasCheck by remember { mutableStateOf(false) }

    com.sora.ui.screens.settings.muzostyle.MuzoSettingsPage(
        title = stringResource(R.string.settings_now_playing),
        onBack = { navController.navigateUp() },
        searchBar = { SubSettingsSearchBar(query = query, onQueryChange = { query = it }) },
    ) {
        SettingsSection(stringResource(R.string.settings_on_the_player), badgeItems().matching(query))
        SettingsSection(stringResource(R.string.settings_section_lyrics), lyricsItems().matching(query))
        SettingsSection(stringResource(R.string.settings_section_videos), videoItems().matching(query))
        SettingsSection(stringResource(R.string.settings_section_canvas), canvasItems(navController) { showCanvasCheck = true }.matching(query))
        Spacer(Modifier.height(140.dp))
    }

    if (showCanvasCheck) {
        CanvasCheckDialog(onDismiss = { showCanvasCheck = false })
    }
}

@Composable
private fun badgeItems(): List<SettingsItem> {
    val (formatBadge, onFormatBadgeChange) = rememberPreference(ShowFormatBadgeKey, defaultValue = true)
    val (formatSampleRate, onFormatSampleRateChange) = rememberPreference(ShowFormatSampleRateKey, defaultValue = false)
    return listOf(
        switchItem(
            key = "Audio format badge",
            title = stringResource(R.string.appearance_format_badge),
            icon = com.sora.ui.screens.settings.mornye.settingsIcon(R.drawable.graphic_eq),
            checked = formatBadge,
            onCheckedChange = onFormatBadgeChange,
        ),
        switchItem(
            key = "Show sample rate",
            title = stringResource(R.string.appearance_sample_rate),
            icon = com.sora.ui.screens.settings.mornye.settingsIcon(R.drawable.speed),
            checked = formatSampleRate,
            onCheckedChange = onFormatSampleRateChange,
            subOptionOf = formatBadge,
        ),
    )
}

@Composable
private fun lyricsItems(): List<SettingsItem> {
    val (youtubeTranslations, onYoutubeTranslationsChange) = rememberPreference(YouTubeCaptionTranslationKey, defaultValue = true)
    val (syncLyricsToVideo, onSyncLyricsToVideoChange) = rememberPreference(SyncLyricsToVideoKey, defaultValue = true)
    val (romanizeAsMain, onRomanizeAsMainChange) = rememberPreference(LyricsRomanizeAsMainKey, defaultValue = false)
    val (highBloom, onHighBloomChange) = rememberPreference(LyricsHighBloomKey, defaultValue = true)
    val (softLight, onSoftLightChange) = rememberPreference(LyricsSoftLightKey, defaultValue = true)
    val (lyricsStyle) = rememberEnumPreference(LyricsMotionStyleKey, defaultValue = LyricsMotionStyle.MOTION)
    val (floatingLyrics, onFloatingLyricsChange) = rememberFloatingLyricsSwitch()
    val (notificationLyrics, onNotificationLyricsChange) = rememberPreference(NotificationLyricsKey, defaultValue = false)
    val (islandLyrics, onIslandLyricsChange) = rememberIslandLyricsSwitch()
    val overlay = LocalZoomOutOverlayState.current
    val (islandLead, onIslandLeadChange) = rememberPreference(IslandLyricsLeadKey, defaultValue = 700)
    val hyperIsland = hyperIslandProtocol(LocalContext.current) >= 3
    return listOf(
        // Neiro's lyrics sources: the sheet with the order, the switches and "prefer syllabic lyrics"
        linkItem(
            key = "Lyrics sources",
            title = stringResource(R.string.lyrics_sources_title),
            description = stringResource(R.string.lyrics_sources_row_desc),
            icon = com.sora.ui.screens.settings.mornye.settingsIcon(R.drawable.lyrics),
            onClick = { overlay.showLyricsSourcesSheet() },
        ),
        switchItem(
            key = "Translations from YouTube",
            title = stringResource(R.string.settings_youtube_translations),
            icon = com.sora.ui.screens.settings.mornye.settingsIcon(R.drawable.translate),
            checked = youtubeTranslations,
            onCheckedChange = onYoutubeTranslationsChange,
        ),
        switchItem(
            key = "Sync lyrics to music videos",
            title = stringResource(R.string.settings_sync_lyrics_video),
            icon = com.sora.ui.screens.settings.mornye.settingsIcon(R.drawable.lyrics),
            checked = syncLyricsToVideo,
            onCheckedChange = onSyncLyricsToVideoChange,
        ),
        switchItem(
            key = "Romanisation as the main line",
            title = stringResource(R.string.settings_romanize_as_main),
            icon = com.sora.ui.screens.settings.mornye.settingsIcon(R.drawable.lyrics),
            checked = romanizeAsMain,
            onCheckedChange = onRomanizeAsMainChange,
        ),
        // only the shaded lyric styles have a bloom to make softer
        switchItem(
            key = "High quality bloom",
            title = stringResource(R.string.appearance_bloom),
            icon = com.sora.ui.screens.settings.mornye.settingsIcon(R.drawable.sparks),
            checked = highBloom,
            onCheckedChange = onHighBloomChange,
            visible = lyricsStyle.shaded,
        ),
        // the blend needs android 10, older phones never see it
        switchItem(
            key = "Tinted lyrics",
            title = stringResource(R.string.appearance_lyrics_soft_light),
            icon = com.sora.ui.screens.settings.mornye.settingsIcon(R.drawable.palette),
            checked = softLight,
            onCheckedChange = onSoftLightChange,
            visible = SoftLightSupported,
        ),
        switchItem(
            key = "Floating lyrics overlay bubble",
            title = stringResource(R.string.settings_floating_lyrics),
            icon = com.sora.ui.screens.settings.mornye.settingsIcon(R.drawable.lyrics),
            checked = floatingLyrics,
            onCheckedChange = onFloatingLyricsChange,
        ),
        switchItem(
            key = "Lyrics in the notification",
            title = stringResource(R.string.settings_notification_lyrics),
            icon = com.sora.ui.screens.settings.mornye.settingsIcon(R.drawable.lyrics),
            checked = notificationLyrics,
            onCheckedChange = onNotificationLyricsChange,
        ),
        switchItem(
            key = "Lyrics on the island",
            title = stringResource(R.string.settings_island_lyrics),
            icon = com.sora.ui.screens.settings.mornye.settingsIcon(R.drawable.lyrics),
            checked = islandLyrics,
            onCheckedChange = onIslandLyricsChange,
            visible = islandLyricsSupported(LocalContext.current),
        ),
        // only hyperos's super island lags behind the song enough to need a head start
        SettingsItem(
            title = { ValueTitle(stringResource(R.string.settings_island_lyrics_lead), "$islandLead ms") },
            highlightKey = "Show island lines early",
            searchText = stringResource(R.string.settings_island_lyrics_lead),
            description = {
                DefaultPlayerSeekBarSlider(
                    value = islandLead.toFloat(),
                    onValueChange = { onIslandLeadChange(it.toInt()) },
                    valueRange = 0f..1500f,
                    steps = 14,
                    modifier = Modifier.padding(top = 8.dp),
                )
            },
            icon = painterResource(R.drawable.speed),
            iconShape = CircleShape,
            isVisible = hyperIsland && islandLyrics,
            isSubOption = true,
        ),
    )
}

@Composable
private fun videoItems(): List<SettingsItem> {
    val (playVideoBackground, onPlayVideoBackgroundChange) = rememberPreference(PlayVideoBackgroundKey, defaultValue = false)
    val (lyricsSync, onLyricsSyncChange) = rememberPreference(YtVideoBackgroundLyricsSyncKey, defaultValue = true)
    val (studioForVideos, onStudioForVideosChange) = rememberPreference(StudioForVideosKey, defaultValue = false)
    val (disableVideoAutoplay, onDisableVideoAutoplayChange) = rememberPreference(DisableVideoAutoplayKey, defaultValue = false)
    return listOf(
        switchItem(
            key = "Always enable Youtube background",
            title = stringResource(R.string.appearance_youtube_background),
            icon = com.sora.ui.screens.settings.mornye.settingsIcon(R.drawable.slow_motion_video),
            checked = playVideoBackground,
            onCheckedChange = onPlayVideoBackgroundChange,
        ),
        // right under the background switch it belongs to, a sub row only joins the row just above it
        switchItem(
            key = "Timestamp matching",
            title = stringResource(R.string.appearance_timestamp_matching),
            icon = com.sora.ui.screens.settings.mornye.settingsIcon(R.drawable.lyrics),
            checked = lyricsSync,
            onCheckedChange = onLyricsSyncChange,
            subOptionOf = playVideoBackground,
        ),
        videoQualityItem(),
        switchItem(
            key = "Disable auto-playing YouTube video",
            title = stringResource(R.string.settings_disable_video_autoplay),
            icon = com.sora.ui.screens.settings.mornye.settingsIcon(R.drawable.slow_motion_video),
            checked = disableVideoAutoplay,
            onCheckedChange = onDisableVideoAutoplayChange,
        ),
        switchItem(
            key = "Studio version for music videos",
            title = stringResource(R.string.settings_studio_for_videos),
            icon = com.sora.ui.screens.settings.mornye.settingsIcon(R.drawable.music_note),
            checked = studioForVideos,
            onCheckedChange = onStudioForVideosChange,
        ),
    )
}

// how sharp youtube videos play, on the cover and in the full video mode
@Composable
private fun videoQualityItem(): SettingsItem {
    val (quality, onQuality) = rememberEnumPreference(VideoQualityKey, defaultValue = VideoQuality.AUTO)
    val overlay = LocalZoomOutOverlayState.current
    val title = stringResource(R.string.video_quality)
    return SettingsItem(
        title = { Text(title) },
        highlightKey = "Video quality",
        descriptionText = videoQualityName(quality),
        searchText = title,
        icon = rememberVectorPainter(Icons.Rounded.HighQuality),
        iconShape = CircleShape,
        onClick = { overlay.showVideoQualitySheet(selected = quality, onSelect = onQuality) },
    )
}

@Composable
private fun canvasItems(navController: NavController, onCanvasCheck: () -> Unit): List<SettingsItem> {
    val (canvasEnabled, onCanvasEnabledChange) = rememberPreference(CanvasThumbnailAnimationKey, defaultValue = true)
    val (canvasWifiOnly, onCanvasWifiOnlyChange) = rememberPreference(CanvasWifiOnlyKey, defaultValue = true)
    val (canvasBest, onCanvasBestChange) = rememberPreference(CanvasBestQualityKey, defaultValue = true)
    val (keepCanvases, onKeepCanvasesChange) = rememberPreference(KeepCanvasesKey, defaultValue = true)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // the canvas sources are the app graph's canvas slot, sorted and paused in its sheet
    val appManager: com.sora.viewmodels.AppManagerViewModel = androidx.hilt.navigation.compose.hiltViewModel()
    val slots by appManager.slots.collectAsState()
    val overlay = LocalZoomOutOverlayState.current
    val canvasRows = slots[com.sora.modules.graph.Slot.Canvas]?.rows.orEmpty()
    return listOf(
        switchItem(
            key = "Enable animated canvas",
            title = stringResource(R.string.appearance_canvas),
            icon = com.sora.ui.screens.settings.mornye.settingsIcon(R.drawable.sparks),
            checked = canvasEnabled,
            onCheckedChange = onCanvasEnabledChange,
        ),
        linkItem(
            key = "Canvas order",
            title = stringResource(R.string.canvas_providers),
            value = canvasRows.filterNot { it.paused }.joinToString(" → ") { it.name },
            icon = painterResource(R.drawable.sparks),
            onClick = {
                overlay.showSlotSheet(
                    com.sora.modules.graph.Slot.Canvas,
                    appManager,
                    onOpenModule = { id -> navController.navigate(com.sora.ui.screens.settings.modules.moduleRoute(id)) },
                    onOpenGraph = { navController.navigate(com.sora.ui.screens.settings.appmanager.appManagerRoute(com.sora.modules.graph.Slot.Canvas)) },
                )
            },
            visible = canvasEnabled,
            isSubOption = true,
        ),
        switchItem(
            key = "Canvas on Wi-Fi only",
            title = stringResource(R.string.appearance_canvas_wifi),
            icon = com.sora.ui.screens.settings.mornye.settingsIcon(R.drawable.wifi_proxy),
            checked = canvasWifiOnly,
            onCheckedChange = onCanvasWifiOnlyChange,
            subOptionOf = canvasEnabled,
        ),
        switchItem(
            key = "Sharpest animated covers",
            title = stringResource(R.string.canvas_best_quality),
            icon = rememberVectorPainter(Icons.Rounded.HighQuality),
            checked = canvasBest,
            onCheckedChange = onCanvasBestChange,
            subOptionOf = canvasEnabled,
        ),
        // Neiro's canvas check: asks every provider whether it answers at all
        linkItem(
            key = "Canvas check",
            title = stringResource(R.string.canvas_check),
            description = stringResource(R.string.canvas_check_desc),
            icon = com.sora.ui.screens.settings.mornye.settingsIcon(R.drawable.sparks),
            onClick = onCanvasCheck,
            visible = canvasEnabled,
            isSubOption = true,
        ),
        switchItem(
            key = "Keep animated covers",
            title = stringResource(R.string.canvas_keep),
            icon = com.sora.ui.screens.settings.mornye.settingsIcon(R.drawable.cached),
            checked = keepCanvases,
            onCheckedChange = { on ->
                onKeepCanvasesChange(on)
                // off frees the space at once instead of leaving the old covers behind
                if (!on) scope.launch { forgetKeptCanvases(context) }
            },
            subOptionOf = canvasEnabled,
        ),
    )
}

// how the player looks lives in customize, these take people to the right card there
@Composable
private fun relatedItems(navController: NavController): List<SettingsItem> {
    val openCustomise = { key: String ->
        SettingsHighlight.pending = key
        navController.navigate("customisation_settings")
    }
    return listOf(
        linkItem(
            key = "Lyrics animation style",
            title = stringResource(R.string.appearance_lyrics_animation),
            icon = com.sora.ui.screens.settings.mornye.settingsIcon(R.drawable.lyrics),
            onClick = { openCustomise("Lyrics animation") },
        ),
        linkItem(
            key = "Hide Top Bar status bar player",
            title = stringResource(R.string.settings_hide_top_bar),
            icon = com.sora.ui.screens.settings.mornye.settingsIcon(R.drawable.tune),
            onClick = { openCustomise(TopBarHighlightKey) },
        ),
        linkItem(
            key = "Hide Bottom Bar navigation bar player",
            title = stringResource(R.string.settings_hide_bottom_bar),
            icon = com.sora.ui.screens.settings.mornye.settingsIcon(R.drawable.tune),
            onClick = { openCustomise(BottomBarHighlightKey) },
        ),
    )
}
