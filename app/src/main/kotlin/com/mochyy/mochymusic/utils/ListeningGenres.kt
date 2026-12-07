// genre family mapping stays local; artist genre lookups delegate only to installed metadata packs

package com.mochyy.mochymusic.utils

import com.mochyy.mochymusic.backend.ExtendedMetadataBackend
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

object ListeningGenres {
    // the Last.fm tags helper rides the app's shared pool instead of its own threads and sockets
    private val client by lazy {
        OkHttpClient.Builder()
            .dispatcher(AppProxy.dispatcher)
            .connectionPool(AppProxy.connectionPool)
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .build()
    }

    private val artistGenres = ConcurrentHashMap<String, String>()

    /** asks installed metadata packs for an artist's primary genre; returns null with zero network traffic when none is installed */
    suspend fun artistGenre(artistName: String): String? {
        val name = artistName.trim()
        val key = name.lowercase(Locale.ROOT)
        if (key.isEmpty()) return null
        artistGenres[key]?.let { return it.ifEmpty { null } }
        val genre = ExtendedMetadataBackend.artistGenre(name)
        if (!genre.isNullOrBlank()) artistGenres[key] = genre
        return genre
    }

    /** blocking bridge for callers on io dispatchers */
    fun itunesGenre(artistName: String): String? = runBlocking { artistGenre(artistName) }

    fun <T> match(genre: String, catalogGenres: List<T>, title: (T) -> String): T? {
        val family = familyOf(genre) ?: return null
        return catalogGenres.firstOrNull { family.matchesExactly(title(it)) }
            ?: catalogGenres.firstOrNull { family.matches(title(it)) }
    }

    fun genreScore(titles: List<String>): Int = titles.count(::isGenre)

    fun isGenre(title: String): Boolean = GenreFamily.entries.any { it.matches(title) }

    private fun familyOf(genre: String): GenreFamily? {
        val lower = genre.lowercase(Locale.ROOT)
        return GenreFamily.entries.firstOrNull { family -> family.source.any { lower.contains(it) } }
    }

    // ── work out genres, from the Integrations page ──────────────────────────────────────────
    //
    // Last.fm's own tags for an artist, asked with the artist's name alone. The tags are a
    // folksonomy — anyone may write anything — so they pass through a fixed vocabulary first:
    // a tag that slips through becomes a row on someone's stats, and there is no signal
    // anywhere that it was wrong. Adding to the list is cheap; letting it grow itself is not.

