/*
 * The Listen Together port's switch, in the shape of Neiro's IosSwitch: every
 * ported settings row toggles through this name. The look is the ported Mornye
 * switch, so the ported page matches the app's settings.
 */

package com.sora.ported.together.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.sora.ui.screens.settings.mornye.MornyeSwitch

@Composable
fun IosSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    MornyeSwitch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
    )
}
