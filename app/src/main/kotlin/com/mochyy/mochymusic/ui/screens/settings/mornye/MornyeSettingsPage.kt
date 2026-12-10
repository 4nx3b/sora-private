// MornyeSettingsPage.kt
// Ported from Mornye (https://github.com/mornyeapp/Mornye), LGPL-3.0, used in Sora under GPL-3.0.
// Sources: lib/theme/app_tokens.dart (headerExpandedTitleSize 28, minTouchTarget 48), lib/theme/mornye_theme.dart
// (MornyeSettingsTheme page fill; headlineMedium 28 / 0.36). Same parameters as the page shell it replaces.

package com.mochyy.mochymusic.ui.screens.settings.mornye

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.LocalPlayerAwareWindowInsets
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeSettingsTokens as T

/** a whole settings page in the saved Mornye settings style: back button, page title, optional explainer and search */
@Composable
internal fun MornyeSettingsPage(
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    largeTitle: String? = null,
    explainer: String? = null,
    /** the page this one sits under, written beside the back button */
    backLabel: String? = null,
    searchBar: (@Composable () -> Unit)? = null,
    titleBadge: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val style = rememberMornyeSettingsStyle()
    CompositionLocalProvider(LocalMornyeSettingsStyle provides style) {
        val m = style == MornyeSettingsStyle.Mornye
        val page = mornyePageColor()
        val label = if (m) (if (androidx.compose.foundation.isSystemInDarkTheme()) androidx.compose.ui.graphics.Color.White else androidx.compose.ui.graphics.Color.Black) else MaterialTheme.colorScheme.onSurface
        val secondary = MaterialTheme.colorScheme.onSurfaceVariant.let { if (m) (if (androidx.compose.foundation.isSystemInDarkTheme()) T.MornyeSecondaryDark else T.MornyeSecondaryLight) else it }
        val bottom = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding()
        val scrollState = rememberScrollState()
        val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val settingsScroll = remember(scrollState, statusTop) { com.mochyy.mochymusic.ui.component.SettingsScroll(scrollState, statusTop + 8.dp) }
        val titleStyle = if (m) {
            TextStyle(fontFamily = MornyeFonts.Inter, fontSize = T.HeaderExpandedTitleSize.sp, letterSpacing = T.MornyeHeadlineMediumSpacing.sp, fontWeight = FontWeight.W700)
        } else MaterialTheme.typography.headlineMedium.copy(fontFamily = MornyeFonts.GoogleSansFlex) // app_theme.dart bundledFontFamily
        Column(modifier.fillMaxSize().background(page).windowInsetsPadding(WindowInsets.statusBars).verticalScroll(scrollState)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 4.dp)) {
                if (onBack != null) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(T.MinTouchTarget).clip(CircleShape).clickable(role = Role.Button, onClick = onBack),
                    ) {
                        MornyeIcon(MornyeIcons.ArrowBack, tint = label, size = 24.dp)
                    }
                }
                if (backLabel != null) {
                    Text(backLabel, color = secondary, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = T.GroupHorizontalInset + T.SectionHeaderInset).padding(top = 8.dp, bottom = 8.dp)) {
                Text(largeTitle ?: title, style = titleStyle, color = label, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false).semantics { heading() })
                if (titleBadge != null) {
                    Spacer(Modifier.width(8.dp)); titleBadge()
                }
            }
            if (explainer != null) {
                Text(explainer, color = secondary, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = T.GroupHorizontalInset + T.SectionHeaderInset).padding(bottom = 8.dp))
            }
            if (searchBar != null) {
                Box(Modifier.fillMaxWidth().padding(vertical = 8.dp)) { searchBar() }
            }
            CompositionLocalProvider(com.mochyy.mochymusic.ui.component.LocalSettingsScroll provides settingsScroll) { content() }
            Spacer(Modifier.height(bottom + 16.dp))
        }
    }
}
