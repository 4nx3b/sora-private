// MuzoSettingsTokens.kt
// The Muzo kit's tokens, re-pointed at the Mornye kit's corrected values (ui/screens/settings/
// mornye/MornyeSettingsTokens.kt): every Muzo-styled page now draws the Mornye style's own
// numbers — the 16dp side inset, the 28dp group, the Cupertino 17sp row title, the sheet's
// #1c1c1e over black — instead of the earlier round's measured-from-screenshots values, which
// had drifted from the reference (17.5dp insets, 20dp radius, 16sp titles).

package com.mochyy.mochymusic.ui.screens.settings.muzostyle

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeSettingsTokens as MT

internal object MuzoSettingsTokens {
    // colours, resolved through the Mornye palette
    val Page: Color get() = MT.Scrim               // the page behind the settings sheet
    val Group: Color get() = MT.Group              // the sheet's grouped-row surface #2c2c2e
    val Divider: Color get() = MT.Divider         // the row hairline #38383a
    val Text: Color get() = MT.Text                // row titles
    val Secondary: Color get() = MT.Secondary     // values, descriptions, section headings
    val Icon: Color get() = MT.Secondary          // icons and chevrons
    val SwitchOffTrack: Color get() = MT.SwitchOff
    val SwitchThumb: Color get() = MT.SwitchThumb

    // layout (dp), the Mornye style's own
    val GroupInset = MT.GroupInset                 // 16dp, settingsHorizontalInset on a phone
    val GroupRadius = MT.GroupRadius               // 28dp, the Mornye group radius
    val RowHeight = MT.RowMinHeight                // 28dp minimum
    val DividerThickness = 1.dp
    val DividerStart = MT.RowPaddingH              // 16dp at both ends
    val IconStart = MT.RowPaddingH
    val IconSize = 24.dp
    val TitleStart = MT.RowPaddingH
    val ChevronEnd = MT.RowPaddingH
    val GroupGap = MT.SectionTop

    // type (sp), the Mornye style's Cupertino roles on Inter
    val RowTitle = MT.RowTitle                     // 17sp bodyLarge
    val RowValue = MT.RowSubtitle                  // 13sp bodySmall
    val SectionHeading = MT.SectionHeading         // 17sp w600
    val LargeTitle = MT.LargeTitle
}
