package com.mochyy.mochymusic.ui.screens.profile

import com.mochyy.mochymusic.ui.theme.Space
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.graphicsLayer
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.constants.ProfilePicUriKey
import com.mochyy.mochymusic.muzo.MuzoAuthService
import com.mochyy.mochymusic.muzo.MuzoProfile
import com.mochyy.mochymusic.muzo.MuzoSession
import com.mochyy.mochymusic.muzo.MuzoSocialService
import com.mochyy.mochymusic.muzo.muzoCachedUser
import com.mochyy.mochymusic.ui.component.liquid.lightweightGlass
import com.mochyy.mochymusic.ui.motion.SoraMotion
import com.mochyy.mochymusic.ui.motion.pressDepth
import com.mochyy.mochymusic.ui.screens.muzo.MuzoAvatar
import com.mochyy.mochymusic.ui.screens.muzo.MuzoColors
import com.mochyy.mochymusic.ui.screens.muzo.MuzoFriendsRoute
import com.mochyy.mochymusic.ui.screens.muzo.MuzoPillButton
import com.mochyy.mochymusic.ui.screens.settings.importsync.YouTubeSyncRoute
import com.mochyy.mochymusic.utils.rememberPreference

object ProfilePopup {
    internal val visible = MutableTransitionState(false)

    internal var anchor: androidx.compose.ui.geometry.Rect? = null
        private set

    internal var morph by androidx.compose.runtime.mutableFloatStateOf(0f)

    private var lastAnchor: androidx.compose.ui.geometry.Rect? = null

    internal fun usable(rect: androidx.compose.ui.geometry.Rect?): Boolean =
        rect != null && rect.width > 1f && rect.height > 1f && rect.left >= 0f && rect.top >= 0f

    /**
     * [anchor] is the tapped avatar in window coordinates; the popup grows out of it and shrinks back into it.
     * An avatar that isn't laid out yet or sits off screen (mid page switch) falls back to the last good one.
     */
    fun open(anchor: androidx.compose.ui.geometry.Rect?) {
        if (!visible.targetState) {
            this.anchor = if (usable(anchor)) anchor.also { lastAnchor = it } else lastAnchor
        }
        visible.targetState = true
    }

    fun close() {
        visible.targetState = false
    }
}

