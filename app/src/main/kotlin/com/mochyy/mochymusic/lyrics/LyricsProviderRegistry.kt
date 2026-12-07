// lyrics provider registry: the built-in online providers sora ships, plus lyrics modules and installed .mochypck packs

package com.mochyy.mochymusic.lyrics

import com.mochyy.mochymusic.constants.PreferredLyricsProvider

object LyricsProviderRegistry {
    // sora's built-in providers, compiled into the app
    private val providerMap = mapOf(
        "YouLyPlus"       to YouLyPlusLyricsProvider,
        "Paxsenix"        to PaxSenixLyricsProvider,
        "BetterLyrics"    to BetterLyricsProvider,
        "Unison"          to UnisonLyricsProvider,
        "SimpMusic"       to SimpMusicLyricsProvider,
        "Muzo"            to MuzoLyricsProvider,
        "LrcLib"          to LrcLibLyricsProvider,
        "Kugou"           to KuGouLyricsProvider,
        "NetEase"         to NetEaseLyricsProvider,
        "QQMusic"         to QQMusicLyricsProvider,
        "Deezer"          to DeezerLyricsProvider,
        "LrcRed"          to LrcRedLyricsProvider,
        "YouTubeSubtitle" to YouTubeSubtitleLyricsProvider,
        "YouTubeMusic"    to YouTubeLyricsProvider,
        "YouTubeCaptions" to YouTubeCaptionsLyricsProvider,
    )

    @Volatile
    private var moduleProviders: Map<String, ModuleLyricsProvider> = emptyMap()

    @Volatile
    private var packProviders: LinkedHashMap<String, PackLyricsProvider> = linkedMapOf()

    fun setModuleProviders(providers: List<ModuleLyricsProvider>, packEntries: List<PackLyricsProvider> = emptyList()) {
        moduleProviders = providers.associateBy { it.name }
        val sortedPack = packEntries.sortedBy { it.descriptor.defaultOrder }
        val map = LinkedHashMap<String, PackLyricsProvider>(sortedPack.size)
        for (p in sortedPack) map[p.name] = p
        packProviders = map
    }

    val hasOnlineProviders: Boolean get() = moduleProviders.isNotEmpty() || packProviders.isNotEmpty()

    // every installed module that adds lyrics, on or off, by provider name to the name it shows; an off one keeps its place in the order
    private var knownModules: Map<String, String> = emptyMap()

    fun setKnownModules(modules: Map<String, String>) {
        knownModules = modules
    }

    /** the names the order is kept over: every lyrics source in the app, the switched-off modules and packs included */
    val orderNames: List<String> get() = (moduleProviders.keys + packProviders.keys + knownModules.keys).distinct() + providerMap.keys

    /** the same set, as the callers that only care that providers exist ask for it */
    val providerNames: List<String> get() = orderNames

    /** a module that adds lyrics but is switched off in Modules */
    fun isModuleOff(name: String): Boolean = name in knownModules && name !in moduleProviders

    fun getProviderByName(name: String): LyricsProvider? = providerMap[name] ?: moduleProviders[name] ?: packProviders[name]

    fun isLastResort(name: String): Boolean = packProviders[name]?.descriptor?.isLastResort == true

    /** the switch a source reads to say whether it's in the chain; null for a module's own sources */
    fun enableKey(name: String): androidx.datastore.preferences.core.Preferences.Key<Boolean>? = when (name) {
        "Kugou"           -> com.mochyy.mochymusic.constants.EnableKugouKey
        "LrcLib"          -> com.mochyy.mochymusic.constants.EnableLrcLibKey
        "BetterLyrics"    -> com.mochyy.mochymusic.constants.EnableBetterLyricsKey
        "SimpMusic"       -> com.mochyy.mochymusic.constants.EnableSimpMusicKey
        "YouLyPlus"       -> com.mochyy.mochymusic.constants.EnableYouLyPlusKey
        "Paxsenix"        -> com.mochyy.mochymusic.constants.EnablePaxsenixKey
        "NetEase"         -> com.mochyy.mochymusic.constants.EnableNetEaseKey
        "QQMusic"         -> com.mochyy.mochymusic.constants.EnableQQMusicKey
        "Deezer"          -> com.mochyy.mochymusic.constants.EnableDeezerKey
        "LrcRed"          -> com.mochyy.mochymusic.constants.EnableLrcRedKey
        "Unison"          -> com.mochyy.mochymusic.constants.EnableUnisonKey
        "Muzo"            -> com.mochyy.mochymusic.constants.EnableMuzoLyricsKey
        "YouTubeMusic"    -> com.mochyy.mochymusic.constants.EnableYouTubeMusicLyricsKey
        "YouTubeSubtitle" -> com.mochyy.mochymusic.constants.EnableYouTubeSubtitleLyricsKey
        "YouTubeCaptions" -> com.mochyy.mochymusic.constants.EnableYouTubeCaptionsKey
        else              -> null
    }

