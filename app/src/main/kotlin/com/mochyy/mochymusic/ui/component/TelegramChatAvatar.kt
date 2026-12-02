package com.mochyy.mochymusic.ui.component

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import coil3.compose.AsyncImage
import com.mochyy.mochymusic.telegram.TelegramChannel
import com.mochyy.mochymusic.telegram.TelegramClient
import com.mochyy.mochymusic.telegram.TgStrippedJpeg
import com.mochyy.mochymusic.ui.screens.muzo.MuzoColors
import java.io.File

@Composable
fun TelegramChatAvatar(channel: TelegramChannel, size: Dp, modifier: Modifier = Modifier) {
    val preview = remember(channel.chatId) {
        channel.photoMinithumbnail?.let { bytes ->
            val jpeg = TgStrippedJpeg.reconstruct(bytes) ?: bytes
            runCatching { BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size)?.asImageBitmap() }.getOrNull()
        }
    }
    var path by remember(channel.chatId) { mutableStateOf<String?>(null) }
    LaunchedEffect(channel.chatId) {
        path = TelegramClient.downloadChatPhotoFile(channel.chatId)
    }
    Box(modifier.size(size).clip(CircleShape).background(MuzoColors.Raised)) {
        preview?.let { Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize()) }
        path?.let { AsyncImage(model = File(it), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize()) }
    }
}
