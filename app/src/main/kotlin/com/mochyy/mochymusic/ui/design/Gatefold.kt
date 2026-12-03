package com.mochyy.mochymusic.ui.design

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.mochyy.mochymusic.utils.NetworkConnectivityObserver
import java.util.Calendar

@Composable
fun GatefoldScaffold(
    twoPane: Boolean,
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = PaddingValues(),
    focal: @Composable () -> Unit,
    list: LazyListScope.() -> Unit,
) {
    if (twoPane) {
        Row(modifier.fillMaxSize()) {
            Box(Modifier.weight(0.42f).fillMaxHeight()) { focal() }
            LazyColumn(state = state, contentPadding = contentPadding, modifier = Modifier.weight(0.58f).fillMaxHeight()) {
                list()
            }
        }
    } else {
        LazyColumn(state = state, contentPadding = contentPadding, modifier = modifier.fillMaxSize()) {
            item(key = "focal", contentType = "focal") { focal() }
            list()
        }
    }
}

@Composable
fun CollapsingTitle(
    title: String,
    listState: LazyListState,
    modifier: Modifier = Modifier,
) {
    val distance = with(LocalDensity.current) { 120.dp.toPx() }
    val collapse by remember(listState, distance) {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) 1f
            else (listState.firstVisibleItemScrollOffset / distance).coerceIn(0f, 1f)
        }
    }
    Text(
        text = title,
        style = MaterialTheme.typography.displaySmall,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = modifier.graphicsLayer {
            val c = collapse
            transformOrigin = TransformOrigin(0f, 1f)
            scaleX = 1f - 0.5f * c
            scaleY = 1f - 0.5f * c
            alpha = 1f - 0.4f * c
        },
    )
}

@Composable
fun rememberDayPart(): DayPart = remember { dayPartOf(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) }

@Composable
fun rememberTwoPane(): Boolean = isTwoPane(LocalConfiguration.current.screenWidthDp)

@Composable
fun rememberOffline(): Boolean {
    val context = LocalContext.current
    val online by produceState(initialValue = true, context) {
        val observer = NetworkConnectivityObserver(context.applicationContext)
        try {
            observer.networkStatus.collect { value = it }
        } finally {
            observer.unregister()
        }
    }
    return !online
}
