// MuzoEditProfileScreen.kt
// Threads-style Edit profile: one outlined card of rows. Every edit is saved to the Muzo server (PUT /api/user/profile,
// MuzoSocialService.updateProfile) so other people see it: applied here first, reverted when the server refuses, then
// confirmed by re-reading the profile. The device keeps a copy (constants/PreferenceKeys.kt MuzoLocal* keys) that is shown
// only on your own profile when the server has no value. The username comes from the Muzo account and stays read-only.

package com.mochyy.mochymusic.ui.screens.muzo

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.muzo.MuzoAuthService
import com.mochyy.mochymusic.muzo.MuzoProfile
import com.mochyy.mochymusic.muzo.MuzoSocialService
import com.mochyy.mochymusic.muzo.muzoCachedUser
import com.mochyy.mochymusic.muzo.muzoServerKept
import com.mochyy.mochymusic.muzo.muzoShouldPushLocal
import com.mochyy.mochymusic.ui.component.TopToaster
import com.mochyy.mochymusic.utils.rememberPreference
import com.mochyy.mochymusic.constants.MuzoLocalBioKey
import com.mochyy.mochymusic.constants.MuzoLocalInterestsKey
import com.mochyy.mochymusic.constants.MuzoLocalLinksKey
import com.mochyy.mochymusic.constants.MuzoLocalFeaturedKey
import com.mochyy.mochymusic.constants.MuzoLocalBadgeKey
import com.mochyy.mochymusic.constants.MuzoLocalPrivateKey
import com.mochyy.mochymusic.constants.MuzoProfileMigratedKey
import kotlinx.coroutines.launch

const val MuzoEditProfileRoute = "muzo_edit_profile"

