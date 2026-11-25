package com.mochyy.mochymusic.ui.screens.profile

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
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
import com.mochyy.mochymusic.ui.component.liquid.lightweightLiquidGlass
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

    fun open() {
        visible.targetState = true
    }

    fun close() {
        visible.targetState = false
    }
}

@Composable
fun ProfilePopupHost(navController: NavController) {
    val state = ProfilePopup.visible
    if (!state.currentState && !state.targetState) return
    val context = LocalContext.current
    val token by remember(context) { MuzoSession.tokenFlow(context) }.collectAsState(MuzoSession.token(context))
    var user by remember { mutableStateOf<MuzoAuthService.MuzoUser?>(null) }
    var profile by remember { mutableStateOf<MuzoProfile?>(null) }
    val (localPicture) = rememberPreference(ProfilePicUriKey, "")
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
        BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
            val wide = maxWidth > 600.dp
            AnimatedVisibility(
                visibleState = state,
                enter = scaleIn(SoraMotion.move(), initialScale = 0.92f, transformOrigin = TransformOrigin(if (wide) 0.5f else 0.92f, 0f)) + fadeIn(SoraMotion.fade()),
                exit = scaleOut(SoraMotion.move(), targetScale = 0.92f, transformOrigin = TransformOrigin(if (wide) 0.5f else 0.92f, 0f)) + fadeOut(SoraMotion.fade()),
                modifier = Modifier
                    .align(if (wide) Alignment.Center else Alignment.TopCenter)
                    .padding(12.dp),
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 340.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        // the popup itself is glass now: liquid or acrylic per the app's
                        // material setting, a flat field only when glass is off entirely
                        .lightweightLiquidGlass(RoundedCornerShape(28.dp), MuzoColors.Field)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                        .padding(vertical = 16.dp),
                ) {
                    val signedIn = token != null
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                    ) {
                        MuzoAvatar(profile?.avatarUrl ?: user?.avatar_url ?: user?.avatar ?: localPicture.ifBlank { null }, 56.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                profile?.name?.ifBlank { null } ?: user?.name?.ifBlank { null } ?: user?.username ?: stringResource(R.string.sora_popup_guest),
                                color = MuzoColors.Text,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            user?.username?.let {
                                Text("@$it", color = MuzoColors.Muted, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    if (signedIn) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp)) {
                            PopupStat(profile?.followers, R.string.muzo_stat_followers, Modifier.weight(1f))
                            PopupStat(profile?.following, R.string.muzo_stat_following, Modifier.weight(1f))
                            PopupStat(profile?.playlistCount, R.string.muzo_stat_playlists, Modifier.weight(1f))
                            PopupStat(profile?.friends, R.string.muzo_stat_friends, Modifier.weight(1f))
                        }
                    } else {
                        Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
                            MuzoPillButton(stringResource(R.string.sora_popup_sign_in), true, { go(YouTubeSyncRoute) }, Modifier.fillMaxWidth())
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    PopupRow(R.drawable.person, R.string.sora_popup_profile) {
                        val name = user?.username
                        if (name != null) go(com.mochyy.mochymusic.ui.screens.muzo.muzoProfileRoute(name)) else go("settings")
                    }
                    if (signedIn) {
                        PopupRow(R.drawable.group_outlined, R.string.sora_popup_friends) { go(MuzoFriendsRoute) }
                        PopupRow(R.drawable.chat_msg, R.string.sora_popup_messages) { go(MuzoFriendsRoute) }
                    }
                    PopupRow(R.drawable.connect_people, R.string.ported_listen_together) { go("listen_together") }
                    PopupRow(R.drawable.settings, R.string.settings) { go("mochy_settings") }
                    PopupRow(R.drawable.person, R.string.sora_popup_device_profile) { go("settings") }
                    if (signedIn) PopupRow(R.drawable.logout, R.string.sora_popup_account) { go(YouTubeSyncRoute) }
                }
            }
        }
    }
}

@Composable
private fun PopupStat(value: Int?, label: Int, modifier: Modifier = Modifier) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        Text(value?.toString() ?: "–", color = MuzoColors.Text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Text(stringResource(label), color = MuzoColors.Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun PopupRow(icon: Int, label: Int, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .pressDepth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp),
    ) {
        Box(Modifier.size(32.dp).clip(CircleShape).background(MuzoColors.Raised), contentAlignment = Alignment.Center) {
            Icon(painterResource(icon), null, tint = MuzoColors.Text, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(stringResource(label), color = MuzoColors.Text, fontSize = 16.sp, modifier = Modifier.weight(1f))
        Icon(painterResource(R.drawable.navigate_next), null, tint = MuzoColors.Muted, modifier = Modifier.size(16.dp))
    }
}
