// MuzoThreadsParts.kt
// Threads-style pieces for the Muzo profile: the top (name, handle, avatar, bio, counts), equal outlined buttons, and tabs.
// Colours and type come from MuzoThreads (MuzoSocialStyle.kt); no literals here.

package com.mochyy.mochymusic.ui.screens.muzo

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

// bio and extra (links · interests) arrive already chosen by muzoShownField: the server's value, which everyone sees, or
// on your own profile this device's copy when the server has none

/** name and handle on the left, the avatar on the right, then the bio, the links and interests line, and a muted counts line */
@Composable
internal fun ThreadsProfileTop(name: String, handle: String, avatarUrl: String?, bio: String, counts: String, extra: String = "") {
    Column(Modifier.fillMaxWidth().padding(horizontal = MuzoGutter)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(name, style = MuzoThreads.Name, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                Text(handle, style = MuzoThreads.Handle, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(12.dp))
            MuzoAvatar(avatarUrl, MuzoThreads.Avatar)
        }
        if (bio.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Text(bio, style = MuzoThreads.Body)
        }
        if (extra.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(extra, style = MuzoThreads.Handle, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(12.dp))
        Text(counts, style = MuzoThreads.Handle, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** a 36 dp outlined button with a 48 dp touch target; filled white (with a near-black label) for Follow */
@Composable
internal fun ThreadsButton(text: String, filled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(MuzoThreads.ButtonRadius)
    // 150 ms fill crossfade; animator scale 0 (calm motion) makes it jump
    val fill by animateColorAsState(if (filled) MuzoThreads.Accent else Color.Transparent, tween(150), label = "threadsButtonFill")
    val label by animateColorAsState(if (filled) MuzoThreads.OnAccent else MuzoThreads.Text, tween(150), label = "threadsButtonLabel")
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.height(48.dp).clickable(role = Role.Button, onClick = onClick),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(MuzoThreads.ButtonHeight)
                .clip(shape)
                .background(fill)
                .border(1.dp, if (filled) MuzoThreads.Accent else MuzoThreads.ControlOutline, shape),
        ) {
            Text(text, style = MuzoThreads.Button, color = label, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** equal-width tabs with a 2 dp underline on the selected one and a 1 dp divider under the row */
@Composable
internal fun ThreadsTabs(labels: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth()) {
            labels.forEachIndexed { i, text ->
                val on = i == selected
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f).selectable(selected = on, role = Role.Tab, onClick = { onSelect(i) }),
                ) {
                    Text(
                        text,
                        style = MuzoThreads.Tab,
                        color = if (on) MuzoThreads.Text else MuzoThreads.Muted,
                        maxLines = 1,
                        modifier = Modifier.padding(vertical = 14.dp),
                    )
                    Box(Modifier.fillMaxWidth().height(2.dp).background(if (on) MuzoThreads.Accent else Color.Transparent))
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = MuzoThreads.Outline)
    }
}
