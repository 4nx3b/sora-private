// MornyeSettingsTokens.kt
// The Mornye settings style, ported one to one from https://github.com/mornyeapp/Mornye.
//
// Every value comes from the Mornye style the reference app draws its settings in (the "Mornye"
// theme, not the Material one), as defined in:
//   - lib/theme/mornye_theme.dart: the colour scheme (page black, sheet #1c1c1e over it, groups
//     #2c2c2e on a sheet and #1c1c1e on the page, secondary #98989f, outlineVariant #38383a),
//     the Mornye tokens (rowPaddingH 16, rowPaddingV 10 / compact 8, rowIconGap 12,
//     rowChevronSize 18, rowMinHeight 28, radiusSheet 32) and the typography (Cupertino sizes:
//     bodyLarge 17, bodyMedium 15 at -0.23 tracking, bodySmall 13 in the secondary colour).
//   - lib/theme/mornye_theme.dart MornyeSettingsTheme: the settings surface overrides
//     (page black / groups #1c1c1e outside a sheet).
//   - lib/widgets/settings_group.dart: the group radius 28 the Mornye style draws, the section
//     header (bodyLarge semibold in onSurfaceVariant, 24 over / 8 under, inset 16 + 16).
//   - lib/widgets/mornye_page_sheet.dart: the sheet (top gap 10, top corners 38, header
//     16 / 16 / 12 with a 44pt glass button) and MornyePageSheetHeader (root 22 w600 at -0.3
//     tracking; pushed 17 w600 centred).
//   - lib/widgets/app_switch.dart: the 63x28 track, the 37x24 thumb, systemGreen on,
//     #39393d off (dark phone).
// The kit draws these fixed values directly, never through sora's theme, so the settings read
// the same on every palette — the same way the reference pins its own theme over the app.

package com.mochyy.mochymusic.ui.screens.settings.mornye

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Whether the kit should draw the dark or the light sheet of the Mornye style. */
data class MornyePalette(
    // colours (Mornye source, mornye_theme.dart _build + MornyeSettingsTheme)
    val scrim: Color,              // the black above a settings sheet / behind the page
    val sheet: Color,              // a settings page sheet's fill: #1c1c1e dark, #f2f2f7 light
    val group: Color,              // groups on the sheet: #2c2c2e dark, white light
    val pageGroup: Color,          // groups on the bare black page: #1c1c1e dark
    val divider: Color,            // colorScheme.outlineVariant: #38383a dark, #c6c6c8 light
    val text: Color,               // onSurface: white / black
    val secondary: Color,          // onSurfaceVariant: #98989f dark, #6c6c70 light
    val switchOn: Color,           // CupertinoColors.systemGreen: #30d158 dark, #34c759 light
    val switchOff: Color,          // the Mornye off track: #39393d dark, #8e8e93 light
    val switchThumb: Color,        // the white wide oval thumb
    val check: Color,              // the choice mark's iOS blue: #0a84ff dark, #0071e3 light
    val accent: Color,             // the accent: #0a84ff dark, #0071e3 light
) {
    companion object {
        /** Mornye's dark settings sheet with soft dark mode on: the charcoal the reference shows. */
        val Dark = MornyePalette(
            scrim = Color(0xFF000000),
            sheet = Color(0xFF1C1C1E),
            group = Color(0xFF2C2C2E),
            pageGroup = Color(0xFF1C1C1E),
            divider = Color(0xFF38383A),
            text = Color(0xFFFFFFFF),
            secondary = Color(0xFF98989F),
            switchOn = Color(0xFF30D158),
            switchOff = Color(0xFF39393D),
            switchThumb = Color(0xFFFFFFFF),
            check = Color(0xFF0A84FF),
            accent = Color(0xFF0A84FF),
        )

        /**
         * Mornye's dark settings sheet with soft dark mode off: the pure dark sheet, every
         * surface drawn as near-black as the rounded sheet's edge still reads over the black
         * behind it — the "pure dark mode" the toggle's off state means.
         */
        val PureDark = MornyePalette(
            scrim = Color(0xFF000000),
            sheet = Color(0xFF060608),
            group = Color(0xFF161618),
            pageGroup = Color(0xFF0C0C0D),
            divider = Color(0xFF26262A),
            text = Color(0xFFFFFFFF),
            secondary = Color(0xFF8F8F95),
            switchOn = Color(0xFF30D158),
            switchOff = Color(0xFF2C2C30),
            switchThumb = Color(0xFFFFFFFF),
            check = Color(0xFF0A84FF),
            accent = Color(0xFF0A84FF),
        )

        /** Mornye's light settings sheet. */
        val Light = MornyePalette(
            scrim = Color(0xFF000000),
            sheet = Color(0xFFF2F2F7),
            group = Color(0xFFFFFFFF),
            pageGroup = Color(0xFFFFFFFF),
            divider = Color(0xFFC6C6C8),
            text = Color(0xFF000000),
            secondary = Color(0xFF6C6C70),
            switchOn = Color(0xFF34C759),
            switchOff = Color(0xFF8E8E93),
            switchThumb = Color(0xFFFFFFFF),
            check = Color(0xFF0071E3),
            accent = Color(0xFF0071E3),
        )
    }
}

