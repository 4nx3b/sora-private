package com.mochyy.mochymusic.ui.motion

object MornyeMotion {
    const val EnterShift = 1f / 3f
    const val CoveredShift = 0.25f
    const val CardScale = 0.88f
    const val CoveredScale = 0.94f
    const val Scrim = 0.32f
    const val SolidAt = 0.75f
    const val SpatialStiffness = 380f
    const val SpatialDamping = 0.8f
    const val EffectsStiffness = 3800f
    const val EffectsDamping = 1f
    const val LeaveMs = 300

    fun shift(width: Int, fraction: Float): Int = (width * fraction).toInt()
}

val SettingsRoutes: Set<String> = setOf(
    "settings", "mochy_settings", "integrations", "integrations_settings", "sources_settings",
    "playback_settings", "general_settings", "customisation_settings", "gesture_settings", "storage_settings",
    "now_playing_settings", "internet_settings", "proxy_settings", "cipher_settings", "crossmix_settings",
    "experimental_settings", "listen_together_settings", "aod_settings",
    "font_settings", "navigation_bar_settings", "app_behaviour_settings",
    "audio_lab", "audio_fx", "audio_quality", "audio_stage", "audio_pass", "equalizer",
    "playback_diagnostics", "stats", "import_sync", "import_providers", "import_progress", "import_tunemymusic",
    "youtube_sync", "youtube_login", "modules", "module_browser", "module_store", "module", "module_page", "developer_playground",
)

fun isSettingsRoute(route: String?): Boolean =
    route != null && route.substringBefore('/').substringBefore('?') in SettingsRoutes