    fun deserializeProviderOrder(orderString: String): List<String> {
        val all = providerNames
        if (all.isEmpty()) return emptyList()
        if (orderString.isBlank()) return getDefaultProviderOrder()
        val saved = orderString.split(",").map { it.trim() }.filter { it in orderNames }.distinct()
        // a lyrics module someone just turned on goes first, they added it to be asked
        val newModules = (moduleProviders.keys + knownModules.keys).distinct().filter { it !in saved }
        return newModules + saved + getDefaultProviderOrder().filter { it !in saved && it !in newModules }
    }

    fun effectiveProviderOrder(orderString: String, preferred: PreferredLyricsProvider): List<String> {
        val all = providerNames
        if (all.isEmpty()) return emptyList()
        if (orderString.isNotBlank()) return deserializeProviderOrder(orderString)
        val preferredName = getProviderNameForEnum(preferred)
        val defaultOrder = getDefaultProviderOrder()
        return if (preferredName in defaultOrder) {
            listOf(preferredName) + defaultOrder.filter { it != preferredName }
        } else {
            defaultOrder
        }
    }

    fun serializeProviderOrder(providers: List<String>): String =
        providers.filter { it in orderNames }.joinToString(",")

    // NetEase, QQ Music and KuGou near the end: they are Chinese services, and LyricsHelper only
    // believes them first-hand for Chinese songs. NetEase leads them because it often has word
    // timing. YouTube's auto captions last of all - they are speech recognition.
    fun getDefaultProviderOrder(): List<String> = (moduleProviders.keys + packProviders.keys + knownModules.keys).distinct() + listOf(
        "BetterLyrics",
        "Unison",
        "YouLyPlus",
        "Paxsenix",
        "LrcRed",
        "SimpMusic",
        "Muzo",
        "LrcLib",
        "Deezer",
        "YouTubeSubtitle",
        "YouTubeMusic",
        "NetEase",
        "QQMusic",
        "Kugou",
        "YouTubeCaptions",
    )

    fun getProviderNameForEnum(enum: PreferredLyricsProvider): String = when (enum) {
        PreferredLyricsProvider.LRCLIB -> "LrcLib"
        PreferredLyricsProvider.KUGOU -> "Kugou"
        PreferredLyricsProvider.BETTER_LYRICS -> "BetterLyrics"
        PreferredLyricsProvider.SIMPMUSIC -> "SimpMusic"
        PreferredLyricsProvider.YOULYPLUS -> "YouLyPlus"
    }

    fun getDisplayName(name: String): String = when (name) {
        "YouLyPlus"       -> "YouLyPlus"
        "Paxsenix"        -> "PaxSenix"
        "BetterLyrics"    -> "Apple Music"
        "Unison"          -> "Unison"
        "SimpMusic"       -> "SimpMusic"
        "Muzo"            -> "Muzo Data"
        "LrcLib"          -> "LrcLib"
        "Kugou"           -> "KuGou"
        "NetEase"         -> "NetEase"
        "QQMusic"         -> "QQ Music"
        "Deezer"          -> "Deezer"
        "LrcRed"          -> "lrc.red"
        "YouTubeSubtitle" -> "YouTube Subtitle"
        "YouTubeMusic"    -> "YouTube Music"
        "YouTubeCaptions" -> "YouTube Auto Captions"
        else              -> packProviders[name]?.displayName
            ?: moduleProviders[name]?.displayName
            ?: knownModules[name]
            ?: name
    }

    fun getProject(name: String): LyricsProject? {
        val desc = packProviders[name]?.descriptor ?: return null
        val projectName = desc.projectName ?: return null
        val projectUrl = desc.projectUrl ?: return null
        return LyricsProject(projectName, projectUrl)
    }

    fun getWebsite(name: String): String? = packProviders[name]?.descriptor?.websiteUrl
}

data class LyricsProject(val name: String, val repoUrl: String)
