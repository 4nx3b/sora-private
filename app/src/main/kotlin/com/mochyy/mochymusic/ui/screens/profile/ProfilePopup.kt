package com.mochyy.mochymusic.ui.screens.profile

// The home profile sheet: a Mornye page sheet that rises over the app when the avatar in the
// top-end corner is tapped, ported one to one from https://github.com/mornyeapp/Mornye
// (lib/widgets/mornye_page_sheet.dart + the reference's account sheet):
//
//  - it rises over the current page — the app behind stays visible, dimmed by the modal barrier
//    and blurred through [ProfilePopup.morph] exactly as the old popup did — to just under the
//    status bar, with 38dp rounded top corners, on the slow spring (500 ms, no bounce);
//  - its root header carries the listener's name at the leading edge and the round glass Close
//    control at the trailing end; a drag down at the top of the sheet dismisses it;
//  - the profile card (avatar, name, @handle) then one group of pills — Messages, Recently
//    played, Device profile, Notifications and Settings — drawn as the Mornye kit draws its
//    rows: #2c2c2e group of 28dp radius, 16dp sides, 17sp titles, Cupertino glyphs, hairlines;
//  - the Settings pill opens the main settings page INSIDE the sheet as its own pushed page
//    (the back disc returns to the profile), exactly as pages pushed from a Mornye sheet open
//    inside it; its rows navigate as the sheet closes.

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.constants.ProfilePicUriKey
import com.mochyy.mochymusic.muzo.MuzoAuthService
import com.mochyy.mochymusic.muzo.MuzoProfile
import com.mochyy.mochymusic.muzo.MuzoSession
import com.mochyy.mochymusic.muzo.muzoCachedUser
import com.mochyy.mochymusic.ui.screens.muzo.MuzoFriendsRoute
import com.mochyy.mochymusic.ui.screens.devices.showDeviceIntegration
import com.mochyy.mochymusic.ui.screens.settings.SettingsListRoute
import com.mochyy.mochymusic.ui.screens.settings.SettingsPaneRoutes
import com.mochyy.mochymusic.ui.screens.settings.openSettingsPage
import com.mochyy.mochymusic.ui.screens.settings.importsync.YouTubeSyncRoute
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeChevron
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeFontFamily
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeGlassDiscButton
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeIcon
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeIcons
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyePageSheetOverlay
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeRowDivider
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeSearchField
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeSettingsGroup
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeSettingsTokens as MT
import com.mochyy.mochymusic.ui.screens.settings.mornye.mornyeGlyph
import com.mochyy.mochymusic.ui.screens.settings.mornye.mornyeVerticalScroll
import com.mochyy.mochymusic.ui.screens.settings.mornye.rememberMornyeScrollState
import com.mochyy.mochymusic.utils.rememberPreference
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer

/** The sheet's two pages: the profile itself, and the main settings pushed inside the sheet. */
internal enum class ProfileSheetPage { Profile, Settings }

object ProfilePopup {
    internal val visible = androidx.compose.runtime.mutableStateOf(false)

    internal var anchor: androidx.compose.ui.geometry.Rect? = null
        private set

    /** 0 closed .. 1 open; MainActivity blurs the page behind with it. */
    internal var morph by androidx.compose.runtime.mutableFloatStateOf(0f)

    private var lastAnchor: androidx.compose.ui.geometry.Rect? = null

    internal fun usable(rect: androidx.compose.ui.geometry.Rect?): Boolean =
        rect != null && rect.width > 1f && rect.height > 1f && rect.left >= 0f && rect.top >= 0f

    /** [anchor] is the tapped avatar in window coordinates (kept for callers; the sheet rises whole) */
    fun open(anchor: androidx.compose.ui.geometry.Rect?) {
        if (!visible.value) {
            this.anchor = if (usable(anchor)) anchor.also { lastAnchor = it } else lastAnchor
        }
        visible.value = true
    }

    fun close() {
        visible.value = false
    }
}

