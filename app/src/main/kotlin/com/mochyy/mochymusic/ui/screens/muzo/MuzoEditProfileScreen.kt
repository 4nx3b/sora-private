// MuzoEditProfileScreen.kt
// Threads-style Edit profile: one outlined card of rows. Every edit is saved to the Muzo server (PUT /api/user/profile,
// MuzoSocialService.updateProfile) so other people see it: applied here first, reverted when the server refuses, then
// confirmed by re-reading the profile. The device keeps a copy (constants/PreferenceKeys.kt MuzoLocal* keys) that is shown
// only on your own profile when the server has no value. The username comes from the Muzo account and stays read-only.

package com.mochyy.mochymusic.ui.screens.muzo

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.muzo.MuzoAuthService
import com.mochyy.mochymusic.muzo.MuzoProfile
import com.mochyy.mochymusic.muzo.MuzoProfileCard
import com.mochyy.mochymusic.muzo.MuzoSocialParse
import com.mochyy.mochymusic.muzo.MuzoSocialService
import com.mochyy.mochymusic.muzo.capped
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

/** set on the previous back stack entry after a save, so the profile page re-reads the server */
const val MuzoProfileChangedKey = "muzo_profile_changed"

private data class EditDraft(
    val name: String = "",
    val avatarUrl: String = "",
    val bio: String = "",
    val interests: String = "",
    val links: String = "",
    val featured: String = "",
    val showStats: Boolean = true,
    val shareActivity: Boolean = true,
) {
    val card: MuzoProfileCard get() = MuzoProfileCard(bio, interests, links, featured).capped()
}

private fun MuzoProfile.toDraft(privacy: MuzoPrivacy?) = EditDraft(
    name = name,
    avatarUrl = avatarUrl.orEmpty(),
    bio = bio.orEmpty(),
    interests = interests.orEmpty(),
    links = links.orEmpty(),
    featured = featured.orEmpty(),
    showStats = showListeningStats ?: privacy?.showListeningStats ?: true,
    shareActivity = shareListeningActivity ?: privacy?.shareListeningActivity ?: true,
)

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
        editing = null
        saving = true
        scope.launch {
            try {
                fun <T> ok(r: MuzoAuthService.Answer<T>): Boolean = when (val l = r.orSignIn(navController)) {
                    is MuzoLoad.Failed -> { TopToaster.error(l.error); false }
                    else -> true
                }
                if (d.name != b.name || d.avatarUrl != b.avatarUrl) {
                    val sent = MuzoSocialService.updateProfile(
                        context,
                        name = d.name.takeIf { it != b.name },
                        avatarUrl = d.avatarUrl.takeIf { it != b.avatarUrl },
                    )
                    if (!ok(sent)) return@launch
                }
                if (d.card != b.card && !ok(MuzoSocialService.saveProfileCard(context, d.card))) return@launch
                if (d.showStats != b.showStats || d.shareActivity != b.shareActivity) {
                    val sent = MuzoSocialService.updatePrivacy(
                        context,
                        showListeningStats = d.showStats.takeIf { it != b.showStats },
                        shareListeningActivity = d.shareActivity.takeIf { it != b.shareActivity },
                    )
                    if (!ok(sent)) return@launch
                }
                // confirm from the server; playlist writes are write-behind, so one late re-read is allowed
                var fresh: MuzoProfile? = null
                for (attempt in 0 until 3) {
                    if (attempt > 0) delay(1000)
                    fresh = (MuzoSocialService.profile(context, user) as? MuzoAuthService.Answer.Ok)?.value
                    if (fresh != null && kept(d, fresh).isEmpty()) break
                }
                if (fresh == null) {
                    TopToaster.error(context.getString(R.string.muzo_edit_not_confirmed))
                    return@launch
                }
                val missing = kept(d, fresh)
                if (missing.isNotEmpty()) {
                    TopToaster.error(context.getString(R.string.muzo_edit_not_saved, missing.joinToString(", ")))
                    return@launch
                }
                val c = d.card
                cacheBio = c.bio
                cacheInterests = c.interests
                cacheLinks = c.links
                cacheFeatured = c.featured
                migrated = true
                base = d
                navController.previousBackStackEntry?.savedStateHandle?.set(MuzoProfileChangedKey, true)
                navController.navigateUp()
            } finally {
                saving = false
            }
        }
    }

    val changed = base != null && draft != base

    MuzoPage {
        EditTopBar(
            saving = saving,
            doneEnabled = changed && !saving,
            onCancel = { navController.navigateUp() },
            onDone = { done() },
        )
        Crossfade(targetState = load, animationSpec = muzoTween(MuzoMotion.Enter), label = "editProfileLoad") { l ->
            when (l) {
                MuzoLoad.Loading -> MuzoNote(stringResource(R.string.muzo_loading))
                is MuzoLoad.Failed -> MuzoNote(stringResource(R.string.muzo_load_failed, l.error))
                is MuzoLoad.Ready -> Column(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = MuzoGutter, vertical = 12.dp),
                ) {
                    val shape = RoundedCornerShape(MuzoThreads.CardRadius)
                    Column(Modifier.fillMaxWidth().border(1.dp, MuzoThreads.ControlOutline, shape).padding(horizontal = 16.dp)) {
                        val toggle = { key: String -> editing = if (editing == key) null else key }
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Box(Modifier.weight(1f)) {
                                EditTextRow(
                                    label = nameLabel,
                                    value = draft.name,
                                    placeholder = "",
                                    open = editing == "name",
                                    onOpen = { toggle("name") },
                                    onClose = { editing = null },
                                    onChange = { draft = draft.copy(name = it) },
                                )
                            }
                            val avatarSource = remember { MutableInteractionSource() }
                            val avatarLabel = stringResource(R.string.muzo_edit_avatar_url)
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(56.dp)
                                    .muzoPress(avatarSource)
                                    .clickable(avatarSource, LocalIndication.current, role = Role.Button, onClickLabel = avatarLabel) { toggle("avatar") },
                            ) {
                                MuzoAvatar(draft.avatarUrl.ifBlank { null }, 48.dp)
                            }
                        }
                        AnimatedVisibility(
                            visible = editing == "avatar",
                            enter = expandVertically(muzoTween(MuzoMotion.Expand)) + fadeIn(muzoTween(MuzoMotion.Enter)),
                            exit = shrinkVertically(muzoTween(MuzoMotion.Expand)) + fadeOut(muzoTween(MuzoMotion.State)),
                        ) {
                            EditTextRow(
                                label = stringResource(R.string.muzo_edit_avatar_url),
                                value = draft.avatarUrl,
                                placeholder = "",
                                open = true,
                                onOpen = {},
                                onClose = { editing = null },
                                onChange = { draft = draft.copy(avatarUrl = it) },
                                keyboardType = KeyboardType.Uri,
                            )
                        }
                        EditDivider()
                        Column(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(vertical = 12.dp)) {
                            Text(stringResource(R.string.muzo_edit_username), style = MuzoThreads.Label)
                            Text(l.value.username, style = MuzoThreads.Handle)
                        }
                        EditDivider()
                        EditTextRow(bioLabel, draft.bio, stringResource(R.string.muzo_edit_bio_add), editing == "bio", { toggle("bio") }, { editing = null }, { draft = draft.copy(bio = it) })
                        EditDivider()
                        EditTextRow(interestsLabel, draft.interests, stringResource(R.string.muzo_edit_interests_add), editing == "interests", { toggle("interests") }, { editing = null }, { draft = draft.copy(interests = it) })
                        EditDivider()
                        EditTextRow(linksLabel, draft.links, stringResource(R.string.muzo_edit_links_add), editing == "links", { toggle("links") }, { editing = null }, { draft = draft.copy(links = it) }, KeyboardType.Uri)
                        EditDivider()
                        EditTextRow(featuredLabel, draft.featured, stringResource(R.string.muzo_edit_featured_add), editing == "featured", { toggle("featured") }, { editing = null }, { draft = draft.copy(featured = it) })
                        EditDivider()
                        Text(
                            stringResource(R.string.muzo_edit_privacy),
                            style = MuzoThreads.Label,
                            modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                        )
                        EditSwitchRow(stringResource(R.string.muzo_edit_show_stats), draft.showStats) { draft = draft.copy(showStats = it) }
                        EditSwitchRow(stringResource(R.string.muzo_edit_share_activity), draft.shareActivity) { draft = draft.copy(shareActivity = it) }
                        Text(
                            stringResource(R.string.muzo_edit_privacy_note),
                            style = MuzoThreads.Handle,
                            modifier = Modifier.padding(bottom = 12.dp),
                        )
                    }
                    Text(
                        stringResource(R.string.muzo_edit_server_note),
                        style = MuzoThreads.Handle,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                    // ends above the navigation bar and Miniplayer (the inset drops them when hidden)
                    Spacer(Modifier.height(muzoBottomPadding().calculateBottomPadding()))
                }
            }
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
            }
        }
    }
}

