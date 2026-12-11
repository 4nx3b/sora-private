// NavBarLayoutEditor.kt
// The navigation bar's tabs: a live miniature bar that follows only the Navigation bar page's own settings (labels,
// width, height, opacity, transparency, corner radius, label spacing, tab order, Listen together), and a reorderable
// list: long-press a handle to drag, or use the up and down buttons. Shown in Navigation bar settings only; Blur
// customisation has its own blur preview. Never drawBackdrop or glassChrome (they crash inside routed content).

package com.mochyy.mochymusic.ui.screens.settings

import android.os.Build
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.constants.NavBarListenTogetherKey
import com.mochyy.mochymusic.constants.NavBarOrderKey
import com.mochyy.mochymusic.ui.component.liquid.GlassValues
import com.mochyy.mochymusic.ui.component.moveNavTab
import com.mochyy.mochymusic.ui.component.parseNavOrder
import com.mochyy.mochymusic.ui.component.serializeNavOrder
import com.mochyy.mochymusic.ui.screens.muzo.MuzoMotion
import com.mochyy.mochymusic.ui.screens.muzo.muzoEase
import com.mochyy.mochymusic.ui.screens.settings.layout.NavTab
import com.mochyy.mochymusic.ui.theme.Space
import com.mochyy.mochymusic.utils.rememberPreference

/** a bar tab's id in NavBarOrderKey (ui/component/NavBarOrder.kt) */
fun navTabId(tab: NavTab): String = when (tab) {
    NavTab.Home -> "home"
    NavTab.Search -> "search"
    NavTab.Library -> "library"
    NavTab.ListenTogether -> "listen_together"
    NavTab.Settings -> "settings"
}

private const val ListenId = "listen_together"
private val RowHeight = 56.dp

private class TabLook(val icon: Int, val label: Int)

private fun look(id: String): TabLook = when (id) {
    "home" -> TabLook(R.drawable.home_outlined, R.string.home)
    "search" -> TabLook(R.drawable.search_outline, R.string.search)
    "library" -> TabLook(R.drawable.lib_outline, R.string.your_library)
    else -> TabLook(R.drawable.connect_people, R.string.ported_listen_together)
}

