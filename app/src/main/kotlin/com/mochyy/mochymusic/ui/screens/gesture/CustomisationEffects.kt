// CustomisationEffects.kt
// The Customisation page's effect sections on the Mornye kit: the blur group with its kept live
// preview and the acrylic page link, animation, the lyric styles as choice chips with the reading
// toggles under them, and the player's bars — each one a Mornye group of switch rows and sliders.
// The little live previews stay only where the user keeps them: the blur and the navigation bar.

package com.mochyy.mochymusic.ui.screens.gesture

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.constants.AnimationSpeedKey
import com.mochyy.mochymusic.constants.BlurQuality
import com.mochyy.mochymusic.constants.BlurQualityKey
import com.mochyy.mochymusic.constants.BlurStrengthPxKey
import com.mochyy.mochymusic.constants.DisableBlurKey
import com.mochyy.mochymusic.constants.EnableElementBlurAnimatorKey
import com.mochyy.mochymusic.constants.EnableProgressiveBlurKey
import com.mochyy.mochymusic.constants.LyricsMotionStyle
import com.mochyy.mochymusic.constants.LyricsMotionStyleKey
import com.mochyy.mochymusic.constants.PlayerNavBarDefault
import com.mochyy.mochymusic.constants.PlayerNavBarKey
import com.mochyy.mochymusic.constants.PlayerStatusBarDefault
import com.mochyy.mochymusic.constants.PlayerStatusBarKey
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeChoiceChips
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeFontFamily
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeIcons
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeSettingsTokens
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoFooterNote
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoGroup
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoRow
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSectionHeading
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSliderRow
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSwitchRow
import com.mochyy.mochymusic.ui.theme.RoundedCornerShape
import com.mochyy.mochymusic.ui.utils.AnimationSpeeds
import com.mochyy.mochymusic.ui.utils.animationSpeedLabel
import com.mochyy.mochymusic.utils.rememberEnumPreference
import com.mochyy.mochymusic.utils.rememberPreference
import kotlin.math.abs
import kotlin.math.roundToInt

private const val MinBlurStrength = 10f
private const val MaxBlurStrength = 50f

// the glass's strength until someone moves the slider, and where the reset puts it back
private const val DefaultBlurStrength = 25f

// glass blur: on or off, progressive or flat bars, low or high quality, and how strong, with the app's own glass as the preview
@Composable
internal fun BlurSection(modifier: Modifier = Modifier, onOpen: () -> Unit = {}) {
    // one Acrylic blur setting: the switch writes the blur and the acrylic chrome together
    val context = LocalContext.current
    val (disableBlur, _) = rememberPreference(DisableBlurKey, defaultValue = false)
    val (progressive, onProgressive) = rememberPreference(EnableProgressiveBlurKey, defaultValue = true)
    val (quality, onQuality) = rememberEnumPreference(BlurQualityKey, com.mochyy.mochymusic.ui.component.DefaultBlurQuality)
    val (strength, onStrength) = rememberPreference(BlurStrengthPxKey, defaultValue = DefaultBlurStrength)
    val haptic = LocalHapticFeedback.current
    var lastTick by remember { mutableIntStateOf((strength / 5f).roundToInt()) }
    val blurOn = !disableBlur
    val defaultQuality = com.mochyy.mochymusic.ui.component.DefaultBlurQuality
    val changed = disableBlur || !progressive || quality != defaultQuality || abs(strength - DefaultBlurStrength) >= 0.5f

    Column(modifier.fillMaxWidth()) {
        MuzoGroup(
            listOf(
                {
                    MuzoSwitchRow(
                        title = stringResource(R.string.appearance_blur),
                        description = stringResource(R.string.appearance_blur_desc),
                        glyph = MornyeIcons.eye,
                        checked = blurOn,
                        onCheckedChange = { com.mochyy.mochymusic.ui.component.liquid.setAcrylicBlur(context, it) },
                    )
                },
                // the kept live preview: the app's own glass as the sample
                { BlurPreviewBlock() },
                {
                    MuzoSwitchRow(
                        title = stringResource(R.string.appearance_progressive_blur),
                        description = stringResource(R.string.appearance_progressive_blur_desc),
                        glyph = MornyeIcons.circleLefthalfFill,
                        checked = progressive,
                        onCheckedChange = onProgressive,
                        enabled = blurOn,
                    )
                },
                { QualityChipsBlock(quality, onQuality, blurOn) },
                // the old card's body opened the Acrylic blur page, where it applies: bars, mini player, sliders, toggles
                {
                    MuzoRow(
                        title = stringResource(R.string.customise_liquid_glass),
                        description = stringResource(R.string.customise_liquid_glass_desc),
                        glyph = MornyeIcons.wandStars,
                        onClick = onOpen,
                    )
                },
            ),
            iconInset = true,
        )
        Spacer(Modifier.height(8.dp))
        MuzoGroup(
            listOf(
                {
                    MuzoSliderRow(
                        title = stringResource(R.string.appearance_blur_strength),
                        valueText = stringResource(R.string.customise_px, strength.roundToInt()),
                        glyph = MornyeIcons.waveformPath,
                        value = strength,
                        onValueChange = { next ->
                            val tick = (next / 5f).roundToInt()
                            if (tick != lastTick) {
                                lastTick = tick
                                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            }
                            onStrength(next)
                        },
                        valueRange = MinBlurStrength..MaxBlurStrength,
                        enabled = blurOn,
                    )
                },
                {
                    MuzoRow(
                        title = stringResource(R.string.customise_reset),
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            com.mochyy.mochymusic.ui.component.liquid.setAcrylicBlur(context, true)
                            onProgressive(true)
                            onQuality(defaultQuality)
                            onStrength(DefaultBlurStrength)
                            lastTick = (DefaultBlurStrength / 5f).roundToInt()
                        },
                        enabled = changed,
                        showChevron = false,
                    )
                },
            ),
            iconInset = true,
        )
    }
}

