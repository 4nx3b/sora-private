// MuzoThreadsParts.kt
// Threads-style pieces for the Muzo profile: the top (name, handle, avatar, bio, links/interests, featured, counts), equal
// outlined buttons that press, and tabs with a sliding underline. Colours and type come from MuzoThreads, motion from
// MuzoMotion (MuzoSocialStyle.kt); no literals here.

package com.mochyy.mochymusic.ui.screens.muzo

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp

// bio, extra (links · interests) and featured arrive already chosen by muzoShownField: the server's value (the "Sora
// profile" card, which everyone sees) or, on your own profile, this device's copy when the server has none

/** name and handle on the left, the avatar on the right, then bio, links and interests, featured, and the counts */
@Composable
internal fun ThreadsProfileTop(
    name: String,
    handle: String,
    avatarUrl: String?,
    bio: String,
    counts: String,
    extra: String = "",
    featured: String = "",
    // your own profile passes its own avatar (camera badge, upload ring); others get the plain avatar
    avatar: (@Composable () -> Unit)? = null,
    // tap the handle to copy it
    onHandleClick: (() -> Unit)? = null,
) {
    val slide = muzoTween<IntOffset>(MuzoMotion.State)
    val fade = muzoTween<Float>(MuzoMotion.State)
    Column(Modifier.fillMaxWidth().padding(horizontal = MuzoGutter)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(name, style = MuzoThreads.Name, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                Text(
                    handle,
                    style = MuzoThreads.Handle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = if (onHandleClick != null) {
                        Modifier.clip(MuzoThreads.PillShape).clickable(role = Role.Button, onClick = onHandleClick)
                    } else Modifier,
                )
            }
            Spacer(Modifier.width(12.dp))
            if (avatar != null) avatar() else MuzoAvatar(avatarUrl, MuzoThreads.Avatar)
        }
        ProfileLine(bio, MuzoThreads.Body, 12.dp, Int.MAX_VALUE)
        ProfileLine(extra, MuzoThreads.Handle, 8.dp, 2)
        ProfileLine(featured, MuzoThreads.Handle, 8.dp, 2)
        Spacer(Modifier.height(12.dp))
        // a changed number (Follow, a new friend) slides in instead of jumping
        AnimatedContent(
            targetState = counts,
            transitionSpec = {
                (slideInVertically(slide) { it / 2 } + fadeIn(fade)) togetherWith
                    (slideOutVertically(slide) { -it / 2 } + fadeOut(fade)) using SizeTransform(clip = false)
            },
            label = "threadsCounts",
        ) { text ->
            Text(text, style = MuzoThreads.Handle, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** one optional line that grows in and out as it gains or loses text (keeping the last text while it collapses) */
@Composable
private fun ProfileLine(text: String, style: TextStyle, top: Dp, maxLines: Int) {
    val last = remember { arrayOf(text) }
    if (text.isNotBlank()) last[0] = text
    AnimatedVisibility(
        visible = text.isNotBlank(),
        enter = expandVertically(muzoTween(MuzoMotion.Expand)) + fadeIn(muzoTween(MuzoMotion.Enter)),
        exit = shrinkVertically(muzoTween(MuzoMotion.Expand)) + fadeOut(muzoTween(MuzoMotion.State)),
    ) {
        Text(last[0], style = style, maxLines = maxLines, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = top))
    }
}

/** a 36 dp outlined button with a 48 dp touch target that presses; filled white (with a near-black label) for Follow */
@Composable
internal fun ThreadsButton(text: String, filled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    // a full pill (44 dp inside a 48 dp target)
    val shape = MuzoThreads.PillShape
    val source = remember { MutableInteractionSource() }
    val fade = muzoTween<Float>(MuzoMotion.State)
    val fill by animateColorAsState(if (filled) MuzoThreads.Accent else Color.Transparent, muzoTween(MuzoMotion.State), label = "threadsButtonFill")
    val label by animateColorAsState(if (filled) MuzoThreads.OnAccent else MuzoThreads.Text, muzoTween(MuzoMotion.State), label = "threadsButtonLabel")
    val edge by animateColorAsState(if (filled) MuzoThreads.Accent else MuzoThreads.ControlOutline, muzoTween(MuzoMotion.State), label = "threadsButtonEdge")
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(48.dp)
            .muzoPress(source)
            .clickable(source, LocalIndication.current, role = Role.Button, onClick = onClick),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(MuzoThreads.PillHeight)
                .clip(shape)
                .background(fill)
                .border(1.dp, edge, shape),
        ) {
            // Follow -> Following crossfades its label
            AnimatedContent(targetState = text, transitionSpec = { fadeIn(fade) togetherWith fadeOut(fade) }, label = "threadsButtonText") { t ->
                Text(t, style = MuzoThreads.Button, color = label, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** equal-width pill tabs; one indicator pill slides to the selected tab, labels fade between on-accent and muted */
@Composable
internal fun ThreadsTabs(labels: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    // a pill segmented control: one indicator pill slides under the selected label (300 ms on the brief's ease)
    Column(modifier.fillMaxWidth().padding(horizontal = MuzoGutter, vertical = 8.dp)) {
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(MuzoThreads.PillShape)
                .background(MuzoColors.Raised),
        ) {
            val tabWidth = maxWidth / labels.size.coerceAtLeast(1)
            val offset by animateDpAsState(tabWidth * selected, muzoEase(), label = "threadsTabIndicator")
            Box(
                Modifier
                    .offset(x = offset)
                    .width(tabWidth)
                    .height(48.dp)
                    .padding(4.dp)
                    .clip(MuzoThreads.PillShape)
                    .background(MuzoThreads.Accent),
            )
            Row(Modifier.fillMaxWidth().height(48.dp)) {
                labels.forEachIndexed { i, text ->
                    val on = i == selected
                    val color by animateColorAsState(if (on) MuzoThreads.OnAccent else MuzoThreads.Muted, muzoEase(), label = "threadsTabLabel")
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(MuzoThreads.PillShape)
                            .selectable(selected = on, role = Role.Tab, onClick = { onSelect(i) }),
                    ) {
                        Text(text, style = MuzoThreads.Tab, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}