@Composable
fun ProfilePopupHost(navController: NavController) {
    val state = ProfilePopup.visible
    if (!state.value && ProfilePopup.morph == 0f) return
    val context = LocalContext.current
    val token by remember(context) { MuzoSession.tokenFlow(context) }.collectAsState(MuzoSession.token(context))
    var user by remember { mutableStateOf<MuzoAuthService.MuzoUser?>(null) }
    var profile by remember { mutableStateOf<MuzoProfile?>(null) }
    val (localPicture) = rememberPreference(ProfilePicUriKey, "")
    LaunchedEffect(token) {
        user = if (token != null) muzoCachedUser(context) else null
        profile = user?.username?.takeIf { it.isNotBlank() }?.let { name ->
            @Suppress("UNCHECKED_CAST")
            (com.mochyy.mochymusic.muzo.MuzoSocialService.profile(context, name) as? MuzoAuthService.Answer.Ok<MuzoProfile>)?.value
        }
    }

    // the sheet's own page stack: the profile page, and the main settings pushed inside it
    var page by remember { mutableStateOf(ProfileSheetPage.Profile) }
    BackHandler(enabled = state.value) {
        if (page == ProfileSheetPage.Settings) page = ProfileSheetPage.Profile else ProfilePopup.close()
    }

    // leaving the sheet always returns to the profile page for the next open
    LaunchedEffect(state.value) {
        if (!state.value) page = ProfileSheetPage.Profile
    }

    // the phone's paired devices live in a sheet, opened over whatever page is showing
    val sheets = com.mochyy.mochymusic.ui.component.LocalZoomOutOverlayState.current
    val devicesLink = com.mochyy.mochymusic.ui.screens.devices.rememberDevicesLink()

    val go: (String) -> Unit = { route ->
        ProfilePopup.close()
        // a settings page opened straight from the sheet lands on the settings list first, so
        // back from the subpage returns to the settings home instead of to wherever the sheet
        // opened from — the same stack the nav bar's own Settings tab builds
        if (route != SettingsListRoute && route in SettingsPaneRoutes) {
            val onList = navController.currentBackStack.value.any {
                it.destination.route == SettingsListRoute
            }
            if (!onList) {
                navController.navigate(SettingsListRoute) { launchSingleTop = true }
            }
            navController.openSettingsPage(route)
        } else {
            navController.navigate(route)
        }
    }

    val signedIn = token != null
    val username = user?.username?.takeIf { it.isNotBlank() }
    val displayName = profile?.name?.ifBlank { null } ?: user?.name?.ifBlank { null } ?: username
        ?: stringResource(R.string.sora_popup_guest)

    MornyePageSheetOverlay(
        visible = state.value,
        onDismiss = { ProfilePopup.close() },
        presence = { ProfilePopup.morph = it },
    ) {
        // the page switch inside the sheet: the new page slides in from the right (350 ms), as
        // Mornye's slidePageRoute runs it, and the one behind holds
        AnimatedContent(
            targetState = page,
            transitionSpec = {
                (slideInHorizontally(tween(350)) { it } + fadeIn(tween(150))) togetherWith
                    (slideOutHorizontally(tween(350)) { -it / 4 } + fadeOut(tween(120)))
            },
            label = "profileSheetPages",
        ) { current ->
            when (current) {
                ProfileSheetPage.Profile -> ProfileSheetPageContent(
                    name = displayName,
                    handle = username,
                    avatarUrl = user?.avatar_url ?: user?.avatar ?: profile?.avatarUrl
                        ?: localPicture.ifBlank { null },
                    signedIn = signedIn,
                    onCard = {
                        if (signedIn && username != null) {
                            go(com.mochyy.mochymusic.ui.screens.muzo.muzoProfileRoute(username))
                        } else {
                            go(YouTubeSyncRoute)
                        }
                    },
                    onMessages = { go(MuzoFriendsRoute) },
                    onRecentlyPlayed = { go("history") },
                    onDeviceProfile = { ProfilePopup.close(); sheets.showDeviceIntegration(devicesLink) },
                    onNotifications = {
                        ProfilePopup.close()
                        runCatching {
                            context.startActivity(
                                android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                    .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName)
                                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
                            )
                        }
                    },
                    onSettings = { page = ProfileSheetPage.Settings },
                    header = {
                        ProfileSheetRootHeader(
                            title = displayName,
                            onClose = { ProfilePopup.close() },
                        )
                    },
                )
                ProfileSheetPage.Settings -> SettingsSheetPageContent(
                    header = {
                        ProfileSheetPushedHeader(
                            title = stringResource(R.string.settings),
                            onBack = { page = ProfileSheetPage.Profile },
                        )
                    },
                    onOpen = go,
                )
            }
        }
    }
}

