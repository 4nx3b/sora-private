// MochySettingsScreen.kt
// The main settings page, redrawn in the Mornye style ported one to one from
// https://github.com/mornyeapp/Mornye (lib/screens/settings/settings_tab.dart, _buildList): the
// settings sheet — 10dp under the status bar, 38dp top corners, #1c1c1e — with its PINNED root
// header (MornyePageSheetHeader root: the 22sp w600 name at the leading edge and the round glass
// control at the trailing end) over the scrolling list, the glass search pill under it, and the
// categories as one inset group of tinted Cupertino-glyph rows parted by hairlines. Search results
// fall in the same group shape, and the module pages a module brings ride under the categories.

package com.mochyy.mochymusic.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.mochyy.mochymusic.LocalPlayerAwareWindowInsets
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.scrobble.ScrobbleSite
import com.mochyy.mochymusic.ui.component.SettingsHighlight
import com.mochyy.mochymusic.ui.screens.settings.importsync.YouTubeSyncRoute
import com.mochyy.mochymusic.ui.screens.settings.integrations.discord.DiscordRoute
import com.mochyy.mochymusic.ui.screens.settings.integrations.scrobbleServiceRoute
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeChevron
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeChoiceMark
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeFontFamily
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeGlass
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeIcon
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeIcons
import com.mochyy.mochymusic.ui.screens.settings.mornye.mornyeGlass
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeRowDivider
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeSettingsGroup
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeSheetRootHeader
import com.mochyy.mochymusic.ui.screens.settings.mornye.mornyeGlyph
import com.mochyy.mochymusic.ui.screens.settings.mornye.mornyeVerticalScroll
import com.mochyy.mochymusic.ui.screens.settings.mornye.rememberMornyeScrollState
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeSettingsTokens as MT
import com.mochyy.mochymusic.ui.screens.settings.layout.SettingsCatalog
import com.mochyy.mochymusic.ui.screens.devices.showDeviceIntegration
import com.mochyy.mochymusic.ui.screens.settings.sora.SettingsTileSpecs

private data class SettingsRow(
    val title: String,
    val page: String,
    val route: String,
    val keywords: String = "",
    val titleRes: Int? = null,
    val pageRes: Int? = null,
) {
    val highlightKey: String get() = title
}

