// MornyeSettingsKit.kt
// The Mornye settings kit, ported one to one from https://github.com/mornyeapp/Mornye, drawing the
// Mornye style the reference app shows in its settings (theme style "Mornye", as the user's
// reference screenshots do). Sources of every value:
//
//  - MornyePageSheet (lib/widgets/mornye_page_sheet.dart): a settings page rises over black as a
//    rounded-top sheet, 10dp under the status bar, 38dp top corners, filled #1c1c1e; its pinned
//    header (MornyePageSheetHeader) is 16/16/12 around a 44pt glass disc with a 22pt glyph, the
//    pushed page's name centred in 17sp w600, and a bottom fade under which content scrolls.
//  - SettingsGroup (lib/widgets/settings_group.dart): one rounded 28dp surface of the sheet's group
//    fill #2c2c2e, rows parted by hairlines of outlineVariant (#38383a) inset 16dp at both ends.
//  - SettingsItem / SettingsSwitchItem: 16dp sides, 10dp tall rows (switch rows 8dp), minHeight 28,
//    bodyLarge titles (17sp Inter), bodySmall notes in onSurfaceVariant (#98989f) 2dp under the
//    title, a CupertinoIcons.forward chevron 18dp on links, a SettingsChoiceMark check on choices.
//  - SettingsSectionHeader: bodyLarge semibold in the secondary colour, inset 32dp, 24 over, 8 under.
//  - SettingsChoiceChip: transparent unselected, surfaceContainerHighest (#3a3a3c) selected, the
//    style's 10dp corner, 48dp tall, 8dp gaps, bodyMedium labels (w600 when selected).
//  - MornyeSegmentedControl (lib/widgets/mornye_chrome.dart): the glass pill with the sliding
//    selection that carries on the 480ms/0.15 spring.
//  - MornyeSlider (lib/widgets/mornye_slider.dart): the iOS 27 slider — a 6dp track, the accent
//    active part, a white 37x24 capsule thumb.
//  - AppSearchField (lib/widgets/app_search_field.dart): the 44dp glass pill, radius 28, the search
//    glyph 24, clear-circled-solid 24, content 20/16.
//  - SettingsInfoCard: surfaceContainerHighest at half over the sheet, the 14dp glyph in the tone's
//    colour, title bodyLarge w600, message bodyMedium.
//
// The kit draws only fixed Mornye values and Compose primitives — nothing of sora's theme,
// fonts, icons or chrome — so the settings read the same on every palette, exactly as the
// reference pins its own theme over the app.

package com.mochyy.mochymusic.ui.screens.settings.mornye

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.materials.HazeMaterials
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeSettingsTokens as T

/** The palette the kit draws in: the charcoal with soft dark mode on, the pure dark one without it. */
val MornyeColors: MornyePalette get() = MornyePaletteActive

/**
 * A whole settings subpage as Mornye shows one inside its sheet (MornyePageSheet +
 * MornyePageSheetHeader): the page fills the screen, 10dp under the status bar the rounded-top
 * sheet rises over black, and a PINNED header — the 44dp glass back disc and the centred page
 * name — shades the sheet colour over the content scrolling under it, fading out at its foot.
 * The content itself scrolls with Android's glide and springs back past both ends
 * (AndroidGlideScrollPhysics).
 *
 * The reference shows no large title on a pushed page and no back label, so [largeTitle] and
 * [backLabel] are accepted (pages still pass them) but not drawn; [explainer] renders as the
 * description under the header, as PrioritySettingsScaffold draws one.
 */
