// MochySettingsScreen.kt

package com.mochyy.mochymusic.ui.screens.settings

import com.mochyy.mochymusic.ui.theme.Space
import com.mochyy.mochymusic.ui.theme.Radius
import androidx.compose.material3.MaterialTheme
import com.mochyy.mochymusic.ui.component.navigateToTab
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.scrobble.ScrobbleSite
import com.mochyy.mochymusic.ui.screens.devices.showDeviceIntegration
import com.mochyy.mochymusic.ui.screens.settings.importsync.YouTubeSyncRoute
import com.mochyy.mochymusic.ui.screens.settings.integrations.IntegrationsRoute
import com.mochyy.mochymusic.ui.screens.settings.integrations.discord.DiscordRoute
import com.mochyy.mochymusic.ui.screens.settings.integrations.scrobbleServiceRoute
import com.mochyy.mochymusic.constants.ProfilePicUriKey
import com.mochyy.mochymusic.ui.component.GlassState
import com.mochyy.mochymusic.ui.component.SettingsHighlight
import com.mochyy.mochymusic.ui.component.glassRoot
import com.mochyy.mochymusic.ui.screens.search.SearchAvatar
import com.mochyy.mochymusic.ui.screens.search.SearchField
import com.mochyy.mochymusic.ui.screens.search.SearchGlassTopBar
import com.mochyy.mochymusic.ui.screens.search.rememberScrollCollapseProgress
import com.mochyy.mochymusic.ui.screens.search.searchTopBarHeight
import com.mochyy.mochymusic.ui.theme.CircleShape
import com.mochyy.mochymusic.ui.theme.InterFontFamily
import com.mochyy.mochymusic.ui.theme.RoundedCornerShape
import com.mochyy.mochymusic.utils.rememberPreference
import com.mochyy.mochymusic.ui.motion.morphClip
import com.mochyy.mochymusic.ui.motion.onHeld
import com.mochyy.mochymusic.ui.screens.settings.layout.SearchBarPlace
import com.mochyy.mochymusic.ui.screens.muzo.MuzoAvatar
import com.mochyy.mochymusic.ui.screens.muzo.MuzoColors
import com.mochyy.mochymusic.ui.component.liquid.lightweightGlass
import com.mochyy.mochymusic.muzo.MuzoSession
import com.mochyy.mochymusic.muzo.muzoCachedUser
import com.mochyy.mochymusic.ui.screens.profile.ProfilePopup
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInWindow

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
    SettingsRow("Swipe down anywhere to close", "Customisation", "customisation_settings", "player close dismiss swipe down pull gesture anywhere"),
    SettingsRow("Open with your finger", "Customisation", "customisation_settings", "player open swipe up mini player follow finger speed velocity gesture"),

    // App behaviour
    SettingsRow("App behaviour", "App behaviour", "general_settings", "general app language updates network data library privacy"),
    SettingsRow("Debug logs", "App behaviour", "debug_logs", "debug logs logcat verbose warning error export text share bug report", R.string.debug_logs_title),
    SettingsRow("Larp mode", "App behaviour", "general_settings", "larp 67 flac 768 khz wadax atlantis dac hi-res lossless bit-perfect flex"),
    SettingsRow("App language", "App behaviour", "general_settings", "language bahasa locale device system indonesia english translate", R.string.app_language),
    SettingsRow("Disable App Updates notice", "App behaviour", "general_settings", "update popup notification updater"),
    SettingsRow("Disable description on settings", "App behaviour", "general_settings", "hide subtitle text rows titles only"),
    SettingsRow("Offline mode", "App behaviour", "general_settings", "play downloaded cache offline"),
    SettingsRow("Data saver", "App behaviour", "general_settings", "data saver mobile metered cellular bandwidth lower quality canvas video"),
    SettingsRow("Internet", "App behaviour", com.mochyy.mochymusic.ui.screens.settings.InternetSettingsRoute, "internet region country dns doh proxy wifi cellular quality blocked spoof"),
    SettingsRow("Listen Together", "Integrations", "listen_together", "listen together party room host guest chat sync queue friends group", R.string.ported_listen_together),
    SettingsRow("Listen Together settings", "Integrations", "listen_together_settings", "listen together username server avatar blocked users settings", R.string.ported_listen_together),
    SettingsRow("YouTube Music region", "App behaviour", com.mochyy.mochymusic.ui.screens.settings.InternetSettingsRoute, "region country geo block spoof youtube music"),
    SettingsRow("DNS over HTTPS", "App behaviour", com.mochyy.mochymusic.ui.screens.settings.InternetSettingsRoute, "dns doh https cloudflare google adguard quad9 resolver"),
    SettingsRow("Audio quality on Wi-Fi", "App behaviour", com.mochyy.mochymusic.ui.screens.settings.InternetSettingsRoute, "quality wifi ceiling stream mobile data cellular"),
    SettingsRow("Proxy", "App behaviour", ProxySettingsRoute, "proxy socks http server vpn network region country blocked bot sign in"),
    SettingsRow("Albums from liked songs", "App behaviour", "general_settings", "albums library liked songs old way apple music"),
    SettingsRow("Pause search history", "App behaviour", "general_settings", "search history pause private incognito privacy", R.string.pause_search_history),
    SettingsRow("Count plays on YouTube views", "App behaviour", "general_settings", "youtube history plays views report count privacy", R.string.settings_youtube_plays),
    SettingsRow("Override lyrics sorting", "App behaviour", "general_settings", "lyrics provider order sort priority duet word sync apple music source", R.string.settings_lyrics_order_override),

    // Playback
    SettingsRow("Playback", "Playback", PlaybackSettingsRoute, "background bluetooth shuffle skip silence mute queue failure"),
    SettingsRow("Keep playing even when closed", "Playback", PlaybackSettingsRoute, "background close stop playback"),
    SettingsRow("Play alongside other apps", "Playback", PlaybackSettingsRoute, "audio focus mix pause other app video game sound together"),
    SettingsRow("Resume on Bluetooth connection", "Playback", PlaybackSettingsRoute, "bluetooth headphones earbuds car connect resume auto play start", R.string.playback_resume_bluetooth),
    SettingsRow("Pause when muted", "Playback", PlaybackSettingsRoute, "pause mute volume silent zero off automatic", R.string.pause_music_when_media_is_muted),
    SettingsRow("Save Player's last state", "Playback", PlaybackSettingsRoute, "persistent queue restore track state"),
    SettingsRow("Keep shuffle on", "Playback", PlaybackSettingsRoute, "shuffle persistent spotify random keep new playlist"),
    SettingsRow("Skip Silence", "Playback", PlaybackSettingsRoute, "silence trim gap interval"),
    SettingsRow("Don't skip on failure", "Playback", PlaybackSettingsRoute, "fail stream error stay skip"),
    SettingsRow("Skip timeout failure", "Playback", PlaybackSettingsRoute, "skip timeout seconds failed stream"),
    SettingsRow("History duration", "Playback", PlaybackSettingsRoute, "history listening count play seconds recorded scrobble", R.string.history_duration),
    SettingsRow("Preload songs", "Playback", PlaybackSettingsRoute, "preload prefetch ahead next songs cache buffer start instantly", R.string.preload_songs),
    SettingsRow("Studio version for music videos", "Playback", PlaybackSettingsRoute, "prefer music only version music video mv audio studio upload omv", R.string.settings_studio_for_videos),
    SettingsRow("Hide videos", "Playback", PlaybackSettingsRoute, "hide music videos home feed shelves", R.string.hide_videos),
    SettingsRow("Hide Recents", "Playback", PlaybackSettingsRoute, "hide recents recently played home shelf", R.string.hide_recents),
    SettingsRow("Hide Top Picks for You", "Playback", PlaybackSettingsRoute, "hide top picks recommendations because you like home", R.string.hide_top_picks),
    SettingsRow("Hide Find Your Mood", "Playback", PlaybackSettingsRoute, "hide moods genres find your mood home shelf", R.string.hide_home_moods),
    SettingsRow("Square video thumbnails", "Playback", PlaybackSettingsRoute, "square video thumbnails music video cover crop", R.string.square_video_thumbnails),
    SettingsRow("Local music folder", "Playback", PlaybackSettingsRoute, "local music folder device files storage import pick", R.string.local_music_folder),
    SettingsRow("Filter non-music audio", "Playback", PlaybackSettingsRoute, "filter non music audio voice notes recordings wav short clips ringtones", R.string.filter_non_music_audio),

    // Now playing
    SettingsRow("Now playing", "Now playing", NowPlayingSettingsRoute, "player lyrics video canvas badge format"),
    SettingsRow("Audio format badge", "Now playing", NowPlayingSettingsRoute, "format codec opus aac flac badge title quality"),
    SettingsRow("Show sample rate", "Now playing", NowPlayingSettingsRoute, "sample rate khz hz format badge quality"),
    SettingsRow("Translations from YouTube", "Now playing", NowPlayingSettingsRoute, "captions translate lyrics language"),
    SettingsRow("Sync lyrics to music videos", "Now playing", NowPlayingSettingsRoute, "lyrics video timing intro skit"),
    SettingsRow("Romanisation as the main line", "Now playing", NowPlayingSettingsRoute, "romaji romanization pinyin latin lyrics japanese korean chinese", R.string.settings_romanize_as_main),
    SettingsRow("High quality bloom", "Now playing", NowPlayingSettingsRoute, "lyrics bloom quality extra soft pass glow"),
    SettingsRow("Tinted lyrics", "Now playing", NowPlayingSettingsRoute, "lyrics soft light blend tint colour color cover inactive grey gray lines"),
    SettingsRow("Floating lyrics overlay bubble", "Now playing", NowPlayingSettingsRoute, "floating lyrics overlay bubble pill other apps draw over", R.string.settings_floating_lyrics),
    SettingsRow("Always enable Youtube background", "Now playing", NowPlayingSettingsRoute, "youtube video background canvas"),
    SettingsRow("Video quality", "Now playing", NowPlayingSettingsRoute, "video quality resolution 4k 2160p 1440p 1080p 720p 480p sharp", R.string.video_quality),
    SettingsRow("Disable auto-playing YouTube video", "Now playing", NowPlayingSettingsRoute, "music video live autoplay cover"),
    SettingsRow("Enable animated canvas", "Now playing", NowPlayingSettingsRoute, "canvas animation spotify looping visual"),
    SettingsRow("Canvas order", "Now playing", NowPlayingSettingsRoute, "canvas order apple music tidal spotify source priority", R.string.canvas_order),
    SettingsRow("Canvas on Wi-Fi only", "Now playing", NowPlayingSettingsRoute, "canvas wifi mobile data", R.string.appearance_canvas_wifi),
    SettingsRow("Lyrics sources", "Now playing", NowPlayingSettingsRoute, "lyrics sources order providers enable disable reorder switch", R.string.lyrics_sources_title),
    SettingsRow("Prefer syllabic lyrics", "Now playing", NowPlayingSettingsRoute, "syllabic word synced lyrics preference line", R.string.prefer_syllabic),
    SettingsRow("Canvas check", "Now playing", NowPlayingSettingsRoute, "canvas check providers reachable health probe tidal apple muzo spotify", R.string.canvas_check),
    SettingsRow("Sharpest animated covers", "Now playing", NowPlayingSettingsRoute, "canvas animated cover motion apple music quality hd 4k sharp resolution", R.string.canvas_best_quality),

    // Audio Lab
    SettingsRow("Audio Lab", "Audio Lab", "audio_lab", "sound effects equalizer fx quality"),
    SettingsRow("Disable on phone speaker", "Audio Lab", "audio_fx", "loudness normalization speaker phone even out volume off", R.string.loudness_off_on_speaker),
    SettingsRow("Transition", "Audio Lab", "crossmix_settings", "crossfade crossmix automix transition gapless blend"),
    SettingsRow("Blend skips", "Audio Lab", "crossmix_settings", "skip next previous back crossfade seamless preload transition fade blend"),
    SettingsRow("Equalizer", "Audio Lab", "equalizer", "eq bass treble band parametric graph autoeq headphones correction preset"),
    SettingsRow("AutoEQ", "Audio Lab", "equalizer", "headphones earbuds correction harman database model"),
    SettingsRow("Audio Quality", "Audio Lab", "audio_quality", "bitrate stream high low lossless hi-res flac monochrome"),
    SettingsRow("Audio Pass", "Audio Lab", "audio_pass", "dac usb output headphones bluetooth codec bit perfect exclusive"),
    SettingsRow("Prefer USB DAC", "Audio Lab", "audio_pass", "usb dac headphones output external audio"),
    SettingsRow("USB DAC passthrough", "Audio Lab", "audio_pass", "bit perfect bitperfect passthrough sample rate dac usb resample"),
    SettingsRow("Hi-res output", "Audio Lab", "audio_pass", "hi res 24 bit float precision lossless flac quality"),
    SettingsRow("Hi-fi resampler", "Audio Lab", "audio_pass", "resample sample rate 44.1 48 khz sinc src quality filter"),
    SettingsRow("Reverb", "Audio Lab", "audio_fx", "room hall echo space fx effect"),
    SettingsRow("Loudness", "Audio Lab", "audio_fx", "boost louder compressor limiter night mode fx"),
    SettingsRow("Audio Normalization", "Audio Lab", "audio_fx", "even out songs loudness volume gain balance replaygain"),
    SettingsRow("Spatial audio", "Audio Lab", "audio_fx", "crossfeed binaural hrtf virtual speakers 3d headphones"),
    SettingsRow("Dolby Atmos", "Audio Lab", "audio_fx", "atmos spatial surround 3d immersive"),
    SettingsRow("Playback speed", "Audio Lab", "audio_fx", "tempo pitch slowed nightcore preserve pitch"),
    SettingsRow("Exponential volume", "Audio Lab", "audio_fx", "volume curve logarithmic limit"),
    SettingsRow("Modules", "Modules", "modules", "apple music source module plugin extension stream subscription"),
    SettingsRow("Apple Music", "Modules", "module/applemusic", "apple music itunes subscription stream aac"),
    SettingsRow("Monochrome", "Modules", "module/monochrome", "monochrome lossless flac hi-res tidal"),
    SettingsRow("Qobuz", "Modules", "module/qobuz", "qobuz lossless hi-res flac 192 account instance"),
    SettingsRow("Deezer", "Modules", "module/deezer", "deezer flac cd 16 bit arl account"),
    SettingsRow("SoundCloud", "Modules", "module/soundcloud", "soundcloud aac 160 uploads remixes sets client id"),
    SettingsRow("Spotify", "Modules", "module/spotify", "spotify web player cdn widevine aac free account sp_dc"),
    SettingsRow("Provider order", "Integrations", com.mochyy.mochymusic.ui.screens.settings.modules.ModulesRoute, "source order apple music monochrome youtube priority", R.string.sources_tab_sources),
    SettingsRow("YouTube Music", "Integrations", com.mochyy.mochymusic.ui.screens.settings.modules.ModulesRoute, "youtube turn off disable provider only monochrome apple music"),
    SettingsRow("Sources", "Integrations", com.mochyy.mochymusic.ui.screens.settings.modules.ModulesRoute, "sources addons plugins webdav smb remote library stream", R.string.sources),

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

