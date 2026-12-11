// GestureScreen.kt
// The Customisation page on the Mornye settings kit: the sheet page with the search field under its
// title, then every section as a Mornye heading over groups of rows — switch rows, sliders and
// choice chips where the old page drew its own cards and preview pagers (the previews stay only
// for the blur and the navigation bar, inside their groups). GestureScreen forwards to it.

package com.mochyy.mochymusic.ui.screens.gesture

import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.mochyy.mochymusic.LocalPlayerConnection
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.constants.HomeStyle
import com.mochyy.mochymusic.constants.HomeStyleKey
import com.mochyy.mochymusic.constants.LandscapeFullCoverKey
import com.mochyy.mochymusic.constants.PlayerStyle
import com.mochyy.mochymusic.constants.PlayerStyleKey
import com.mochyy.mochymusic.constants.PlaylistStyle
import com.mochyy.mochymusic.constants.PlaylistStyleKey
import com.mochyy.mochymusic.constants.PlayerSwipeDownAnywhereKey
import com.mochyy.mochymusic.constants.PlayerSwipeUpFollowsKey
import com.mochyy.mochymusic.constants.SwipeLeftActionKey
import com.mochyy.mochymusic.constants.SwipeRightActionKey
import com.mochyy.mochymusic.constants.ThumbnailCornerRadiusKey
import com.mochyy.mochymusic.ui.component.DefaultSwipeLeft
import com.mochyy.mochymusic.ui.component.DefaultSwipeRight
import com.mochyy.mochymusic.ui.component.HomeCardCornerRadius
import com.mochyy.mochymusic.ui.component.LocalPlayerBottomSheetState
import com.mochyy.mochymusic.ui.component.LocalSettingsScroll
import com.mochyy.mochymusic.ui.component.SettingsHighlight
import com.mochyy.mochymusic.ui.component.SettingsPlacement
import com.mochyy.mochymusic.ui.component.SongSwipeAction
import com.mochyy.mochymusic.ui.component.reveal
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeChoiceChips
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeFontFamily
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeIcons
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeSettingsTokens
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoGroup
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSearchField
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSectionHeading
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSettingsPage
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSwitchRow
import com.mochyy.mochymusic.ui.screens.settings.BottomBarHighlightKey
import com.mochyy.mochymusic.ui.screens.settings.TopBarHighlightKey
import com.mochyy.mochymusic.utils.rememberEnumPreference
import com.mochyy.mochymusic.utils.rememberPreference
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filter

@Composable
fun GestureScreen(navController: NavController) = CustomisationScreen(navController)

// the customize page's parts in order, with what a search or a settings result can find each one by
private enum class CustomiseSection(@StringRes val titleRes: Int, val keys: List<String>, val words: String) {
    ICONS(R.string.customise_icons, listOf("Icons", "App icon"), "icon icons app launcher home screen mochy outline anime material you white black dark transparent"),
    SOFT_DARK(R.string.customise_soft_dark, listOf("Enable soft dark mode"), "soft dark mode theme charcoal grey gray dim night colours colors"),
    FONT(R.string.customise_font, listOf(FontHighlightKey), "font typeface ttf otf import system heading subheading global bold italic light customizer 폰트 글꼴"),
    ROUNDING(R.string.customise_cover_rounding, listOf("Cover rounding"), "cover rounding corner radius square rounded art"),
    PLAYLIST(R.string.customise_playlist_styles, listOf("Playlist styles"), "playlist styles flow classic minimal header"),
    PLAYER(R.string.customise_player_styles, listOf("Player styles"), "player styles flagship turntable ipod poster timeline lyrics editor customize"),
    HOME(R.string.customise_home_styles, listOf("Home styles"), "home styles mochyy listen now hop in hero"),
    // one Acrylic blur card: the old Blur card and the glass card merged (its keys and words kept so search still finds it)
    BLUR(R.string.appearance_blur, listOf("Blur", "Progressive blur", "Blur quality", "Blur strength", "Acrylic blur", "Frosted blur", "Frosted glass", "Grain amount", "Grain size"), "blur acrylic glass frosted progressive flat quality low high strength px grain tint saturation nav bar miniplayer slider toggle switch liquid glass"),
    NAVIGATION_BAR(R.string.navigation_bar_settings_title, listOf("Navigation bar"), "navigation bar nav tabs labels glow width height opacity transparency corner radius spacing dimensions"),
    AOD(R.string.aod_title, listOf("AOD custom"), "aod always on display screen saver dream bedside clock battery dim brightness pixel shift"),
    ANIMATION(R.string.appearance_animation, listOf("Animation", "Animation speed"), "animation speed motion transitions off faster slower"),
    LYRICS(R.string.appearance_lyrics_animation, listOf("Lyrics animation"), "lyrics animation style 1 2 boring plain shader glow wave"),
    TOP_BAR(R.string.customise_top_bar, listOf(TopBarHighlightKey), "top bar status bar player clock battery icons hide"),
    BOTTOM_BAR(R.string.customise_bottom_bar, listOf(BottomBarHighlightKey), "bottom bar navigation bar nav buttons gesture handle back home recents player hide"),
    GESTURE(R.string.customise_gesture, listOf("Gesture", "Swipe right", "Swipe left", "Swipe down anywhere to close"), "gesture swipe left right slide songs player close down");