/** the sheet's root header: the listener's name at the leading edge, the glass Close at the end */
@Composable
private fun ProfileSheetRootHeader(title: String, onClose: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = MT.GroupInset,
                end = MT.GroupInset,
                top = MT.SheetHeaderTop,
                bottom = MT.SheetHeaderBottom,
            ),
    ) {
        androidx.compose.foundation.text.BasicText(
            title,
            style = TextStyle(
                fontSize = MT.RootTitle,
                fontWeight = MT.RootTitleWeight,
                fontFamily = MornyeFontFamily,
                color = MT.Text,
                letterSpacing = MT.RootTitleTracking.sp,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(12.dp))
        MornyeGlassDiscButton(
            glyph = mornyeGlyph(MornyeIcons.xmark),
            contentDescription = null,
            onClick = onClose,
        )
    }
}

/** the sheet's pushed-page header: the glass back disc and the page name centred, 17sp w600 */
@Composable
private fun ProfileSheetPushedHeader(title: String, onBack: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = MT.GroupInset,
                end = MT.GroupInset,
                top = MT.SheetHeaderTop,
                bottom = MT.SheetHeaderBottom,
            ),
    ) {
        MornyeGlassDiscButton(
            glyph = mornyeGlyph(MornyeIcons.back),
            contentDescription = null,
            onClick = onBack,
        )
        Box(
            Modifier
                .weight(1f)
                .padding(horizontal = MT.SheetHeaderMiddleSpacing),
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.foundation.text.BasicText(
                title,
                style = TextStyle(
                    fontSize = MT.SheetTitle,
                    fontWeight = MT.SheetTitleWeight,
                    fontFamily = MornyeFontFamily,
                    color = MT.Text,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        // the far side of the header balances the back disc's 44dp
        Spacer(Modifier.size(MT.SheetHeaderButton))
    }
}

/** one page of the sheet: its scrolling content under the room for [header], which pins above */
@Composable
private fun SheetPage(
    header: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    val scroll = rememberMornyeScrollState()
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .mornyeVerticalScroll(scroll),
        ) {
            Spacer(Modifier.height(MT.SheetHeaderTop + MT.SheetHeaderButton + MT.SheetHeaderBottom))
            content()
            Spacer(Modifier.height(bottom + 16.dp))
        }
        header()
    }
}