@Composable
fun NavBarLayoutEditor(modifier: Modifier = Modifier) {
    val (csv, setCsv) = rememberPreference(NavBarOrderKey, "")
    val (listen, setListen) = rememberPreference(NavBarListenTogetherKey, false)
    val order = remember(csv) { parseNavOrder(csv) }
    val shown = order.filter { it != ListenId || listen }
    Column(modifier.fillMaxWidth().padding(horizontal = Space.l)) {
        Text(stringResource(R.string.nav_editor_title), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        Text(
            stringResource(R.string.nav_editor_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp, bottom = Space.s),
        )
        NavBarMiniPreview(shown)
        Spacer(Modifier.height(Space.s))
        NavOrderList(order, listen, setListen) { setCsv(serializeNavOrder(it)) }
    }
}

/** a miniature bar over a sample backdrop; it follows only this page's settings, and every change animates */
@Composable
private fun NavBarMiniPreview(shown: List<String>) {
    val scheme = MaterialTheme.colorScheme
    val (labels) = rememberPreference(com.mochyy.mochymusic.constants.NavBarShowLabelsKey, false)
    val (widthPref) = rememberPreference(com.mochyy.mochymusic.constants.NavBarWidthKey, com.mochyy.mochymusic.constants.NavBarWidthDefault)
    val (heightPref) = rememberPreference(com.mochyy.mochymusic.constants.NavBarHeightKey, com.mochyy.mochymusic.constants.NavBarHeightDefault)
    val (opacityPref) = rememberPreference(com.mochyy.mochymusic.constants.NavBarOpacityKey, com.mochyy.mochymusic.constants.NavBarOpacityDefault)
    val (transparencyPref) = rememberPreference(com.mochyy.mochymusic.constants.NavBarTransparencyKey, com.mochyy.mochymusic.constants.NavBarTransparencyDefault)
    val (cornerPref) = rememberPreference(com.mochyy.mochymusic.constants.NavBarCornerRadiusKey, com.mochyy.mochymusic.constants.NavBarCornerRadiusDefault)
    val (spacingPref) = rememberPreference(com.mochyy.mochymusic.constants.NavBarLabelSpacingKey, com.mochyy.mochymusic.constants.NavBarLabelSpacingDefault)
    val widthF by androidx.compose.animation.core.animateFloatAsState(widthPref.coerceIn(0.5f, 1f), muzoEase<Float>(), label = "navPreviewWidth")
    val heightF by androidx.compose.animation.core.animateFloatAsState(heightPref.coerceIn(0.8f, 1.4f), muzoEase<Float>(), label = "navPreviewHeight")
    val fill by androidx.compose.animation.core.animateFloatAsState(
        (opacityPref.coerceIn(0.2f, 1f) * (1f - transparencyPref.coerceIn(0f, 0.95f))).coerceIn(0.05f, 1f),
        muzoEase<Float>(),
        label = "navPreviewFill",
    )
    val corner by androidx.compose.animation.core.animateFloatAsState(cornerPref.coerceIn(0f, 48f), muzoEase<Float>(), label = "navPreviewCorner")
    val spacing by androidx.compose.animation.core.animateFloatAsState(spacingPref.coerceIn(0f, 16f), muzoEase<Float>(), label = "navPreviewSpacing")
    val labelAlpha by androidx.compose.animation.core.animateFloatAsState(if (labels) 1f else 0f, muzoEase<Float>(), label = "navPreviewLabels")
    val barHeight = (52f * heightF).dp
    val backdrop = Brush.linearGradient(listOf(scheme.primaryContainer, scheme.tertiaryContainer, scheme.secondaryContainer))
    val barShape = RoundedCornerShape(minOf(corner, 52f * heightF / 2f).dp)
    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = Modifier.fillMaxWidth().height(132.dp).clip(RoundedCornerShape(16.dp)).background(backdrop),
    ) {
        Box(Modifier.padding(12.dp).fillMaxWidth(widthF).height(barHeight).clip(barShape)) {
            Box(Modifier.matchParentSize().background(scheme.surface.copy(alpha = fill)))
            BoxWithConstraints(Modifier.matchParentSize()) {
                val slot: Dp = maxWidth / shown.size.coerceAtLeast(1)
                shown.forEachIndexed { i, id ->
                    key(id) {
                        val x by animateDpAsState(slot * i, muzoEase(), label = "navPreviewTab")
                        val l = look(id)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.offset(x = x).width(slot).fillMaxHeight(),
                        ) {
                            Icon(painterResource(l.icon), null, tint = scheme.onSurface, modifier = Modifier.size(18.dp))
                            if (labelAlpha > 0f) {
                                Spacer(Modifier.height((spacing * 0.5f).dp))
                                Text(
                                    stringResource(l.label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.graphicsLayer { alpha = labelAlpha },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NavOrderList(order: List<String>, listen: Boolean, onListen: (Boolean) -> Unit, onOrder: (List<String>) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val rowPx = with(LocalDensity.current) { RowHeight.toPx() }
    var dragging by remember { mutableStateOf<String?>(null) }
    var dragY by remember { mutableFloatStateOf(0f) }
    val current by rememberUpdatedState(order)
    val write by rememberUpdatedState(onOrder)
    Column {
        order.forEachIndexed { i, id ->
            key(id) {
                val l = look(id)
                val label = stringResource(l.label)
                val lifted = dragging == id
                val lift by animateDpAsState(if (lifted) 6.dp else 0.dp, muzoEase(MuzoMotion.Fast), label = "navRowLift")
                val hidden = id == ListenId && !listen
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(RowHeight)
                        .zIndex(if (lifted) 1f else 0f)
                        .graphicsLayer {
                            translationY = if (lifted) dragY else 0f
                            shadowElevation = lift.toPx()
                            shape = RoundedCornerShape(12.dp)
                            clip = lifted
                        }
                        .background(if (lifted) scheme.surfaceVariant else Color.Transparent),
                ) {
                    Icon(
                        com.mochyy.mochymusic.ui.screens.settings.mornye.settingsIcon(R.drawable.drag_handle),
                        contentDescription = stringResource(R.string.nav_editor_drag, label),
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(48.dp)
                            .pointerInput(id) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = { dragging = id; dragY = 0f },
                                    onDragEnd = { dragging = null; dragY = 0f },
                                    onDragCancel = { dragging = null; dragY = 0f },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        dragY += amount.y
                                        val o = current
                                        val idx = o.indexOf(id)
                                        if (dragY > rowPx / 2 && idx in 0 until o.lastIndex) {
                                            write(moveNavTab(o, idx, idx + 1))
                                            dragY -= rowPx
                                        } else if (dragY < -rowPx / 2 && idx > 0) {
                                            write(moveNavTab(o, idx, idx - 1))
                                            dragY += rowPx
                                        }
                                    },
                                )
                            }
                            .padding(12.dp),
                    )
                    Icon(painterResource(l.icon), null, tint = scheme.onSurface.copy(alpha = if (hidden) 0.6f else 1f), modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(12.dp))
                    Text(
                        label,
                        style = MaterialTheme.typography.bodyLarge,
                        color = scheme.onSurface.copy(alpha = if (hidden) 0.7f else 1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (id == ListenId) Switch(checked = listen, onCheckedChange = onListen)
                    IconButton(onClick = { write(moveNavTab(current, i, i - 1)) }, enabled = i > 0) {
                        Icon(com.mochyy.mochymusic.ui.screens.settings.mornye.settingsIcon(R.drawable.arrow_upward), contentDescription = stringResource(R.string.nav_editor_move_up, label))
                    }
                    IconButton(onClick = { write(moveNavTab(current, i, i + 1)) }, enabled = i < order.lastIndex) {
                        Icon(com.mochyy.mochymusic.ui.screens.settings.mornye.settingsIcon(R.drawable.arrow_downward), contentDescription = stringResource(R.string.nav_editor_move_down, label))
                    }
                }
            }
        }
    }
}