@Composable
fun MornyeSettingsPage(
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    largeTitle: String? = null,
    explainer: String? = null,
    backLabel: String? = null,
    searchBar: (@Composable () -> Unit)? = null,
    titleBadge: (@Composable () -> Unit)? = null,
    scrollState: androidx.compose.foundation.ScrollState? = null,
    /** a page that brings its own bounce scroll (the audio lab's preview watches its offset) */
    mornyeScroll: MornyeScrollState? = null,
    /** the room to leave under the content (the app's own bars); pure dp, no app dependency */
    bottomInset: Dp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
    content: @Composable ColumnScope.() -> Unit,
) {
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val scroll = mornyeScroll ?: rememberMornyeScrollState()
    val scrolling: Modifier = if (scrollState != null) {
        // a page that drives an outside scroll state (a preview that hides when scrolled past)
        Modifier.verticalScroll(scrollState)
    } else {
        Modifier.mornyeVerticalScroll(scroll)
    }
    // the sheet's scroll driving the haze: the page's own bounce scroll, or the outside one,
    // turned into the 0-to-1 intensity the fade rises with — nothing at rest, full past the run.
    // The state is read inside the derivation so scrolling recomposes only the haze band itself
    val density = androidx.compose.ui.platform.LocalDensity.current
    val hazeRunPx = with(density) { SheetHazeFadeIn.toPx() }
    val hazeScroll = scrollState ?: scroll.scrollState
    val hazeIntensity by remember(hazeScroll, hazeRunPx) {
        androidx.compose.runtime.derivedStateOf {
            (hazeScroll.value / hazeRunPx).coerceIn(0f, 1f)
        }
    }
    val sheetTopPx = with(density) { (statusTop + T.SheetTopGap).toPx() }
    val radiusPx = with(density) { T.SheetRadius.toPx() }
    // the sheet's own silhouette, drawn with the scrim in one pass so its 38dp rounded top
    // corners show over the black no matter what paints around it
    val sheetShape = RoundedCornerShape(topStart = T.SheetRadius, topEnd = T.SheetRadius)
    // the haze the sheet's content feeds as it scrolls under the pinned header: the reference's
    // glass blurs what passes under it, and the app's other pages carry the same scroll haze
    val hazeState = remember { HazeState() }
    Box(
        modifier
            .fillMaxSize()
            .drawBehind {
                // the app's own page the sheet rises over — the very background the app draws
                // behind it, so above the sheet's rounded corners that background shows, not bare
                // black (the sheet's silhouette below still covers the rest of the screen)
                drawRect(T.Backdrop)
                // the sheet itself: the rounded-top rect from under the status bar down
                val path = androidx.compose.ui.graphics.Path().apply {
                    addRoundRect(
                        androidx.compose.ui.geometry.RoundRect(
                            rect = androidx.compose.ui.geometry.Rect(0f, sheetTopPx, size.width, size.height),
                            topLeft = androidx.compose.ui.geometry.CornerRadius(radiusPx, radiusPx),
                            topRight = androidx.compose.ui.geometry.CornerRadius(radiusPx, radiusPx),
                        )
                    )
                }
                drawPath(path, MornyeColors.sheet)
            },
    ) {
        // the scrolling content of the sheet, clipped to the same rounded shape and feeding
        // the haze the header band then blurs
        Column(
            Modifier
                .fillMaxSize()
                .padding(top = statusTop + T.SheetTopGap)
                .clip(sheetShape)
                .hazeSource(hazeState)
                .then(scrolling),
        ) {
            Spacer(Modifier.height(T.SheetHeaderTop + T.SheetHeaderButton + T.SheetHeaderBottom))
            if (searchBar != null) searchBar()
            if (explainer != null) {
                androidx.compose.foundation.text.BasicText(
                    explainer,
                    style = TextStyle(
                        fontSize = T.RowSubtitleMedium,
                        fontFamily = MornyeFontFamily,
                        color = MornyeColors.secondary,
                    ),
                    modifier = Modifier.padding(
                        start = T.GroupInset,
                        top = 4.dp,
                        end = T.GroupInset,
                        bottom = 8.dp,
                    ),
                )
            }
            content()
            Spacer(Modifier.height(bottomInset + 16.dp))
        }
        // the haze under the pinned header's foot, over the scrolling content: nothing at rest,
        // then the progressive blur and the sheet-coloured scrim fade rising with the scroll —
        // the ArchiveTune top fade the app's own tabs draw, on the sheet's own numbers
        MornyeSheetHaze(
            hazeState = hazeState,
            intensity = hazeIntensity,
            topGap = statusTop + T.SheetTopGap + T.SheetHeaderTop + maxOf(T.SheetHeaderButton, 22.dp) + T.SheetHeaderBottom,
        )
        // the pinned sheet header, over the scrolling content with its fade — starting at the
        // sheet's own top edge (statusTop + SheetTopGap down), never in the status bar band
        MornyeSheetHeader(
            title = title,
            onBack = onBack,
            badge = titleBadge,
            modifier = Modifier.padding(top = statusTop + T.SheetTopGap),
        )
    }
}

