// MuzoProfileCard.kt
// Muzo's PUT /api/user/profile stores only username, name, email, avatar and password (see the backend docs), so the
// Threads-style fields (bio, interests, links, featured) are published in one public, empty playlist of the account named
// "Sora profile", its description holding versioned JSON. Everyone reads it from GET /api/users/:u/profile playlists; the
// app hides that playlist from playlist lists. Pure: kotlinx.serialization only, no Android.

package com.mochyy.mochymusic.muzo

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put

const val MuzoProfileCardName = "Sora profile"
const val MuzoProfileCardVersion = 1
const val MuzoProfileCardFieldMax = 300
const val MuzoProfileCardLinksMax = 4

data class MuzoProfileCard(
    val bio: String = "",
    val interests: String = "",
    val links: String = "",
    val featured: String = "",
) {
    val isBlank: Boolean get() = bio.isBlank() && interests.isBlank() && links.isBlank() && featured.isBlank()
}

private val cardJson = Json { ignoreUnknownKeys = true; isLenient = true }

/** trimmed, each field at most 300 characters, links at most 4 entries (split on spaces or commas, joined by a space) */
fun MuzoProfileCard.capped(): MuzoProfileCard = MuzoProfileCard(
    bio = bio.trim().take(MuzoProfileCardFieldMax),
    interests = interests.trim().take(MuzoProfileCardFieldMax),
    links = links.split(Regex("[\\s,]+")).filter { it.isNotBlank() }.take(MuzoProfileCardLinksMax).joinToString(" ").take(MuzoProfileCardFieldMax),
    featured = featured.trim().take(MuzoProfileCardFieldMax),
)

/** {"sora_profile":1, "bio":..} with the capped values; blank fields are left out */
fun encodeProfileCard(card: MuzoProfileCard): String {
    val c = card.capped()
    return buildJsonObject {
        put("sora_profile", MuzoProfileCardVersion)
        if (c.bio.isNotBlank()) put("bio", c.bio)
        if (c.interests.isNotBlank()) put("interests", c.interests)
        if (c.links.isNotBlank()) put("links", c.links)
        if (c.featured.isNotBlank()) put("featured", c.featured)
    }.toString()
}

private fun parseObject(text: String?): JsonObject? =
    text?.let { runCatching { cardJson.parseToJsonElement(it) }.getOrNull() as? JsonObject }

private fun JsonObject.text(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull

/** the card a playlist description carries, or null when it isn't a version-1 Sora profile card */
fun decodeProfileCard(description: String?): MuzoProfileCard? {
    val o = parseObject(description) ?: return null
    if (o.text("sora_profile")?.toDoubleOrNull()?.toInt() != MuzoProfileCardVersion) return null
    fun field(key: String) = (o[key] as? JsonPrimitive)?.takeIf { it.isString }?.content.orEmpty()
    return MuzoProfileCard(field("bio"), field("interests"), field("links"), field("featured")).capped()
}

/** the carrier playlist: named "Sora profile" and with a card (or no description at all, as some list routes omit it) */
fun isProfileCard(name: String, description: String?): Boolean =
    name.trim() == MuzoProfileCardName && (description.isNullOrBlank() || decodeProfileCard(description) != null)

private fun playlistObjects(body: String): List<JsonObject> {
    val root: JsonElement = runCatching { cardJson.parseToJsonElement(body) }.getOrNull() ?: return emptyList()
    val arr = root as? JsonArray ?: (root as? JsonObject)?.get("playlists") as? JsonArray ?: return emptyList()
    return arr.filterIsInstance<JsonObject>()
}

/** ids of your own card playlists in a GET /api/playlists answer (saved playlists of others are skipped) */
fun muzoOwnProfileCardIds(body: String): List<String> = playlistObjects(body)
    .filter { o -> o.text("is_owner") != "false" && isProfileCard(o.text("name").orEmpty(), o.text("description")) }
    .mapNotNull { it.text("id")?.takeIf(String::isNotBlank) }

/** the new playlist's id from a POST /api/playlists answer ({"playlist":{"id":..}}) */
fun muzoCreatedPlaylistId(body: String): String? {
    val root = parseObject(body) ?: return null
    val p = root["playlist"] as? JsonObject ?: root
    return p.text("id")?.takeIf(String::isNotBlank)
}
