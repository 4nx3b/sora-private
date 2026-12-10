package com.mochyy.mochymusic.ui.screens.muzo

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mochyy.mochymusic.ui.theme.Space
import com.mochyy.mochymusic.ui.theme.Radius
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import com.mochyy.mochymusic.ui.component.haze.hazeSourceCompat
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.mochyy.mochymusic.LocalPlayerAwareWindowInsets
import com.mochyy.mochymusic.LocalPlayerConnection
import androidx.compose.ui.graphics.graphicsLayer
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.muzo.MuzoAuthService
import com.mochyy.mochymusic.muzo.MuzoMessage
import com.mochyy.mochymusic.muzo.MuzoSharedSong
import com.mochyy.mochymusic.muzo.MuzoSocialService
import com.mochyy.mochymusic.playback.queues.YouTubeQueue
import com.mochyy.mochymusic.ui.component.TopToaster
import com.mochyy.mochymusic.module.catalog.WatchEndpoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val PollMs = 5_000L

@Composable
fun MuzoChatScreen(navController: NavController, userId: String, name: String, username: String, avatar: String?) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val player = LocalPlayerConnection.current
    val playing = player?.mediaMetadata?.collectAsStateWithLifecycle()?.value
    // the vinyl on a song card spins only while that song is the current one and playing
    val playingNow = player?.isPlaying?.collectAsStateWithLifecycle()?.value == true
    var messages by remember(userId) { mutableStateOf<MuzoLoad<List<MuzoMessage>>>(MuzoLoad.Loading) }
    var pending by remember(userId) { mutableStateOf(emptyList<MuzoMessage>()) }
    var online by remember { mutableStateOf<Boolean?>(null) }
    var draft by remember { mutableStateOf("") }
    val list = rememberLazyListState()

    suspend fun refresh() {
        val r = MuzoSocialService.thread(context, userId).orSignIn(navController)
        if (r is MuzoLoad.Ready || messages !is MuzoLoad.Ready) messages = r
    }

    LaunchedEffect(userId) {
        MuzoSocialService.markRead(context, userId).orSignIn(navController)
        if (username.isNotBlank()) {
            (MuzoSocialService.profile(context, username) as? MuzoAuthService.Answer.Ok)?.let { online = it.value.online }
        }
    }
    LaunchedEffect(userId, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (isActive) {
                refresh()
                delay(PollMs)
            }
        }
    }

    val shown = (messages as? MuzoLoad.Ready)?.value.orEmpty() + pending
    val rows = remember(shown) { chatRows(shown, ZoneId.systemDefault()) }
    LaunchedEffect(rows.size) { if (rows.isNotEmpty()) list.scrollToItem(rows.lastIndex) }

    fun send(local: MuzoMessage, call: suspend () -> MuzoAuthService.Answer<Unit>) {
        pending = pending + local
        scope.launch {
            val r = call().orSignIn(navController)
            if (r is MuzoLoad.Failed) TopToaster.error(context.getString(R.string.muzo_send_failed, r.error)) else refresh()
            pending = pending - local
        }
    }

    fun sendText() {
        val text = draft.trim()
        if (text.isEmpty()) return
        draft = ""
        send(MuzoMessage("local-${System.nanoTime()}", true, text, null, null, System.currentTimeMillis())) {
            MuzoSocialService.sendText(context, userId, text)
        }
    }

    val shareable = playing?.takeIf { it.localUri == null }
    fun sendSong() {
        val m = shareable ?: return
        // MediaMetadata.duration is in seconds (0 or less when unknown); the link carries milliseconds
        val song = MuzoSharedSong(
            m.id, m.title, m.artists.joinToString { it.name }, m.thumbnailUrl,
            durationMs = m.duration.takeIf { it > 0 }?.let { it * 1000L },
            isVideo = m.isVideoSong,
        )
        send(MuzoMessage("local-${System.nanoTime()}", true, null, null, song, System.currentTimeMillis())) {
            MuzoSocialService.sendSong(context, userId, song)
        }
    }

    val density = androidx.compose.ui.platform.LocalDensity.current
    var composerHeight by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val composerBottom = com.mochyy.mochymusic.ported.together.ui.chatComposerBottomPadding()
    var headerHeight by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    // the blur behind the header samples the message list only, so the header and the composer stay sharp
    val chatHaze = com.mochyy.mochymusic.ui.component.haze.rememberScreenHeaderHaze()
    MuzoPage {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (val l = messages) {
                MuzoLoad.Loading -> if (pending.isEmpty()) MuzoNote(stringResource(R.string.muzo_loading))
                is MuzoLoad.Failed -> if (pending.isEmpty()) MuzoNote(stringResource(R.string.muzo_load_failed, l.error))
                is MuzoLoad.Ready -> if (rows.isEmpty()) MuzoNote(stringResource(R.string.muzo_no_messages), Modifier.align(Alignment.Center))
            }
            LazyColumn(
                state = list,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = MuzoGutter,
                    end = MuzoGutter,
                    top = with(density) { headerHeight.toDp() } + 4.dp,
                    bottom = with(density) { composerHeight.toDp() } + composerBottom + 8.dp,
                ),
                modifier = Modifier.fillMaxSize().hazeSourceCompat(chatHaze),
            ) {
                items(rows, key = { r ->
                    when (r) {
                        is ChatRow.Day -> "d" + r.date
                        is ChatRow.Bubble -> "m" + r.message.id
                    }
                }, contentType = { "r" }) { r ->
                    when (r) {
                        is ChatRow.Day -> DaySeparator(r.date)
                        is ChatRow.Bubble -> MessageBubble(r.message, playing?.id, playingNow) { song ->
                            player?.playQueue(YouTubeQueue(WatchEndpoint(videoId = song.videoId)))
                        }
                    }
                }
            }
            // ArchiveTune's top fade behind the header (drawn before it, so the title and icons stay sharp); top only,
            // no clip, so no dark corners and nothing near the composer
            if (headerHeight > 0) {
                com.mochyy.mochymusic.ui.component.haze.HomeTopFadeBlur(
                    hazeState = chatHaze,
                    pageColor = MuzoColors.Surface,
                    barHeight = with(density) { headerHeight.toDp() },
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .onSizeChanged { headerHeight = it.height }
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = MuzoGutter, vertical = Space.s),
            ) {
                MuzoRoundIconButton(R.drawable.arrow_back_ios, stringResource(R.string.back_content_desc), { navController.navigateUp() })
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .padding(horizontal = Space.m)
                            .clip(RoundedCornerShape(percent = 50))
                            .background(MuzoColors.Raised.copy(alpha = 0.55f))
                            .padding(horizontal = Space.xxl, vertical = 6.dp),
                    ) {
                        Text(name, color = MuzoColors.Text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            stringResource(if (online == true) R.string.muzo_online else R.string.muzo_offline),
                            color = MuzoColors.Muted,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                val openProfile = stringResource(R.string.muzo_open_profile)
                MuzoAvatar(
                    avatar,
                    48.dp,
                    Modifier.clickable(enabled = username.isNotBlank(), role = Role.Button, onClickLabel = openProfile) {
                        navController.navigate(muzoProfileRoute(username))
                    }.semantics { contentDescription = openProfile },
                )
            }
            Composer(
                draft = draft,
                onDraft = { draft = it },
                canShare = shareable != null,
                onShare = { sendSong() },
                onSend = { sendText() },
                onPeople = { navController.navigate("listen_together") },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = composerBottom)
                    .onSizeChanged { composerHeight = it.height },
            )
        }
    }
}