    // launcher icons only switch on android 8+, where launchers draw adaptive icons
    val available: Boolean get() = this != ICONS || android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O

    // every word typed has to show up in the section's english words, its names, or its title in the app's language
    fun matches(query: String, shownTitle: String): Boolean {
        val words = query.trim().lowercase().split(' ').filter { it.isNotBlank() }
        if (words.isEmpty()) return true
        val haystack = (this.words + " " + keys.joinToString(" ") + " " + shownTitle).lowercase()
        return words.all { it in haystack }
    }
}

// settings > customisation: the Mornye sheet page, its search field, and its sections in order
@Composable
fun CustomisationScreen(navController: NavController) {
    var query by rememberSaveable { mutableStateOf("") }
    val fontSectionState = rememberFontSectionState()
    val titles = CustomiseSection.entries.associateWith { stringResource(it.titleRes) }
    val shown = CustomiseSection.entries.filter { it.available && it.matches(query, titles.getValue(it)) }
    // the sheet scrolls its own content, so the wide layout is read off the screen, not the scroll
    val configuration = LocalConfiguration.current
    val landscape = configuration.screenWidthDp > configuration.screenHeightDp && configuration.screenWidthDp >= 600

    MuzoSettingsPage(
        title = stringResource(R.string.customise_title),
        onBack = { navController.navigateUp() },
        searchBar = { MuzoSearchField(query, { query = it }, stringResource(R.string.settings_search_placeholder)) },
    ) {
        if (shown.isEmpty()) {
            Text(
                text = stringResource(R.string.customise_nothing_matches, query),
                color = MornyeSettingsTokens.Secondary,
                style = TextStyle(fontSize = 16.sp, fontFamily = MornyeFontFamily),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            )
        } else if (landscape && shown.size > 1) {
            // two balanced columns in landscape so the groups use the wide screen cleanly without crowding
            val left = shown.filterIndexed { index, _ -> index % 2 == 0 }
            val right = shown.filterIndexed { index, _ -> index % 2 == 1 }
            androidx.compose.foundation.layout.Row(
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.weight(1f)) { left.forEach { SectionBlock(it, fontSectionState, navController) } }
                Column(Modifier.weight(1f)) { right.forEach { SectionBlock(it, fontSectionState, navController) } }
            }
        } else {
            shown.forEach { SectionBlock(it, fontSectionState, navController) }
        }
    }
}

// one section under the search filter: its own box a settings result scrolls to and flashes
@Composable
private fun SectionBlock(
    section: CustomiseSection,
    fontSectionState: FontSectionState,
    navController: NavController,
) {
    Box(Modifier.highlightTarget(section.keys)) {
        CustomiseSectionContent(
            section,
            fontSectionState,
            onOpenGlass = { navController.navigate(com.mochyy.mochymusic.ui.screens.settings.GlassSettingsRoute) },
            onOpenNavigationBar = { navController.navigate(com.mochyy.mochymusic.ui.screens.settings.NavigationBarSettingsRoute) },
            onOpenAod = { navController.navigate(com.mochyy.mochymusic.ui.screens.settings.AodSettingsRoute) },
            onOpenFont = { navController.navigate(com.mochyy.mochymusic.ui.screens.settings.FontSettingsRoute) },
        )
    }
}