/** the profile page: the profile card, then the one group of pills */
@Composable
private fun ProfileSheetPageContent(
    name: String,
    handle: String?,
    avatarUrl: String?,
    signedIn: Boolean,
    onCard: () -> Unit,
    onMessages: () -> Unit,
    onRecentlyPlayed: () -> Unit,
    onDeviceProfile: () -> Unit,
    onNotifications: () -> Unit,
    onSettings: () -> Unit,
    header: @Composable () -> Unit,
) {
    SheetPage(header = header) {
        // the profile card: the reference's account row — avatar 56, name 17sp, @handle 15sp
        MornyeSettingsGroup {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onCard)
                    .padding(horizontal = MT.RowPaddingH, vertical = 16.dp),
            ) {
                SheetAvatar(avatarUrl, 56.dp)
                Spacer(Modifier.width(MT.RowIconGap))
                Column(Modifier.weight(1f)) {
                    androidx.compose.foundation.text.BasicText(
                        name,
                        style = TextStyle(
                            fontSize = MT.RowTitle,
                            fontWeight = FontWeight.W500,
                            fontFamily = MornyeFontFamily,
                            color = MT.Text,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (handle != null) {
                        Spacer(Modifier.height(MT.SubtitleGap))
                        androidx.compose.foundation.text.BasicText(
                            "@$handle",
                            style = TextStyle(
                                fontSize = MT.RowSubtitleMedium,
                                fontFamily = MornyeFontFamily,
                                color = MT.Secondary,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.width(MT.SwitchGap))
                MornyeChevron()
            }
        }
        if (!signedIn) {
            // the sign-in pill, drawn as the reference's filled button: the accent fill, a
            // white 17sp label, the 12dp control radius, 22dp sides
            Spacer(Modifier.height(12.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MT.GroupInset)
                    .heightIn(min = 50.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MT.Check)
                    .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onCard)
                    .padding(horizontal = 22.dp, vertical = 12.dp),
            ) {
                androidx.compose.foundation.text.BasicText(
                    stringResource(R.string.sora_popup_sign_in),
                    style = TextStyle(
                        fontSize = MT.RowTitle,
                        fontWeight = FontWeight.W600,
                        fontFamily = MornyeFontFamily,
                        color = Color.White,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        // the pills: Messages, Recently played, Device profile, Notifications, Settings
        MornyeSettingsGroup {
            PillRow(stringResource(R.string.sora_popup_messages), MornyeIcons.ellipsesBubble, onMessages)
            MornyeRowDivider()
            PillRow(stringResource(R.string.recently_played), MornyeIcons.clock, onRecentlyPlayed)
            MornyeRowDivider()
            PillRow(stringResource(R.string.sora_popup_device_profile), MornyeIcons.devicePhonePortrait, onDeviceProfile)
            MornyeRowDivider()
            PillRow(stringResource(R.string.sora_popup_notifications), MornyeIcons.bell, onNotifications)
            MornyeRowDivider()
            PillRow(stringResource(R.string.settings), MornyeIcons.gearAlt, onSettings)
        }
    }
}

/** one pill of the sheet: a 24dp Cupertino glyph, a 17sp title, the forward chevron */
@Composable
private fun PillRow(title: String, glyph: Int, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = MT.RowMinHeight)
            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
            .padding(horizontal = MT.RowPaddingH, vertical = MT.RowPaddingV),
    ) {
        MornyeIcon(glyph = mornyeGlyph(glyph), size = 24.dp, tint = MT.Secondary)
        Spacer(Modifier.width(MT.RowIconGap))
        androidx.compose.foundation.text.BasicText(
            title,
            style = TextStyle(
                fontSize = MT.RowTitle,
                fontFamily = MornyeFontFamily,
                color = MT.Text,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(MT.SwitchGap))
        MornyeChevron()
    }
}

/** the avatar of the profile card: the stored picture, else the person glyph on a dark disc */
@Composable
private fun SheetAvatar(url: String?, size: androidx.compose.ui.unit.Dp) {
    if (url != null) {
        AsyncImage(
            model = url,
            placeholder = painterResource(R.drawable.person),
            error = painterResource(R.drawable.person),
            contentDescription = null,
            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(CircleShape),
        )
    } else {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(Color(0xFF1C1C1E)),
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.material3.Icon(
                painter = painterResource(R.drawable.person),
                contentDescription = null,
                tint = MT.Secondary,
                modifier = Modifier.size(size / 2),
            )
        }
    }
}

/**
 * The main settings page pushed inside the sheet: the glass search pill, then the categories as
 * one inset group of tinted Cupertino-glyph rows — the same rows the app's settings home draws.
 */
@Composable
private fun SettingsSheetPageContent(
    header: @Composable () -> Unit,
    onOpen: (String) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    SheetPage(header = header) {
        MornyeSearchField(
            query = query,
            onQueryChange = { query = it },
            hint = stringResource(R.string.settings_search_placeholder),
        )
        Spacer(Modifier.height(8.dp))
        MornyeSettingsGroup {
            val specs = com.mochyy.mochymusic.ui.screens.settings.sora.SettingsTileSpecs
            specs.values.forEachIndexed { index, spec ->
                val title = stringResource(spec.title)
                if (query.isBlank() || title.contains(query, ignoreCase = true)) {
                    CategoryRow(
                        title = title,
                        glyph = SheetCategoryGlyphs[spec.id] ?: MornyeIcons.gearAlt,
                        tint = SheetCategoryTints[spec.id] ?: MT.Text,
                        onClick = { onOpen(spec.route) },
                    )
                    if (index < specs.size - 1) MornyeRowDivider()
                }
            }
        }
    }
}

/** one category row of the settings page inside the sheet, as the settings home draws them */
@Composable
private fun CategoryRow(title: String, glyph: Int, tint: Color, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = MT.RowMinHeight)
            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
            .padding(horizontal = MT.RowPaddingH, vertical = MT.RowPaddingV),
    ) {
        // the category's coloured tile, as the settings home's rows carry theirs
        com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeCategoryTile(glyph = glyph, color = tint)
        Spacer(Modifier.width(MT.RowIconGap))
        androidx.compose.foundation.text.BasicText(
            title,
            style = TextStyle(
                fontSize = MT.RowTitle,
                fontFamily = MornyeFontFamily,
                color = MT.Text,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(MT.SwitchGap))
        MornyeChevron()
    }
}

// the colour[600] each category's tile wears inside the sheet, matching the settings home's
private val SheetCategoryTints = mapOf(
    com.mochyy.mochymusic.ui.screens.settings.layout.SettingsCatalog.AudioLab to Color(0xFFF4511E),      // deepOrange600
    com.mochyy.mochymusic.ui.screens.settings.layout.SettingsCatalog.Playback to Color(0xFF3949AB),     // indigo600
    com.mochyy.mochymusic.ui.screens.settings.layout.SettingsCatalog.Behaviour to Color(0xFF1E88E5),   // blue600
    com.mochyy.mochymusic.ui.screens.settings.layout.SettingsCatalog.Customisation to Color(0xFF8E24AA), // purple600
    com.mochyy.mochymusic.ui.screens.settings.layout.SettingsCatalog.Storage to Color(0xFF546E7A),      // blueGrey600
    com.mochyy.mochymusic.ui.screens.settings.layout.SettingsCatalog.Integrations to Color(0xFF00ACC1), // cyan600
)

private val SheetCategoryGlyphs = mapOf(
    com.mochyy.mochymusic.ui.screens.settings.layout.SettingsCatalog.AudioLab to MornyeIcons.sliderHorizontal3,
    com.mochyy.mochymusic.ui.screens.settings.layout.SettingsCatalog.Playback to MornyeIcons.gauge,
    com.mochyy.mochymusic.ui.screens.settings.layout.SettingsCatalog.Behaviour to MornyeIcons.gearAlt,
    com.mochyy.mochymusic.ui.screens.settings.layout.SettingsCatalog.Customisation to MornyeIcons.paintbrush,
    com.mochyy.mochymusic.ui.screens.settings.layout.SettingsCatalog.Storage to MornyeIcons.tray,
    com.mochyy.mochymusic.ui.screens.settings.layout.SettingsCatalog.Integrations to MornyeIcons.link,
)

/**
 * MainActivity applies this to the page behind the sheet: a 32 dp blur that follows the sheet's
 * presence (API 31+), a dark dim below that — the reference's page behind its page sheet.
 */
@Composable
fun profilePopupBackdropBlur(): Modifier {
    return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
        Modifier.graphicsLayer {
            val p = ProfilePopup.morph.coerceIn(0f, 1f)
            val radius = (32f * p).dp.toPx()
            renderEffect = if (p > 0f) androidx.compose.ui.graphics.BlurEffect(radius, radius, androidx.compose.ui.graphics.TileMode.Decal) else null
        }
    } else {
        Modifier.drawWithContent {
            drawContent()
            val p = ProfilePopup.morph.coerceIn(0f, 1f)
            if (p > 0f) drawRect(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.6f * p))
        }
    }
}