// search ids stay english so rows can find themselves, what's shown and matched follows the app's language
private val LocalizedRowTitles = mapOf(
    "Customisation" to R.string.settings_customisation_category,
    "Blur" to R.string.appearance_blur,
    "Progressive blur" to R.string.appearance_progressive_blur,
    "Blur quality" to R.string.appearance_blur_quality,
    "Blur strength" to R.string.appearance_blur_strength,
    "Animation" to R.string.appearance_animation,
    "Lyrics animation" to R.string.appearance_lyrics_animation,
    "Larp mode" to R.string.larp_mode,
    "Disable App Updates notice" to R.string.settings_updates_notice,
    "Offline mode" to R.string.settings_offline_mode,
    "Data saver" to R.string.settings_data_saver,
    "Proxy" to R.string.proxy,
    "Albums from liked songs" to R.string.settings_albums_from_likes,
    "Keep playing even when closed" to R.string.playback_keep_playing,
    "Play alongside other apps" to R.string.playback_mix_other_apps,
    "Save Player's last state" to R.string.playback_save_state,
    "Keep shuffle on" to R.string.settings_persistent_shuffle,
    "Disable auto-playing YouTube video" to R.string.settings_disable_video_autoplay,
    "Translations from YouTube" to R.string.settings_youtube_translations,
    "Sync lyrics to music videos" to R.string.settings_sync_lyrics_video,
    "Don't skip on failure" to R.string.settings_dont_skip_failure,
    "Skip timeout failure" to R.string.settings_skip_timeout,
    "Skip Silence" to R.string.playback_skip_silence,
    "Audio format badge" to R.string.appearance_format_badge,
    "Show sample rate" to R.string.appearance_sample_rate,
    "Always enable Youtube background" to R.string.appearance_youtube_background,
    "Enable animated canvas" to R.string.appearance_canvas,
    "High quality bloom" to R.string.appearance_bloom,
    "Tinted lyrics" to R.string.appearance_lyrics_soft_light,
    "Audio Pass" to R.string.audiopass_hub_title,
    "Prefer USB DAC" to R.string.playback_usb_prefer,
    "USB DAC passthrough" to R.string.playback_usb_passthrough,
    "Hi-res output" to R.string.playback_hires,
    "Hi-fi resampler" to R.string.playback_hifi,
    "Audio Lab" to R.string.settings_audio_lab_category,
    "Modules" to R.string.settings_modules_category,
    "Storage" to R.string.storage,
    "App behaviour" to R.string.settings_app_behaviour,
    "Playback" to R.string.settings_playback_category,
    "Now playing" to R.string.settings_now_playing,
    "Disable description on settings" to R.string.settings_hide_descriptions,
    "Cover rounding" to R.string.customise_cover_rounding,
    "Playlist styles" to R.string.customise_playlist_styles,
    "Player styles" to R.string.customise_player_styles,
    "Home styles" to R.string.customise_home_styles,
    "Element blur" to R.string.customise_element_blur,
    "Animation speed" to R.string.customise_animation_speed,
    "Top Bar on player" to R.string.customise_top_bar,
    "Gesture" to R.string.customise_gesture,
    "Swipe right" to R.string.customise_swipe_right,
    "Swipe left" to R.string.customise_swipe_left,
    "Swipe down anywhere to close" to R.string.customise_swipe_down_anywhere,
    "Open with your finger" to R.string.customise_swipe_up_follows,
)
private val LocalizedRowPages = mapOf(
    "App behaviour" to R.string.settings_app_behaviour,
    "Playback" to R.string.settings_playback_category,
    "Now playing" to R.string.settings_now_playing,
    "Customisation" to R.string.settings_customisation_category,
    "Storage" to R.string.storage,
    "Audio Lab" to R.string.settings_audio_lab_category,
    "Modules" to R.string.settings_modules_category,
    "Integrations" to R.string.integrations,
)

