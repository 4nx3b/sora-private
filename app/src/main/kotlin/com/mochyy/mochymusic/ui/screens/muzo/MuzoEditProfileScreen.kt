// MuzoEditProfileScreen.kt
// Threads-style Edit profile: a Cancel / title / Done bar over one outlined card of rows. Rows expand in place and edit
// drafts; Done saves only what changed, each to where Muzo really stores it:
//  - name and avatar URL: PUT /api/user/profile (MuzoSocialService.updateProfile)
//  - bio, interests, links, featured: the public "Sora profile" card playlist (saveProfileCard, MuzoProfileCard.kt)
//  - listening privacy: PATCH /api/user/privacy (updatePrivacy)
// A failure shows the server's error and keeps the drafts on screen; success re-reads the profile, checks the server
// kept every field, caches the values on the device (constants/PreferenceKeys.kt MuzoLocal* keys) and goes back.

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
import com.mochyy.mochymusic.muzo.MuzoPrivacy
import com.mochyy.mochymusic.muzo.MuzoProfile
import com.mochyy.mochymusic.muzo.MuzoProfileCard
import com.mochyy.mochymusic.muzo.MuzoSocialParse
import com.mochyy.mochymusic.muzo.MuzoSocialService
import com.mochyy.mochymusic.muzo.capped
import com.mochyy.mochymusic.muzo.muzoCachedUser
import com.mochyy.mochymusic.muzo.muzoServerKept
import com.mochyy.mochymusic.ui.component.TopToaster
import com.mochyy.mochymusic.utils.rememberPreference
import com.mochyy.mochymusic.constants.MuzoLocalBioKey
import com.mochyy.mochymusic.constants.MuzoLocalInterestsKey
import com.mochyy.mochymusic.constants.MuzoLocalLinksKey
import com.mochyy.mochymusic.constants.MuzoLocalFeaturedKey
import com.mochyy.mochymusic.constants.MuzoProfileMigratedKey
import kotlinx.coroutines.delay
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
    var load by remember { mutableStateOf<MuzoLoad<MuzoProfile>>(MuzoLoad.Loading) }
    var me by remember { mutableStateOf<String?>(null) }
    // base: what the server has; draft: what the rows show (Done saves the difference)
    var base by remember { mutableStateOf<EditDraft?>(null) }
    var draft by remember { mutableStateOf(EditDraft()) }
    var saving by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<String?>(null) }

    var cacheBio by rememberPreference(MuzoLocalBioKey, "")
    var cacheInterests by rememberPreference(MuzoLocalInterestsKey, "")
    var cacheLinks by rememberPreference(MuzoLocalLinksKey, "")
    var cacheFeatured by rememberPreference(MuzoLocalFeaturedKey, "")
    var migrated by rememberPreference(MuzoProfileMigratedKey, false)

    val signInRequired = stringResource(R.string.muzo_sign_in_required)
    val nameLabel = stringResource(R.string.muzo_edit_name)
    val bioLabel = stringResource(R.string.muzo_edit_bio)
    val interestsLabel = stringResource(R.string.muzo_edit_interests)
    val linksLabel = stringResource(R.string.muzo_edit_links)
    val featuredLabel = stringResource(R.string.muzo_edit_featured)
    val nameBlank = stringResource(R.string.muzo_edit_name_blank)

    LaunchedEffect(Unit) {
        val user = muzoCachedUser(context)?.username
        if (user == null) {
            load = MuzoLoad.Failed(signInRequired)
            return@LaunchedEffect
        }
        me = user
        val l = MuzoSocialService.profile(context, user).orSignIn(navController)
        if (l !is MuzoLoad.Ready) {
            load = l
            return@LaunchedEffect
        }
        val p = l.value
        val privacy = if (p.showListeningStats == null || p.shareListeningActivity == null) {
            (MuzoSocialService.get(context, "/api/user/privacy") as? MuzoAuthService.Answer.Ok)?.value?.let(MuzoSocialParse::privacy)
        } else null
        var server = p.toDraft(privacy)
        var start = server
        // one-time migration of what earlier versions kept on this device only; never over a card the server has
        if (!migrated) {
            val local = MuzoProfileCard(cacheBio, cacheInterests, cacheLinks, cacheFeatured).capped()
            if (!server.card.isBlank || local.isBlank) {
                migrated = true
            } else if (MuzoSocialService.saveProfileCard(context, local) is MuzoAuthService.Answer.Ok) {
                migrated = true
                server = server.copy(bio = local.bio, interests = local.interests, links = local.links, featured = local.featured)
                start = server
            } else {
                // not published yet: offered as drafts, so Done publishes them
                start = server.copy(bio = local.bio, interests = local.interests, links = local.links, featured = local.featured)
            }
        }
        base = server
        draft = start
        load = MuzoLoad.Ready(p)
    }

    // bio, interests, links and featured are confirmed by saveProfileCard itself (it reads the new card playlist back by
    // id), so the playlist swap's write-behind lag in the profile re-read can't surface as a false error; the re-read
    // checks the name only
    fun kept(d: EditDraft, f: MuzoProfile): List<String> =
        if (muzoServerKept(d.name, f.name)) emptyList() else listOf(nameLabel)

    fun done() {
        val b = base ?: return
        val user = me ?: return
        val d = draft.copy(name = draft.name.trim(), avatarUrl = draft.avatarUrl.trim())
        if (d.name.isBlank()) {
            TopToaster.error(nameBlank)
            return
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

/** Cancel at the start, the title centred, Done at the end; Done swaps to a 16 dp spinner while saving */
@Composable
private fun EditTopBar(saving: Boolean, doneEnabled: Boolean, onCancel: () -> Unit, onDone: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars).height(56.dp).padding(horizontal = 8.dp),
    ) {
        EditTextAction(stringResource(R.string.muzo_edit_cancel), enabled = !saving, onClick = onCancel, modifier = Modifier.align(Alignment.CenterStart))
        Text(stringResource(R.string.muzo_edit_profile), style = MuzoThreads.Button)
        val fadeSpec = muzoTween<Float>(MuzoMotion.State)
        Box(Modifier.align(Alignment.CenterEnd)) {
            AnimatedContent(
                targetState = saving,
                transitionSpec = { fadeIn(fadeSpec) togetherWith fadeOut(fadeSpec) },
                label = "editDone",
            ) { busy ->
                if (busy) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(48.dp)) {
                        CircularProgressIndicator(color = MuzoThreads.Text, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    }
                } else {
                    EditTextAction(stringResource(R.string.muzo_edit_done), enabled = doneEnabled, onClick = onDone)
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
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .muzoPress(source)
                        .clickable(source, LocalIndication.current, role = Role.Button, onClick = onOpen)
                        .padding(vertical = 12.dp),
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
