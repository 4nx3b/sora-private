// CustomisationCards.kt
// What the Mornye Customisation page still draws for itself: the cover rounding group (its slider
// and reset) and the player styles row. The bespoke style preview cards are gone with the preview
// pagers — the style pickers are Mornye choice chips now — except PreviewCard, which the settings
// list still uses for the rows that carry a live preview.

package com.mochyy.mochymusic.ui.screens.gesture

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.constants.PlayerStyle
import com.mochyy.mochymusic.ui.component.RemoteFocus
import com.mochyy.mochymusic.ui.component.pressBounce
import com.mochyy.mochymusic.ui.screens.audiolab.LabColors
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoGroup
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoRow
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSectionHeading
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSliderRow
import com.mochyy.mochymusic.ui.theme.RoundedCornerShape
import com.mochyy.mochymusic.ui.theme.Space
import kotlin.math.roundToInt

// the slider runs from a square corner to this many px
internal const val MaxCoverRadius = 45f

// how round covers are until someone changes it, and where the reset puts them back
internal const val DefaultCoverRadius = 10f

internal val CardShape = RoundedCornerShape(22.dp)
internal val StyleCardHeight = 187.dp
internal val CardTextInset = 22.dp

// the outline round the style that's in use
private val HighlightColor = Color.White.copy(alpha = 0.9f)

private val CardLabelStyleCache = com.mochyy.mochymusic.ui.theme.subheadingTextStyle(
    TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 14.sp, letterSpacing = (-0.03).em),
)
internal val CardLabelStyle: TextStyle get() = CardLabelStyleCache.current()

private val CardValueStyleCache = com.mochyy.mochymusic.ui.theme.headingTextStyle(
    TextStyle(fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 34.sp, letterSpacing = (-0.045).em, color = com.mochyy.mochymusic.ui.theme.ActivePalette.current.text),
)
internal val CardValueStyle: TextStyle get() = CardValueStyleCache.current()

private val CaptionStyleCache = com.mochyy.mochymusic.ui.theme.globalTextStyle(
    TextStyle(fontWeight = FontWeight.Medium, fontSize = 10.sp, letterSpacing = (-0.01).em),
)
internal val CaptionStyle: TextStyle get() = CaptionStyleCache.current()

// the cover rounding setting: the section heading over one Mornye group, the slider with its px value and the reset under it
@Composable
fun CoverRoundingSection(
    radiusPx: Float,
    onRadiusChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    var lastTick by remember { mutableIntStateOf((radiusPx / 5f).roundToInt()) }

    Column(modifier.fillMaxWidth()) {
        MuzoSectionHeading(stringResource(R.string.customise_cover_rounding).replace('\n', ' '))
        MuzoGroup(
            listOf(
                {
                    MuzoSliderRow(
                        title = stringResource(R.string.customise_customize_it),
                        value = radiusPx.coerceIn(0f, MaxCoverRadius),
                        onValueChange = { next ->
                            val tick = (next / 5f).roundToInt()
                            // a tick every 5px, so the drag feels like it has notches
                            if (tick != lastTick) {
                                lastTick = tick
                                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            }
                            onRadiusChange(next)
                        },
                        valueRange = 0f..MaxCoverRadius,
                        valueText = stringResource(R.string.customise_px, radiusPx.roundToInt()),
                    )
                },
                {
                    MuzoRow(
                        title = stringResource(R.string.customise_reset),
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            onRadiusChange(DefaultCoverRadius)
                        },
                        // the reset fades out of reach while everything is already at its default
                        enabled = kotlin.math.abs(radiusPx - DefaultCoverRadius) >= 0.5f,
                        showChevron = false,
                    )
                },
            ),
        )
    }
}

// the player has an editor of its own: the section heading over the row that shows the style in use and opens that editor
@Composable
fun PlayerStyleCard(
    selected: PlayerStyle,
    onOpenEditor: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth()) {
        MuzoSectionHeading(stringResource(R.string.customise_player_styles))
        MuzoGroup(
            listOf(
                {
                    MuzoRow(
                        title = selected.displayName,
                        description = stringResource(R.string.customise_player_caption),
                        onClick = onOpenEditor,
                    )
                },
            ),
        )
    }
}

// a settings door with a little lit screen of what lies behind it: the settings
// list's categories and every page link that leads somewhere with something to show
@Composable
internal fun PreviewCard(
    category: String,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    ringed: Boolean = false,
    height: Dp = StyleCardHeight,
    preview: @Composable BoxScope.() -> Unit,
) {
    val ring by animateColorAsState(
        targetValue = if (ringed || selected) HighlightColor else Color.Transparent,
        animationSpec = tween(220),
        label = "styleHighlight",
    )
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .pressBounce(interaction, pressedScale = 0.97f)
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(height)
            .clip(CardShape)
            .background(if (selected) SelectedCardColor else LabColors.Card)
            .clickable(interactionSource = interaction, indication = RemoteFocus, onClick = onClick),
    ) {
        PreviewFrame(modifier = Modifier.align(Alignment.BottomEnd), content = preview)
        Text(
            text = category,
            style = CardLabelStyle,
            color = Color.White.copy(alpha = 0.9f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = CardTextInset, top = CardTextInset, end = PreviewWidth + 28.dp),
        )
        // a long name shrinks to fit beside the preview instead of breaking mid-word
        BasicText(
            text = title,
            style = CardValueStyle,
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 17.sp, maxFontSize = 32.sp),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = CardTextInset, bottom = Space.xl, end = PreviewWidth + 28.dp),
        )
        // drawn last so the outline runs over the preview's edge too
        Box(modifier = Modifier.matchParentSize().border(2.dp, ring, CardShape))
    }
}

private val SelectedCardColor = Color(0xFF3A3A3E)
