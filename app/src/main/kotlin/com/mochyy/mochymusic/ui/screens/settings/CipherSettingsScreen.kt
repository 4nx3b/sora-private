// stream engine cache settings delegated to the active .mochypck backend pack; core holds no youtube cipher code

package com.mochyy.mochymusic.ui.screens.settings

import com.mochyy.mochymusic.ui.theme.Space
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.backend.CatalogBackend
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoGroup
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoRow
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSettingsPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun CipherSettingsScreen(navController: NavController) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val hasBackend by CatalogBackend.isAvailable.collectAsState()
    val backendName by CatalogBackend.activeProviderName.collectAsState()
    var isRefreshing by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    MuzoSettingsPage(
        title = stringResource(R.string.cipher_settings_title),
        onBack = { navController.navigateUp() },
    ) {
        // the backend status card is custom content, kept inside the page shell
        Card(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Space.l, vertical = Space.s),
            colors =
                CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
        ) {
            Column(modifier = Modifier.padding(Space.l)) {
                Text(
                    text = if (hasBackend) {
                        backendName ?: stringResource(R.string.cipher_byos_status_pack)
                    } else {
                        stringResource(R.string.cipher_byos_status_none)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = if (hasBackend) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.cipher_byos_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        message?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = Space.xl, vertical = Space.xs),
            )
        }

        MuzoGroup(
            listOf(
                {
                    MuzoRow(
                        title = if (isRefreshing) stringResource(R.string.cipher_refreshing) else stringResource(R.string.cipher_refresh_now),
                        description = stringResource(R.string.cipher_downloading_script),
                        icon = R.drawable.refresh,
                        onClick = onClick@{
                            if (isRefreshing || !hasBackend) return@onClick
                            isRefreshing = true
                            message = null
                            coroutineScope.launch {
                                withContext(Dispatchers.IO) {
                                    CatalogBackend.trimMemory()
                                    CatalogBackend.prewarm()
                                }
                                message = context.getString(R.string.cipher_byos_refresh_done)
                                isRefreshing = false
                            }
                        },
                    )
                },
                {
                    MuzoRow(
                        title = stringResource(R.string.cipher_clear_cached_title),
                        icon = R.drawable.restore,
                        onClick = {
                            coroutineScope.launch {
                                withContext(Dispatchers.IO) { CatalogBackend.trimMemory() }
                                message = context.getString(R.string.cipher_byos_cleared)
                            }
                        },
                    )
                },
            ),
        )
    }
}

@Composable
private fun CipherInfoRow(
    label: String,
    value: String,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = Space.xs),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = Space.l),
        )
    }
}
