package com.mochyy.mochymusic.ui.design

import android.os.PowerManager
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.mochyy.mochymusic.ui.utils.AppMotion
import kotlinx.coroutines.delay

val GatefoldEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
const val MotionFast = 150
const val MotionBase = 300
const val MotionReveal = 800
const val MotionStagger = 80

@Composable
fun rememberCalmMotion(): Boolean {
    val context = LocalContext.current
    val system = remember(context) {
        val scale = runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f)
        val saver = context.getSystemService(PowerManager::class.java)?.isPowerSaveMode == true
        scale == 0f || saver
    }
    return system || !AppMotion.enabled
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TitleReveal(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
) {
    val calm = rememberCalmMotion()
    val words = remember(text) { text.split(' ').filter { it.isNotEmpty() } }
    val rise = with(LocalDensity.current) { 12.dp.toPx() }
    FlowRow(modifier) {
        words.forEachIndexed { i, word ->
            val progress = remember(text, i) { Animatable(if (calm) 1f else 0f) }
            LaunchedEffect(text, i, calm) {
                if (calm) {
                    progress.snapTo(1f)
                } else {
                    delay(revealDelayMs(i))
                    progress.animateTo(1f, tween(MotionReveal, easing = GatefoldEase))
                }
            }
            Text(
                text = if (i < words.lastIndex) "$word " else word,
                style = style,
                color = color,
                modifier = Modifier
                    .clipToBounds()
                    .graphicsLayer {
                        val p = progress.value
                        alpha = p
                        translationY = (1f - p) * rise
                    },
            )
        }
    }
}