@Composable
private fun EditTextAction(text: String, enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val source = remember { MutableInteractionSource() }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .heightIn(min = 48.dp)
            .widthIn(min = 48.dp)
            .muzoPress(source)
            .clickable(source, LocalIndication.current, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp),
    ) {
        Text(text, style = MuzoThreads.Button, color = if (enabled) MuzoThreads.Text else MuzoThreads.Muted)
    }
}

/** a row that reads label + value, and expands in place into a text field bound to the draft */
@Composable
private fun EditTextRow(
    label: String,
    value: String,
    placeholder: String,
    open: Boolean,
    onOpen: () -> Unit,
    onClose: () -> Unit,
    onChange: (String) -> Unit,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    val enterSpec = muzoTween<Float>(MuzoMotion.Enter)
    val exitSpec = muzoTween<Float>(MuzoMotion.State)
    Box(Modifier.fillMaxWidth().animateContentSize(muzoTween(MuzoMotion.Expand))) {
        AnimatedContent(
            targetState = open,
            transitionSpec = { fadeIn(enterSpec) togetherWith fadeOut(exitSpec) },
            label = "editRow",
        ) { editingNow ->
            if (editingNow) {
                OutlinedTextField(
                    value = value,
                    onValueChange = onChange,
                    label = { Text(label) },
                    shape = RoundedCornerShape(MuzoThreads.ButtonRadius),
                    keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onClose() }),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                )
            } else {
                val source = remember { MutableInteractionSource() }
                Column(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button) {
                        val old = isPrivate
                        val v = !old
                        save({ isPrivate = v }, { isPrivate = old }, { keptFlag(v, it.isPrivate) }) { MuzoSocialService.updateProfile(context, isPrivate = v) }
                    }.padding(vertical = 12.dp),
                ) {
                    Text(label, style = MuzoThreads.Label)
                    Text(value.ifBlank { placeholder }, style = MuzoThreads.Handle)
                }
            }
        }
    }
}

@Composable
private fun EditSwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange),
    ) {
        Text(label, style = MuzoThreads.Label, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun EditDivider() = HorizontalDivider(thickness = 1.dp, color = MuzoThreads.Outline)
