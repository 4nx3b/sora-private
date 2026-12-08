package com.mochyy.mochymusic.ui.screens.muzo

import com.mochyy.mochymusic.ui.theme.Space
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.mochyy.mochymusic.LocalPlayerConnection
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.muzo.MuzoAuthService
import com.mochyy.mochymusic.muzo.MuzoProfile
import com.mochyy.mochymusic.muzo.MuzoSocialService
import com.mochyy.mochymusic.muzo.muzoCachedUser
import com.mochyy.mochymusic.playback.queues.YouTubeQueue
import com.mochyy.mochymusic.ui.component.TopToaster
import com.mochyy.mochymusic.module.catalog.WatchEndpoint
import kotlinx.coroutines.launch
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import com.mochyy.mochymusic.constants.MuzoLocalBioKey
import com.mochyy.mochymusic.constants.MuzoLocalInterestsKey
import com.mochyy.mochymusic.constants.MuzoLocalLinksKey
import com.mochyy.mochymusic.muzo.muzoShownField
import com.mochyy.mochymusic.constants.MuzoLocalFeaturedKey
import androidx.compose.animation.Crossfade
import androidx.compose.runtime.collectAsState
import kotlinx.coroutines.flow.MutableStateFlow

@Composable
fun MuzoProfileScreen(navController: NavController, username: String) {
    val context = LocalContext.current
    var load by remember(username) { mutableStateOf<MuzoLoad<MuzoProfile>>(MuzoLoad.Loading) }
    var me by remember { mutableStateOf<String?>(null) }
    var tab by rememberSaveable(key = "muzoProfileTabNoUploads") { mutableIntStateOf(0) }

    // bumped when Edit profile saved (it sets MuzoProfileChangedKey on this entry), so the server's new values show
    var reloads by remember(username) { mutableIntStateOf(0) }
    val entry = remember { navController.currentBackStackEntry }
    val changedFlow = remember(entry) {
        entry?.savedStateHandle?.getStateFlow(MuzoProfileChangedKey, false) ?: MutableStateFlow(false)
    }
    val profileChanged by changedFlow.collectAsState()
    LaunchedEffect(profileChanged) {
        if (profileChanged) {
            entry?.savedStateHandle?.set(MuzoProfileChangedKey, false)
            reloads++
        }
    }

    LaunchedEffect(username, reloads) {
        me = muzoCachedUser(context)?.username
        val l = MuzoSocialService.profile(context, username).orSignIn(navController)
        // a failed refresh keeps the profile already on screen
        if (l is MuzoLoad.Ready<*> || load !is MuzoLoad.Ready<*>) load = l
    }

    MuzoPage {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = MuzoGutter, vertical = Space.s),
        ) {
            MuzoRoundIconButton(
                R.drawable.arrow_back_ios,
                stringResource(R.string.back_content_desc),
                { navController.navigateUp() },
                Modifier.align(Alignment.CenterStart),
            )
            Text(
                "@$username",
                color = MuzoColors.Text,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 64.dp),
            )
        }
        // loading -> content crossfades on the phase only (loading, failed, ready), so a follow or reload inside Ready
        // doesn't re-fade or recreate the list
        val phase = when (load) { MuzoLoad.Loading -> 0; is MuzoLoad.Failed -> 1; is MuzoLoad.Ready<*> -> 2 }
        Crossfade(
            targetState = phase,
            animationSpec = muzoTween(MuzoMotion.Enter),
            label = "profileLoad",
        ) { p ->
            when (p) {
                0 -> MuzoNote(stringResource(R.string.muzo_loading))
                1 -> MuzoNote(stringResource(R.string.muzo_load_failed, (load as? MuzoLoad.Failed)?.error.orEmpty()))
                else -> (load as? MuzoLoad.Ready<MuzoProfile>)?.let { l ->
                    val self = me != null && me.equals(l.value.username, ignoreCase = true)
                    val playlistCantOpen = stringResource(R.string.muzo_playlist_cant_open)
                    LazyColumn(contentPadding = muzoBottomPadding()) {
                        item {
                            ProfileHeader(l.value, self, navController, onChange = { load = MuzoLoad.Ready(it) })
                        }
                        item {
                            ThreadsTabs(
                                listOf(
                                    stringResource(R.string.muzo_stat_playlists),
                                    stringResource(R.string.muzo_tab_stats),
                                ),
                                tab,
                                { tab = it },
                                Modifier.padding(top = Space.xl, bottom = Space.l),
                            )
                        }
                        when (tab) {
                            0 -> playlistItems(l.value, self, navController, playlistCantOpen)
                            else -> statItems(l.value)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileHeader(profile: MuzoProfile, self: Boolean, navController: NavController, onChange: (MuzoProfile) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var menu by remember { mutableStateOf(false) }
    val joined = remember(profile.joinedAt) {
        profile.joinedAt?.atZone(ZoneId.systemDefault())?.format(DateTimeFormatter.ofPattern("MMM yyyy", Locale.getDefault()))
    }

    fun toggleFollow() {
        val before = profile
        onChange(profile.copy(isFollowing = !before.isFollowing, followers = (before.followers + if (before.isFollowing) -1 else 1).coerceAtLeast(0)))
        scope.launch {
            val r = if (before.isFollowing) MuzoSocialService.unfollow(context, before.id) else MuzoSocialService.follow(context, before.id)
            val l = r.orSignIn(navController)
            if (l is MuzoLoad.Failed) {
                onChange(before)
                TopToaster.error(l.error)
            }
        }
    }

    fun relationshipAction() {
        menu = false
        val friends = muzoRelationship(profile.relationship) == MuzoRelationship.Friends
        scope.launch {
            val r = if (friends) {
                MuzoSocialService.removeFriend(context, profile.id).also { if (it is MuzoAuthService.Answer.Ok) onChange(profile.copy(relationship = "none", friends = (profile.friends - 1).coerceAtLeast(0))) }
            } else {
                MuzoSocialService.sendFriendRequest(context, profile.id, profile.username).also { if (it is MuzoAuthService.Answer.Ok) onChange(profile.copy(relationship = "pending")) }
            }
            when (val l = r.orSignIn(navController)) {
                is MuzoLoad.Failed -> TopToaster.error(l.error)
                else -> Unit
            }
        }
    }

    // Threads-style top: name and handle left, avatar right, then the bio, links and interests (the server's, which everyone
    // sees; this device's copy only on your own profile when the server has none), the counts line, and two equal buttons
    val localBio by com.mochyy.mochymusic.utils.rememberPreference(MuzoLocalBioKey, "")
    val localLinks by com.mochyy.mochymusic.utils.rememberPreference(MuzoLocalLinksKey, "")
    val localInterests by com.mochyy.mochymusic.utils.rememberPreference(MuzoLocalInterestsKey, "")
    val localFeatured by com.mochyy.mochymusic.utils.rememberPreference(MuzoLocalFeaturedKey, "")
    val extra = listOf(
        muzoShownField(profile.links, localLinks, self),
        muzoShownField(profile.interests, localInterests, self),
    ).filter { it.isNotBlank() }.joinToString(" · ")
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    val copiedText = stringResource(R.string.muzo_copied_handle, profile.username)
    Column(modifier = Modifier.fillMaxWidth().padding(top = Space.l)) {
        ThreadsProfileTop(
            name = profile.name,
            handle = if (joined != null) stringResource(R.string.muzo_handle_joined, profile.username, joined) else "@${profile.username}",
            avatarUrl = profile.avatarUrl,
            bio = muzoShownField(profile.bio, localBio, self),
            counts = stringResource(R.string.muzo_threads_counts, profile.followers, profile.following, profile.friends),
            extra = extra,
            featured = muzoShownField(profile.featured, localFeatured, self),
            avatar = if (self) {
                { MuzoOwnAvatar(profile.avatarUrl, navController) { url -> onChange(profile.copy(avatarUrl = url)) } }
            } else null,
            onHandleClick = {
                clipboard.setText(androidx.compose.ui.text.AnnotatedString("@${profile.username}"))
                TopToaster.show(copiedText)
            },
        )
        if (self) {
            Row(Modifier.fillMaxWidth().padding(horizontal = MuzoGutter).padding(top = Space.l)) {
                ThreadsButton(
                    stringResource(R.string.muzo_edit_profile),
                    filled = false,
                    onClick = { navController.navigate(MuzoEditProfileRoute) },
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(Space.s))
                MuzoLogOutPill(navController, Modifier.weight(1f))
            }
        }
        if (!self) {
            Spacer(Modifier.height(Space.xl))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = MuzoGutter)) {
                ThreadsButton(
                    stringResource(if (profile.isFollowing) R.string.muzo_following_button else R.string.muzo_follow),
                    filled = !profile.isFollowing,
                    onClick = { toggleFollow() },
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(Space.s))
                ThreadsButton(
                    stringResource(R.string.muzo_message),
                    filled = false,
                    onClick = { navController.navigate(muzoChatRoute(profile.id, profile.name, profile.username, profile.avatarUrl)) },
                    modifier = Modifier.weight(1f),
                )
                Box {
                    val more = stringResource(R.string.muzo_more)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(48.dp).clickable(role = Role.Button, onClickLabel = more) { menu = true },
                    ) {
                        Icon(painterResource(R.drawable.more_horiz), contentDescription = more, tint = MuzoColors.Text)
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        profile.room?.let { code ->
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.muzo_join_room)) },
                                onClick = {
                                    menu = false
                                    com.mochyy.mochymusic.ported.together.ListenTogetherInvite.offer(code)
                                    navController.navigate("listen_together")
                                },
                            )
                        }
                        when (muzoRelationship(profile.relationship)) {
                            MuzoRelationship.Friends -> DropdownMenuItem(
                                text = { Text(stringResource(R.string.muzo_remove_friend), color = MuzoColors.Danger) },
                                onClick = { relationshipAction() },
                            )
                            MuzoRelationship.Pending -> DropdownMenuItem(
                                text = { Text(stringResource(R.string.muzo_request_pending)) },
                                onClick = { menu = false },
                                enabled = false,
                            )
                            MuzoRelationship.None -> DropdownMenuItem(
                                text = { Text(stringResource(R.string.muzo_add_friend)) },
                                onClick = { relationshipAction() },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.Stat(value: Int, label: String, labelSize: TextUnit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
        Text(value.toString(), color = MuzoColors.Text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Text(label, color = MuzoColors.Muted, fontSize = labelSize, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun PlaylistCell(art: Any?, title: String, subtitle: String, modifier: Modifier, onClick: () -> Unit) {
    // tapping opens (plays) the playlist; it had no tap action before
    Column(modifier.clickable(role = Role.Button, onClick = onClick)) {
        coil3.compose.AsyncImage(
            model = art,
            contentDescription = title,
            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(com.mochyy.mochymusic.constants.GridThumbnailCornerRadius))
                .background(MuzoColors.Field),
        )
        Spacer(Modifier.height(Space.s))
        Text(title, color = MuzoColors.Text, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(subtitle, color = MuzoColors.Muted, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private fun LazyListScope.playlistItems(
    p: MuzoProfile,
    own: Boolean,
    navController: NavController,
    cantOpen: String,
) {
    if (p.playlists.isEmpty()) item { MuzoNote(stringResource(R.string.muzo_no_playlists)) }
    items(p.playlists.chunked(2), key = { "pr" + it.first().id }, contentType = { "playlistRow" }) { row ->
        // tab switches fade the rows in and out (snaps with motion off)
        Row(modifier = Modifier.fillMaxWidth().animateItem(fadeInSpec = muzoEase(MuzoMotion.Base), placementSpec = muzoEase(MuzoMotion.Base), fadeOutSpec = muzoEase(MuzoMotion.Fast)).padding(horizontal = MuzoGutter, vertical = Space.s)) {
            row.forEachIndexed { i, it ->
                if (i > 0) Spacer(Modifier.width(Space.m))
                PlaylistCell(it.cover, it.name, pluralStringResource(R.plurals.muzo_song_count, it.songCount, it.songCount), Modifier.weight(1f)) {
                    // opens the playlist's song list (nothing plays here); no share code on someone else's playlist: say so
                    val source = com.mochyy.mochymusic.muzo.muzoPlaylistSource(it, own)
                    if (source == null) TopToaster.error(cantOpen)
                    else navController.navigate(
                        com.mochyy.mochymusic.muzo.muzoPlaylistRoute(source, it.name) { s -> android.net.Uri.encode(s) },
                    )
                }
            }
            if (row.size == 1) {
                Spacer(Modifier.width(Space.m))
                Spacer(Modifier.weight(1f))
            }
        }
    }
}

private fun LazyListScope.statItems(p: MuzoProfile) {
    if (p.statsHidden) {
        item { MuzoNote(stringResource(R.string.muzo_stats_hidden)) }
        return
    }
    item(key = "totalPlays", contentType = "hero") {
        Text(
            pluralStringResource(R.plurals.muzo_play_count, p.totalPlays, p.totalPlays),
            color = MuzoColors.Text,
            style = MaterialTheme.typography.displaySmall,
            modifier = Modifier.animateItem(fadeInSpec = muzoEase(MuzoMotion.Base), placementSpec = muzoEase(MuzoMotion.Base), fadeOutSpec = muzoEase(MuzoMotion.Fast)).padding(horizontal = MuzoGutter, vertical = Space.s),
        )
    }
    if (p.topSongs.isNotEmpty()) {
        item(key = "topSongsHeader", contentType = "header") { androidx.compose.foundation.layout.Box(Modifier.animateItem(fadeInSpec = muzoEase(MuzoMotion.Base), placementSpec = muzoEase(MuzoMotion.Base), fadeOutSpec = muzoEase(MuzoMotion.Fast))) { StatHeading(stringResource(R.string.muzo_top_songs)) } }
        itemsIndexed(p.topSongs, key = { _, it -> "s" + it.videoId }, contentType = { _, _ -> "s" }) { i, s ->
            val player = LocalPlayerConnection.current
            androidx.compose.foundation.layout.Box(Modifier.animateItem(fadeInSpec = muzoEase(MuzoMotion.Base), placementSpec = muzoEase(MuzoMotion.Base), fadeOutSpec = muzoEase(MuzoMotion.Fast))) {
                com.mochyy.mochymusic.ui.design.TrackRow(
                    cover = s.thumbnail,
                    title = "${i + 1}. ${s.title}",
                    meta = "${s.artist} · " + pluralStringResource(R.plurals.muzo_play_count, s.playCount, s.playCount),
                    onClick = { player?.playQueue(YouTubeQueue(WatchEndpoint(videoId = s.videoId))) },
                    showDivider = i < p.topSongs.lastIndex,
                )
            }
        }
    }
    if (p.topArtists.isNotEmpty()) {
        item(key = "topArtistsHeader", contentType = "header") { androidx.compose.foundation.layout.Box(Modifier.animateItem(fadeInSpec = muzoEase(MuzoMotion.Base), placementSpec = muzoEase(MuzoMotion.Base), fadeOutSpec = muzoEase(MuzoMotion.Fast))) { StatHeading(stringResource(R.string.muzo_top_artists)) } }
        itemsIndexed(p.topArtists, key = { _, it -> "a" + it.name }, contentType = { _, _ -> "a" }) { i, a ->
            androidx.compose.foundation.layout.Box(Modifier.animateItem(fadeInSpec = muzoEase(MuzoMotion.Base), placementSpec = muzoEase(MuzoMotion.Base), fadeOutSpec = muzoEase(MuzoMotion.Fast))) {
                com.mochyy.mochymusic.ui.design.TrackRow(
                    cover = a.thumbnail,
                    title = "${i + 1}. ${a.name}",
                    meta = pluralStringResource(R.plurals.muzo_play_count, a.playCount, a.playCount),
                    // a top artist carries no id, so there's no page to open: the row shows the stat and isn't tappable
                    onClick = null,
                    showDivider = i < p.topArtists.lastIndex,
                )
            }
        }
    }
}

@Composable
private fun StatHeading(text: String) {
    Text(text, color = MuzoColors.Text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = MuzoGutter, end = MuzoGutter, top = Space.xl, bottom = Space.s))
}

