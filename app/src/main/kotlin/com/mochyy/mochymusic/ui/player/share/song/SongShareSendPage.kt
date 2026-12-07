// SongShareSendPage.kt

package com.mochyy.mochymusic.ui.player.share.song

import com.mochyy.mochymusic.ui.theme.Space
import android.content.Context
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.media3.datasource.DataSource
import androidx.media3.transformer.ExportException
import com.mochyy.mochymusic.LocalPlayerConnection
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.ui.component.PopupSheetState
import com.mochyy.mochymusic.ui.component.SheetPillButton
import com.mochyy.mochymusic.ui.player.menu.MenuRowSurface
import com.mochyy.mochymusic.ui.player.share.ShareMuted
import com.mochyy.mochymusic.ui.player.share.song.export.ShareApp
import com.mochyy.mochymusic.ui.player.share.song.export.ShareEncoders
import com.mochyy.mochymusic.ui.player.share.song.export.ShareFrameRates
import com.mochyy.mochymusic.ui.player.share.song.export.ShareThermal
import com.mochyy.mochymusic.ui.player.share.song.export.shareConfirmed
import com.mochyy.mochymusic.ui.player.share.song.export.shareMayEncode
import com.mochyy.mochymusic.ui.player.share.song.export.ShareCodec
import com.mochyy.mochymusic.ui.player.share.song.export.ShareCodecSupport
import com.mochyy.mochymusic.ui.player.share.song.export.codecSelectable
import com.mochyy.mochymusic.ui.player.share.song.export.keepCodecOnChange
import com.mochyy.mochymusic.ui.player.share.song.export.forcedHevc4k
import com.mochyy.mochymusic.ui.player.share.song.export.shareAutoBitrate
import com.mochyy.mochymusic.ui.player.share.song.export.shareEffectiveBitrate
import com.mochyy.mochymusic.ui.player.share.song.export.ShareExportJob
import com.mochyy.mochymusic.ui.player.share.song.export.ShareQuality
import com.mochyy.mochymusic.ui.player.share.song.export.ShareRequest
import com.mochyy.mochymusic.ui.player.share.song.export.ShareTheme
import com.mochyy.mochymusic.ui.player.share.song.export.exportAndShare
import com.mochyy.mochymusic.ui.player.share.song.export.installedPackage
import com.mochyy.mochymusic.ui.player.share.song.export.sendTo
import com.mochyy.mochymusic.ui.player.share.song.export.takesSticker
import com.mochyy.mochymusic.ui.theme.InterFontFamily
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.FileNotFoundException
import java.io.IOException
import com.mochyy.mochymusic.ui.component.RemoteFocus
import com.mochyy.mochymusic.ui.component.sheetHandleRoom
import androidx.compose.foundation.horizontalScroll

// "Share to": the finished picture, the three apps, and export and share for everything else
internal fun PopupSheetState.showSendPage(session: SongShareSession) {
    val popup = this
    val send = SendState(session)
    show(
        buttonBar = { SendButton(send) },
        // leaving the page stops an export that's still running
        onClosed = send::cancel,
    ) {
        SendContent(send, live = popup.rememberIsFront())
    }
}

// one export at a time, shared by the page and its button
@Stable
private class SendState(val session: SongShareSession) {
    var quality by mutableStateOf<ShareQuality?>(null)
    var job by mutableStateOf<ShareExportJob?>(null)
    var progress by mutableFloatStateOf(0f)
    var note by mutableStateOf<Int?>(null)
    // reruns the last failed export; set only after a failure
    var retry by mutableStateOf<(() -> Unit)?>(null)
    var scope: CoroutineScope? = null
    var context: Context? = null
    var theme: ShareTheme? = null
    var songSource: DataSource.Factory? = null
    private var running: Job? = null

    val working: Boolean get() = job != null

