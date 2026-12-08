// MuzoOwnProfileParts.kt
// Pieces only your own Muzo profile shows: the avatar with a camera badge (photo picker -> PUT /api/user/avatar, a
// progress ring while it uploads, a crossfade to the new photo), a full-screen avatar viewer, and Log out with a confirm.
// Colours from MuzoColors / MuzoThreads, motion from muzoEase (snaps when motion is turned down); no literals here.

package com.mochyy.mochymusic.ui.screens.muzo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.navigation.NavController
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.muzo.MuzoAuthService
import com.mochyy.mochymusic.muzo.MuzoSocialService
import com.mochyy.mochymusic.muzo.clearMuzoSession
import com.mochyy.mochymusic.muzo.muzoCachedUser
import com.mochyy.mochymusic.muzo.saveMuzoUser
import com.mochyy.mochymusic.ui.component.TopToaster
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

/** the picked image as a JPEG (quality 88) whose longest edge is at most 1024 px, or null when it can't be read */
internal suspend fun muzoAvatarJpeg(context: Context, uri: Uri): ByteArray? = withContext(Dispatchers.IO) {
    runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val longest = maxOf(bounds.outWidth, bounds.outHeight)
        if (longest <= 0) return@runCatching null
        var sample = 1
        while (longest / (sample * 2) >= 1024) sample *= 2
        val decoded = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return@runCatching null
        val edge = maxOf(decoded.width, decoded.height)
        val scaled = if (edge > 1024) {
            val f = 1024f / edge
            Bitmap.createScaledBitmap(decoded, (decoded.width * f).toInt().coerceAtLeast(1), (decoded.height * f).toInt().coerceAtLeast(1), true)
        } else decoded
        ByteArrayOutputStream().use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 88, out)
            out.toByteArray()
        }
    }.getOrNull()
}

/**
 * Your avatar: tap to view it full screen, the camera badge to pick a new photo. While it uploads a ring sits over it;
 * the new photo crossfades in. onUploaded gets the server's new URL.
 */
@Composable
internal fun MuzoOwnAvatar(url: String?, navController: NavController, onUploaded: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var uploading by remember { mutableStateOf(false) }
    var viewing by remember { mutableStateOf(false) }
    val failed = stringResource(R.string.muzo_photo_unreadable)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null || uploading) return@rememberLauncherForActivityResult
        uploading = true
        scope.launch {
            val bytes = muzoAvatarJpeg(context, uri)
            if (bytes == null) {
                TopToaster.error(failed)
            } else {
                when (val l = MuzoSocialService.uploadAvatar(context, bytes, "image/jpeg").orSignIn(navController)) {
                    is MuzoLoad.Ready -> {
                        onUploaded(l.value)
                        // the home popup reads the cached account, so it shows the new photo too
                        muzoCachedUser(context)?.let { saveMuzoUser(context, it.copy(avatar = l.value, avatar_url = l.value)) }
                    }
                    is MuzoLoad.Failed -> TopToaster.error(l.error)
                    MuzoLoad.Loading -> Unit
                }
            }
            uploading = false
        }
    }
    val changeLabel = stringResource(R.string.muzo_change_photo)
    val viewLabel = stringResource(R.string.muzo_view_photo)
    val avatarSource = remember { MutableInteractionSource() }
    val badgeSource = remember { MutableInteractionSource() }
    // the avatar top-start, the 48 dp badge target bottom-end, both inside this box
    Box(Modifier.size(MuzoThreads.Avatar + 16.dp)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.TopStart)
                .size(MuzoThreads.Avatar)
                .muzoPress(avatarSource)
                .clip(CircleShape)
                .clickable(avatarSource, LocalIndication.current, enabled = !url.isNullOrBlank(), role = Role.Image, onClickLabel = viewLabel) { viewing = true },
        ) {
            Crossfade(targetState = url, animationSpec = muzoEase(), label = "muzoOwnAvatar") { u ->
                MuzoAvatar(u, MuzoThreads.Avatar)
            }
            AnimatedVisibility(visible = uploading, enter = fadeIn(muzoEase(MuzoMotion.Fast)), exit = fadeOut(muzoEase(MuzoMotion.Fast))) {
                Box(Modifier.fillMaxSize().background(MuzoColors.Raised.copy(alpha = 0.6f)), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MuzoColors.Text, strokeWidth = 2.dp, modifier = Modifier.size(28.dp))
                }
            }
        }
        // the camera badge: the whole 48 dp box takes the tap; it draws a 24 dp circle in its centre
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(48.dp)
                .muzoPress(badgeSource)
                .clip(CircleShape)
                .clickable(badgeSource, LocalIndication.current, enabled = !uploading, role = Role.Button, onClickLabel = changeLabel) {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(MuzoThreads.Accent)
                    .border(2.dp, MuzoThreads.OnAccent, CircleShape),
            ) {
                Icon(painterResource(R.drawable.edit), contentDescription = changeLabel, tint = MuzoThreads.OnAccent, modifier = Modifier.size(14.dp))
            }
        }
    }
    if (viewing && !url.isNullOrBlank()) MuzoAvatarViewer(url) { viewing = false }
}

/** the avatar full screen; tap anywhere (or back) to close */
@Composable
internal fun MuzoAvatarViewer(url: String, onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val closeLabel = stringResource(R.string.muzo_close_photo)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(MuzoColors.Raised.copy(alpha = 0.92f))
                .clickable(role = Role.Button, onClickLabel = closeLabel, onClick = onClose),
        ) {
            MuzoArtSquare(url)
        }
    }
}

@Composable
private fun MuzoArtSquare(url: String) {
    Box(Modifier.fillMaxWidth().padding(24.dp).aspectRatio(1f).clip(CircleShape)) {
        coil3.compose.AsyncImage(
            model = url,
            contentDescription = null,
            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/** Log out as a pill: asks first, then signs out with the existing clearMuzoSession and leaves the profile */
@Composable
internal fun MuzoLogOutPill(navController: NavController, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var asking by remember { mutableStateOf(false) }
    ThreadsButton(stringResource(R.string.muzo_log_out), filled = false, onClick = { asking = true }, modifier = modifier)
    if (asking) {
        AlertDialog(
            onDismissRequest = { asking = false },
            title = { Text(stringResource(R.string.muzo_log_out_title)) },
            text = { Text(stringResource(R.string.muzo_log_out_body)) },
            confirmButton = {
                TextButton(onClick = {
                    asking = false
                    scope.launch {
                        clearMuzoSession(context)
                        navController.navigateUp()
                    }
                }) { Text(stringResource(R.string.muzo_log_out), color = MuzoColors.Danger) }
            },
            dismissButton = { TextButton(onClick = { asking = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}