    /** the artist's tags, the first two that read as genres; blocking, null when nothing answered */
    fun lastFmGenre(artistName: String): String? {
        val name = artistName.trim()
        if (name.isEmpty() || com.mochyy.mochymusic.BuildConfig.LASTFM_API_KEY.isBlank()) return null
        val tags = runCatching {
            val encoded = URLEncoder.encode(name, Charsets.UTF_8.name())
            val request = Request.Builder()
                .url(
                    "https://ws.audioscrobbler.com/2.0/?method=artist.gettoptags" +
                        "&artist=$encoded" +
                        "&api_key=${com.mochyy.mochymusic.BuildConfig.LASTFM_API_KEY}" +
                        "&autocorrect=1&format=json",
                )
                .header("User-Agent", "mochy/${com.mochyy.mochymusic.BuildConfig.VERSION_NAME}")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use emptyList()
                val body = response.body?.string() ?: return@use emptyList()
                val top = JSONObject(body).optJSONObject("toptags") ?: return@use emptyList()
                val array = top.optJSONArray("tag") ?: return@use emptyList()
                (0 until array.length()).mapNotNull { array.optJSONObject(it)?.optString("name") }
            }
        }.getOrDefault(emptyList())
        val genres = tags.asSequence().mapNotNull(::canonicalGenre).distinct().take(2).toList()
        return genres.firstOrNull()
    }

    /** a tag as a genre this app names, or null when it is not one */
    private fun canonicalGenre(tag: String): String? {
        val cleaned = tag.trim().lowercase(Locale.ROOT)
            .replace('-', ' ')
            .replace("&", "and")
            .replace(Regex("[^a-z0-9 ]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (cleaned.isEmpty()) return null
        return GenreVocabulary[cleaned] ?: GenreVocabulary[GenreAliases[cleaned] ?: return null]
    }

    /** how the genres are spelt on screen */
    private val GenreSpellings = mapOf(
        "randb" to "R&B",
        "edm" to "EDM",
        "lo fi" to "Lo-Fi",
        "hip hop" to "Hip-Hop",
        "k pop" to "K-Pop",
        "j pop" to "J-Pop",
        "j rock" to "J-Rock",
        "c pop" to "C-Pop",
        "drum and bass" to "Drum & Bass",
        "singer songwriter" to "Singer-Songwriter",
    )

    /** the genres this app names; anything a Last.fm tag may mean, and nothing else */
    private val GenreVocabulary: Map<String, String> = listOf(
        "pop", "rock", "hip hop", "rap", "randb", "soul", "funk", "jazz", "blues",
        "country", "folk", "indie", "indie pop", "indie rock", "alternative",
        "alternative rock", "metal", "heavy metal", "punk", "punk rock", "hardcore",
        "electronic", "house", "deep house", "techno", "trance", "dubstep",
        "drum and bass", "edm", "ambient", "lo fi", "synthpop", "disco",
        "classical", "opera", "soundtrack", "instrumental", "acoustic",
        "reggae", "reggaeton", "dancehall", "ska", "latin", "salsa", "bossa nova",
        "afrobeats", "afrobeat", "k pop", "j pop", "j rock", "c pop",
        "bollywood", "punjabi", "desi", "bhangra", "hindi", "sufi", "ghazal",
        "singer songwriter", "emo", "grunge", "shoegaze", "psychedelic",
        "progressive rock", "hard rock", "garage rock", "post punk", "new wave",
        "gospel", "christian", "world", "experimental", "trap", "drill", "grime",
        "phonk", "hyperpop", "chillout", "downtempo", "jungle", "garage",
        "bluegrass", "americana", "swing", "big band", "motown", "britpop",
        "dream pop", "art pop", "noise", "industrial", "gothic", "doom metal",
        "black metal", "death metal", "thrash metal", "metalcore", "post rock",
        "math rock", "jam band", "surf rock", "rockabilly", "boom bap",
        "cloud rap", "conscious hip hop", "west coast rap", "east coast rap",
    ).associateWith { normalised ->
        GenreSpellings[normalised] ?: normalised.split(" ").joinToString(" ") { word ->
            word.replaceFirstChar { it.uppercase(Locale.ROOT) }
        }
    }

    /** tags that are a genre in the vocabulary under another name */
    private val GenreAliases = mapOf(
        "rnb" to "randb",
        "r and b" to "randb",
        "rhythm and blues" to "randb",
        "contemporary randb" to "randb",
        "hiphop" to "hip hop",
        "hip hop rap" to "hip hop",
        "lofi" to "lo fi",
        "lo fi hip hop" to "lo fi",
        "chillhop" to "lo fi",
        "kpop" to "k pop",
        "jpop" to "j pop",
        "jrock" to "j rock",
        "cpop" to "c pop",
        "korean" to "k pop",
        "dnb" to "drum and bass",
        "drum n bass" to "drum and bass",
        "drumandbass" to "drum and bass",
        "electronica" to "electronic",
        "electro" to "electronic",
        "dance" to "electronic",
        "electropop" to "synthpop",
        "synth pop" to "synthpop",
        "indierock" to "indie rock",
        "indiepop" to "indie pop",
        "alt rock" to "alternative rock",
        "altrock" to "alternative rock",
        "singersongwriter" to "singer songwriter",
        "female vocalists" to "pop",
        "hindi pop" to "bollywood",
        "indian" to "desi",
        "filmi" to "bollywood",
        "afro beats" to "afrobeats",
        "afropop" to "afrobeats",
        "amapiano" to "afrobeats",
        "regueton" to "reggaeton",
        "latin pop" to "latin",
        "trip hop" to "downtempo",
        "nu metal" to "metal",
        "classic rock" to "rock",
        "soft rock" to "rock",
        "pop rock" to "rock",
        "pop punk" to "punk",
        "hardcore punk" to "hardcore",
        "orchestral" to "classical",
        "film score" to "soundtrack",
        "score" to "soundtrack",
        "ost" to "soundtrack",
        "chill" to "chillout",
        "chillwave" to "chillout",
        "worship" to "christian",
        "rap rock" to "rap",
        "gangsta rap" to "rap",
        "underground hip hop" to "hip hop",
    )
}

private enum class GenreFamily(val source: List<String>, val catalog: List<String>) {
    KPop(listOf("k-pop"), listOf("k-pop", "kpop")),
    JPop(listOf("j-pop", "anime"), listOf("j-pop", "jpop")),
    Mandopop(listOf("mandopop", "cantopop", "c-pop", "chinese"), listOf("mandopop", "cantopop")),
    HipHop(listOf("hip-hop", "hip hop", "rap"), listOf("hip-hop", "hip hop", "hiphop", "rap")),
    RnB(listOf("r&b", "soul", "funk"), listOf("r&b", "soul")),
    Electronic(
        listOf("electronic", "dance", "house", "techno", "trance", "edm", "dubstep"),
        listOf("dance", "electr", "elektr", "dansa", "électr", "eletr"),
    ),
    Metal(listOf("metal"), listOf("metal")),
    Latin(listOf("latin", "reggaeton", "salsa", "bachata"), listOf("latin")),
    Alternative(listOf("alternative", "indie"), listOf("indie", "altern")),
    Rock(listOf("rock", "punk", "grunge"), listOf("rock")),
    Jazz(listOf("jazz"), listOf("jazz")),
    Classical(listOf("classical", "opera"), listOf("classical", "klasik", "clásic", "classiq", "klassik", "clássic", "classic")),
    Country(listOf("country", "americana"), listOf("country")),
    Reggae(listOf("reggae", "dancehall", "caribbean"), listOf("reggae")),
    Blues(listOf("blues"), listOf("blues")),
    Folk(listOf("folk", "singer/songwriter", "acoustic"), listOf("folk", "akustik", "acoustic", "acústic")),
    Christian(listOf("christian", "gospel"), listOf("christian", "gospel", "kristen", "rohani", "cristian", "chrétien")),
    Soundtrack(listOf("soundtrack"), listOf("soundtrack", "musical")),
    African(listOf("afro", "african", "amapiano"), listOf("afric", "afrika", "afro")),
    Arabic(listOf("arabic"), listOf("arab")),
    Indian(listOf("bollywood", "indian", "hindi", "punjabi", "tamil"), listOf("india")),
    Brazilian(listOf("brazil", "mpb", "sertanejo", "samba", "bossa"), listOf("brazil", "brasil")),
    Dangdut(listOf("dangdut"), listOf("dangdut")),
    Pop(listOf("pop"), listOf("pop"));

    fun matches(title: String): Boolean {
        val t = title.lowercase(Locale.ROOT)
        return catalog.any { t.contains(it) }
    }

    fun matchesExactly(title: String): Boolean {
        val t = title.trim().lowercase(Locale.ROOT)
        return catalog.any { t == it }
    }
}