private val dayFormat = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault())
private val timeFormat = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())

private fun time(ms: Long): String =
    if (ms <= 0) "" else Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).format(timeFormat)

@Composable
private fun DaySeparator(date: LocalDate) {
    Box(Modifier.fillMaxWidth().padding(vertical = Space.m), contentAlignment = Alignment.Center) {
        Text(date.format(dayFormat), color = MuzoColors.Muted, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun MessageBubble(message: MuzoMessage, currentId: String?, isPlaying: Boolean, onPlay: (MuzoSharedSong) -> Unit) {
    val shape = RoundedCornerShape(Radius.l)
    val fill = if (message.fromMe) MuzoColors.Selected else MuzoColors.Raised
    Box(
        Modifier.fillMaxWidth(),
        contentAlignment = if (message.fromMe) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        when {
            message.song != null -> SongBubble(
                message.song, time(message.sentAt), fill,
                spinning = isPlaying && currentId == message.song.videoId,
                onPlay = onPlay,
            )
            message.imageUrl != null -> Box(
                Modifier.fillMaxWidth(0.6f).aspectRatio(3f / 4f).clip(shape).background(fill),
            ) {
                AsyncImage(
                    model = message.imageUrl,
                    contentDescription = message.text,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Text(
                    time(message.sentAt),
                    color = MuzoColors.Text,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(Space.s)
                        .clip(RoundedCornerShape(percent = 50))
                        .background(MuzoColors.Scrim)
                        .padding(horizontal = Space.s, vertical = 2.dp),
                )
            }
            else -> Row(
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier
                    .widthIn(max = 300.dp)
                    .clip(shape)
                    .background(fill)
                    .padding(horizontal = Space.l, vertical = 10.dp),
            ) {
                Text(message.text.orEmpty(), color = MuzoColors.Text, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f, fill = false))
                Text(time(message.sentAt), color = MuzoColors.Muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = Space.s))
            }
        }
    }
}

@Composable
private fun SongBubble(song: MuzoSharedSong, time: String, fill: androidx.compose.ui.graphics.Color, spinning: Boolean, onPlay: (MuzoSharedSong) -> Unit) {
    Column(
        Modifier
            .widthIn(max = 340.dp)
            .fillMaxWidth(0.75f)
            .clip(RoundedCornerShape(24.dp))
            .background(fill)
            .padding(start = Space.m, end = Space.m, top = Space.s, bottom = Space.s),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MuzoColors.Track)
                .padding(10.dp),
        ) {
            VinylDisc(song.thumbnail, spinning, fill)
            Column(Modifier.weight(1f).padding(horizontal = Space.m)) {
                Text(song.title, color = MuzoColors.Text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val duration = com.mochyy.mochymusic.muzo.MuzoSongLink.formatDuration(song.durationMs)
                Text(
                    if (duration != null) "${song.artist} · $duration" else song.artist,
                    color = MuzoColors.Muted, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            val label = stringResource(R.string.muzo_play_song, song.title)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button, onClickLabel = label) { onPlay(song) },
            ) {
                Icon(painterResource(R.drawable.play), contentDescription = label, tint = MuzoColors.Text, modifier = Modifier.size(28.dp))
            }
        }
        if (time.isNotEmpty()) Text(time, color = MuzoColors.Muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = Space.s, top = 6.dp))
    }
}

