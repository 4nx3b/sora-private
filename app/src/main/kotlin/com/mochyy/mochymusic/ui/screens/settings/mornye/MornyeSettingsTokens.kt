// MornyeSettingsTokens.kt
// The Mornye settings style, ported one to one from https://github.com/mornyeapp/Mornye
// (lib/theme/app_tokens.dart, lib/theme/mornye_theme.dart, lib/widgets/settings_group.dart,
// lib/widgets/app_switch.dart, lib/widgets/mornye_page_sheet.dart, lib/widgets/mornye_chrome.dart,
// lib/widgets/mornye_selection_pill.dart). Every colour was re-measured against the user's
// Mornye screenshot (1080 x 2412, 2.628 px per dp) and matches the source values.

package com.mochyy.mochymusic.ui.screens.settings.mornye

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal object MornyeSettingsTokens {
    // colours (Mornye source + pixel-verified)
    val Scrim = Color(0xFF000000)          // the black above a settings sheet / behind the page
    val Sheet = Color(0xFF1C1C1E)           // mornyePageSheetColor: a settings page sheet's fill (pixel: #1C1C1E)
    val Group = Color(0xFF2C2C2E)           // settingsGroupColor on a sheet: surfaceContainer (pixel: #2C2C2E)
    val PageGroup = Color(0xFF1C1C1E)       // settingsGroupColor on the black page
    val Divider = Color(0xFF38383A)         // colorScheme.outlineVariant, the row hairline (pixel: #38383A)
    val Text = Color(0xFFFFFFFF)            // onSurface
    val Secondary = Color(0xFF98989F)      // onSurfaceVariant: subtitles, section headings (pixel: #98989F)
    val SwitchOn = Color(0xFF30D158)        // CupertinoColors.systemGreen, dark (pixel: #30D158)
    val SwitchOff = Color(0xFF39393D)       // the Mornye off track
    val SwitchThumb = Color(0xFFFFFFFF)     // the white wide oval thumb
    val Check = Color(0xFF0A84FF)            // the choice mark's iOS blue (pixel: #0A84FF on the reference screenshot)

    // the settings sheet's shape (MornyePageSheet)
    val SheetTopGap = 10.dp                  // air between the status bar and the sheet
    val SheetRadius = 38.dp                   // the sheet's rounded top corners
    val SheetHeaderTop = 16.dp                // MornyePageSheetHeader._top
    val SheetHeaderBottom = 12.dp            // MornyePageSheetHeader._bottom
    val SheetHeaderButton = 44.dp             // MornyePageSheetHeader._button (the back disc)

    // the group (SettingsGroup + MornyeSettingsTheme)
    val GroupInset = 16.dp                   // settingsHorizontalInset on a phone
    val GroupVerticalMargin = 4.dp            // SettingsGroup's vertical padding
    val GroupRadius = 28.dp                   // the Mornye group radius (context.isMornye ? 28)

    // rows (AppTokens.standard + SettingsItem / SettingsSwitchItem)
    val RowPaddingH = 20.dp                   // tokens.rowPaddingH
    val RowPaddingV = 16.dp                   // tokens.rowPaddingV (a SettingsItem)
    val RowPaddingVCompact = 12.dp            // tokens.rowPaddingVCompact (a switch row)
    val RowIconGap = 16.dp                    // tokens.rowIconGap (top-level rows only)
    val ChevronSize = 24.dp                   // tokens.rowChevronSize
    val SubtitleGap = 2.dp                    // the 2dp between a title and its subtitle

    // type (M3 roles on Google Sans Flex, sizes in sp)
    val RowTitle = 16.sp                      // bodyLarge
    val RowSubtitle = 12.sp                   // bodySmall (a SettingsItem's subtitle in Mornye)
    val RowSubtitleMedium = 14.sp             // bodyMedium (a switch row's subtitle)
    val SectionHeading = 16.sp                 // bodyLarge + w600, the Mornye section heading
    val SheetTitle = 17.sp                    // MornyePageSheetHeader: titleMedium 17 w600
    val SheetTitleWeight = FontWeight.W600
    val RootTitle = 22.sp                     // MornyePageSheetHeader root: titleLarge 22 w600
    val LargeTitle = 28.sp                     // tokens.headerExpandedTitleSize
    val CollapsedTitle = 20.sp                // tokens.headerCollapsedTitleSize
    val SegmentLabel = 14.sp                  // bodyMedium, a segment's label

    // the switch (_MornyeSwitch)
    val SwitchWidth = 63.dp                   // the track's width
    val SwitchHeight = 28.dp                  // the track's height
    val SwitchRadius = 14.dp                  // 63 x 28, rounded to 14
    val SwitchPadding = 2.dp                  // the track's inner padding
    val SwitchThumbWidth = 37.dp              // the wide oval thumb
    val SwitchThumbHeight = 24.dp
    val SwitchThumbRadius = 12.dp
    val SwitchGap = 8.dp                      // the trailing gap before a switch

    // the segmented control (MornyeSegmentedControl + MornyeSelectionPill)
    val SegmentHeight = 56.dp                  // at least 56 (15 + 36 clamped)
    val SegmentRadius = 28.dp                  // height / 2
    val SegmentPadding = 4.dp                 // the pill's padding around the segments
    val SegmentSelectedRadius = 24.dp          // the 48 tall selected pill, fully rounded

    // the section heading's inset (16 edge + 16 under the title's start, as Mornye places it)
    val SectionStart = 32.dp
    val SectionTop = 24.dp
    val SectionBottom = 8.dp

    // the choice mark (SettingsChoiceMark)
    val ChoiceMarkSize = 24.dp

    // the choice chip (SettingsChoiceChip): transparent unselected, surfaceContainerHighest selected,
    // the cover radius (12), the 48dp tap target, 8dp gaps
    val ChoiceChipRadius = 12.dp          // tokens.radiusCover
    val ChoiceChipHeight = 48.dp           // tokens.minTouchTarget
    val ChoiceChipGap = 8.dp               // the chip grid's spacing
    val ChoiceChipSelected = Color(0xFF3A3A3C) // surfaceContainerHighest, dark
}

// the Google Sans Flex face Mornye bundles (pubspec: family "Google Sans Flex").
// The variable ttf carries the wght axis; Compose applies it through the weight slots below.
internal val MornyeFontFamily = androidx.compose.ui.text.font.FontFamily(
    androidx.compose.ui.text.font.Font(
        com.mochyy.mochymusic.R.font.google_sans_flex,
        weight = androidx.compose.ui.text.font.FontWeight.Normal,
    ),
    androidx.compose.ui.text.font.Font(
        com.mochyy.mochymusic.R.font.google_sans_flex,
        weight = androidx.compose.ui.text.font.FontWeight.Medium,
    ),
    androidx.compose.ui.text.font.Font(
        com.mochyy.mochymusic.R.font.google_sans_flex,
        weight = androidx.compose.ui.text.font.FontWeight.SemiBold,
    ),
    androidx.compose.ui.text.font.Font(
        com.mochyy.mochymusic.R.font.google_sans_flex,
        weight = androidx.compose.ui.text.font.FontWeight.Bold,
    ),
)