/** how far the sheet has to scroll before the haze reaches its full strength */
private val SheetHazeFadeIn = 96.dp

/** how far past the header's foot the haze keeps fading out */
private val SheetHazeRun = 88.dp

/** the haze's peak blur, as the ArchiveTune fade draws it */
private const val SheetHazePeak = 0.75f

/** the haze scrim's peak alpha (the ArchiveTune top fade's own number) */
private const val SheetHazeScrimPeak = 0.42f

/** how many stops the haze scrim's gradient is drawn with */
private const val SheetHazeScrimStops = 12

/**
 * The haze the content scrolls into under the pinned header's foot: the ArchiveTune top fade
 * (HomeTopFadeBlur, the same fade the app's own tabs draw), drawn in the sheet's own colour.
 *
 * The band sits BELOW the header's foot so its whole run is visible: content scrolling up
 * first passes the progressive blur and the sheet-coloured scrim (0.42 peak fading out across
 * the run, full strength past 96dp of scroll, nothing at rest) and only then slides under the
 * opaque header — the reference's pages fade out the same way as their rows pass under it.
 */
@OptIn(dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi::class)
@Composable
private fun MornyeSheetHaze(
    hazeState: HazeState,
    intensity: Float,
    topGap: Dp,
    modifier: Modifier = Modifier,
) {
    if (intensity <= 0.01f) return
    // the progressive blur: ultra-thin in the sheet's colour, strongest at the header's foot
    Box(
        modifier
            .padding(top = topGap)
            .fillMaxWidth()
            .height(SheetHazeRun)
            .graphicsLayer { alpha = intensity }
            .hazeEffect(
                state = hazeState,
                style = HazeMaterials.ultraThin(MornyeColors.sheet),
            ) {
                progressive = HazeProgressive.verticalGradient(
                    easing = androidx.compose.animation.core.EaseOutCubic,
                    startIntensity = SheetHazePeak,
                    endIntensity = 0f,
                )
                noiseFactor = 0f
            },
    )
    // the scrim: the sheet's own colour laid over the run, fading out at its foot
    val scrim = remember(MornyeColors.sheet) {
        Brush.verticalGradient(
            colorStops = Array(SheetHazeScrimStops) { i ->
                val t = i / (SheetHazeScrimStops - 1f)
                t to MornyeColors.sheet.copy(alpha = SheetHazeScrimPeak * (1f - androidx.compose.animation.core.EaseOutCubic.transform(t)))
            },
        )
    }
    Box(
        modifier
            .padding(top = topGap)
            .fillMaxWidth()
            .height(SheetHazeRun)
            .graphicsLayer { alpha = intensity }
            .background(scrim),
    )
}

/** the pinned sheet header: the glass back disc, the page name centred, 17sp w600, and the fade */
@Composable
private fun MornyeSheetHeader(
    title: String,
    onBack: (() -> Unit)?,
    badge: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
) {
    MornyeSheetHeaderRow(title = title, onBack = onBack, badge = badge, root = false, modifier = modifier)
}

/**
 * The pinned header of a sheet's FIRST page (MornyePageSheetHeader root mode): its title at the
 * leading edge in 22sp w600 at -0.3 tracking, 4dp after the header's start inset, and the round
 * glass control at the trailing end with 12dp before it. Draw it over the scrolling content with
 * the same fade at its foot.
 */
@Composable
fun MornyeSheetRootHeader(
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    badge: (@Composable () -> Unit)? = null,
) {
    MornyeSheetHeaderRow(title = title, onBack = null, badge = badge, root = true, rootBack = onBack, modifier = modifier)
}

