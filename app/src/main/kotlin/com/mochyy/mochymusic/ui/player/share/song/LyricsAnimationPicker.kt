// LyricsAnimationPicker.kt
// The lyrics animation for this share, as one row of chips placed right above the live preview (editor page
// and card page), so each tap is seen at once below it. A pick changes only session.lyricsLook; the global
// LyricsMotionStyleKey is never written.

package com.mochyy.mochymusic.ui.player.share.song

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.constants.LyricsMotionStyle
import com.mochyy.mochymusic.lyrics.CustomLyricsStyles

/** the built-in styles the share offers: every entry, in enum order; Accompanist needs API 29 like the lyrics page */
internal fun shareAnimationStyles(sdk: Int): List<LyricsMotionStyle> =
    LyricsMotionStyle.entries.filter { it != LyricsMotionStyle.ACCOMPANIST || sdk >= 29 }

@Composable
internal fun LyricsAnimationPicker(session: SongShareSession, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val look = session.lyricsLook
    // re-read when the look changes, so a style saved on the Select styles page shows up here too
    val custom = remember(look) { CustomLyricsStyles.all(context) }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.song_share_lyrics_animation),
            color = Color.White,
            style = MaterialTheme.typography.titleSmall,
        )
        // scrolls sideways inside itself, so the sheet never does at phone width
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            shareAnimationStyles(android.os.Build.VERSION.SDK_INT).forEach { style ->
                AnimationChip(
                    label = stringResource(com.mochyy.mochymusic.ui.screens.gesture.lyricStyleNameRes(style)),
                    selected = look.customStyle == null && look.motionStyle == style,
                ) {
                    session.lyricsLook = session.lyricsLook.copy(motionStyle = style, customStyle = null)
                    session.lyricsLookPicked = true
                }
            }
            custom.forEach { style ->
                AnimationChip(label = style.name, selected = look.customStyle?.id == style.id) {
                    session.lyricsLook = session.lyricsLook.copy(customStyle = style)
                    session.lyricsLookPicked = true
                }
            }
        }
    }
}

@Composable
private fun AnimationChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = Modifier
            .heightIn(min = 44.dp)
            .clip(shape)
            .background(if (selected) Color.White else Color.White.copy(alpha = 0.14f))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = if (selected) Color(0xFF111111) else Color.White,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
        )
    }
}