@Composable
private fun CustomiseSectionContent(
    section: CustomiseSection,
    fontSectionState: FontSectionState,
    onOpenGlass: () -> Unit = {},
    onOpenNavigationBar: () -> Unit = {},
    onOpenAod: () -> Unit = {},
    onOpenFont: () -> Unit = {},
) {
    when (section) {
        CustomiseSection.ICONS -> IconsSection()
        CustomiseSection.FONT -> FontSection(fontSectionState)
        CustomiseSection.ROUNDING -> {
            val (coverRadiusPx, onCoverRadiusChange) = rememberPreference(ThumbnailCornerRadiusKey, defaultValue = DefaultCoverRadius)
            CoverRoundingSection(
                radiusPx = coverRadiusPx,
                onRadiusChange = { next ->
                    onCoverRadiusChange(next)
                    HomeCardCornerRadius = next.dp
                },
            )
        }
        CustomiseSection.PLAYLIST -> {
            val (coverRadiusPx) = rememberPreference(ThumbnailCornerRadiusKey, defaultValue = DefaultCoverRadius)
            val (playlistStyle, onPlaylistStyleChange) = rememberEnumPreference(PlaylistStyleKey, defaultValue = PlaylistStyle.FLOW)
            StylePagerSection(
                category = stringResource(R.string.customise_playlist_styles),
                styles = PlaylistStyle.entries,
                selected = playlistStyle,
                nameOf = { it.displayName },
                onSelect = onPlaylistStyleChange,
            ) { PlaylistStylePreview(style = it, coverRadius = coverRadiusPx.dp) }
        }
        CustomiseSection.SOFT_DARK -> {
            val (softDark, setSoftDark) = rememberPreference(com.mochyy.mochymusic.constants.SoftDarkModeKey, defaultValue = true)
            Column {
                MuzoSectionHeading(stringResource(R.string.customise_soft_dark))
                MuzoGroup(
                    listOf(
                        {
                            MuzoSwitchRow(
                                title = stringResource(R.string.customise_soft_dark_enable),
                                description = stringResource(R.string.customise_soft_dark_desc),
                                glyph = MornyeIcons.moon,
                                checked = softDark,
                                onCheckedChange = setSoftDark,
                            )
                        },
                    ),
                    iconInset = true,
                )
            }
        }
        CustomiseSection.PLAYER -> PlayerSection()
        CustomiseSection.HOME -> {
            val (coverRadiusPx) = rememberPreference(ThumbnailCornerRadiusKey, defaultValue = DefaultCoverRadius)
            val (homeStyle, onHomeStyleChange) = rememberEnumPreference(HomeStyleKey, defaultValue = HomeStyle.MOCHYY)
            StylePagerSection(
                category = stringResource(R.string.customise_home_styles),
                styles = HomeStyle.entries,
                selected = homeStyle,
                nameOf = { it.displayName },
                onSelect = onHomeStyleChange,
            ) { HomeStylePreview(style = it, coverRadius = coverRadiusPx.dp) }
        }
        CustomiseSection.BLUR -> BlurSection(onOpen = onOpenGlass)
        CustomiseSection.NAVIGATION_BAR -> NavigationBarSection(onOpen = onOpenNavigationBar)
        CustomiseSection.FONT -> FontSection(onOpen = onOpenFont)
        CustomiseSection.AOD -> AodSection(onOpen = onOpenAod)
        CustomiseSection.ANIMATION -> AnimationSection()
        CustomiseSection.LYRICS -> LyricsStyleSection()
        CustomiseSection.TOP_BAR -> TopBarSection()
        CustomiseSection.BOTTOM_BAR -> BottomBarSection()
        CustomiseSection.GESTURE -> GestureSection()
    }
}

// the player has its own editor (covering both portrait and landscape cover styles), so this row opens it directly
@Composable
private fun PlayerSection() {
    val context = LocalContext.current
    val playerConnection = LocalPlayerConnection.current
    val playerSheetState = LocalPlayerBottomSheetState.current
    val playerStyle by rememberEnumPreference(PlayerStyleKey, defaultValue = PlayerStyle.FLAGSHIP)
    val playFirst = stringResource(R.string.customise_play_first)
    Column {
        PlayerStyleCard(
            selected = playerStyle,
            onOpenEditor = {
                val hasMedia = playerConnection?.player?.currentMediaItem != null
                if (hasMedia) {
                    playerSheetState?.expandSoft()
                    playerConnection?.requestPlayerStudio()
                } else {
                    Toast.makeText(context, playFirst, Toast.LENGTH_SHORT).show()
                }
            },
        )
        LandscapePlayerCard()
    }
}

// the flagship turned sideways: a rounded square beside the controls, or the whole cover melting into them
@Composable
private fun LandscapePlayerCard() {
    val (fullCover, setFullCover) = rememberPreference(LandscapeFullCoverKey, defaultValue = false)
    Column {
        MuzoSectionHeading(stringResource(R.string.customise_landscape_player))
        MuzoGroup(
            listOf(
                {
                    MuzoSwitchRow(
                        title = stringResource(R.string.customise_landscape_full_cover),
                        description = stringResource(R.string.customise_landscape_full_cover_desc),
                        glyph = MornyeIcons.photoOnRectangle,
                        checked = fullCover,
                        onCheckedChange = setFullCover,
                    )
                },
            ),
            iconInset = true,
        )
    }
}