@Composable
fun ProfilePopupHost(navController: NavController) {
    val state = ProfilePopup.visible
    if (!state.currentState && !state.targetState && ProfilePopup.morph == 0f) return
    val context = LocalContext.current
    val token by remember(context) { MuzoSession.tokenFlow(context) }.collectAsState(MuzoSession.token(context))
    var user by remember { mutableStateOf<MuzoAuthService.MuzoUser?>(null) }
    var profile by remember { mutableStateOf<MuzoProfile?>(null) }
    val (localPicture) = rememberPreference(ProfilePicUriKey, "")
    // Listen together already in the navigation bar: the popup doesn't repeat it
    val (listenInBar) = rememberPreference(com.mochyy.mochymusic.constants.NavBarListenTogetherKey, false)
    LaunchedEffect(token) {
        user = if (token != null) muzoCachedUser(context) else null
        profile = user?.username?.takeIf { it.isNotBlank() }?.let { name ->
            @Suppress("UNCHECKED_CAST")
            (MuzoSocialService.profile(context, name) as? MuzoAuthService.Answer.Ok<MuzoProfile>)?.value
        }
    }
    BackHandler(enabled = state.targetState) { ProfilePopup.close() }
    val go: (String) -> Unit = { route ->
        ProfilePopup.close()
        navController.navigate(route)
    }

    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(visibleState = state, enter = fadeIn(SoraMotion.fade()), exit = fadeOut(SoraMotion.fade())) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(MuzoColors.Scrim)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { ProfilePopup.close() },
            )
        }
        val morph = remember { androidx.compose.animation.core.Animatable(0f) }
        LaunchedEffect(state.targetState) {
            val target = if (state.targetState) 1f else 0f
            if (com.mochyy.mochymusic.ui.utils.AppMotion.enabled) {
                morph.animateTo(
                    target,
                    androidx.compose.animation.core.spring(
                        dampingRatio = com.mochyy.mochymusic.ui.component.ContainerOpenDamping,
                        stiffness = com.mochyy.mochymusic.ui.component.ContainerOpenStiffness,
                    ),
                ) { ProfilePopup.morph = value }
            } else {
                morph.snapTo(target)
                ProfilePopup.morph = target
            }
        }
        var cardBounds by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
        BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
            val wide = maxWidth > 600.dp
            val cardWidth = minOf(320.dp, maxWidth - 32.dp)
            Box(
                Modifier
                    .align(if (wide) Alignment.Center else Alignment.TopEnd)
                    .padding(top = Space.s, end = Space.l, start = Space.l)
                    .onGloballyPositioned { cardBounds = it.boundsInWindow() }
                    .pointerInput(Unit) {
                        var dragged = 0f
                        detectVerticalDragGestures(
                            onDragStart = { dragged = 0f },
                            onVerticalDrag = { _, dy -> dragged += dy },
                            onDragEnd = { if (dragged > 48.dp.toPx()) ProfilePopup.close() },
                        )
                    }
                    .graphicsLayer {
                        val p = morph.value.coerceIn(0f, 1.2f)
                        val to = cardBounds
                        if (to == null || to.width <= 0f || to.height <= 0f) {
                            alpha = 0f
                            return@graphicsLayer
                        }
                        // no avatar to grow from: the top-end corner, where the avatar usually is, never the centre
                        val avatar = 40.dp.toPx()
                        val from = ProfilePopup.anchor?.takeIf { ProfilePopup.usable(it) }
                            ?: androidx.compose.ui.geometry.Rect(to.right - avatar, to.top, to.right, to.top + avatar)
                        val sx = from.width / to.width
                        val sy = from.height / to.height
                        scaleX = sx + (1f - sx) * p
                        scaleY = sy + (1f - sy) * p
                        transformOrigin = TransformOrigin(0f, 0f)
                        translationX = (from.left - to.left) * (1f - p)
                        translationY = (from.top - to.top) * (1f - p)
                        alpha = (p * 3f).coerceIn(0f, 1f)
                        shape = RoundedCornerShape(lerpDp((from.width / 2f).toDp(), 24.dp, p.coerceIn(0f, 1f)))
                        clip = true
                    },
            ) {
                Column(
                    modifier = Modifier
                        .width(cardWidth)
                        .graphicsLayer { alpha = ((morph.value - 0.55f) / 0.45f).coerceIn(0f, 1f) }
                        .clip(RoundedCornerShape(24.dp))
                        // the popup itself is glass now: liquid or acrylic per the app's
                        // material setting, a flat field only when glass is off entirely
                        .lightweightGlass(RoundedCornerShape(24.dp), MuzoColors.Field)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                        .padding(vertical = Space.l),
                ) {
                    val signedIn = token != null
                    // the header: avatar, name, @handle; signed in, it opens your Muzo profile
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Space.s)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(enabled = signedIn && user?.username != null, role = androidx.compose.ui.semantics.Role.Button) {
                                user?.username?.let { go(com.mochyy.mochymusic.ui.screens.muzo.muzoProfileRoute(it)) }
                            }
                            .padding(horizontal = Space.s, vertical = 8.dp),
                    ) {
                        MuzoAvatar(user?.avatar_url ?: user?.avatar ?: profile?.avatarUrl ?: localPicture.ifBlank { null }, 48.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                profile?.name?.ifBlank { null } ?: user?.name?.ifBlank { null } ?: user?.username ?: stringResource(R.string.sora_popup_guest),
                                color = MuzoColors.Text,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            user?.username?.let {
                                Text("@$it", color = MuzoColors.Muted, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    if (!signedIn) {
                        Spacer(Modifier.height(10.dp))
                        Box(Modifier.fillMaxWidth().padding(horizontal = Space.l)) {
                            MuzoPillButton(stringResource(R.string.sora_popup_sign_in), true, { go(YouTubeSyncRoute) }, Modifier.fillMaxWidth())
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Box(Modifier.fillMaxWidth().padding(horizontal = Space.l).height(1.dp).background(MuzoColors.Raised))
                    Spacer(Modifier.height(6.dp))
                    val rows = buildList<Triple<Int, Int, () -> Unit>> {
                        add(Triple(R.drawable.person, R.string.sora_popup_profile) {
                            val name = user?.username
                            if (name != null) go(com.mochyy.mochymusic.ui.screens.muzo.muzoProfileRoute(name)) else go("settings")
                        })
                        if (signedIn) add(Triple(R.drawable.chat_msg, R.string.sora_popup_messages) { go(MuzoFriendsRoute) })
                        if (!listenInBar) add(Triple(R.drawable.connect_people, R.string.ported_listen_together) { go("listen_together") })
                        add(Triple(R.drawable.settings, R.string.settings) { go("mochy_settings") })
                        add(Triple(R.drawable.person, R.string.sora_popup_device_profile) { go("settings") })
                    }
                    Column(Modifier.fillMaxWidth().padding(horizontal = Space.s)) {
                        rows.forEachIndexed { i, (icon, label, action) ->
                            // each row fades in a little after the one above as the card opens (snaps with motion off)
                            PopupRow(icon, label, action, Modifier.graphicsLayer {
                                alpha = ((morph.value - 0.6f - i * 0.05f) / 0.3f).coerceIn(0f, 1f)
                            })
                        }
                    }
                }
            }
        }
    }
}

/** one popup entry: a 56 dp full-width row, 20 dp icon and a bodyLarge label, pressing in slightly */
@Composable
private fun PopupRow(icon: Int, label: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .pressDepth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
            .padding(horizontal = Space.m),
    ) {
        Icon(painterResource(icon), null, tint = MuzoColors.Text, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(16.dp))
        Text(stringResource(label), color = MuzoColors.Text, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private fun lerpDp(a: androidx.compose.ui.unit.Dp, b: androidx.compose.ui.unit.Dp, t: Float) = a + (b - a) * t

@Composable
fun profilePopupBackdropBlur(): Modifier =
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
        Modifier.graphicsLayer {
            val p = ProfilePopup.morph.coerceIn(0f, 1f)
            val radius = (32f * p).dp.toPx()
            renderEffect = if (p > 0f) androidx.compose.ui.graphics.BlurEffect(radius, radius, androidx.compose.ui.graphics.TileMode.Decal) else null
        }
    } else {
        Modifier.drawWithContent {
            drawContent()
            val p = ProfilePopup.morph.coerceIn(0f, 1f)
            if (p > 0f) drawRect(Color.Black.copy(alpha = 0.6f * p))
        }
    }