    fun start(work: suspend ShareRequest.() -> Int?) {
        if (working) return
        val scope = scope ?: return
        val request = ShareRequest(
            context = context ?: return,
            session = session,
            theme = theme ?: return,
            quality = quality ?: ShareQuality.FullHd,
            songSource = songSource ?: return,
            job = ShareExportJob(),
        )
        job = request.job
        note = null
        retry = null
        // the song stops while the export reads it, so the two don't fight over the phone, and stays stopped once it's handed to another app
        val wasPlaying = session.previewWanted
        session.previewWanted = false
        running = scope.launch {
            var handedOff = false
            try {
                note = request.work()
                handedOff = true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                // kept in release builds, where timber logs nothing
                Log.e("SongShare", "Share export failed", e)
                note = if (e.isConnectionProblem()) R.string.song_share_failed else R.string.song_share_failed_retry
                // the same export again, offered as 'Retry at 60 fps' when a high rate failed
                retry = { start(work) }
            } finally {
                job = null
                if (!handedOff) session.previewWanted = wasPlaying
            }
        }
    }

    fun cancel() {
        job?.cancelled = true
        running?.cancel()
    }
}

// only a failure to load something is worth blaming on the connection; a picture is made entirely on the phone
private fun Throwable.isConnectionProblem(): Boolean = generateSequence(this) { it.cause }.any { cause ->
    cause is IOException && cause !is FileNotFoundException ||
        cause is ExportException && cause.errorCode in ExportException.ERROR_CODE_IO_UNSPECIFIED..ExportException.ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE
}

@Composable
private fun SendContent(send: SendState, live: Boolean) {
    val session = send.session
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val playerConnection = LocalPlayerConnection.current
    // made once: each one builds its own http client
    val songSource = remember(playerConnection) { playerConnection?.service?.shareDataSourceFactory() }
    val video = session.isVideo
    SideEffect {
        send.scope = scope
        send.context = context
        send.theme = ShareTheme(colors, typography)
        send.songSource = songSource
    }
    // the sharpest the phone can make: 4k pictures always, 4k video when its encoder takes it
    // 4K is offered whenever an encoder takes the size at some rate; an unconfirmed rate shows a note instead of hiding
    val canUltraHd = remember(video, send.session.exportCodec) {
        // H.265 picked: 4K stays on (forced), even if the phone doesn't confirm it
        !video || send.session.exportCodec == ShareCodec.HEVC || ShareFrameRates.any { shareMayEncode(ShareQuality.UltraHd, it) }
    }
    LaunchedEffect(canUltraHd) {
        if (send.quality == null || (!canUltraHd && send.quality == ShareQuality.UltraHd)) {
            send.quality = if (canUltraHd) ShareQuality.UltraHd else ShareQuality.FullHd
        }
    }
    // the export's progress lives off the main thread; it's copied in a few times a second
    LaunchedEffect(send.job) {
        val job = send.job ?: return@LaunchedEffect
        while (true) {
            send.progress = job.progress
            delay(100)
        }
    }
    val previewHeight = (LocalConfiguration.current.screenHeightDp * 0.4f).dp

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(top = sheetHandleRoom())) {
        Text(
            stringResource(R.string.song_share_send_title),
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleLarge,
            letterSpacing = (-0.8).sp,
            color = Color.White,
            modifier = Modifier.padding(top = Space.xs, bottom = 14.dp),
        )
        Box(Modifier.fillMaxWidth().height(previewHeight)) {
            SongSharePreview(
                session = session,
                live = live,
                modifier = Modifier.fillMaxSize(),
                movable = false,
            )
            if (video) {
                PreviewPill(
                    playing = session.previewWanted,
                    enabled = !send.working,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp),
                ) { session.previewWanted = !session.previewWanted }
            }
        }
        // a still background makes a picture; this turns it into a video with the song, the lyrics flowing through the picked lines
        if (!session.hasVideoBackground) {
            Spacer(Modifier.height(14.dp))
            ShareAsVideoRow(session, enabled = !send.working)
        }
        Divider()
        val stickers = !session.isCardOnly && ShareApp.entries.any { it.takesSticker(context) }
        Caption(stringResource(if (stickers) R.string.song_share_send_apps_sticker else R.string.song_share_send_apps))
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            ShareApp.entries.forEach { app ->
                AppTile(app, enabled = !send.working) { send.start { sendTo(app); null } }
            }
        }
        Spacer(Modifier.height(16.dp))
        QualityPicker(send, canUltraHd, video)
        if (video) {
            FrameRatePicker(send)
            val q = send.quality ?: ShareQuality.FullHd
            if (send.session.exportFps > 0 && !shareConfirmed(q, send.session.exportFps)) Caption(stringResource(R.string.song_share_may_not_work))
            if (ShareThermal.hot.value) Caption(stringResource(R.string.song_share_thermal))
            CodecPicker(send)
            BitratePicker(send)
        }
        Divider()
        when {
            send.working -> ExportProgress(send.progress, video)
            send.note != null -> {
                Caption(stringResource(send.note!!))
                // a failed high-rate export gets an obvious next step: same settings, 60 fps
                val again = send.retry
                // H.265 at 4K is forced, so a failure says so and offers the same settings again (the codec never changes)
                val hevc4k = video && send.session.exportCodec == ShareCodec.HEVC && send.quality == ShareQuality.UltraHd
                // retry is only set after a failure, so a successful export's note never shows this
                if (hevc4k && again != null) Caption(stringResource(R.string.song_share_hevc4k_failed))
                if (hevc4k && again != null) {
                    androidx.compose.material3.TextButton(
                        onClick = { again() },
                        modifier = Modifier.heightIn(min = 44.dp),
                    ) { Text(stringResource(R.string.song_share_retry_same)) }
                }
                if (video && again != null && send.session.exportFps > 60) {
                    androidx.compose.material3.TextButton(
                        onClick = {
                            send.session.exportFps = 60
                            again()
                        },
                        modifier = Modifier.heightIn(min = 44.dp),
                    ) { Text(stringResource(R.string.song_share_retry_60)) }
                }
            }
            else -> Caption(stringResource(R.string.song_share_send_or))
        }
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun ShareAsVideoRow(session: SongShareSession, enabled: Boolean) {
    ShareSwitchRow(
        title = stringResource(R.string.song_share_as_video),
        hint = stringResource(R.string.song_share_as_video_hint),
        checked = session.shareAsVideo,
        enabled = enabled,
        onCheckedChange = { on ->
            session.shareAsVideo = on
            // the lyrics play the lines that were picked, unless the part was moved by hand
            if (on && session.pick != null && !session.windowTouched) session.fitWindowToPick()
        },
    )
}