/**
 * A compact vinyl: the song's thumbnail as the label of a 56 dp disc with a centre hole. It turns (one turn per 4 s) only
 * while this song is the current one and playing, keeps its angle when paused, and stays still when motion is calm.
 */
@Composable
private fun VinylDisc(thumbnail: String?, spinning: Boolean, hole: androidx.compose.ui.graphics.Color) {
    val calm = com.mochyy.mochymusic.ui.design.rememberCalmMotion()
    val angle = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(spinning, calm) {
        if (!spinning || calm) return@LaunchedEffect
        while (true) {
            val start = angle.value % 360f
            angle.snapTo(start)
            angle.animateTo(
                start + 360f,
                androidx.compose.animation.core.tween(4000, easing = androidx.compose.animation.core.LinearEasing),
            )
        }
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(56.dp)
            .graphicsLayer { rotationZ = angle.value }
            .clip(CircleShape)
            .background(MuzoColors.Scrim),
    ) {
        AsyncImage(
            model = thumbnail,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(30.dp).clip(CircleShape),
        )
        Box(Modifier.size(6.dp).clip(CircleShape).background(hole))
    }
}

@Composable
private fun Composer(
    draft: String,
    onDraft: (String) -> Unit,
    canShare: Boolean,
    onShare: () -> Unit,
    onSend: () -> Unit,
    onPeople: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hint = stringResource(R.string.muzo_message_hint)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.s),
        modifier = modifier.fillMaxWidth().padding(horizontal = MuzoGutter, vertical = Space.s),
    ) {
        MuzoRoundIconButton(R.drawable.group_outlined, stringResource(R.string.muzo_listen_together), onPeople, iconSize = 24.dp)
        BasicTextField(
            value = draft,
            onValueChange = onDraft,
            textStyle = TextStyle(color = MuzoColors.Text, fontSize = 17.sp),
            cursorBrush = SolidColor(MuzoColors.Text),
            maxLines = 4,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { onSend() }),
            modifier = Modifier.weight(1f).semantics { contentDescription = hint },
            decorationBox = { inner ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(MuzoColors.Raised)
                        .padding(start = 18.dp, end = Space.xs),
                ) {
                    Box(Modifier.weight(1f).padding(vertical = 10.dp)) {
                        if (draft.isEmpty()) Text(hint, color = MuzoColors.Muted, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                        inner()
                    }
                    val share = stringResource(R.string.muzo_share_song)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable(enabled = canShare, role = Role.Button, onClickLabel = share, onClick = onShare),
                    ) {
                        Icon(
                            painterResource(R.drawable.music_note),
                            contentDescription = share,
                            tint = if (canShare) MuzoColors.Text else MuzoColors.Muted,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            },
        )
        MuzoRoundIconButton(R.drawable.arrow_upward, stringResource(R.string.muzo_send), onSend, enabled = draft.isNotBlank(), iconSize = 22.dp)
    }
}