private val SettingsRowIndex = listOf(
    // Customisation
    SettingsRow("Customisation", "Customisation", "customisation_settings", "customize cover rounding playlist player home styles gesture swipe blur animation lyrics"),
    SettingsRow("Cover rounding", "Customisation", "customisation_settings", "square rounded corner radius px thumbnail art"),
    SettingsRow("Playlist styles", "Customisation", "customisation_settings", "flow classic minimal header layout"),
    SettingsRow("Player styles", "Customisation", "customisation_settings", "flagship turntable ipod poster timeline lyrics studio customize player cover"),
    SettingsRow("Home styles", "Customisation", "customisation_settings", "mochyy listen now hop in hero layout grid"),
    SettingsRow("Navigation bar", "Customisation", NavigationBarSettingsRoute, "navigation bar nav tabs bottom bar size shape", R.string.navigation_bar_settings_title),
    SettingsRow("Tab bar and mini player in Settings", "Navigation bar", NavigationBarSettingsRoute, "hide show tab bar navigation mini player settings pages full screen", R.string.navigation_bar_in_settings),
    SettingsRow("AOD custom", "Customisation", AodSettingsRoute, "aod always on display screen saver dream bedside clock battery brightness dimming pixel shift touch lock", R.string.aod_title),
    SettingsRow("Font", "Customisation", FontSettingsRoute, "font typeface type text sf pro inter system custom ttf otf", R.string.font),
    SettingsRow("SF Pro fonts", "Customisation", FontCatalogRoute, "sf pro apple font catalog download kouzu", R.string.sf_pro_fonts),
    SettingsRow("Glass glow", "Customisation", NavigationBarSettingsRoute, "glass glow rim light sheen intensity navigation bar", R.string.navigation_bar_glass_glow),
    SettingsRow("Show labels", "Customisation", NavigationBarSettingsRoute, "labels tab names under icons navigation bar", R.string.navigation_bar_labels),
    SettingsRow("Navigation bar dimensions", "Customisation", NavigationBarSettingsRoute, "width height opacity transparency label spacing corner radius reset navigation bar", R.string.navigation_bar_dimensions),
    SettingsRow("Blur", "Customisation", "customisation_settings", "blur glass frosted performance lag"),
    SettingsRow("Progressive blur", "Customisation", "customisation_settings", "gradient fade top bar hairline flat"),
    SettingsRow("Blur quality", "Customisation", "customisation_settings", "low high glass performance"),
    SettingsRow("Blur strength", "Customisation", "customisation_settings", "radius px glass amount"),
    SettingsRow("Element blur", "Customisation", "customisation_settings", "lyrics line blur cover zoom title morph menu page wipe"),
    SettingsRow("Animation", "Customisation", "customisation_settings", "transition motion off reduce disable"),
    SettingsRow("Animation speed", "Customisation", "customisation_settings", "faster slower duration scale motion"),
    SettingsRow("Lyrics animation", "Customisation", "customisation_settings", "lyrics style 1 2 boring plain shader glow wave agsl letters"),
    SettingsRow("Top Bar on player", "Customisation", "customisation_settings", "status bar hide clock battery player top"),
    SettingsRow("Gesture", "Customisation", "customisation_settings", "swipe slide song list left right queue library download play next playlist details"),
    SettingsRow("Swipe right", "Customisation", "customisation_settings", "slide song list queue library download play next playlist details action"),
    SettingsRow("Swipe left", "Customisation", "customisation_settings", "slide song list queue library download play next playlist details action"),
    SettingsRow("Swipe down anywhere to close", "Customisation", "customisation_settings", "swipe down close player anywhere gesture"),
    SettingsRow("Open with your finger", "Customisation", "customisation_settings", "swipe up follows finger open player gesture"),
    SettingsRow("Larp mode", "Customisation", "customisation_settings", "larp roleplay fake offline mode", R.string.larp_mode),
    SettingsRow("Disable description on settings", "Customisation", "customisation_settings", "descriptions rows off compact settings hide", R.string.settings_hide_descriptions),
    SettingsRow("Offline mode", "Customisation", "general_settings", "offline mode no internet requests block", R.string.settings_offline_mode),
    SettingsRow("Data saver", "Customisation", "general_settings", "data saver images artwork skip mobile", R.string.settings_data_saver),
    SettingsRow("Proxy", "Customisation", ProxySettingsRoute, "proxy http https socks port address url", R.string.proxy),
    SettingsRow("Larp mode", "Customisation", "general_settings", "larp roleplay fake offline mode", R.string.larp_mode),

    // Playback
    SettingsRow("Playback", "Playback", PlaybackSettingsRoute, "player audio playback quality usb dac exclusive hires resampler pauses ducking"),
    SettingsRow("Keep playing even when closed", "Playback", PlaybackSettingsRoute, "keep playing closed background persistent playback"),
    SettingsRow("Play alongside other apps", "Playback", PlaybackSettingsRoute, "mix with other apps audio focus"),
    SettingsRow("Save Player's last state", "Playback", PlaybackSettingsRoute, "save state restore queue position song"),
    SettingsRow("Keep shuffle on", "Playback", PlaybackSettingsRoute, "persistent shuffle remember"),
    SettingsRow("Skip Silence", "Playback", PlaybackSettingsRoute, "silence skip trim quiet parts"),
    SettingsRow("Prefer USB DAC", "Playback", PlaybackSettingsRoute, "usb dac digital analog converter prefer exclusive"),
    SettingsRow("USB DAC passthrough", "Playback", PlaybackSettingsRoute, "usb dac bitperfect passthrough direct"),
    SettingsRow("Hi-res output", "Playback", PlaybackSettingsRoute, "high resolution audio 24 bit 96 khz"),
    SettingsRow("Hi-fi resampler", "Playback", PlaybackSettingsRoute, "resampler soxr hifi quality upsampling"),
    SettingsRow("Equalizer", "Playback", "equalizer", "equalizer bands presets bass treble eq"),
    SettingsRow("Auto-fade in/out", "Playback", PlaybackSettingsRoute, "fade in out transition cross between songs"),
    SettingsRow("Pause on headphone disconnect", "Playback", PlaybackSettingsRoute, "pause headphones disconnect unplug"),
    SettingsRow("Repeat initial setup", "Experimental", "experimental_settings", "onboarding wizard setup"),
    SettingsRow("Audio Pass", "Playback", PlaybackSettingsRoute, "audio pass bypass mixer direct output"),

    // Now playing
    SettingsRow("Now playing", "Now playing", NowPlayingSettingsRoute, "player now playing screen lyrics canvas video"),
    SettingsRow("Disable auto-playing YouTube video", "Now playing", NowPlayingSettingsRoute, "autoplay youtube video disable"),
    SettingsRow("Translations from YouTube", "Now playing", NowPlayingSettingsRoute, "translations youtube captions"),
    SettingsRow("Sync lyrics to music videos", "Now playing", NowPlayingSettingsRoute, "sync lyrics video timing"),
    SettingsRow("Audio format badge", "Now playing", NowPlayingSettingsRoute, "format badge flac mp3 quality tag"),
    SettingsRow("Show sample rate", "Now playing", NowPlayingSettingsRoute, "sample rate khz bit depth"),
    SettingsRow("Always enable Youtube background", "Now playing", NowPlayingSettingsRoute, "youtube background always enable"),
    SettingsRow("Enable animated canvas", "Now playing", NowPlayingSettingsRoute, "animated canvas loop"),
    SettingsRow("High quality bloom", "Now playing", NowPlayingSettingsRoute, "bloom glow high quality"),
    SettingsRow("Tinted lyrics", "Now playing", NowPlayingSettingsRoute, "tinted lyrics soft light color"),

    // Integrations
    SettingsRow("Discord", "Integrations", DiscordRoute, "discord rich presence rpc status activity listening playing profile behaviour pause clear"),
    SettingsRow("Last.fm", "Integrations", scrobbleServiceRoute(ScrobbleSite.LASTFM), "lastfm scrobble scrobbling history stats account sign in"),
    SettingsRow("Libre.fm", "Integrations", scrobbleServiceRoute(ScrobbleSite.LIBREFM), "librefm scrobble scrobbling history stats account sign in"),
    SettingsRow("Now Playing", "Integrations", scrobbleServiceRoute(ScrobbleSite.LASTFM), "scrobble now playing status profile lastfm librefm"),
    SettingsRow("Send likes", "Integrations", scrobbleServiceRoute(ScrobbleSite.LASTFM), "love loved songs lastfm librefm scrobble"),
    SettingsRow("YouTube Music", "Integrations", YouTubeSyncRoute, "youtube ytm sync account sign in likes library playlists history"),

    // Storage
    SettingsRow("Storage", "Storage", "storage_settings", "space disk size cache downloads clear free junk delete"),
    SettingsRow("Music cache limit", "Storage", "storage_settings", "cache size limit space song stream"),
    SettingsRow("Manage downloads", "Storage", "storage_settings", "downloads delete remove biggest offline space"),
    SettingsRow("Remove all downloads", "Storage", "storage_settings", "delete clear downloads offline space"),
    SettingsRow("Download order", "Storage", "storage_settings", "download order source priority provider where downloads come from", R.string.quality_download_order),
    SettingsRow("Download only on Wi-Fi", "Storage", "storage_settings", "downloads wifi only blocking metered mobile data wait", R.string.storage_download_wifi_only),
    SettingsRow("External downloader", "Storage", "storage_settings", "external downloader app package hand off youtube another", R.string.storage_external_downloader),
    SettingsRow("Canvas cache", "Storage", "storage_settings", "canvas cache limit clear video loops animated covers", R.string.storage_canvas_cache),
    SettingsRow("Clear lyrics cache", "Storage", "storage_settings", "clear lyrics cache delete saved refetch", R.string.storage_clear_lyrics_cache),
    SettingsRow("Backup", "Storage", com.mochyy.mochymusic.ui.screens.settings.integrations.backup.BackupRoute, "backup restore cloud dropbox webdav onedrive schedule", R.string.integration_backup_name),

    // Experimental
    SettingsRow("Device integration", "Integrations", com.mochyy.mochymusic.ui.screens.devices.DeviceIntegrationRoute, "tv television android tv google tv phone tablet car head unit pair link sync stream downloads big screen remote control devices"),
    SettingsRow("Import & sync", "Experimental", "experimental_settings", "import spotify apple music deezer tidal tunemymusic csv youtube sync export backup transfer"),
    SettingsRow("Big disc cover styles", "Experimental", "experimental_settings", "disc vinyl cover"),
    SettingsRow("Music haptics", "Experimental", "experimental_settings", "vibration haptic"),
    SettingsRow("Cipher", "Experimental", "experimental_settings", "player script signature refresh"),
    SettingsRow("Playback diagnostics", "Experimental", "experimental_settings", "logs potoken stream client debug"),
    SettingsRow("Repeat initial setup", "Experimental", "experimental_settings", "onboarding wizard setup"),
    SettingsRow("Show where songs play from", "Experimental", "experimental_settings", "source banner toast apple music monochrome youtube"),
    SettingsRow("Force playback", "Experimental", "experimental_settings", "fallback skip error stream failed youtube"),
)