@Composable
private fun SendButton(send: SendState) {
    if (send.working) {
        SheetPillButton(text = stringResource(R.string.song_share_cancel), onClick = send::cancel)
    } else {
        SheetPillButton(
            text = stringResource(R.string.song_share_export_button),
            onClick = { send.start { if (exportAndShare()) R.string.song_share_saved else null } },
        )
    }
}

@Composable
private fun PreviewPill(playing: Boolean, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Text(
        stringResource(if (playing) R.string.song_share_pause else R.string.song_share_preview),
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Bold,
        style = MaterialTheme.typography.labelMedium,
        color = Color.White,
        modifier = modifier
            .graphicsLayer { alpha = if (enabled) 1f else 0.4f }
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.42f))
            .clickable(remember { MutableInteractionSource() }, indication = RemoteFocus, enabled = enabled, onClick = onClick)
            .padding(horizontal = 26.dp, vertical = 7.dp),
    )
}

// the app's own icon from the phone; a missing app shows greyed out and says so
@Composable
private fun AppTile(app: ShareApp, enabled: Boolean, onClick: () -> Unit) {
    val context = LocalContext.current
    val target by produceState<String?>(null, app) { value = withContext(Dispatchers.IO) { app.installedPackage(context) } }
    val icon by produceState<ImageBitmap?>(null, target) {
        val name = target ?: return@produceState
        value = withContext(Dispatchers.IO) {
            runCatching { context.packageManager.getApplicationIcon(name).toBitmap(144, 144).asImageBitmap() }.getOrNull()
        }
    }
    val installed = target != null
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(68.dp)
            .graphicsLayer { alpha = if (installed && enabled) 1f else 0.4f }
            .clickable(remember { MutableInteractionSource() }, indication = RemoteFocus, enabled = installed && enabled, onClick = onClick),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(64.dp).clip(RoundedCornerShape(18.dp)).background(Color.White),
        ) {
            icon?.let { Image(it, contentDescription = null, modifier = Modifier.fillMaxSize()) }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(if (installed) app.label else R.string.song_share_app_missing),
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

// a video is named the way videos are (4k, 1080p); a picture just says which one is sharper
@Composable
private fun QualityPicker(send: SendState, canUltraHd: Boolean, video: Boolean) {
    val labels = if (video) {
        listOf(ShareQuality.UltraHd to R.string.song_share_quality_4k, ShareQuality.FullHd to R.string.song_share_quality_1080)
    } else {
        listOf(ShareQuality.UltraHd to R.string.song_share_quality_best, ShareQuality.FullHd to R.string.song_share_quality_standard)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(Space.s), verticalAlignment = Alignment.CenterVertically) {
        Caption(stringResource(R.string.song_share_quality))
        labels.forEach { (quality, label) ->
            val on = send.quality == quality
            val enabled = !send.working && (quality != ShareQuality.UltraHd || canUltraHd)
            Text(
                stringResource(label),
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                modifier = Modifier
                    .graphicsLayer { alpha = if (enabled) 1f else 0.35f }
                    .clip(CircleShape)
                    .background(if (on) MenuRowSurface else Color.Transparent)
                    .border(1.dp, Color.White.copy(alpha = if (on) 0.5f else 0.15f), CircleShape)
                    .clickable(remember { MutableInteractionSource() }, indication = RemoteFocus, enabled = enabled) { send.quality = quality }
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            )
        }
    }
}

// the video's frame rate: every frame is drawn fresh at that rate (word sync, scroll, everything), so 120 really is 120.
// A rate this phone's encoder can't take at the chosen quality is greyed out, with a note why
@Composable
private fun FrameRatePicker(send: SendState) {
    val session = send.session
    val quality = send.quality ?: ShareQuality.FullHd
    val supported = remember(quality, session.exportCodec) { ShareFrameRates.associateWith { shareMayEncode(quality, it) || forcedHevc4k(session.exportCodec, quality) } }
    // the custom rate's state, hoisted so the chip and the field below both see it
    val customOpen = remember { androidx.compose.runtime.mutableStateOf(false) }
    val customText = remember { androidx.compose.runtime.mutableStateOf("") }
    val customRejected = remember { androidx.compose.runtime.mutableStateOf(false) }
    LaunchedEffect(quality) {
        // checked against the encoder itself, so a custom rate it accepts survives a quality change
        if (session.exportFps == 0 || !(shareMayEncode(quality, session.exportFps) || forcedHevc4k(session.exportCodec, quality))) session.exportFps = ShareEncoders.frameRateFor(quality)
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(top = Space.s)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Space.s),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.horizontalScroll(rememberScrollState()),
        ) {
            Caption(stringResource(R.string.song_share_frame_rate))
            ShareFrameRates.forEach { fps ->
                val on = session.exportFps == fps
                val enabled = !send.working && supported[fps] == true
                Text(
                    stringResource(R.string.song_share_fps, fps),
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    modifier = Modifier
                        .graphicsLayer { alpha = if (enabled) 1f else 0.35f }
                        .clip(CircleShape)
                        .background(if (on) MenuRowSurface else Color.Transparent)
                        .border(1.dp, Color.White.copy(alpha = if (on) 0.5f else 0.15f), CircleShape)
                        .clickable(remember { MutableInteractionSource() }, indication = RemoteFocus, enabled = enabled) { session.exportFps = fps }
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
            // any rate the encoder takes at this quality; it never silently turns into another one
            val custom = session.exportFps !in ShareFrameRates
            Text(
                if (custom) stringResource(R.string.song_share_fps, session.exportFps) else stringResource(R.string.song_share_fps_custom),
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                modifier = Modifier
                    .graphicsLayer { alpha = if (!send.working) 1f else 0.35f }
                    .clip(CircleShape)
                    .background(if (custom) MenuRowSurface else Color.Transparent)
                    .border(1.dp, Color.White.copy(alpha = if (custom) 0.5f else 0.15f), CircleShape)
                    .clickable(remember { MutableInteractionSource() }, indication = RemoteFocus, enabled = !send.working) { customOpen.value = !customOpen.value }
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            )
        }
        if (customOpen.value) {
            androidx.compose.material3.OutlinedTextField(
                value = customText.value,
                onValueChange = { text ->
                    // kept as typed (up to 4 digits) so an out-of-range entry like 2400 is rejected, never cut to 240
                    val digits = text.filter(Char::isDigit).take(4)
                    customText.value = digits
                    val value = digits.toIntOrNull()
                    if (value != null && value in 1..240) {
                        val ok = shareMayEncode(quality, value) || forcedHevc4k(session.exportCodec, quality)
                        customRejected.value = !ok
                        if (ok) session.exportFps = value
                    } else {
                        customRejected.value = digits.isNotEmpty()
                    }
                },
                label = { Text(stringResource(R.string.song_share_fps_field)) },
                singleLine = true,
                enabled = !send.working,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                modifier = Modifier.padding(top = Space.s),
            )
        }
        if (supported.values.any { !it } || customRejected.value) Caption(stringResource(R.string.song_share_fps_unsupported))
    }
}

// one option pill, the same look as the Quality and Frame rate rows
@Composable
private fun SendChip(label: String, on: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Text(
        label,
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Bold,
        style = MaterialTheme.typography.labelMedium,
        color = Color.White,
        modifier = Modifier
            .graphicsLayer { alpha = if (enabled) 1f else 0.35f }
            .clip(CircleShape)
            .background(if (on) MenuRowSurface else Color.Transparent)
            .border(1.dp, Color.White.copy(alpha = if (on) 0.5f else 0.15f), CircleShape)
            .clickable(remember { MutableInteractionSource() }, indication = RemoteFocus, enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp),
    )
}

@Composable
private fun SendRowTitle(text: String) {
    Text(
        text,
        fontFamily = InterFontFamily,
        style = MaterialTheme.typography.labelMedium,
        color = Color.White.copy(alpha = 0.7f),
        modifier = Modifier.padding(bottom = 6.dp),
    )
}

// the video codec: only what this phone can encode and the MP4 muxer takes at this quality and rate; a fallback is said
@Composable
private fun CodecPicker(send: SendState) {
    val session = send.session
    val quality = send.quality ?: ShareQuality.FullHd
    val fps = session.exportFps.takeIf { it > 0 } ?: ShareEncoders.frameRateFor(quality)
    // what the encoder confirms at this size and rate; H.265 at 4K is selectable even when it doesn't (forced)
    val confirmed = remember(quality, fps) {
        ShareCodec.entries.associateWith { ShareCodecSupport.encodes(it, quality.width, quality.height, fps) }
    }
    val supported = remember(quality, fps) {
        ShareCodec.entries.associateWith { codecSelectable(it, quality, confirmed[it] == true) }
    }
    val fellBack = remember { androidx.compose.runtime.mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(supported) {
        val kept = keepCodecOnChange(session.exportCodec, quality, confirmed[session.exportCodec] == true)
        if (kept != session.exportCodec) {
            session.exportCodec = kept
            fellBack.value = true
        }
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(top = Space.s)) {
        SendRowTitle(stringResource(R.string.song_share_codec))
        Row(
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState()),
        ) {
            ShareCodec.entries.forEach { codec ->
                SendChip(codec.label, session.exportCodec == codec, supported[codec] == true && !send.working) {
                    session.exportCodec = codec
                    fellBack.value = false
                }
            }
        }
        when {
            fellBack.value -> Caption(stringResource(R.string.song_share_codec_fell_back))
            forcedHevc4k(session.exportCodec, quality) && confirmed[ShareCodec.HEVC] != true -> Caption(stringResource(R.string.song_share_may_not_work))
            supported.values.any { !it } -> Caption(stringResource(R.string.song_share_codec_unsupported))
        }
        if (session.exportCodec != ShareCodec.H264) Caption(stringResource(R.string.song_share_codec_compat))
    }
}

// the bitrate: Auto (today's value for H.264, lower for more efficient codecs) or a custom value inside the encoder's range
@Composable
private fun BitratePicker(send: SendState) {
    val session = send.session
    val quality = send.quality ?: ShareQuality.FullHd
    val fps = session.exportFps.takeIf { it > 0 } ?: ShareEncoders.frameRateFor(quality)
    val codec = session.exportCodec
    val range = remember(codec) { ShareCodecSupport.bitrateRange(codec) }
    val auto = shareAutoBitrate(ShareEncoders.bitrateFor(quality, fps), codec, range)
    val custom = session.customBitrateBps
    // a custom value stays inside what the encoder takes when the codec changes
    androidx.compose.runtime.LaunchedEffect(range) {
        session.customBitrateBps?.let { v -> session.customBitrateBps = v.coerceIn(range) }
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(top = Space.s)) {
        SendRowTitle(stringResource(R.string.song_share_bitrate))
        Row(
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.horizontalScroll(rememberScrollState()),
        ) {
            SendChip(stringResource(R.string.song_share_bitrate_auto), custom == null, !send.working) {
                session.customBitrateBps = null
            }
            SendChip(stringResource(R.string.song_share_fps_custom), custom != null, !send.working) {
                if (custom == null) session.customBitrateBps = auto.coerceIn(range)
            }
            Text(
                stringResource(R.string.song_share_mbps, shareEffectiveBitrate(custom, auto, range) / 1_000_000),
                fontFamily = InterFontFamily,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
            )
        }
        if (custom != null) {
            val minMbps = (range.first / 1_000_000).coerceAtLeast(1)
            val maxMbps = (range.last / 1_000_000).coerceAtLeast(minMbps + 1)
            androidx.compose.material3.Slider(
                value = (custom / 1_000_000f).coerceIn(minMbps.toFloat(), maxMbps.toFloat()),
                // whole Mbps, never outside what the encoder accepts
                onValueChange = { v -> session.customBitrateBps = ((v + 0.5f).toInt() * 1_000_000).coerceIn(range) },
                valueRange = minMbps.toFloat()..maxMbps.toFloat(),
                enabled = !send.working,
                modifier = Modifier.padding(horizontal = Space.l),
            )
        }
    }
}

@Composable
private fun ExportProgress(progress: Float, video: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Caption(
            if (video) {
                stringResource(R.string.song_share_making_video, (progress * 100).toInt())
            } else {
                stringResource(R.string.song_share_making_picture)
            },
        )
        Spacer(Modifier.height(10.dp))
        Spacer(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = Space.xl)
                .height(6.dp)
                .drawBehind {
                    val radius = CornerRadius(size.height / 2f)
                    drawRoundRect(MenuRowSurface, cornerRadius = radius)
                    drawRoundRect(Color.White, size = Size(size.width * progress.coerceIn(0.02f, 1f), size.height), cornerRadius = radius)
                },
        )
    }
}

@Composable
private fun Caption(text: String) {
    Text(
        text,
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        style = MaterialTheme.typography.bodyMedium,
        color = ShareMuted,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = Space.m),
    )
}

@Composable
private fun Divider() {
    Spacer(
        Modifier
            .padding(horizontal = 6.dp, vertical = 14.dp)
            .fillMaxWidth()
            .height(1.dp)
            .background(Color.White.copy(alpha = 0.1f)),
    )
}
