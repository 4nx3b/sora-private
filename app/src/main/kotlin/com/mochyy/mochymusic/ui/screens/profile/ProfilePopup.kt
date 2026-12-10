package com.mochyy.mochymusic.ui.screens.profile

// The home profile menu: a small, solid dropdown that drops from the avatar in the top-end corner, like the Muzo app's
// account menu. Opaque Raised card (20 dp corners, soft shadow), a header with avatar, name and @handle, then 48 dp rows.
// Open: fade + scale 0.92 -> 1 over 180 ms from the top-end corner; close: fade + scale to 0.96 over 120 ms; snaps with
// motion off. No glass and no backdrop blur.

import com.mochyy.mochymusic.ui.theme.Space
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.draw.drawWithContent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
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
import androidx.compose.material3.Surface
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.constants.ProfilePicUriKey
import com.mochyy.mochymusic.muzo.MuzoAuthService
import com.mochyy.mochymusic.muzo.MuzoProfile
import com.mochyy.mochymusic.muzo.MuzoSession
import com.mochyy.mochymusic.muzo.MuzoSocialService
import com.mochyy.mochymusic.muzo.muzoCachedUser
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

    /** 0 closed .. 1 open; other code reads it */
    internal var morph by androidx.compose.runtime.mutableFloatStateOf(0f)

    private var lastAnchor: androidx.compose.ui.geometry.Rect? = null

    internal fun usable(rect: androidx.compose.ui.geometry.Rect?): Boolean =
        rect != null && rect.width > 1f && rect.height > 1f && rect.left >= 0f && rect.top >= 0f

    /** [anchor] is the tapped avatar in window coordinates (kept for callers; the menu always drops from the top end) */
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

private val MenuEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
private const val OpenMs = 180
private const val CloseMs = 120

