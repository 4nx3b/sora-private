// SubSettingsScaffold.kt
// The glue that puts the app's subpages on the Mornye settings kit (ui/screens/settings/mornye):
// the page, and the search field the pages passed a searchBar for. The kit itself stays free of
// sora; this bridge hands it the app's own bottom inset, and nothing more.

package com.mochyy.mochymusic.ui.component

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mochyy.mochymusic.LocalPlayerAwareWindowInsets
import androidx.compose.foundation.layout.asPaddingValues

@Composable
fun SubSettingsScaffold(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    searchBar: (@Composable () -> Unit)? = null,
    /** the page this one sits under, written beside the back button ("‹ Audio Lab") */
    backLabel: String? = null,
    /** a small mark beside the title, like a beta tag; it fades as the title shrinks into the bar */
    titleBadge: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    // the app's own bars' inset, handed to the self-contained kit as a plain dp
    val bottom = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding()
    com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeSettingsPage(
        title = title,
        onBack = onBack,
        modifier = modifier,
        searchBar = searchBar,
        backLabel = backLabel,
        titleBadge = titleBadge,
        bottomInset = bottom + 16.dp,
        content = content,
    )
}

/** the subpage search field, drawn as the Mornye kit's glass pill (AppSearchField) */
@Composable
fun SubSettingsSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeSearchField(
        query = query,
        onQueryChange = onQueryChange,
        modifier = modifier,
        hint = androidx.compose.ui.res.stringResource(
            com.mochyy.mochymusic.R.string.settings_search_placeholder
        ),
    )
}
