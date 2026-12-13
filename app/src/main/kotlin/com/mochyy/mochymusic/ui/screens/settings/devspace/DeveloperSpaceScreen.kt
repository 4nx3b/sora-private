// dev spaces: a pager with a page for each person who makes mochy, the repo numbers are fetched on every open

package com.mochyy.mochymusic.ui.screens.settings.devspace

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mochyy.mochymusic.ui.theme.Space
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.mochyy.mochymusic.BuildConfig
import com.mochyy.mochymusic.LocalPlayerAwareWindowInsets
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSettingsPage
import com.mochyy.mochymusic.ui.utils.stableSystemBars
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlin.math.abs

/** how long the picker stays open showing names after the last tap or swipe */
private const val PickerOpenMs = 2600L

@Composable
fun DeveloperSpaceScreen(navController: NavController, initialPage: Int = 0) {
    val stats by DevSpaceRepository.current.collectAsStateWithLifecycle()
    val loading by DevSpaceRepository.loading.collectAsStateWithLifecycle()

    // every open asks GitHub again; the playground page reuses what this fetched
    LaunchedEffect(Unit) { DevSpaceRepository.refresh(BuildConfig.BUILD_TIME_MILLIS, force = true) }

    val pagerState = rememberPagerState(initialPage = initialPage.coerceIn(0, DevPeople.lastIndex)) { DevPeople.size }
    val scrollStates = DevPeople.map { rememberScrollState() }
    val scope = rememberCoroutineScope()

    var pickerOpen by remember { mutableStateOf(false) }
    // swiping to someone else shows their name for a moment, like tapping the capsule would
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.drop(1).collect { pickerOpen = true }
    }
    LaunchedEffect(pickerOpen, pagerState.settledPage) {
        if (pickerOpen) {
            delay(PickerOpenMs)
            pickerOpen = false
        }
    }

    // the banner keeps its edge-to-edge height, the sheet's header rides above it inside the page scroll
    val topInset = WindowInsets.stableSystemBars.asPaddingValues().calculateTopPadding()
    val bottomInset = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding()
    val bannerHeight = topInset + 118.dp
    val ready = stats != null || !loading

    MuzoSettingsPage(
        title = stringResource(R.string.dev_spaces_back_label),
        onBack = { navController.navigateUp() },
    ) {
        DevPersonPicker(
            people = DevPeople,
            pagerState = pagerState,
            expanded = pickerOpen,
            onTap = { index ->
                when {
                    index != pagerState.currentPage -> {
                        pickerOpen = true
                        scope.launch {
                            pagerState.animateScrollToPage(index, animationSpec = spring(dampingRatio = 0.86f, stiffness = 260f))
                        }
                    }
                    // a second tap on whoever you're on folds it away again
                    else -> pickerOpen = !pickerOpen
                }
            },
            modifier = Modifier.padding(start = DevSideInset - Space.s, top = 2.dp, bottom = 2.dp),
        )
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val person = DevPeople[page]
            DevProfilePage(
                person = person,
                scrollState = scrollStates[page],
                bannerHeight = bannerHeight,
                modifier = Modifier.graphicsLayer {
                    // the page leaving sinks back a little and dims, so a swipe has some depth
                    val offset = abs(pagerState.currentPage - page + pagerState.currentPageOffsetFraction).coerceIn(0f, 1f)
                    val s = 1f - 0.06f * offset
                    scaleX = s
                    scaleY = s
                    alpha = 1f - 0.45f * offset
                },
            ) {
                PlaygroundCard(stats = stats, settled = ready, onClick = { navController.navigate(DevPlaygroundRoute) })
                Spacer(Modifier.height(maxOf(160.dp, bottomInset + 140.dp)))
            }
        }
    }
}