// the blur card's live preview, framed inside the group
@Composable
private fun BlurPreviewBlock() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .height(150.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(FrameFill),
    ) {
        BlurPreview()
    }
}

// the blur quality: its label over Mornye's choice chips
@Composable
private fun QualityChipsBlock(quality: BlurQuality, onQuality: (BlurQuality) -> Unit, enabled: Boolean) {
    Column(Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.appearance_blur_quality),
            color = MornyeSettingsTokens.Text,
            style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.W400, fontFamily = MornyeFontFamily),
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 6.dp),
        )
        MornyeChoiceChips(
            options = listOf(stringResource(R.string.appearance_low), stringResource(R.string.appearance_high)),
            selectedIndex = if (quality == BlurQuality.LOW) 0 else 1,
            onSelect = { onQuality(if (it == 0) BlurQuality.LOW else BlurQuality.HIGH) },
            enabled = enabled,
            modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 12.dp),
        )
    }
}

// every animation in the app: off stops them all, the speed sits on top of android's own animation scale
@Composable
internal fun AnimationSection(modifier: Modifier = Modifier) {
    val (enabled, onEnabled) = rememberPreference(EnableElementBlurAnimatorKey, defaultValue = true)
    val (speed, onSpeed) = rememberPreference(AnimationSpeedKey, defaultValue = 1f)
    val haptic = LocalHapticFeedback.current
    val stops = AnimationSpeeds

    Column(modifier.fillMaxWidth()) {
        MuzoGroup(
            listOf(
                {
                    MuzoSwitchRow(
                        title = stringResource(R.string.appearance_animation),
                        description = stringResource(R.string.appearance_animation_desc),
                        glyph = MornyeIcons.arrow2Circlepath,
                        checked = enabled,
                        onCheckedChange = onEnabled,
                    )
                },
                {
                    MuzoSliderRow(
                        title = stringResource(R.string.customise_animation_speed),
                        valueText = animationSpeedLabel(speed),
                        glyph = MornyeIcons.gauge,
                        value = speed,
                        onValueChange = { raw ->
                            // the slider steps on the speeds themselves, so a drag lands on one and ticks as it moves
                            val next = stops.minByOrNull { abs(it - raw) } ?: raw
                            if (next != speed) {
                                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                onSpeed(next)
                            }
                        },
                        valueRange = stops.first()..stops.last(),
                        enabled = enabled,
                        steps = stops.size - 2,
                    )
                },
            ),
            iconInset = true,
        )
        MuzoFooterNote(stringResource(if (speed == 1f) R.string.customise_animation_follows else R.string.customise_animation_on_top))
    }
}