@Composable
private fun MornyeSheetHeaderRow(
    title: String,
    onBack: (() -> Unit)?,
    badge: (@Composable () -> Unit)?,
    root: Boolean,
    rootBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val extentTop = T.SheetHeaderTop
    val rowHeight = maxOf(T.SheetHeaderButton, 22.dp)
    val extentBottom = T.SheetHeaderBottom
    Box(
        modifier
            .fillMaxWidth()
            .height(extentTop + rowHeight + extentBottom)
            // the sheet colour over the scrolling content, clipped to the sheet's own rounded
            // shape so the band never squares off the sheet's top corners, fading out across
            // the header's foot (MornyePageSheetHeader's _SheetHeaderDelegate gradient)
            .clip(RoundedCornerShape(topStart = T.SheetRadius, topEnd = T.SheetRadius))
            .drawBehind {
                // the header's own colour, then the fade across its foot
                drawRect(color = MornyeColors.sheet)
                val fade = T.SheetHeaderBottom.toPx()
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(MornyeColors.sheet, MornyeColors.sheet.copy(alpha = 0f)),
                        startY = size.height - fade,
                        endY = size.height,
                    ),
                    topLeft = androidx.compose.ui.geometry.Offset(0f, size.height - fade),
                    size = androidx.compose.ui.geometry.Size(size.width, fade),
                )
            },
    ) {
        if (root) {
            // the sheet root: the title at the leading edge, the glass control at the trailing end
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = T.GroupInset,
                        end = T.GroupInset,
                        top = extentTop,
                        bottom = extentBottom,
                    ),
            ) {
                androidx.compose.foundation.text.BasicText(
                    title,
                    style = TextStyle(
                        fontSize = T.RootTitle,
                        fontWeight = T.RootTitleWeight,
                        fontFamily = MornyeFontFamily,
                        color = MornyeColors.text,
                        letterSpacing = T.RootTitleTracking.sp,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                badge?.invoke()
                Spacer(Modifier.width(12.dp))
                if (rootBack != null) {
                    MornyeGlassDiscButton(
                        glyph = mornyeGlyph(MornyeIcons.back),
                        contentDescription = null,
                        onClick = rootBack,
                    )
                }
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = T.GroupInset,
                        end = T.GroupInset,
                        top = extentTop,
                        bottom = extentBottom,
                    ),
            ) {
                if (onBack != null) {
                    MornyeGlassDiscButton(
                        glyph = mornyeGlyph(MornyeIcons.back),
                        contentDescription = null,
                        onClick = onBack,
                    )
                }
                Box(
                    Modifier
                        .weight(1f)
                        .padding(horizontal = T.SheetHeaderMiddleSpacing),
                    contentAlignment = Alignment.Center,
                ) {
                    androidx.compose.foundation.text.BasicText(
                        title,
                        style = TextStyle(
                            fontSize = T.SheetTitle,
                            fontWeight = T.SheetTitleWeight,
                            fontFamily = MornyeFontFamily,
                            color = MornyeColors.text,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                // the far side of the header balances the back disc's 44dp
                Box(Modifier.size(T.SheetHeaderButton)) { badge?.invoke() }
            }
        }
    }
}

/** a section heading as Mornye writes one: bodyLarge semibold in the secondary colour */
@Composable
fun MornyeSectionHeader(text: String, modifier: Modifier = Modifier) {
    androidx.compose.foundation.text.BasicText(
        text,
        style = TextStyle(
            fontSize = T.SectionHeading,
            fontWeight = T.SectionWeight,
            fontFamily = MornyeFontFamily,
            color = MornyeColors.secondary,
        ),
        modifier = modifier.padding(
            start = T.SectionStart,
            end = T.GroupInset,
            top = T.SectionTop,
            bottom = T.SectionBottom,
        ),
    )
}

/**
 * One settings group: a single 28dp rounded surface of the sheet's group fill. The rows inside
 * draw their own hairlines with [MornyeRowDivider]; the group adds none of its own.
 */
@Composable
fun MornyeSettingsGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = T.GroupInset, vertical = T.GroupVerticalMargin)
            .clip(RoundedCornerShape(T.GroupRadius))
            .background(MornyeColors.group),
    ) {
        content()
    }
}