@Composable
fun MuzoEditProfileScreen(navController: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var profile by remember { mutableStateOf<MuzoProfile?>(null) }
    var me by remember { mutableStateOf<String?>(null) }
    var bio by rememberPreference(MuzoLocalBioKey, "")
    var interests by rememberPreference(MuzoLocalInterestsKey, "")
    var links by rememberPreference(MuzoLocalLinksKey, "")
    var featured by rememberPreference(MuzoLocalFeaturedKey, "")
    var badge by rememberPreference(MuzoLocalBadgeKey, false)
    var isPrivate by rememberPreference(MuzoLocalPrivateKey, false)
    var migrated by rememberPreference(MuzoProfileMigratedKey, false)
    val deviceOnly = stringResource(R.string.muzo_edit_saved_device_only)
    // which text row is open for editing, and its draft (written once on Save)
    var editing by remember { mutableStateOf<String?>(null) }
    var draft by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        val user = muzoCachedUser(context)?.username ?: return@LaunchedEffect
        me = user
        val l = MuzoSocialService.profile(context, user).orSignIn(navController)
        if (l !is MuzoLoad.Ready) return@LaunchedEffect
        val p = l.value
        profile = p
        // this device's values before the sync (rememberPreference has already warmed the cache)
        val localBio = bio
        val localInterests = interests
        val localLinks = links
        val localFeatured = featured
        val localBadge = badge
        val localPrivate = isPrivate

        // the server wins wherever it has a value
        p.bio?.takeIf { it.isNotBlank() }?.let { bio = it }
        p.interests?.takeIf { it.isNotBlank() }?.let { interests = it }
        p.links?.takeIf { it.isNotBlank() }?.let { links = it }
        p.featured?.takeIf { it.isNotBlank() }?.let { featured = it }
        p.badge?.let { badge = it }
        p.isPrivate?.let { isPrivate = it }

        // one-time migration: push what only this device has, never over a server value
        if (!migrated) {
            val pushBio = localBio.takeIf { muzoShouldPushLocal(p.bio, it, false) }
            val pushInterests = localInterests.takeIf { muzoShouldPushLocal(p.interests, it, false) }
            val pushLinks = localLinks.takeIf { muzoShouldPushLocal(p.links, it, false) }
            val pushFeatured = localFeatured.takeIf { muzoShouldPushLocal(p.featured, it, false) }
            val pushBadge = true.takeIf { p.badge == null && localBadge }
            val pushPrivate = true.takeIf { p.isPrivate == null && localPrivate }
            if (listOf(pushBio, pushInterests, pushLinks, pushFeatured, pushBadge, pushPrivate).all { it == null }) {
                migrated = true
            } else {
                val r = MuzoSocialService.updateProfile(
                    context,
                    bio = pushBio,
                    interests = pushInterests,
                    links = pushLinks,
                    featured = pushFeatured,
                    badge = pushBadge,
                    isPrivate = pushPrivate,
                )
                if (r is MuzoAuthService.Answer.Ok) {
                    migrated = true
                    val fresh = MuzoSocialService.profile(context, user)
                    if (fresh is MuzoAuthService.Answer.Ok) profile = fresh.value
                }
            }
        }
    }

    /**
     * Applies one field's change here first, then saves it to the server: reverted with the server's error when that
     * fails; re-read when it succeeds, saying so when the server didn't keep the value (then only this device has it).
     */
    fun save(
        apply: () -> Unit,
        revert: () -> Unit,
        kept: (MuzoProfile) -> Boolean,
        call: suspend () -> MuzoAuthService.Answer<Unit>,
    ) {
        apply()
        scope.launch {
            when (val l = call().orSignIn(navController)) {
                is MuzoLoad.Failed -> {
                    revert()
                    TopToaster.error(l.error)
                }
                is MuzoLoad.Ready -> {
                    val user = me ?: return@launch
                    val fresh = MuzoSocialService.profile(context, user)
                    if (fresh is MuzoAuthService.Answer.Ok) {
                        profile = fresh.value
                        if (!kept(fresh.value)) TopToaster.show(deviceOnly, iconRes = R.drawable.person)
                    }
                }
                MuzoLoad.Loading -> Unit
            }
        }
    }

    fun saveText(old: String, v: String, set: (String) -> Unit, returned: (MuzoProfile) -> String?, call: suspend () -> MuzoAuthService.Answer<Unit>) {
        if (v == old) return
        save({ set(v) }, { set(old) }, { muzoServerKept(v, returned(it)) }, call)
    }

    // a false switch the server doesn't store (null) reads the same to everyone, so only a dropped true is device-only
    fun keptFlag(v: Boolean, returned: Boolean?) = returned == v || (!v && returned == null)

    MuzoPage {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars).padding(horizontal = MuzoGutter, vertical = 8.dp),
        ) {
            MuzoRoundIconButton(
                R.drawable.arrow_back_ios,
                stringResource(R.string.back_content_desc),
                { navController.navigateUp() },
                Modifier.align(Alignment.CenterStart),
            )
            Text(stringResource(R.string.muzo_edit_profile), style = MuzoThreads.Button)
        }
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = MuzoGutter, vertical = 12.dp)) {
            val shape = RoundedCornerShape(MuzoThreads.CardRadius)
            Column(Modifier.fillMaxWidth().border(1.dp, MuzoThreads.ControlOutline, shape).padding(horizontal = 16.dp)) {
                @Composable
                fun TextRow(key: String, label: String, value: String, placeholder: String, onSave: (String) -> Unit) {
                    if (editing == key) {
                        Column(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                            OutlinedTextField(
                                value = draft,
                                onValueChange = { draft = it },
                                label = { Text(label) },
                                shape = RoundedCornerShape(MuzoThreads.ButtonRadius),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                                ThreadsButton(stringResource(R.string.muzo_edit_cancel), filled = false, onClick = { editing = null }, modifier = Modifier.weight(1f))
                                ThreadsButton(stringResource(R.string.muzo_edit_save), filled = true, onClick = {
                                    onSave(draft.trim())
                                    editing = null
                                }, modifier = Modifier.weight(1f))
                            }
                        }
                    } else {
                        Column(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button) {
                                draft = value
                                editing = key
                            }.padding(vertical = 12.dp),
                        ) {
                            Text(label, style = MuzoThreads.Label)
                            Text(value.ifBlank { placeholder }, style = MuzoThreads.Handle)
                        }
                    }
                }

                @Composable
                fun Divider() = HorizontalDivider(thickness = 1.dp, color = MuzoThreads.Outline)

                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Box(Modifier.weight(1f)) {
                        val name = profile?.name.orEmpty()
                        TextRow("name", stringResource(R.string.muzo_edit_name), name, "") { v ->
                            // a blank name is rejected: the old one stays
                            if (v.isNotBlank() && v != name) {
                                save(
                                    apply = { profile = profile?.copy(name = v) },
                                    revert = { profile = profile?.copy(name = name) },
                                    kept = { it.name.trim() == v.trim() },
                                ) { MuzoSocialService.updateProfile(context, name = v) }
                            }
                        }
                    }
                    if (editing != "name") MuzoAvatar(profile?.avatarUrl, 48.dp)
                }
                Divider()
                Column(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                    Text(stringResource(R.string.muzo_edit_username), style = MuzoThreads.Label)
                    Text(profile?.username.orEmpty(), style = MuzoThreads.Handle)
                }
                Divider()
                TextRow("bio", stringResource(R.string.muzo_edit_bio), bio, stringResource(R.string.muzo_edit_bio_add)) { v ->
                    saveText(bio, v, { bio = it }, { it.bio }) { MuzoSocialService.updateProfile(context, bio = v) }
                }
                Divider()
                TextRow("interests", stringResource(R.string.muzo_edit_interests), interests, stringResource(R.string.muzo_edit_interests_add)) { v ->
                    saveText(interests, v, { interests = it }, { it.interests }) { MuzoSocialService.updateProfile(context, interests = v) }
                }
                Divider()
                TextRow("links", stringResource(R.string.muzo_edit_links), links, stringResource(R.string.muzo_edit_links_add)) { v ->
                    saveText(links, v, { links = it }, { it.links }) { MuzoSocialService.updateProfile(context, links = v) }
                }
                Divider()
                TextRow("featured", stringResource(R.string.muzo_edit_featured), featured, stringResource(R.string.muzo_edit_featured_add)) { v ->
                    saveText(featured, v, { featured = it }, { it.featured }) { MuzoSocialService.updateProfile(context, featured = v) }
                }
                Divider()
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                    Text(stringResource(R.string.muzo_edit_badge), style = MuzoThreads.Label, modifier = Modifier.weight(1f))
                    Switch(checked = badge, onCheckedChange = { v ->
                        val old = badge
                        save({ badge = v }, { badge = old }, { keptFlag(v, it.badge) }) { MuzoSocialService.updateProfile(context, badge = v) }
                    })
                }
                Divider()
                Column(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button) {
                        val old = isPrivate
                        val v = !old
                        save({ isPrivate = v }, { isPrivate = old }, { keptFlag(v, it.isPrivate) }) { MuzoSocialService.updateProfile(context, isPrivate = v) }
                    }.padding(vertical = 12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.muzo_edit_privacy), style = MuzoThreads.Label, modifier = Modifier.weight(1f))
                        Text(stringResource(if (isPrivate) R.string.muzo_edit_private else R.string.muzo_edit_public), style = MuzoThreads.Handle)
                    }
                    Spacer(Modifier.padding(top = 4.dp))
                    Text(stringResource(R.string.muzo_edit_privacy_note), style = MuzoThreads.Handle)
                }
            }
            Text(
                stringResource(R.string.muzo_edit_server_note),
                style = MuzoThreads.Handle,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }
}