// the bubbles follow the Mornye palette so soft dark mode off draws them pure too
internal val BubbleColor: Color get() = com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeColors.pageGroup

// the icon circles the recommendations and steered rows still draw behind their glyphs
internal val IconBgColor: Color get() = com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeThemeState.softDarkColor(0xFF333338, 0xFF1D1D21)
internal val SelectedBubbleColor: Color get() = com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeThemeState.softDarkColor(0xFF3A3A3E, 0xFF242428)

// the colour[600] each category's tile wears, as _CategoryIcon draws its tiles
private val CategoryTints = mapOf(
    SettingsCatalog.AudioLab to Color(0xFFF4511E),      // deepOrange600 — _CategoryIcon's colour[600] tile
    SettingsCatalog.Playback to Color(0xFF3949AB),     // indigo600
    SettingsCatalog.Behaviour to Color(0xFF1E88E5),   // blue600
    SettingsCatalog.Customisation to Color(0xFF8E24AA), // purple600
    SettingsCatalog.Storage to Color(0xFF546E7A),      // blueGrey600
    SettingsCatalog.Integrations to Color(0xFF00ACC1), // cyan600
)

// the Cupertino glyph each category's row draws, as mornyeIconFor maps the reference's own
// category icons (lib/theme/mornye_icons.dart): the equalizer's sliders, the playback gauge,
// the app gear, the appearance paintbrush, the storage tray, the integrations link
private val CategoryGlyphs = mapOf(
    SettingsCatalog.AudioLab to MornyeIcons.sliderHorizontal3,
    SettingsCatalog.Playback to MornyeIcons.gauge,
    SettingsCatalog.Behaviour to MornyeIcons.gearAlt,
    SettingsCatalog.Customisation to MornyeIcons.paintbrush,
    SettingsCatalog.Storage to MornyeIcons.tray,
    SettingsCatalog.Integrations to MornyeIcons.link,
)