@Composable
private fun GestureSection() {
    val (right, setRight) = rememberEnumPreference(SwipeRightActionKey, defaultValue = DefaultSwipeRight)
    val (left, setLeft) = rememberEnumPreference(SwipeLeftActionKey, defaultValue = DefaultSwipeLeft)
    Column {
        MuzoSectionHeading(stringResource(R.string.customise_gesture))
        MuzoGroup(
            listOf(
                { SwipePickerRow(stringResource(R.string.customise_swipe_right), stringResource(R.string.customise_swipe_right_desc), right, setRight, MornyeIcons.chevronRight) },
                { SwipePickerRow(stringResource(R.string.customise_swipe_left), stringResource(R.string.customise_swipe_left_desc), left, setLeft, MornyeIcons.chevronLeft) },
            ),
        )
        PlayerGestureCard()
    }
}

// one swipe direction in the gesture group: its glyph and name over Mornye chips that pick what the swipe does,
// drawn in the kit's own type — the title medium 17, the note regular 13, the chips 15 w500/w600
@Composable
private fun SwipePickerRow(title: String, subtitle: String, action: SongSwipeAction, onPick: (SongSwipeAction) -> Unit, glyph: Int) {
    val haptic = LocalHapticFeedback.current
    Column(Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = MornyeSettingsTokens.RowPaddingH, end = MornyeSettingsTokens.RowPaddingH, top = 12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeIcon(
                    glyph = com.mochyy.mochymusic.ui.screens.settings.mornye.mornyeGlyph(glyph),
                    size = 24.dp,
                    tint = MornyeSettingsTokens.Secondary,
                )
                Spacer(Modifier.width(MornyeSettingsTokens.RowIconGap))
                Text(
                    text = title,
                    color = MornyeSettingsTokens.Text,
                    style = TextStyle(fontSize = MornyeSettingsTokens.RowTitle, fontWeight = MornyeSettingsTokens.RowTitleWeight, fontFamily = MornyeFontFamily),
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = MornyeSettingsTokens.Secondary,
                style = TextStyle(fontSize = MornyeSettingsTokens.RowSubtitle, fontWeight = MornyeSettingsTokens.RowSubtitleWeight, fontFamily = MornyeFontFamily),
                modifier = Modifier.padding(start = 24.dp + MornyeSettingsTokens.RowIconGap),
            )
        }
        MornyeChoiceChips(
            options = SongSwipeAction.entries.map { stringResource(it.title) },
            selectedIndex = SongSwipeAction.entries.indexOf(action),
            onSelect = { picked ->
                val next = SongSwipeAction.entries[picked]
                if (next != action) {
                    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    onPick(next)
                }
            },
            modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 12.dp),
        )
    }
}

// the open player's own gestures, out of the box only its top strip and its cover close it with a swipe down so a crooked swipe over the controls cant throw it away, and this brings back closing it from anywhere for those who'd rather not reach for the top of a tall phone
@Composable
private fun PlayerGestureCard() {
    val (anywhere, setAnywhere) = rememberPreference(PlayerSwipeDownAnywhereKey, defaultValue = false)
    val (follows, setFollows) = rememberPreference(PlayerSwipeUpFollowsKey, defaultValue = true)
    MuzoGroup(
        listOf(
            {
                MuzoSwitchRow(
                    title = stringResource(R.string.customise_swipe_down_anywhere),
                    glyph = MornyeIcons.chevronDown,
                    checked = anywhere,
                    onCheckedChange = setAnywhere,
                )
            },
            {
                MuzoSwitchRow(
                    title = stringResource(R.string.customise_swipe_up_follows),
                    glyph = MornyeIcons.chevronUp,
                    checked = follows,
                    onCheckedChange = setFollows,
                )
            },
        ),
        iconInset = true,
    )
}

// a section a search result or a related row points at scrolls into view and its outline flashes once
@Composable
internal fun Modifier.highlightTarget(keys: List<String>): Modifier {
    val requester = remember { BringIntoViewRequester() }
    val flash = remember { Animatable(0f) }
    val settingsScroll = LocalSettingsScroll.current
    val density = LocalDensity.current
    val placement = remember { SettingsPlacement() }
    LaunchedEffect(keys) {
        // watched, not keyed on: clearing the request restarted the effect and cut it off before it scrolled
        snapshotFlow { SettingsHighlight.pending }.filter { it in keys }.collect {
            SettingsHighlight.pending = null
            // let the page finish opening first, or it scrolls while still sliding in
            delay(320)
            val target = placement.coords
            if (settingsScroll != null && target != null) settingsScroll.reveal(target, density) else requester.bringIntoView()
            flash.animateTo(1f, tween(220))
            flash.animateTo(0f, tween(900))
        }
    }
    return this
        .bringIntoViewRequester(requester)
        .onPlaced { placement.coords = it }
        .drawWithContent {
            drawContent()
            val a = flash.value
            if (a > 0f) {
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.9f * a),
                    cornerRadius = CornerRadius(22.dp.toPx()),
                    style = Stroke(width = 2.dp.toPx()),
                )
            }
        }
}
