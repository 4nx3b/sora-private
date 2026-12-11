// the page every audio lab screen sits on: the Mornye settings sheet ported one to one from
// https://github.com/mornyeapp/Mornye — a rounded-top #1c1c1e sheet rising over the page
// behind 10dp under the status bar, the 44dp glass back disc with the centered 17sp w600 page
// name, the page's own cards and groups on the sheet (their design untouched), the FX art a
// page passes as the preview block at the sheet's top.

package com.mochyy.mochymusic.ui.screens.audiolab

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.ui.component.LocalSettingsScroll
import com.mochyy.mochymusic.ui.component.SettingsScroll
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeSettingsPage
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeSettingsTokens
import com.mochyy.mochymusic.ui.screens.settings.mornye.mornyeGlyph
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeIcons
import com.mochyy.mochymusic.ui.screens.settings.mornye.rememberMornyeScrollState
import com.mochyy.mochymusic.ui.theme.RoundedCornerShape
import com.mochyy.mochymusic.ui.theme.InterFontFamily
import com.mochyy.mochymusic.ui.theme.Space
import com.mochyy.mochymusic.ui.theme.softOr

/** the page's name as the sheet header centers it: one line, the two parts joined ("Audio Lab") */
class LabTitle(
    val first: String,
    val second: String,
    val firstSize: TextUnit = 46.sp,
    val secondSize: TextUnit = 46.sp,
    val firstDim: Boolean = false,
    val secondDim: Boolean = false,
    val secondBadge: String? = null,
) {
    /** "Audio" + "Lab" -> "Audio Lab"; a one-word title stays the single word */
    val joined: String get() = listOf(first, second).filter { it.isNotBlank() }.joinToString(" ")
}

/** the height the FX preview block reserves: the cards (186) plus the count label above them */
internal val LabPreviewHeight = 240.dp

/** art is drawn at the sheet's top as its preview; it is told when the page has scrolled it away so it can stop animating */
@Composable
fun AudioLabPage(
    title: LabTitle,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    art: (@Composable BoxScope.(hidden: State<Boolean>) -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    // the sheet's own bounce scroll, so the preview can watch where it has been scrolled to
    val scroll = rememberMornyeScrollState()
    val density = LocalDensity.current
    // the preview stops its fan turn once the page has scrolled it out of the sheet
    val hidden = remember(scroll, density) {
        derivedStateOf { scroll.scrollState.value >= with(density) { (LabPreviewHeight + 80.dp).toPx().toInt() } }
    }
    // the rows the settings search highlights reveal against this page's own scroll
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val settingsScroll = remember(scroll, statusTop) { SettingsScroll(scroll.scrollState, statusTop + 88.dp) }
    MornyeSettingsPage(
        title = title.joined,
        onBack = onBack,
        modifier = modifier,
        explainer = subtitle,
        mornyeScroll = scroll,
    ) {
        CompositionLocalProvider(LocalSettingsScroll provides settingsScroll) {
            if (art != null) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = MornyeSettingsTokens.GroupInset)
                        .height(LabPreviewHeight)
                        .clipToBounds(),
                ) {
                    art(hidden)
                }
            }
            // the page's own cards and groups, inset from the sheet's edge as every sheet
            // content sits: never touching the frame
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MornyeSettingsTokens.GroupInset),
            ) {
                content()
            }
        }
    }
}

/** a section's name over its group, grey and bold, as in the mocks */
@Composable
fun LabSheetTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Bold,
        style = MaterialTheme.typography.titleLarge,
        letterSpacing = (-0.02).em,
        color = Color(0xFF8E8E93),
        modifier = modifier.padding(start = Space.xs, top = 6.dp, bottom = Space.m),
    )
}

/** the rounded group a section's rows sit in */
@Composable
fun LabGroup(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(softOr(Color(0xFF1A1A1C), Color(0xFF1C1E22)))
            .padding(Space.m),
        verticalArrangement = Arrangement.spacedBy(Space.s),
        content = content,
    )
}

/** the back disc of a Mornye sheet's header: 44dp, the glass fill, the 22dp arrow */
@Composable
internal fun LabBackButton(onBack: () -> Unit, modifier: Modifier = Modifier) {
    com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeGlassDiscButton(
        glyph = mornyeGlyph(MornyeIcons.back),
        contentDescription = null,
        onClick = onBack,
        modifier = modifier,
    )
}