@Composable
fun MochySettingsScreen(navController: NavController, pane: SettingsPane? = null) {
    val focusManager = LocalFocusManager.current
    val sheets = com.mochyy.mochymusic.ui.component.LocalZoomOutOverlayState.current
    val devices = com.mochyy.mochymusic.ui.screens.devices.rememberDevicesLink()
    // on a wide screen the list stays put and its pages open beside it; device integration is a sheet over either
    val open: (String) -> Unit = { route ->
        SettingsGridTransition.clearPending()
        when {
            route == com.mochyy.mochymusic.ui.screens.devices.DeviceIntegrationRoute -> sheets.showDeviceIntegration(devices)
            pane != null -> navController.openSettingsPage(route)
            else -> navController.navigate(route)
        }
    }
    val openFromGridCard: (String) -> Unit = { route ->
        when {
            route == com.mochyy.mochymusic.ui.screens.devices.DeviceIntegrationRoute -> {
                SettingsGridTransition.clearPending()
                sheets.showDeviceIntegration(devices)
            }
            pane != null -> {
                SettingsGridTransition.clearPending()
                navController.openSettingsPage(route)
            }
            else -> {
                SettingsGridTransition.arm(route)
                navController.navigate(route)
            }
        }
    }
    val selected = pane?.selectedRoute
    // the list scrolls with Android's glide and springs back past both ends, as the reference's
    // AndroidGlideScrollPhysics does
    val scrollState = rememberMornyeScrollState()

    var query by remember { mutableStateOf(TextFieldValue()) }
    BackHandler(enabled = query.text.isNotBlank()) {
        query = TextFieldValue()
        focusManager.clearFocus()
    }

    val context = LocalContext.current
    val steeredDevice by devices.remote.target.collectAsState()
    val steeredSections = steeredDevice?.let { com.mochyy.mochymusic.ui.screens.devices.rememberSteeredSections(it) } ?: emptyList()
    // picked again each time the list opens, so a tip that was just followed stops showing
    // sora's own settings search index rides on top of upstream's steered-results search
    val steeredResults = remember(query.text, steeredSections, steeredDevice) {
        val q = query.text.trim()
        if (steeredDevice == null || q.isEmpty()) emptyList()
        else steeredSections.flatMap { section ->
            section.items
                .filter { it.title.contains(q, ignoreCase = true) || section.title.contains(q, ignoreCase = true) }
                .map { section to it }
        }
    }

    val results = remember(query.text, context) {
        val q = query.text.trim()
        if (q.isBlank()) {
            emptyList()
        } else {
            SettingsRowIndex.filter {
                it.title.contains(q, ignoreCase = true) ||
                    (it.titleRes ?: LocalizedRowTitles[it.title])?.let { id -> context.getString(id).contains(q, ignoreCase = true) } == true ||
                    (it.pageRes ?: LocalizedRowPages[it.page])?.let { id -> context.getString(id).contains(q, ignoreCase = true) } == true ||
                    it.keywords.contains(q, ignoreCase = true) ||
                    it.page.contains(q, ignoreCase = true)
            }
        }
    }

    val bottomInset = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding()
    val bottomSpacerHeight = bottomInset + 24.dp

    // the page itself: Mornye's settings sheet — the pinned root header over the scrolling list
    // (the 22sp name at the leading edge, the glass back disc at the trailing end), the glass
    // search pill under it, then the categories
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    androidx.compose.foundation.layout.Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MT.Scrim)
            .padding(top = statusTop + MT.SheetTopGap),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(topStart = MT.SheetRadius, topEnd = MT.SheetRadius))
                .background(MT.Sheet)
                .mornyeVerticalScroll(scrollState),
        ) {
            // the header's room: content starts under the pinned root header
            Spacer(Modifier.height(MT.SheetHeaderTop + MT.SheetHeaderButton + MT.SheetHeaderBottom))

            MornyeSettingsSearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = stringResource(R.string.settings_search_placeholder),
            )

        // Search results when the user types, as Mornye's one group of search rows
        AnimatedVisibility(
            visible = query.text.isNotBlank(),
            enter = fadeIn(tween(160, easing = FastOutSlowInEasing)),
            exit = fadeOut(tween(120, easing = FastOutSlowInEasing)),
        ) {
            val searching = query.text.isNotBlank()
            if (searching) {
                if (steeredDevice != null) {
                    if (steeredResults.isEmpty()) {
                        Text(
                            text = stringResource(R.string.settings_nothing_matches, query.text),
                            color = MT.Secondary,
                            style = TextStyle(fontSize = MT.RowSubtitleMedium, fontFamily = MornyeFontFamily),
                            modifier = Modifier.padding(horizontal = MT.GroupInset, vertical = 24.dp),
                        )
                    } else {
                        MornyeSettingsGroup {
                            steeredResults.forEachIndexed { index, (section, item) ->
                                MornyeCategoryRow(
                                    iconRes = section.iconRes,
                                    tint = MT.Text,
                                    title = item.title,
                                    subtitle = section.title,
                                    onClick = {
                                        SettingsHighlight.pending = item.key
                                        open(com.mochyy.mochymusic.ui.screens.devices.steeredSettingsRoute(section.id))
                                    },
                                )
                                if (index < steeredResults.lastIndex) MornyeRowDivider()
                            }
                        }
                    }
                } else if (results.isEmpty()) {
                    Text(
                        text = stringResource(R.string.settings_nothing_matches, query.text),
                        color = MT.Secondary,
                        style = TextStyle(fontSize = MT.RowSubtitleMedium, fontFamily = MornyeFontFamily),
                        modifier = Modifier.padding(horizontal = MT.GroupInset, vertical = 24.dp),
                    )
                } else {
                    MornyeSettingsGroup {
                        results.forEachIndexed { index, entry ->
                            MornyeCategoryRow(
                                iconRes = categoryIcon(entry.page),
                                tint = CategoryTints[entry.page] ?: MT.Text,
                                glyph = categoryGlyph(entry.page),
                                title = (entry.titleRes ?: LocalizedRowTitles[entry.title])?.let { stringResource(it) } ?: entry.title,
                                subtitle = (entry.pageRes ?: LocalizedRowPages[entry.page])?.let { stringResource(it) } ?: entry.page,
                                onClick = {
                                    SettingsHighlight.pending = entry.highlightKey
                                    open(entry.route)
                                },
                            )
                            if (index < results.lastIndex) MornyeRowDivider()
                        }
                    }
                }
            }
        }

        // while this phone steers a device, settings shows only the categories that device has too, in the phone's own category structure
        if (query.text.isBlank()) {
            val steered = steeredDevice
            if (steered != null) {
                SteeringNote(devices)
                com.mochyy.mochymusic.ui.screens.devices.SteeredSettingsCategories(
                    sections = steeredSections,
                    selected = selected,
                    open = open,
                    onStop = devices.remote::stop,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            } else {
                // the categories, one inset group of tinted rows, the module pages riding under
                // them; the reference leaves 24dp between its cards (12dp margins either side)
                MornyeSettingsGroup(
                    modifier = Modifier.padding(vertical = 8.dp),
                ) {
                    SettingsTileSpecs.values.forEachIndexed { index, spec ->
                        MornyeCategoryRow(
                            iconRes = categoryIconOf(spec.id),
                            tint = CategoryTints[spec.id] ?: MT.Text,
                            glyph = CategoryGlyphs[spec.id],
                            title = stringResource(spec.title),
                            onClick = { open(spec.route) },
                            selected = selected == spec.route,
                        )
                        if (index < SettingsTileSpecs.size - 1) MornyeRowDivider()
                    }
                }
                com.mochyy.mochymusic.ui.screens.settings.modules.ModuleSettingsPages(open = open, selected = selected)
            }
        }

        // Headroom spacer for the app's own bars
        Spacer(modifier = Modifier.height(bottomSpacerHeight))
        }
        // the pinned root header over the scrolling list: the name at the leading edge, the
        // round glass back disc at the trailing end (MornyePageSheetHeader's root row)
        MornyeSheetRootHeader(
            title = stringResource(R.string.settings),
            onBack = { navController.popBackStack() },
        )
    }
}