// the lyric styles as Mornye's choice chips, with the readings and the translation they're drawn with under them
@Composable
internal fun LyricsStyleSection(modifier: Modifier = Modifier) {
    val (style, onStyle) = rememberEnumPreference(LyricsMotionStyleKey, defaultValue = LyricsMotionStyle.MOTION)
    val haptic = LocalHapticFeedback.current
    val entries = LyricsMotionStyle.entries
    val names = entries.associateWith { stringResource(lyricStyleNameRes(it)) }

    Column(modifier.fillMaxWidth()) {
        MuzoSectionHeading(stringResource(R.string.customise_lyrics_animation).replace('\n', ' '))
        MornyeChoiceChips(
            options = entries.map { names.getValue(it) },
            selectedIndex = entries.indexOf(style),
            onSelect = { picked ->
                val next = entries[picked]
                if (next != style) {
                    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    onStyle(next)
                }
            },
        )
        Spacer(Modifier.height(8.dp))
        LyricsReadingToggles()
    }
}

// romanisation, the romanisation as the line itself and translation, what every style draws under and over its words, plus the lyrics floating over other apps
@Composable
private fun LyricsReadingToggles(modifier: Modifier = Modifier) {
    val languages = com.mochyy.mochymusic.ui.player.RomanizeLanguageKeys.map { rememberPreference(it, defaultValue = com.mochyy.mochymusic.constants.defaultRomanize(it)) }
    val romanize = languages.any { it.value }
    val (asMain, onAsMain) = rememberPreference(com.mochyy.mochymusic.constants.LyricsRomanizeAsMainKey, defaultValue = false)
    val (translate, onTranslate) = rememberPreference(com.mochyy.mochymusic.constants.TranslateLyricsKey, defaultValue = false)
    val (floating, onFloating) = com.mochyy.mochymusic.floating.rememberFloatingLyricsSwitch()
    val (readingScript, onReadingScript) = rememberPreference(
        com.mochyy.mochymusic.constants.LyricsReadingScriptKey,
        defaultValue = com.mochyy.mochymusic.constants.defaultReadingScript(),
    )
    MuzoGroup(
        listOf(
            {
                MuzoSwitchRow(
                    title = stringResource(R.string.customise_lyrics_romanisation),
                    glyph = MornyeIcons.textformatAbc,
                    checked = romanize,
                    onCheckedChange = { on -> languages.forEach { it.value = on } },
                )
            },
            {
                MuzoSwitchRow(
                    title = stringResource(R.string.settings_romanize_as_main),
                    glyph = MornyeIcons.textformat,
                    checked = asMain,
                    onCheckedChange = onAsMain,
                    enabled = romanize,
                )
            },
            {
                MuzoSwitchRow(
                    title = stringResource(R.string.settings_reading_in_hangul),
                    glyph = MornyeIcons.globe,
                    checked = readingScript == "hangul",
                    onCheckedChange = { onReadingScript(if (it) "hangul" else "latin") },
                    enabled = romanize,
                )
            },
            {
                MuzoSwitchRow(
                    title = stringResource(R.string.customise_lyrics_translation),
                    glyph = MornyeIcons.arrowRightArrowLeft,
                    checked = translate,
                    onCheckedChange = { on ->
                        onTranslate(on)
                        // takes effect on the song playing now, not only from the next one
                        if (on) com.mochyy.mochymusic.lyrics.LyricsTranslationHelper.triggerManualTranslation() else com.mochyy.mochymusic.lyrics.LyricsTranslationHelper.triggerClearTranslations()
                    },
                )
            },
            {
                MuzoSwitchRow(
                    title = stringResource(R.string.settings_floating_lyrics),
                    glyph = MornyeIcons.quoteBubble,
                    checked = floating,
                    onCheckedChange = onFloating,
                )
            },
        ),
        modifier = modifier,
        iconInset = true,
    )
}

// a lyric style's name in the app's language
internal fun lyricStyleNameRes(style: LyricsMotionStyle): Int = when (style) {
    LyricsMotionStyle.MOTION -> R.string.appearance_style_1
    LyricsMotionStyle.LEGACY -> R.string.appearance_style_2
    LyricsMotionStyle.BORING -> R.string.customise_style_boring
    LyricsMotionStyle.PLAIN -> R.string.customise_style_plain
    LyricsMotionStyle.ACCOMPANIST -> R.string.customise_style_accompanist
}

