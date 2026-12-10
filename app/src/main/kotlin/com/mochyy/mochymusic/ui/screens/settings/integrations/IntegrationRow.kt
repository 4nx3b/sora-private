package com.mochyy.mochymusic.ui.screens.settings.integrations

import com.mochyy.mochymusic.ui.theme.Space
import com.mochyy.mochymusic.ui.theme.Radius
import androidx.compose.material3.MaterialTheme
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.ui.theme.RoundedCornerShape
import com.mochyy.mochymusic.ui.theme.squarable

private val CardColor = Color(0xFF232323)
private val CardShape = RoundedCornerShape(16.dp)
private val IconShape = RoundedCornerShape(Radius.s)

/** grey line under a settings page's big title, as in the integrations and discord mocks */
@Composable
internal fun IntegrationPageSubtitle(text: String) {
    // the page's explainer line, as Mornye writes one: secondary colour on Google Sans Flex
    Text(
        text = text,
        color = Color(0xFF98989F),
        style = MaterialTheme.typography.bodyMedium,
        fontFamily = com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeFontFamily,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 18.dp),
    )
}

/** one service on the integrations page: its app icon, its name and one short line about it */
@Composable
internal fun IntegrationRow(
    name: String,
    description: String,
    @DrawableRes icon: Int,
    onClick: () -> Unit,
    // the colour behind the icon, for a round logo that should still read as a square tile
    iconBackground: Color = Color.Transparent,
    // room around a plain glyph, so it sits inside its tile instead of filling it like a logo does
    iconPadding: Dp = 0.dp,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(CardShape)
            .background(CardColor)
            .clickable(onClick = onClick)
            .padding(horizontal = Space.l, vertical = Space.m),
    ) {
        Image(
            painter = painterResource(icon),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(34.dp)
                .clip(IconShape)
                .background(iconBackground)
                .padding(iconPadding),
        )
        Column(Modifier.padding(start = Space.m)) {
            Text(
                text = name,
                color = com.mochyy.mochymusic.ui.theme.ActivePalette.current.text,
                style = MaterialTheme.typography.titleSmall,
                lineHeight = 18.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = description,
                color = Color.White.copy(alpha = 0.55f),
                style = MaterialTheme.typography.labelSmall,
                lineHeight = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** one row with a switch instead of a page: the integrations list's own toggle rows */
@Composable
internal fun IntegrationSwitchRow(
    name: String,
    description: String,
    @DrawableRes icon: Int,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(CardShape)
            .background(CardColor)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = Space.l, vertical = Space.m),
    ) {
        Image(
            painter = painterResource(icon),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(34.dp)
                .clip(IconShape),
        )
        Column(
            Modifier
                .padding(start = Space.m)
                .weight(1f),
        ) {
            Text(
                text = name,
                color = com.mochyy.mochymusic.ui.theme.ActivePalette.current.text,
                style = MaterialTheme.typography.titleSmall,
                lineHeight = 18.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = description,
                color = Color.White.copy(alpha = 0.55f),
                style = MaterialTheme.typography.labelSmall,
                lineHeight = 14.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