/**
 * The kit's own soft-dark switch, set from the app's "Enable soft dark mode" preference: on draws
 * the charcoal sheet above, off the pure dark one. A snapshot state so every draw lambda reading
 * [MornyePaletteActive] redraws the moment the toggle flips.
 */
object MornyeThemeState {
    /** soft dark mode on: the charcoal sheet; off: the pure dark one */
    var softDark by mutableStateOf(true)

    /**
     * The colour of the app's own page behind the sheet — set from the app's active palette
     * (MainActivity snapshots it beside the soft-dark toggle). The sheet pages draw it above
     * their rounded top corners instead of bare black, so the sheet rises over the very
     * background the app shows, exactly as the reference's pages sit on the app's own page.
     */
    var backdrop by mutableStateOf<Color>(Color(0xFF000000))

    /** the charcoal value with soft dark on, the pure one without it */
    fun softDarkColor(soft: Long, pure: Long): Color =
        if (softDark) Color(soft) else Color(pure)
}

/** The palette the kit draws right now: the charcoal with soft dark on, the pure dark without it. */
val MornyePaletteActive: MornyePalette get() = if (MornyeThemeState.softDark) MornyePalette.Dark else MornyePalette.PureDark

/**
 * The settings sheet's shape and metrics (MornyePageSheet + MornyePageSheetHeader), the group
 * (SettingsGroup + MornyeSettingsTheme) and the rows (AppTokens of the Mornye style +
 * SettingsItem / SettingsSwitchItem).
 */
object MornyeSettingsTokens {
    // the settings sheet's shape (lib/widgets/mornye_page_sheet.dart)
    val SheetTopGap = 10.dp               // air between the status bar and the sheet
    val SheetRadius = 38.dp                // the sheet's rounded top corners
    val SheetHeaderTop = 16.dp              // MornyePageSheetHeader._top
    val SheetHeaderBottom = 12.dp           // MornyePageSheetHeader._bottom
    val SheetHeaderButton = 44.dp           // MornyePageSheetHeader._button (the glass disc)
    val SheetHeaderBarIcon = 22.dp          // the glyph inside the glass disc (AppIcon size 22)
    val SheetHeaderMiddleSpacing = 12.dp    // NavigationToolbar middleSpacing

    // the group (lib/widgets/settings_group.dart + MornyeSettingsTheme)
    val GroupInset = 16.dp                  // settingsHorizontalInset on a phone
    val GroupVerticalMargin = 4.dp           // SettingsGroup's vertical padding
    val GroupRadius = 28.dp                 // the Mornye group radius (context.isMornye ? 28)

    // rows (the Mornye style's own AppTokens + SettingsItem / SettingsSwitchItem)
    val RowPaddingH = 16.dp                 // tokens.rowPaddingH
    val RowPaddingV = 10.dp                 // tokens.rowPaddingV (a SettingsItem)
    val RowPaddingVCompact = 8.dp           // tokens.rowPaddingVCompact (a switch row)
    val RowMinHeight = 28.dp                // tokens.rowMinHeight
    val RowIconGap = 12.dp                  // tokens.rowIconGap
    val RowIconDividerIndent = 52.dp        // tokens.rowIconDividerIndent
    val ChevronSize = 18.dp                 // tokens.rowChevronSize (CupertinoIcons.forward)
    val SubtitleGap = 2.dp                  // the 2dp between a title and its subtitle
    val ChoiceMarkSize = 24.dp              // SettingsChoiceMark's slot

    // the category tile (_CategoryIcon, a phone's 24pt tile)
    val CategoryTileSize = 24.dp             // the tile the category's glyph sits on
    val CategoryTileRadius = 6.dp            // its rounded corner
    val CategoryTileGlyph = 15.dp            // the white symbol inside the tile