// the icon a category's rows carry, from the settings catalog
private fun categoryIconOf(id: String): Int =
    com.mochyy.mochymusic.ui.screens.settings.SettingsCategoriesCatalog
        .firstOrNull { it.id == id }?.iconRes ?: R.drawable.settings

// search results arrive by page name; the catalog's icon for that page
private fun categoryIcon(page: String): Int {
    val found = com.mochyy.mochymusic.ui.screens.settings.findSettingsCategory(page.replace(' ', '_'))
    return found?.iconRes ?: R.drawable.settings
}

// the Cupertino glyph that category's rows draw, by the category id
private fun categoryGlyph(page: String): Int = CategoryGlyphs[page] ?: MornyeIcons.gearAlt

/** the glass search field Mornye's settings list carries: 44dp tall, rounded 28, the panel tint */
@Composable
private fun MornyeSettingsSearchField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    placeholder: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = MT.GroupInset, vertical = 8.dp)
            .height(MT.SearchHeight)
            .mornyeGlass(
                radius = MT.SearchRadius,
                fill = MornyeGlass.panelTint(dark = true),
                dark = true,
            )
            .padding(horizontal = MT.SearchContentH),
    ) {
        MornyeIcon(
            glyph = mornyeGlyph(MornyeIcons.search),
            size = MT.SearchIcon,
            tint = MT.Secondary,
        )
        Spacer(Modifier.width(8.dp))
        Box(Modifier.weight(1f)) {
            if (value.text.isEmpty()) {
                Text(
                    placeholder,
                    color = MT.Secondary,
                    style = TextStyle(fontSize = MT.RowTitle, fontFamily = MornyeFontFamily),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(fontSize = MT.RowTitle, color = MT.Text, fontFamily = MornyeFontFamily),
                cursorBrush = SolidColor(MT.Text),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (value.text.isNotEmpty()) {
            MornyeIcon(
                glyph = mornyeGlyph(MornyeIcons.clearCircledSolid),
                size = 24.dp,
                tint = MT.Secondary,
                modifier = Modifier.clickable { onValueChange(TextFieldValue()) },
            )
        }
    }
}

/**
 * One row of the settings list: a tinted Cupertino glyph 24dp, a title in bodyLarge, an optional
 * subtitle in bodySmall and the forward chevron, as Mornye's own destinations read
 * (settings_tab.dart's _itemFor over SettingsItem: icon 24 in the category colour, 12dp gap,
 * 16dp sides, 10dp tall, the row at least 28dp).
 */
@Composable
internal fun MornyeCategoryRow(
    iconRes: Int,
    tint: Color,
    title: String,
    subtitle: String? = null,
    selected: Boolean = false,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    glyph: Int? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = MT.RowMinHeight)
            .clickable(enabled = enabled && onClick != null, onClick = { onClick?.invoke() })
            .padding(horizontal = MT.RowPaddingH, vertical = MT.RowPaddingV),
    ) {
        if (glyph != null) {
            // the category's coloured tile: the white Cupertino symbol on the colour[600] square
            com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeCategoryTile(
                glyph = glyph,
                color = tint,
            )
        } else {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.width(MT.RowIconGap))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                color = MT.Text,
                style = TextStyle(fontSize = MT.RowTitle, fontWeight = FontWeight.W400, fontFamily = MornyeFontFamily),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Spacer(Modifier.height(MT.SubtitleGap))
                Text(
                    text = subtitle,
                    color = MT.Secondary,
                    style = TextStyle(fontSize = MT.RowSubtitle, fontFamily = MornyeFontFamily),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (selected) {
            // a wide-screen pane lights its open page: the Mornye choice check
            MornyeChoiceMark(selected = true)
        } else if (onClick != null) {
            Spacer(Modifier.width(MT.SwitchGap))
            MornyeChevron()
        }
    }
}

// while this phone steers a device, the settings here win there too, so a line up top says so
@Composable
private fun SteeringNote(link: com.mochyy.mochymusic.ui.screens.devices.DevicesLink) {
    val target by link.remote.target.collectAsState()
    val steered = target ?: return
    Text(
        stringResource(R.string.remote_settings_follow, steered.name),
        style = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontFamily = MornyeFontFamily),
        color = MT.Secondary,
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 14.dp),
    )
}

// the category bubble the dev playground and steered settings lists use, in the Mornye row look
@Composable
internal fun CategoryBubble(
    title: String,
    iconRes: Int,
    onClick: () -> Unit,
    // lit while its page is open beside the list on a wide screen
    selected: Boolean = false,
) {
    MornyeCategoryRow(
        iconRes = iconRes,
        tint = MT.Text,
        title = title,
        selected = selected,
        onClick = onClick,
    )
}

