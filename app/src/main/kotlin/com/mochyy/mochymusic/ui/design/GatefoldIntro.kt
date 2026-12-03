package com.mochyy.mochymusic.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import com.mochyy.mochymusic.ui.theme.Radius
import com.mochyy.mochymusic.ui.theme.ScreenPadding
import com.mochyy.mochymusic.ui.theme.Size
import com.mochyy.mochymusic.ui.theme.Space

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoodIntro(
    greeting: String,
    moods: List<String>,
    onMood: (String) -> Unit,
    offlineLabel: String?,
    onOffline: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth().padding(horizontal = ScreenPadding, vertical = Space.m)) {
        TitleReveal(
            text = greeting,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(Space.m))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Space.s),
            verticalArrangement = Arrangement.spacedBy(Space.s),
        ) {
            if (offlineLabel != null) MoodChip(offlineLabel, onOffline)
            moods.forEach { mood -> MoodChip(mood) { onMood(mood) } }
        }
    }
}

@Composable
private fun MoodChip(label: String, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(Radius.l)
    Box(
        modifier = Modifier
            .heightIn(min = Size.target)
            .clip(shape)
            .background(scheme.surfaceContainerHigh)
            .border(Size.hairline, scheme.outlineVariant, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Space.l),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = scheme.onSurface)
    }
}
