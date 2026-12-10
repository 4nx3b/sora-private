// the page every audio lab screen sits on: the Mornye settings sheet ported one to one from
// https://github.com/mornyeapp/Mornye — a rounded-top #1c1c1e sheet rising over black 10dp under
// the status bar, the 44dp glass back disc with the centered 17sp w600 page name, the page's
// groups on the sheet. The FX art a page passes stays as the preview block at the sheet's top.

package com.mochyy.mochymusic.ui.screens.audiolab

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeSectionHeader
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeSettingsGroup
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeSettingsPage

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
    val scroll = rememberScrollState()
    // the preview stops its fan turn once the page has scrolled it out of the sheet
    val density = LocalDensity.current
    val hidden = remember(scroll, density) {
        derivedStateOf { scroll.value >= with(density) { (LabPreviewHeight + 80.dp).roundToPx() } }
    }
    MornyeSettingsPage(
        title = title.joined,
        onBack = onBack,
        modifier = modifier,
        explainer = subtitle,
        scrollState = scroll,
    ) {
        if (art != null) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeSettingsTokens.GroupInset)
                    .height(LabPreviewHeight)
                    .clipToBounds(),
            ) {
                art(hidden)
            }
        }
        content()
    }
}

/** a section's name over its group: the Mornye section header, bodyLarge w600 in the secondary colour */
@Composable
fun LabSheetTitle(text: String, modifier: Modifier = Modifier) {
    MornyeSectionHeader(text, modifier)
}

/** the rounded group a section's rows sit in: the Mornye group, one 28dp surface of the sheet's group fill */
@Composable
fun LabGroup(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    MornyeSettingsGroup(modifier = modifier, content = content)
}

/** the back disc of a Mornye sheet's header: 44dp, the dimple glass fill, the 22dp arrow */
@Composable
internal fun LabBackButton(onBack: () -> Unit, modifier: Modifier = Modifier) {
    com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeBackDiscButton(onClick = onBack, modifier = modifier)
}
