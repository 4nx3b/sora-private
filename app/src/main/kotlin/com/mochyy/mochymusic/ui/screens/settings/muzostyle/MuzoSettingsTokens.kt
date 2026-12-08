// MuzoSettingsTokens.kt
// Every value below was measured with PIL from the user's Muzo screenshots (1080 x 2412 px, 2.628 px per dp):
// attachments/Screenshot_20261208-210513_Muzo-4310e8.png (settings home), -210521_Muzo-481e7a.png (Appearance),
// -210529_Muzo-6382c4.png (Integrations). Two colours are raised for contrast and are marked as such.

package com.mochyy.mochymusic.ui.screens.settings.muzostyle

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal object MuzoSettingsTokens {
    // colours (sampled)
    val Page = Color(0xFF000000)            // page background
    val Group = Color(0xFF1C1C1E)           // grouped-row surface (28, 28, 30)
    val Divider = Color(0xFF616162)         // 1 px row divider (97, 97, 98)
    val Text = Color(0xFFFFFFFF)            // row titles, 17.0:1 on Group
    val Secondary = Color(0xFF98989F)       // values, descriptions, section headings: 5.94:1 on Group, 7.33:1 on Page
    // icons and chevrons: sampled #636366 is 2.84:1 on Group; raised to the nearest 3:1 grey
    val Icon = Color(0xFF67676A)
    val SwitchOffTrack = Color(0xFF3D3D41)  // sampled; 1.57:1 on Group, so the off switch also gets an Icon-grey outline
    val SwitchThumb = Color(0xFFFFFFFF)

    // layout (dp)
    val GroupInset = 17.5.dp                // group edge to screen edge, each side
    val GroupRadius = 20.dp                 // measured 20.2 dp
    val RowHeight = 52.dp                   // measured 52.1-52.5 dp per row
    val DividerThickness = 0.5.dp           // 1 px at 2.6x
    val DividerStart = 62.4.dp              // divider starts past the icon, from the group edge
    val IconStart = 23.6.dp                 // icon left edge, from the group edge
    val IconSize = 18.dp                    // measured 16.7-17.9 dp
    val TitleStart = 63.9.dp                // title left edge, from the group edge
    val ChevronEnd = 37.dp                  // chevron right edge sits ~339 dp into a ~376 dp group
    val GroupGap = 57.5.dp                  // space between groups, the section heading sits in it

    // type (sp), from measured text heights
    val RowTitle = 16.sp
    val RowValue = 15.sp                    // value text ~15 dp tall incl. descenders
    val SectionHeading = 13.sp
    val LargeTitle = 28.sp
}