internal val BubbleColor = Color(0xFF1C1C1E)

// the categories on the settings list: a little shorter than the Customisation cards, so all six show at once
private val SettingsCategoryCardHeight = 150.dp
private val SelectedBubbleColor = Color(0xFF3A3A3E)

// the header holds the mochy mark with the big "Settings" under it, taller than search's title-only header
private val SettingsTitleBlockHeight = 88.dp
private val SettingsMarkSize = 32.dp
internal val IconBgColor = Color(0xFF333338)

@Composable
fun MochySettingsScreen(navController: NavController, pane: SettingsPane? = null) {
    val focusManager = LocalFocusManager.current
    val sheets = com.mochyy.mochymusic.ui.component.LocalZoomOutOverlayState.current
    val devices = com.mochyy.mochymusic.ui.screens.devices.rememberDevicesLink()
    // on a wide screen the list stays put and its pages open beside it; device integration is a sheet over either
    val open: (String) -> Unit = { route ->
        when {
            route == com.mochyy.mochymusic.ui.screens.devices.DeviceIntegrationRoute -> sheets.showDeviceIntegration(devices)
            pane != null -> navController.openSettingsPage(route)
            else -> navController.navigate(route)
        }
    }
    val selected = pane?.selectedRoute
    val scrollState = rememberScrollState()
    val glassState = remember { GlassState() }

    val (profilePicUri) = rememberPreference(ProfilePicUriKey, "")
    val (savedLayout, saveLayout) = com.mochyy.mochymusic.ui.screens.settings.sora.rememberSettingsLayout()
    var editing by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf<com.mochyy.mochymusic.ui.screens.settings.layout.SettingsLayout?>(null) }
    val pageStyle = (draft ?: savedLayout).style
    BackHandler(enabled = editing) { draft = null; editing = false }

    var query by remember { mutableStateOf(TextFieldValue()) }
    var isSearchFocused by remember { mutableStateOf(false) }

    val isSearching = isSearchFocused || query.text.isNotBlank()

    // the search bar's placement is a page-style choice: the top bar only carries it in Top,
    // Bottom and InPage pin it where the layout asked for it, Hidden removes it entirely
    val searchBarTop = pageStyle.searchBar == SearchBarPlace.Top
    val renderSpec = remember(pageStyle) { com.mochyy.mochymusic.ui.screens.settings.layout.SettingsRenderSpec.from(pageStyle) }
    val compactSearch = renderSpec.compactSearch
    val pageSwitching = com.mochyy.mochymusic.ui.motion.LocalPageTransitionRunning.current
    // the haze behind the top bar is off at the top and comes in over the first 48 dp of scroll
    val hazeRangePx = with(androidx.compose.ui.platform.LocalDensity.current) { 48.dp.toPx() }
    val searchGlass = renderSpec.blurBehindSearch && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S

    BackHandler(enabled = isSearching) {
        query = TextFieldValue()
        isSearchFocused = false
        focusManager.clearFocus()
    }

    val context = LocalContext.current
    val steeredDevice by devices.remote.target.collectAsState()
    val steeredSections = steeredDevice?.let { com.mochyy.mochymusic.ui.screens.devices.rememberSteeredSections(it) } ?: emptyList()
    // picked again each time the list opens, so a tip that was just followed stops showing
    val recommendations = remember(context) { com.mochyy.mochymusic.ui.screens.settings.pickRecommendations(context) }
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

    // the account header mirrors whichever account is live: Muzo's own name and
    // email when signed in there, else the local profile, else a sign-in prompt
    val muzoToken by remember(context) { MuzoSession.tokenFlow(context) }.collectAsState(MuzoSession.token(context))
    var muzoUser by remember { mutableStateOf<com.mochyy.mochymusic.muzo.MuzoAuthService.MuzoUser?>(null) }
    LaunchedEffect(muzoToken, context) {
        muzoUser = if (muzoToken != null) muzoCachedUser(context) else null
    }
    val (accountName) = rememberPreference(com.mochyy.mochymusic.constants.AccountNameKey, "")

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

    // same latch and settle collapse as library and search, crossing the threshold always finishes the morph even after the user stops scrolling mid gesture
    val collapseProgress by rememberScrollCollapseProgress(scrollState)
    var bottomSearchCompact by remember { mutableStateOf(false) }
    LaunchedEffect(scrollState) {
        var last = scrollState.value
        snapshotFlow { scrollState.value }.collect { now ->
            when {
                now <= 0 -> bottomSearchCompact = false
                now - last > 12 -> bottomSearchCompact = true
                last - now > 12 -> bottomSearchCompact = false
            }
            last = now
        }
    }

    // Animated fade for content when search bar is tapped
    val contentAlpha by animateFloatAsState(
        targetValue = if (isSearching) 0f else 1f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "contentAlpha"
    )
    // flips only at the ends of the fade, so the page isn't recomposed on every frame of it
    val showContent by remember { derivedStateOf { contentAlpha > 0.001f } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(com.mochyy.mochymusic.ui.theme.ActivePalette.current.page),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .glassRoot(glassState, isActive = { !pageSwitching && (searchGlass || scrollState.value > 0 || pageStyle.searchBar == SearchBarPlace.Bottom) }),
        ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
        ) {
            Spacer(modifier = Modifier.height(searchTopBarHeight(
                titleBlockHeight = SettingsTitleBlockHeight,
                withField = searchBarTop,
            )))

            // Search results view when user types
            AnimatedVisibility(
                visible = query.text.isNotBlank(),
                enter = fadeIn(tween(160, easing = FastOutSlowInEasing)) +
                    slideInVertically(tween(160, easing = FastOutSlowInEasing)) { 20 },
                exit = fadeOut(tween(120, easing = FastOutSlowInEasing))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (steeredDevice != null) {
                        if (steeredResults.isEmpty()) {
                            Text(
                                text = stringResource(R.string.settings_nothing_matches, query.text),
                                fontFamily = InterFontFamily,
                                fontSize = 15.sp,
                                color = Color.White.copy(alpha = 0.6f),
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 12.dp)
                            )
                        } else {
                            steeredResults.forEach { (section, item) ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(BubbleColor)
                                        .clickable {
                                            SettingsHighlight.pending = item.key
                                            open(com.mochyy.mochymusic.ui.screens.devices.steeredSettingsRoute(section.id))
                                        }
                                        .padding(horizontal = 16.dp, vertical = 14.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(IconBgColor),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                painter = painterResource(section.iconRes),
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(11.dp))
                                        Column {
                                            Text(
                                                text = item.title,
                                                fontFamily = InterFontFamily,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 16.sp,
                                                color = Color.White
                                            )
                                            Text(
                                                text = section.title,
                                                fontFamily = InterFontFamily,
                                                fontSize = 12.sp,
                                                color = Color.White.copy(alpha = 0.55f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else if (results.isEmpty()) {
                        Text(
                            text = stringResource(R.string.settings_nothing_matches, query.text),
                            fontFamily = InterFontFamily,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White.copy(alpha = 0.6f),
                            modifier = Modifier.padding(horizontal = Space.xs, vertical = Space.m)
                        )
                    } else {
                        results.forEach { entry ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(Radius.l))
                                    .background(BubbleColor)
                                    .clickable {
                                        SettingsHighlight.pending = entry.highlightKey
                                        open(entry.route)
                                    }
                                    .padding(horizontal = Space.l, vertical = 14.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(IconBgColor),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.settings),
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(11.dp))
                                    Column {
                                        Text(
                                            text = (entry.titleRes ?: LocalizedRowTitles[entry.title])?.let { stringResource(it) } ?: entry.title,
                                            fontFamily = InterFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = com.mochyy.mochymusic.ui.theme.ActivePalette.current.text
                                        )
                                        Text(
                                            text = (entry.pageRes ?: LocalizedRowPages[entry.page])?.let { stringResource(it) } ?: entry.page,
                                            fontFamily = InterFontFamily,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.55f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Normal Settings Content (fades smoothly to black when search is focused)
            if (showContent) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { alpha = contentAlpha }
                ) {
                    SteeringNote(devices)
                    // while this phone steers a device, settings shows only the categories that device has too, in the phone's own category structure
                    val steered = steeredDevice
                    if (steered != null) {
                        com.mochyy.mochymusic.ui.screens.devices.SteeredSettingsCategories(
                            sections = steeredSections,
                            selected = selected,
                            open = open,
                            onStop = devices.remote::stop,
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                        return@Column
                    }
                    RecommendedCard(recommendations = recommendations, open = open)
                    // the account row the settings page opens with: avatar, the live account's
                    // name and email, opening the liquid-glass profile popup on tap
                    SettingsAccountCard(
                        avatarUrl = muzoUser?.avatar_url ?: muzoUser?.avatar
                            ?: profilePicUri.ifBlank { null },
                        name = muzoUser?.name?.ifBlank { null } ?: muzoUser?.username
                            ?: accountName.ifBlank { null }
                            ?: stringResource(R.string.sora_popup_guest),
                        subtitle = muzoUser?.email?.ifBlank { null }
                            ?: muzoUser?.username?.let { "@$it" }
                            ?: stringResource(R.string.sora_popup_sign_in),
                    )

                    // the page-style's search bar, in the page: the same field the top bar
                    // carries, pinned into the content instead of the header
                    if (pageStyle.searchBar == SearchBarPlace.InPage) {
                        Spacer(modifier = Modifier.height(14.dp))
                        SearchField(
                            value = query,
                            onValueChange = { query = it },
                            onSearch = {},
                            placeholder = stringResource(R.string.settings_search_placeholder),
                            focused = isSearchFocused,
                            onFocusChanged = { isSearchFocused = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .then(
                                    if (pageStyle.glassBehindBottomBar) {
                                        Modifier.lightweightGlass(RoundedCornerShape(28.dp), MuzoColors.Field)
                                    } else {
                                        Modifier.background(MuzoColors.Field, RoundedCornerShape(28.dp))
                                    },
                                )
                                .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(28.dp)),
                            trailing = if (query.text.isNotEmpty()) {
                                {
                                    Icon(
                                        painter = painterResource(R.drawable.close),
                                        contentDescription = stringResource(R.string.settings_clear_search),
                                        tint = Color.White.copy(alpha = 0.7f),
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .clickable { query = TextFieldValue() },
                                    )
                                }
                            } else {
                                null
                            },
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    com.mochyy.mochymusic.ui.screens.settings.sora.SoraSettingsHome(
                        selected = selected,
                        open = open,
                        editing = editing,
                        onEditingChange = { on -> if (on) draft = savedLayout; editing = on },
                        draft = draft,
                        onDraftChange = { draft = it },
                        saved = savedLayout,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(Space.m)
                    ) {
                        // in the order of the design: sound first, then how the app acts and looks, then the rest
                        CategoryBubble(
                            title = stringResource(R.string.settings_audio_lab_category),
                            iconRes = R.drawable.equalizer,
                            selected = selected == "audio_lab",
                            onClick = { open("audio_lab") }
                        )

                        CategoryBubble(
                            title = stringResource(R.string.settings_playback_category),
                            iconRes = R.drawable.play,
                            selected = selected == PlaybackSettingsRoute,
                            onClick = { open(PlaybackSettingsRoute) }
                        )

                        CategoryBubble(
                            title = stringResource(R.string.settings_now_playing),
                            iconRes = R.drawable.lyrics,
                            selected = selected == NowPlayingSettingsRoute,
                            onClick = { open(NowPlayingSettingsRoute) }
                        )

                        CategoryBubble(
                            title = stringResource(R.string.settings_app_behaviour),
                            iconRes = R.drawable.settings,
                            selected = selected == "general_settings",
                            onClick = { open("general_settings") }
                        )

                        CategoryBubble(
                            title = stringResource(R.string.settings_customisation_category),
                            iconRes = R.drawable.palette,
                            selected = selected == "customisation_settings",
                            onClick = { open("customisation_settings") }
                        )

                        CategoryBubble(
                            title = stringResource(R.string.storage),
                            iconRes = R.drawable.storage,
                            selected = selected == "storage_settings",
                            onClick = { open("storage_settings") }
                        )

                        CategoryBubble(
                            title = stringResource(R.string.security_settings),
                            iconRes = R.drawable.security,
                            selected = selected == SecuritySettingsRoute,
                            onClick = { open(SecuritySettingsRoute) }
                        )

                        CategoryBubble(
                            title = stringResource(R.string.integrations),
                            iconRes = R.drawable.integration,
                            selected = selected == IntegrationsRoute,
                            onClick = { open(IntegrationsRoute) }
                        )

                        CategoryBubble(
                            title = stringResource(R.string.devices_title),
                            iconRes = R.drawable.cast_connected,
                            selected = false,
                            onClick = { open(com.mochyy.mochymusic.ui.screens.devices.DeviceIntegrationRoute) }
                        )

                        CategoryBubble(
                            title = stringResource(R.string.settings_modules_category),
                            iconRes = R.drawable.library_add,
                            selected = selected == "modules",
                            onClick = { open("modules") }
                        )

                        // pages the modules that are on bring to settings, right under modules
                        com.mochyy.mochymusic.ui.screens.settings.modules.ModuleSettingsPages(open = open, selected = selected)
                    }
                }
            }

            val bottomInset = com.mochyy.mochymusic.LocalPlayerAwareWindowInsets.current.asPaddingValues()
            val bottomPadding = bottomInset.calculateBottomPadding()
            val bottomSpacerHeight = maxOf(340.dp, bottomPadding + 160.dp)

            // Headroom spacer for smooth scrolling past collapse threshold and bottom bar
            Spacer(modifier = Modifier.height(bottomSpacerHeight))
        }
        }

        com.mochyy.mochymusic.ui.screens.settings.sora.SoraEditorBar(
            visible = editing,
            onDiscard = { draft = null; editing = false },
            onReset = { draft = savedLayout },
            onDone = { draft?.let(saveLayout); draft = null; editing = false },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = com.mochyy.mochymusic.LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding() + 12.dp),
        )

        // the page-style's search bar, at the bottom: the same field, floating over the
        // content above the player's bars, frosted when the layout asked for glass there
        if (pageStyle.searchBar == SearchBarPlace.Bottom && !editing) {
            val compact = compactSearch && bottomSearchCompact && !isSearching
            val barWidth by androidx.compose.animation.core.animateFloatAsState(
                if (compact) 0f else 1f,
                com.mochyy.mochymusic.ui.motion.SoraMotion.move(),
                label = "bottom-search-width",
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = Space.l)
                    .fillMaxWidth()
                    .wrapContentWidth(Alignment.End)
                    .fillMaxWidth(0.14f + 0.86f * barWidth)
                    .heightIn(min = 44.dp)
                    .padding(
                        bottom = com.mochyy.mochymusic.LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding() + 12.dp,
                    ),
            ) {
                if (searchGlass) {
                    SettingsSearchGlass(glassState, Modifier.matchParentSize(), strong = true)
                } else {
                    Box(
                        Modifier
                            .matchParentSize()
                            .shadow(12.dp, RoundedCornerShape(percent = 50), ambientColor = Color.Black, spotColor = Color.Black)
                            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(percent = 50))
                            .background(MuzoColors.Field, RoundedCornerShape(percent = 50)),
                    )
                }
                SearchField(
                    value = query,
                    onValueChange = { query = it },
                    onSearch = {},
                    placeholder = stringResource(R.string.settings_search_placeholder),
                    focused = isSearchFocused,
                    onFocusChanged = { isSearchFocused = it },
                    containerColor = Color.Transparent,
                    modifier = Modifier.fillMaxWidth(),
                    trailing = if (query.text.isNotEmpty()) {
                        {
                            Icon(
                                painter = painterResource(R.drawable.close),
                                contentDescription = stringResource(R.string.settings_clear_search),
                                tint = Color.White.copy(alpha = 0.7f),
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .clickable { query = TextFieldValue() },
                            )
                        }
                    } else {
                        null
                    },
                )
            }
        }

        // Top bar: Mochy mark + "Settings" title slide away on scroll (progressive glass blur
        // behind the gradient, matching Library/Search) while the search field glides up to sit
        // beside the profile avatar.
        SearchGlassTopBar(
            glassState = glassState,
            progressProvider = { collapseProgress },
            hazeProvider = { (scrollState.value / hazeRangePx).coerceIn(0f, 1f) },
            pureBlack = true,
            title = stringResource(R.string.settings),
            titleBlockHeight = SettingsTitleBlockHeight,
            titleContent = {
                com.mochyy.mochymusic.ui.screens.settings.sora.SoraSettingsTitle(pageStyle)
            },
            trailing = {
                // at rest it sits beside the mark like the design, and drops to the search field's middle as the header folds
                if (pageStyle.showAvatar) SearchAvatar(
                    modifier = Modifier.graphicsLayer {
                        val lift = (SettingsTitleBlockHeight / 2 - SettingsMarkSize / 2).toPx()
                        translationY = -(1f - collapseProgress) * lift
                    },
                    imageUrl = profilePicUri.ifBlank { null },
                    shape = with(com.mochyy.mochymusic.ui.screens.settings.sora.ShapeChoiceShapes) { pageStyle.avatarShape.toShape() },
                    onClick = {
                        // back to the profile page these were opened from, not a second copy of it on top
                        if (!navController.popBackStack("settings", inclusive = false)) navController.navigateToTab("settings")
                    },
                )
            },
        ) {
            if (searchBarTop) Box {
                if (searchGlass) SettingsSearchGlass(glassState, Modifier.matchParentSize())
                SearchField(
                    height = com.mochyy.mochymusic.ui.screens.search.SearchFieldHeight +
                        (40.dp - com.mochyy.mochymusic.ui.screens.search.SearchFieldHeight) * (if (compactSearch) collapseProgress else 0f),
                    containerColor = if (searchGlass) Color.Transparent else null,
                    value = query,
                    onValueChange = { query = it },
                    onSearch = {},
                    placeholder = stringResource(R.string.settings_search_placeholder),
                    focused = isSearchFocused,
                    onFocusChanged = { isSearchFocused = it },
                    trailing = if (query.text.isNotEmpty()) {
                        {
                            Icon(
                                painter = painterResource(R.drawable.close),
                                contentDescription = stringResource(R.string.settings_clear_search),
                                tint = Color.White.copy(alpha = 0.7f),
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .clickable { query = TextFieldValue() },
                            )
                        }
                    } else {
                        null
                    },
                )
            }
        }
    }
}

@Composable
private fun SettingsAccountCard(
    avatarUrl: String?,
    name: String,
    subtitle: String,
) {
    var cardRect by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .heightIn(min = 72.dp)
            .clip(RoundedCornerShape(24.dp))
            .lightweightGlass(RoundedCornerShape(24.dp), MuzoColors.Field)
            .clickable { ProfilePopup.open(cardRect) }
            .padding(horizontal = 14.dp, vertical = Space.m),
    ) {
        // local photo paths need the file scheme for coil to load them
        val model = avatarUrl?.trim()?.takeIf { it.isNotBlank() }?.let {
            when {
                it.startsWith("content://") || it.startsWith("file://") || it.startsWith("http://") || it.startsWith("https://") -> it
                else -> "file://$it"
            }
        }
        MuzoAvatar(model, 52.dp, Modifier.onGloballyPositioned { cardRect = it.boundsInWindow() })
        Spacer(modifier = Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = name,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.titleMedium,
                color = com.mochyy.mochymusic.ui.theme.ActivePalette.current.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                fontFamily = InterFontFamily,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.55f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            painter = painterResource(R.drawable.navigate_next),
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.5f),
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
internal fun CategoryBubble(
    title: String,
    iconRes: Int,
    onClick: () -> Unit,
    // lit while its page is open beside the list on a wide screen
    selected: Boolean = false,
) {
    // the badge turns from a circle into a cookie while the row is held
    var held by remember { mutableStateOf(false) }
    val badge = com.mochyy.mochymusic.ui.motion.rememberMorph(com.mochyy.mochymusic.ui.motion.MotionPolygons.Circle, com.mochyy.mochymusic.ui.motion.MotionPolygons.Cookie)
    val badgeShape = com.mochyy.mochymusic.ui.motion.morphProgress(held)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .onHeld { held = it }
            .clip(RoundedCornerShape(22.dp))
            .background(if (selected) SelectedBubbleColor else BubbleColor)
            .clickable(onClick = onClick)
            .padding(horizontal = Space.l),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .morphClip(badge) { badgeShape.value }
                    .background(IconBgColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.titleMedium,
                color = com.mochyy.mochymusic.ui.theme.ActivePalette.current.text,
            )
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
        fontFamily = InterFontFamily,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        color = Color.White.copy(alpha = 0.6f),
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 14.dp),
    )
}

/** the page's own backdrop, blurred behind the settings search pill and tinted like the field */
@Composable
private fun SettingsSearchGlass(state: com.mochyy.mochymusic.ui.component.GlassState, modifier: Modifier, strong: Boolean = false) {
    val pill = RoundedCornerShape(percent = 50)
    val blurs = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S
    val acrylicGrain = com.mochyy.mochymusic.ui.component.liquid.LocalGlass.current.acrylic
    val tint = when {
        !blurs -> 0.8f
        strong -> 0.42f
        else -> 0.6f
    }
    val body = if (strong) modifier.border(1.dp, Color.White.copy(alpha = 0.10f), pill) else modifier
    com.mochyy.mochymusic.ui.component.GlassPillBackground(
        state = state,
        blurRadius = { com.mochyy.mochymusic.ui.component.GlassChromeBlurRadius },
        tint = MuzoColors.Field.copy(alpha = tint),
        shape = pill,
        modifier = body.clip(pill).then(
            if (strong && blurs) Modifier.drawWithContent {
                drawContent()
                if (acrylicGrain) drawRect(brush = com.mochyy.mochymusic.ui.component.liquid.acrylicGrainBrush(), alpha = 0.06f)
            } else Modifier,
        ),
    )
}