/** the hairline a Mornye group parts its rows with, inset 16dp at both ends — 52dp past a leading icon */
@Composable
fun MornyeRowDivider(modifier: Modifier = Modifier, iconInset: Boolean = false) {
    androidx.compose.foundation.layout.Box(
        modifier
            .fillMaxWidth()
            .padding(
                start = if (iconInset) T.RowIconDividerIndent else T.RowPaddingH,
                end = T.RowPaddingH,
            )
            .height(1.dp)
            .background(MornyeColors.divider),
    )
}

/** the trailing forward chevron of a page row: CupertinoIcons.forward, 18dp, the secondary colour */
@Composable
fun MornyeChevron() {
    MornyeIcon(
        glyph = mornyeGlyph(MornyeIcons.forward),
        size = T.ChevronSize,
        tint = MornyeColors.secondary,
    )
}

/** the check a selected choice row carries, else an empty 24dp slot (SettingsChoiceMark) */
@Composable
fun MornyeChoiceMark(selected: Boolean) {
    if (selected) {
        MornyeIcon(
            glyph = mornyeGlyph(MornyeIcons.checkmark),
            size = T.ChoiceMarkSize,
            tint = MornyeColors.check,
        )
    } else {
        Spacer(Modifier.size(T.ChoiceMarkSize))
    }
}

/**
 * A category's glyph as the reference's _CategoryIcon draws it on a phone: the white Cupertino
 * symbol 15dp on a 24dp tile of the category's colour[600], rounded 6 — the coloured tile the
 * settings home and its search results carry beside every category's title.
 */
@Composable
fun MornyeCategoryTile(
    glyph: Int,
    color: Color,
    modifier: Modifier = Modifier,
) {
    androidx.compose.foundation.layout.Box(
        modifier
            .size(T.CategoryTileSize)
            .clip(RoundedCornerShape(T.CategoryTileRadius))
            .background(color),
        contentAlignment = Alignment.Center,
    ) {
        MornyeIcon(
            glyph = mornyeGlyph(glyph),
            size = T.CategoryTileGlyph,
            tint = Color.White,
        )
    }
}

/**
 * A row of Mornye choice chips (SettingsChoiceChip): transparent unselected,
 * surfaceContainerHighest (#3a3a3c) selected, the style's 10dp corner, 48dp tall, 8dp gaps,
 * bodyMedium labels (15sp) semibold when selected, in onSurface's colour then.
 */