    // type (the Mornye style's Cupertino-based roles on Inter, sizes in sp)
    val RowTitle = 17.sp                    // bodyLarge: the Cupertino 17 a row title draws in
    val RowSubtitle = 13.sp                 // bodySmall: a SettingsItem's subtitle
    val RowSubtitleMedium = 15.sp           // bodyMedium: a switch row's subtitle
    val SectionHeading = 17.sp              // bodyLarge + w600, the Mornye section heading
    val SheetTitle = 17.sp                  // MornyePageSheetHeader: titleMedium 17 w600 centred
    val RootTitle = 22.sp                   // the sheet root: titleLarge 22 w600 at -0.3 tracking
    val LargeTitle = 34.sp                  // tokens.headerExpandedTitleSize (the Mornye style's)

    // the weights the page's parts draw in, one role to a weight so every part reads in its own
    // type: the pinned name heaviest, the section headings semibold, the rows a step bolder than
    // their notes, the chips marking their pick — the "a bit bold" hierarchy across the parts
    val RowTitleWeight = FontWeight.W500    // a row's title: medium, one step bolder than its note
    val RowSubtitleWeight = FontWeight.W400  // a row's note: the face's own regular
    val RowValueWeight = FontWeight.W500    // a trailing value: medium like the title
    val ChipWeight = FontWeight.W500        // an unchosen chip's label
    val ChipSelectedWeight = FontWeight.W600 // the picked chip's label: semibold

    // the switch (_MornyeSwitch)
    val SwitchWidth = 63.dp                 // the track's width
    val SwitchHeight = 28.dp                // the track's height
    val SwitchRadius = 14.dp                // 63 x 28, rounded to 14
    val SwitchPadding = 2.dp                // the track's inner padding
    val SwitchThumbWidth = 37.dp            // the wide oval thumb
    val SwitchThumbHeight = 24.dp
    val SwitchThumbRadius = 12.dp
    val SwitchGap = 8.dp                    // the trailing gap before a switch
    val SwitchTouchWidth = 71.dp            // the 71x44 the gesture area spans
    val SwitchTouchHeight = 44.dp

    // the segmented control (MornyeSegmentedControl + MornyeSelectionPill)
    val SegmentHeight = 56.dp
    val SegmentRadius = 28.dp
    val SegmentPadding = 4.dp
    val SegmentSelectedRadius = 24.dp
    val SegmentLabel = 15.sp                // bodyMedium, a segment's label

    // the choice chip (SettingsChoiceChip)
    val ChoiceChipRadius = 10.dp            // the Mornye chip's corner (radiusCover 10 of the style)
    val ChoiceChipHeight = 48.dp             // tokens.minTouchTarget
    val ChoiceChipGap = 8.dp                // the chip grid's spacing

    // the search field (AppSearchField: 44 tall, radius 28, 20 in / 16 vertical padding)
    val SearchHeight = 56.dp               // measured 58dp in the reference
    val SearchRadius = 28.dp               // the pill's half at 56dp
    val SearchIcon = 24.dp
    val SearchContentH = 20.dp
    val SearchContentV = 16.dp

    // the section heading's inset (settingsHorizontalInset + 16, as SettingsSectionHeader pads it)
    val SectionStart = 32.dp
    val SectionTop = 24.dp
    val SectionBottom = 8.dp

    /** The accent text tracking of the Mornye style's headline roles. */
    val RootTitleTracking = -0.3f
    val BodyMediumTracking = -0.23f

    val SheetTitleWeight = FontWeight.W600
    val RootTitleWeight = FontWeight.W600
    val SectionWeight = FontWeight.W600

    // The colour roles, resolved through the active palette (the charcoal with soft dark on,
    // the pure dark without it) under the field names the kit has carried since its first port,
    // so every page that reads the tokens keeps compiling on the new values.
    val Scrim: Color get() = MornyePaletteActive.scrim

    /** the app's own page colour behind the sheet (what shows above its rounded corners) */
    val Backdrop: Color get() = MornyeThemeState.backdrop
    val Sheet: Color get() = MornyePaletteActive.sheet
    val Group: Color get() = MornyePaletteActive.group
    val PageGroup: Color get() = MornyePaletteActive.pageGroup
    val Divider: Color get() = MornyePaletteActive.divider
    val Text: Color get() = MornyePaletteActive.text
    val Secondary: Color get() = MornyePaletteActive.secondary
    val SwitchOn: Color get() = MornyePaletteActive.switchOn
    val SwitchOff: Color get() = MornyePaletteActive.switchOff
    val SwitchThumb: Color get() = MornyePaletteActive.switchThumb
    val Check: Color get() = MornyePaletteActive.check
    val ChoiceChipSelected: Color get() = MornyeThemeState.softDarkColor(0xFF3A3A3C, 0xFF242428)

    // the sheet root's collapsed companion, as the earlier kit's callers read it
    val CollapsedTitle = 17.sp
}