@Composable
fun ProfilePopupHost(navController: NavController) {
    val state = ProfilePopup.visible
    if (!state.currentState && !state.targetState && ProfilePopup.morph == 0f) return
    val context = LocalContext.current
    val token by remember(context) { MuzoSession.tokenFlow(context) }.collectAsState(MuzoSession.token(context))
    var user by remember { mutableStateOf<MuzoAuthService.MuzoUser?>(null) }
    var profile by remember { mutableStateOf<MuzoProfile?>(null) }
    val (localPicture) = rememberPreference(ProfilePicUriKey, "")
    // Listen together already in the navigation bar: the menu doesn't repeat it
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

    val motion = com.mochyy.mochymusic.ui.utils.AppMotion.enabled
    val progress = remember { Animatable(0f) }
    // Glasmio's spring morph (ui/screens/profile/motion): the card grows out of the avatar and folds back into it.
    // With motion off, or before the card has been measured, the plain fade below is used.
    val morphMotion = remember { com.mochyy.mochymusic.ui.screens.profile.motion.PopupMorphMotion() }
    var morphFrame by remember { mutableStateOf<com.mochyy.mochymusic.ui.screens.profile.motion.PopupMorphFrame?>(null) }
    var cardRect by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    val density = androidx.compose.ui.platform.LocalDensity.current.density
    LaunchedEffect(state.targetState, motion, cardRect) {
        val target = if (state.targetState) 1f else 0f
        val card = cardRect
        if (!motion || card == null || card.width <= 0f || card.height <= 0f) {
            morphFrame = null
            if (motion) {
                progress.animateTo(
                    target,
                    if (state.targetState) tween(OpenMs, easing = MenuEase) else tween(CloseMs, easing = MenuEase),
                ) { ProfilePopup.morph = value }
            } else {
                progress.snapTo(target)
            }
            ProfilePopup.morph = target
            return@LaunchedEffect
        }
        if (!morphMotion.initialized) {
            val a = ProfilePopup.anchor?.takeIf { it.width > 0f && it.height > 0f }
                ?: androidx.compose.ui.geometry.Rect(card.right - 40f * density, card.top - 48f * density, card.right, card.top - 8f * density)
            morphMotion.initialize(
                com.mochyy.mochymusic.ui.screens.profile.motion.MorphRect(a.left, a.top, a.right, a.bottom),
                com.mochyy.mochymusic.ui.screens.profile.motion.MorphRect(card.left, card.top, card.right, card.bottom),
                20f * density,
                density,
            )
        }
        morphMotion.retarget(state.targetState)
        morphFrame = morphMotion.frame
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val settled = morphMotion.advanceBy((now - last) / 1_000_000_000f)
            last = now
            morphFrame = morphMotion.frame
            // the page behind blurs with the card's content progress
            ProfilePopup.morph = morphMotion.frame.contentProgress
            if (settled) break
        }
        ProfilePopup.morph = target
    }

    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visibleState = state,
            enter = fadeIn(tween(OpenMs, easing = MenuEase)),
            exit = fadeOut(tween(CloseMs, easing = MenuEase)),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(MuzoColors.Scrim)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { ProfilePopup.close() },
            )
        }
        BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
            val cardWidth = minOf(264.dp, maxWidth - 32.dp)
            val opening = state.targetState
            Surface(
                // frosted over the blurred page: Raised at 82% with a hairline edge (reference card: #202020, ~263 dp wide)
                color = MuzoColors.Raised.copy(alpha = 0.82f),
                shape = RoundedCornerShape(20.dp),
                shadowElevation = 4.dp,
                border = androidx.compose.foundation.BorderStroke(1.dp, MuzoColors.Divider),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 32.dp, end = 36.dp)
                    .width(cardWidth)
                    // resting bounds, measured before the morph transform below
                    .onGloballyPositioned { cardRect = it.boundsInWindow() }
                    .graphicsLayer {
                        val f = morphFrame
                        val c = cardRect
                        if (f != null && c != null && c.width > 0f && c.height > 0f) {
                            val sx = (f.bounds.width / c.width).coerceAtLeast(0.001f)
                            val sy = (f.bounds.height / c.height).coerceAtLeast(0.001f)
                            transformOrigin = TransformOrigin(0f, 0f)
                            scaleX = sx
                            scaleY = sy
                            translationX = f.bounds.left - c.left
                            translationY = f.bounds.top - c.top
                            shape = RoundedCornerShape((f.radiusX / sx).coerceAtLeast(0f))
                            clip = true
                            alpha = 1f
                        } else {
                            val p = progress.value.coerceIn(0f, 1f)
                            val from = if (opening) 0.92f else 0.96f
                            alpha = p
                            scaleX = from + (1f - from) * p
                            scaleY = from + (1f - from) * p
                            transformOrigin = TransformOrigin(1f, 0f)
                        }
                    }
                    .pointerInput(Unit) {
                        var dragged = 0f
                        detectVerticalDragGestures(
                            onDragStart = { dragged = 0f },
                            onVerticalDrag = { _, dy -> dragged += dy },
                            onDragEnd = { if (dragged > 48.dp.toPx()) ProfilePopup.close() },
                        )
                    }
                    // taps on the card stay on the card
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
            ) {
                Column(Modifier.graphicsLayer { alpha = morphFrame?.contentProgress ?: 1f }.padding(vertical = 8.dp)) {
                    val signedIn = token != null
                    val username = user?.username?.takeIf { it.isNotBlank() }
                    // header: avatar, name, @handle; signed in, it opens your Muzo profile
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp)
                            .clip(RoundedCornerShape(12.dp))
                            // signed in: your Muzo profile; signed out: the Muzo sign-in
                            .clickable(role = Role.Button) {
                                if (signedIn && username != null) go(com.mochyy.mochymusic.ui.screens.muzo.muzoProfileRoute(username))
                                else go(YouTubeSyncRoute)
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        MuzoAvatar(user?.avatar_url ?: user?.avatar ?: profile?.avatarUrl ?: localPicture.ifBlank { null }, 40.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                profile?.name?.ifBlank { null } ?: user?.name?.ifBlank { null } ?: username ?: stringResource(R.string.sora_popup_guest),
                                color = MuzoColors.Text,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            username?.let {
                                Text("@$it", color = MuzoColors.Muted, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    if (!signedIn) {
                        Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                            MuzoPillButton(stringResource(R.string.sora_popup_sign_in), true, { go(YouTubeSyncRoute) }, Modifier.fillMaxWidth())
                        }
                    }
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                            .height(1.dp)
                            .background(MuzoColors.Divider),
                    )
                    // the reference's rows (Recently played, Notifications, Settings), plus Messages, which stays
                    if (signedIn) MenuRow(R.drawable.chat_msg, R.string.sora_popup_messages) { go(MuzoFriendsRoute) }
                    MenuRow(R.drawable.history, R.string.recently_played) { go("history") }
                    // Sora has no notifications screen: this opens Android's notification settings for the app
                    MenuRow(R.drawable.notification, R.string.sora_popup_notifications) {
                        ProfilePopup.close()
                        runCatching {
                            context.startActivity(
                                android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                    .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName)
                                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
                            )
                        }
                    }
                    MenuRow(R.drawable.settings, R.string.settings) { go("mochy_settings") }
                }
            }
        }
    }
}

/** one menu entry: at least 48 dp, a 22 dp icon, a bodyLarge label and a 12 dp ripple inset 4 dp */
@Composable
private fun MenuRow(icon: Int, label: Int, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
            .heightIn(min = 48.dp)
            .pressDepth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp),
    ) {
        Icon(painterResource(icon), null, tint = MuzoColors.Text, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(16.dp))
        Text(stringResource(label), color = MuzoColors.Text, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * MainActivity applies this to the page behind the menu: a 32 dp blur that follows the open/close progress (API 31+), a
 * dark dim below that. It always applies while the menu is open, independent of the Element blur switch: gating it on
 * that switch left users with Element blur off seeing no blur at all.
 */
@Composable
fun profilePopupBackdropBlur(): Modifier {
    return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
        Modifier.graphicsLayer {
            val p = ProfilePopup.morph.coerceIn(0f, 1f)
            val radius = (32f * p).dp.toPx()
            renderEffect = if (p > 0f) androidx.compose.ui.graphics.BlurEffect(radius, radius, androidx.compose.ui.graphics.TileMode.Decal) else null
        }
    } else {
        Modifier.drawWithContent {
            drawContent()
            val p = ProfilePopup.morph.coerceIn(0f, 1f)
            if (p > 0f) drawRect(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.6f * p))
        }
    }
}