@Composable
fun MornyeChoiceChips(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val columns = options.size.coerceAtMost(3)
    val haptics = com.mochyy.mochymusic.ui.component.rememberSettingsHaptics()
    val rows = options.chunked(columns)
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = T.GroupInset),
        verticalArrangement = Arrangement.spacedBy(T.ChoiceChipGap),
    ) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(T.ChoiceChipGap),
            ) {
                row.forEach { label ->
                    val index = options.indexOf(label)
                    val selected = index == selectedIndex
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = T.ChoiceChipHeight)
                            .clip(RoundedCornerShape(T.ChoiceChipRadius))
                            .background(
                                if (selected && enabled) T.ChoiceChipSelected else Color.Transparent
                            )
                            .clickable(enabled = enabled, role = Role.Button) {
                                if (index != selectedIndex) haptics.tick()
                                onSelect(index)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        androidx.compose.foundation.text.BasicText(
                            label,
                            style = TextStyle(
                                fontSize = T.RowSubtitleMedium,
                                fontWeight = if (selected) T.ChipSelectedWeight else T.ChipWeight,
                                fontFamily = MornyeFontFamily,
                                color = if (selected && enabled) MornyeColors.text else MornyeColors.secondary,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                // a short last row keeps its chips at the same slot width
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/**
 * The Mornye segmented control (mornye_chrome.dart's MornyeSegmentedControl): the 56dp glass pill
 * on the panel tint, its selection a lighter pill that slides between slots on the carry spring
 * (480ms, bounce 0.15), labels bodyMedium 15sp, semibold in the selected one.
 */
@Composable
fun MornyeSegmentedControl(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val count = labels.size.coerceAtLeast(1)
    val haptics = com.mochyy.mochymusic.ui.component.rememberSettingsHaptics()
    // the pill slides between slots, on the carry spring
    val slide = androidx.compose.animation.core.Animatable(selectedIndex.toFloat())
    androidx.compose.runtime.LaunchedEffect(selectedIndex) {
        slide.animateTo(
            selectedIndex.toFloat(),
            animationSpec = MornyeMotion.carry,
        )
    }
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .padding(horizontal = T.GroupInset, vertical = 8.dp)
            .height(T.SegmentHeight)
            .mornyeGlass(
                radius = T.SegmentHeight / 2,
                fill = MornyeGlass.panelTint(dark = true),
                dark = true,
            )
            .padding(T.SegmentPadding),
    ) {
        val slotWidth = maxWidth / count
        // the selected segment: a lighter pill the width of its slot, placed by the sliding fraction
        Box(
            Modifier
                .offset(x = slotWidth * slide.value)
                .width(slotWidth)
                .fillMaxHeight()
                .clip(RoundedCornerShape(T.SegmentSelectedRadius))
                .background(Color(0xFF3E3E40)),
        )
        Row(Modifier.fillMaxSize()) {
            labels.forEachIndexed { index, label ->
                val selected = index == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(enabled = enabled, role = Role.Button) {
                            if (index != selectedIndex) {
                                haptics.tick()
                                onSelect(index)
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    androidx.compose.foundation.text.BasicText(
                        label,
                        style = TextStyle(
                            fontSize = T.SegmentLabel,
                            fontWeight = if (selected) T.ChipSelectedWeight else T.ChipWeight,
                            fontFamily = MornyeFontFamily,
                            color = MornyeColors.text,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * The iOS 27 slider of the Mornye style (lib/widgets/mornye_slider.dart): a 6dp track with the
 * accent active part, a white 37x24 capsule thumb, a 48dp touch band. Drag moves the value;
 * discrete steps glide on the fast spring.
 */
@Composable
fun MornyeSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    discrete: Boolean = false,
) {
    var fraction by remember(value) { mutableStateOf(value.coerceIn(0f, 1f)) }
    val haptics = com.mochyy.mochymusic.ui.component.rememberSettingsHaptics()
    // a tick each time the drag crosses a 10% mark, never on every pixel
    var lastBucket by remember { mutableStateOf((value.coerceIn(0f, 1f) * 10f).toInt()) }
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(48.dp),
    ) {
        val trackWidth = constraints.maxWidth.toFloat()
        val fractionPx = fraction * trackWidth
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            val trackY = size.height / 2f
            val thickness = 6.dp.toPx()
            // the inactive track
            drawRoundRect(
                color = MornyeColors.switchOff,
                topLeft = androidx.compose.ui.geometry.Offset(0f, trackY - thickness / 2),
                size = androidx.compose.ui.geometry.Size(size.width, thickness),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(thickness / 2, thickness / 2),
            )
            // the accent active part
            drawRoundRect(
                color = MornyeColors.accent,
                topLeft = androidx.compose.ui.geometry.Offset(0f, trackY - thickness / 2),
                size = androidx.compose.ui.geometry.Size(fractionPx, thickness),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(thickness / 2, thickness / 2),
            )
            // the white capsule thumb (37 x 24)
            val thumbWidth = 37.dp.toPx()
            val thumbHeight = 24.dp.toPx()
            drawRoundRect(
                color = Color.White,
                topLeft = androidx.compose.ui.geometry.Offset(
                    (fractionPx - thumbWidth / 2).coerceIn(0f, size.width - thumbWidth),
                    trackY - thumbHeight / 2,
                ),
                size = androidx.compose.ui.geometry.Size(thumbWidth, thumbHeight),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(thumbHeight / 2, thumbHeight / 2),
            )
        }
        val interaction = remember { MutableInteractionSource() }
        Box(
            Modifier
                .fillMaxSize()
                .draggable(
                    interactionSource = interaction,
                    orientation = Orientation.Horizontal,
                    enabled = enabled,
                    state = rememberDraggableState { delta ->
                        val next = (fraction + delta / trackWidth).coerceIn(0f, 1f)
                        fraction = if (discrete) next else next
                        val bucket = (fraction * 10f).toInt()
                        if (bucket != lastBucket) {
                            lastBucket = bucket
                            haptics.tick()
                        }
                        onValueChange(fraction)
                    },
                    onDragStopped = {
                        onValueChangeFinished?.invoke()
                    },
                ),
        )
    }
}

/**
 * The settings search field (AppSearchField as the Settings tab draws it): the glass pill — 56dp
 * tall (measured 58dp in the reference), radius its half, the #1e1e20 glass tint over the sheet
 * with the bright top hairline, the search glyph 24, content 20/16, clear-circled-solid when
 * there is text, 17sp text of the page's own colour.
 */
@Composable
fun MornyeSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    hint: String = "",
) {
    Box(
        modifier
            .fillMaxWidth()
            .padding(horizontal = T.GroupInset, vertical = 8.dp)
            .height(T.SearchHeight)
            .mornyeGlass(
                radius = T.SearchRadius,
                fill = MornyeGlass.fieldTint(dark = true),
                dark = true,
            )
            .padding(horizontal = T.SearchContentH, vertical = T.SearchContentV),
        contentAlignment = Alignment.CenterStart,
    ) {
        androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
            MornyeIcon(
                glyph = mornyeGlyph(MornyeIcons.search),
                size = T.SearchIcon,
                tint = MornyeColors.secondary,
            )
            Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f)) {
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontSize = T.RowTitle,
                        fontFamily = MornyeFontFamily,
                        color = MornyeColors.text,
                    ),
                    cursorBrush = SolidColor(MornyeColors.accent),
                    modifier = Modifier.fillMaxWidth(),
                    decorationBox = { inner ->
                        if (query.isEmpty()) {
                            androidx.compose.foundation.text.BasicText(
                                hint,
                                style = TextStyle(
                                    fontSize = T.RowTitle,
                                    fontFamily = MornyeFontFamily,
                                    color = MornyeColors.secondary,
                                ),
                            )
                        } else {
                            inner()
                        }
                    },
                )
            }
            if (query.isNotEmpty()) {
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier
                        .size(24.dp)
                        .clickable(role = Role.Button) { onQueryChange("") },
                    contentAlignment = Alignment.Center,
                ) {
                    MornyeIcon(
                        glyph = mornyeGlyph(MornyeIcons.clearCircledSolid),
                        size = 24.dp,
                        tint = MornyeColors.secondary,
                    )
                }
            }
        }
    }
}

/**
 * The Mornye info card (SettingsInfoCard): surfaceContainerHighest at half over the sheet,
 * the 14dp glyph in the tone's colour, the title bodyLarge w600, the message bodyMedium 15sp.
 */
@Composable
fun MornyeNoticeCard(
    title: String?,
    message: String,
    modifier: Modifier = Modifier,
    glyph: Int = MornyeIcons.info,
    glyphColor: Color = MornyeColors.secondary,
) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = T.GroupInset, vertical = 8.dp)
            .clip(RoundedCornerShape(T.GroupRadius))
            .background(T.ChoiceChipSelected.copy(alpha = 0.5f))
            .padding(14.dp),
    ) {
        androidx.compose.foundation.layout.Row {
            MornyeIcon(
                glyph = mornyeGlyph(glyph),
                size = 14.dp,
                tint = glyphColor,
            )
            Spacer(Modifier.width(6.dp))
            Column {
                if (title != null) {
                    androidx.compose.foundation.text.BasicText(
                        title,
                        style = TextStyle(
                            fontSize = T.RowTitle,
                            fontWeight = FontWeight.W600,
                            fontFamily = MornyeFontFamily,
                            color = MornyeColors.text,
                        ),
                    )
                }
                androidx.compose.foundation.text.BasicText(
                    message,
                    style = TextStyle(
                        fontSize = T.RowSubtitleMedium,
                        fontFamily = MornyeFontFamily,
                        color = MornyeColors.secondary,
                    ),
                )
            }
        }
    }
}