// the phone's status bar over the open player
@Composable
internal fun TopBarSection(modifier: Modifier = Modifier) {
    val (shown, onShown) = rememberPreference(PlayerStatusBarKey, defaultValue = PlayerStatusBarDefault)
    MuzoGroup(
        listOf(
            {
                MuzoSwitchRow(
                    title = stringResource(R.string.customise_top_bar),
                    description = stringResource(R.string.customise_top_bar_desc),
                    glyph = MornyeIcons.clock,
                    checked = shown,
                    onCheckedChange = onShown,
                )
            },
        ),
        modifier = modifier,
        iconInset = true,
    )
}

// the phone's navigation bar under the open player
@Composable
internal fun BottomBarSection(modifier: Modifier = Modifier) {
    val (shown, onShown) = rememberPreference(PlayerNavBarKey, defaultValue = PlayerNavBarDefault)
    MuzoGroup(
        listOf(
            {
                MuzoSwitchRow(
                    title = stringResource(R.string.customise_bottom_bar),
                    description = stringResource(R.string.customise_bottom_bar_desc),
                    glyph = MornyeIcons.devicePhonePortrait,
                    checked = shown,
                    onCheckedChange = onShown,
                )
            },
        ),
        modifier = modifier,
        iconInset = true,
    )
}

// the navigation bar's page: its look drawn live under the row that opens it
@Composable
internal fun NavigationBarSection(onOpen: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth()) {
        MuzoGroup(
            listOf(
                {
                    MuzoRow(
                        title = stringResource(R.string.navigation_bar_settings_title),
                        description = stringResource(R.string.navigation_bar_settings_desc),
                        glyph = MornyeIcons.rectangleGrid1x2,
                        onClick = onOpen,
                    )
                },
                // the kept live preview of the bar as its page sets it
                { NavPreviewBlock() },
            ),
            iconInset = true,
        )
    }
}

// the navigation bar preview, framed inside the group
@Composable
private fun NavPreviewBlock() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .height(150.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(FrameFill),
    ) {
        NavBarStylePreview()
    }
}

// the font the app is set in, picked on its page
@Composable
internal fun FontSection(onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val name = rememberFontName()
    MuzoGroup(
        listOf(
            {
                MuzoRow(
                    title = stringResource(R.string.font),
                    value = name,
                    description = stringResource(R.string.font_settings_desc),
                    glyph = MornyeIcons.textformatSize,
                    onClick = onOpen,
                )
            },
        ),
        modifier = modifier,
        iconInset = true,
    )
}

// the picked font's name as the Font page shows it
@Composable
internal fun rememberFontName(): String {
    val (font) = rememberEnumPreference(com.mochyy.mochymusic.constants.AppFontKey, com.mochyy.mochymusic.constants.AppFont.DEFAULT)
    val (customName) = rememberPreference(com.mochyy.mochymusic.constants.CustomFontNameKey, "")
    return when (font) {
        com.mochyy.mochymusic.constants.AppFont.DEFAULT -> stringResource(R.string.font_sora_default)
        com.mochyy.mochymusic.constants.AppFont.SF_PRO -> stringResource(R.string.font_sf_pro)
        com.mochyy.mochymusic.constants.AppFont.SYSTEM -> stringResource(R.string.font_system)
        com.mochyy.mochymusic.constants.AppFont.CUSTOM -> customName.ifBlank { stringResource(R.string.font_custom) }
    }
}

// the always-on playing screen: its switch, and the row that opens its page
@Composable
internal fun AodSection(onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val (enabled, onEnabled) = rememberPreference(com.mochyy.mochymusic.constants.AodEnabledKey, defaultValue = false)
    MuzoGroup(
        listOf(
            {
                MuzoRow(
                    title = stringResource(R.string.aod_title),
                    description = stringResource(R.string.aod_enabled_desc),
                    glyph = MornyeIcons.clock,
                    onClick = onOpen,
                )
            },
            {
                MuzoSwitchRow(
                    title = stringResource(R.string.aod_enabled),
                    glyph = MornyeIcons.bolt,
                    checked = enabled,
                    onCheckedChange = onEnabled,
                )
            },
        ),
        modifier = modifier,
        iconInset = true,
    )
}
