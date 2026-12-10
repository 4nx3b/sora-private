package com.mochyy.mochymusic.ui.screens.settings.integrations.navidrome

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.constants.AllowHttpKey
import com.mochyy.mochymusic.constants.AllowLocalNetworkKey
import com.mochyy.mochymusic.constants.HomeSearchProviderKey
import com.mochyy.mochymusic.constants.NavidromeAutoSyncKey
import com.mochyy.mochymusic.constants.NavidromeSyncHistoryKey
import com.mochyy.mochymusic.constants.NavidromeSyncLikesKey
import com.mochyy.mochymusic.constants.NavidromeSyncPlaylistsKey
import com.mochyy.mochymusic.constants.SpotifyClientModeKey
import com.mochyy.mochymusic.module.AccountState
import com.mochyy.mochymusic.module.ServiceIds
import com.mochyy.mochymusic.ui.screens.settings.SecuritySettingsRoute
import com.mochyy.mochymusic.ui.screens.settings.integrations.ServiceIntegrationPage
import com.mochyy.mochymusic.ui.screens.settings.integrations.discord.DiscordTextField
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeFontFamily
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeSegmentedControl
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeSettingsTokens
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoGroup
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSectionHeading
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSwitchRow
import com.mochyy.mochymusic.ui.theme.CircleShape
import com.mochyy.mochymusic.ui.theme.RoundedCornerShape
import com.mochyy.mochymusic.utils.rememberPreference
import com.mochyy.mochymusic.viewmodels.ModulesViewModel
import kotlinx.coroutines.launch

const val NavidromeIntegrationRoute = "integrations_settings/navidrome"

private val NavidromeBlue = Color(0xFF0084FF)

@Composable
fun NavidromeScreen(
    navController: NavController,
    modulesViewModel: ModulesViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val name = stringResource(R.string.integration_navidrome_name)

    val (homeProvider, setHomeProvider) = rememberPreference(HomeSearchProviderKey, defaultValue = "")
    val (_, setLegacySpotifyMode) = rememberPreference(SpotifyClientModeKey, defaultValue = false)
    val (autoSync, setAutoSync) = rememberPreference(NavidromeAutoSyncKey, defaultValue = true)
    val (syncHistory, setSyncHistory) = rememberPreference(NavidromeSyncHistoryKey, defaultValue = true)
    val (syncLikes, setSyncLikes) = rememberPreference(NavidromeSyncLikesKey, defaultValue = true)
    val (syncPlaylists, setSyncPlaylists) = rememberPreference(NavidromeSyncPlaylistsKey, defaultValue = true)
    val (allowHttp) = rememberPreference(AllowHttpKey, defaultValue = false)
    val (allowLocalNet) = rememberPreference(AllowLocalNetworkKey, defaultValue = false)

    var serverUrl by rememberSaveable { mutableStateOf("") }
    var username by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var legacyAuth by rememberSaveable { mutableStateOf(false) }
    var connecting by remember { mutableStateOf(false) }
    var connectError by remember { mutableStateOf<String?>(null) }

    val isNavidromeHomeActive = homeProvider == ServiceIds.NAVIDROME

    ServiceIntegrationPage(
        serviceId = ServiceIds.NAVIDROME,
        title = name,
        subtitle = stringResource(R.string.navidrome_integration_subtitle),
        packHighlights = stringResource(R.string.navidrome_pack_highlights),
        brandIcon = R.drawable.provider_navidrome,
        brandTint = NavidromeBlue,
        navController = navController,
        showLinkPaste = false,
        customSignInContent = { onConnected ->
            val trimmedUrl = serverUrl.trim()
            val needsHttpHint = trimmedUrl.startsWith("http://", ignoreCase = true) && !allowHttp
            val looksLocal = trimmedUrl.contains("192.168.") || trimmedUrl.contains("10.") ||
                trimmedUrl.contains("100.") || trimmedUrl.contains(".local") || trimmedUrl.contains(".ts.net")
            val needsLocalHint = looksLocal && !allowLocalNet

            MuzoGroup(
                listOf(
                    @Composable {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 16.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.navidrome_connect_title),
                                color = MornyeSettingsTokens.Text,
                                style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.W400, fontFamily = MornyeFontFamily),
                            )
                            Spacer(Modifier.height(10.dp))
                            DiscordTextField(
                                value = serverUrl,
                                onValueChange = { serverUrl = it; connectError = null },
                                hint = stringResource(R.string.navidrome_url_hint),
                            )
                            Spacer(Modifier.height(8.dp))
                            DiscordTextField(
                                value = username,
                                onValueChange = { username = it; connectError = null },
                                hint = stringResource(R.string.navidrome_username_hint),
                            )
                            Spacer(Modifier.height(8.dp))
                            DiscordTextField(
                                value = password,
                                onValueChange = { password = it; connectError = null },
                                hint = stringResource(R.string.navidrome_password_hint),
                            )
                            Spacer(Modifier.height(10.dp))
                            MornyeSegmentedControl(
                                labels = listOf(
                                    stringResource(R.string.navidrome_auth_token),
                                    stringResource(R.string.navidrome_auth_legacy),
                                ),
                                selectedIndex = if (legacyAuth) 1 else 0,
                                onSelect = { index -> legacyAuth = index == 1 },
                            )

                            if (needsHttpHint || needsLocalHint) {
                                Spacer(Modifier.height(10.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0x33FFB340))
                                        .clickable { navController.navigate(SecuritySettingsRoute) }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.navidrome_network_hint),
                                        color = Color(0xFFFFD580),
                                        style = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontFamily = MornyeFontFamily),
                                    )
                                }
                            }

                            connectError?.let { err ->
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = err,
                                    color = Color(0xFFFF6961),
                                    style = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontFamily = MornyeFontFamily),
                                )
                            }

                            Spacer(Modifier.height(12.dp))
                            val canSubmit = !connecting && serverUrl.isNotBlank() && username.isNotBlank() && password.isNotEmpty()
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clip(CircleShape)
                                    .background(if (canSubmit) Color.White else Color(0xFF232325))
                                    .clickable(enabled = canSubmit) {
                                        connecting = true
                                        connectError = null
                                        scope.launch {
                                            val result = modulesViewModel.connectNavidrome(
                                                serverUrl = serverUrl.trim(),
                                                username = username.trim(),
                                                password = password,
                                                legacyAuth = legacyAuth,
                                            )
                                            connecting = false
                                            when (result) {
                                                is AccountState.SignedIn -> {
                                                    password = ""
                                                    Toast.makeText(
                                                        context,
                                                        context.getString(R.string.module_signed_in, name),
                                                        Toast.LENGTH_SHORT,
                                                    ).show()
                                                    onConnected()
                                                }
                                                is AccountState.Expired -> connectError = result.reason
                                                AccountState.SignedOut -> connectError = context.getString(R.string.navidrome_connect_failed)
                                            }
                                        }
                                    },
                            ) {
                                if (connecting) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = Color.White,
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = stringResource(R.string.navidrome_connecting),
                                            color = Color.White,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                } else {
                                    Text(
                                        text = stringResource(R.string.navidrome_connect_button),
                                        color = if (canSubmit) Color.Black else MornyeSettingsTokens.Secondary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                    },
                ),
            )
        },
        extraContent = {
            MuzoSectionHeading(stringResource(R.string.svc_home_search_section))
            MuzoGroup(
                listOf(
                    @Composable {
                        MuzoSwitchRow(
                            title = stringResource(R.string.svc_use_for_home_search_title, name),
                            description = stringResource(R.string.svc_use_for_home_search_desc, name),
                            checked = isNavidromeHomeActive,
                            onCheckedChange = { on ->
                                setHomeProvider(if (on) ServiceIds.NAVIDROME else "")
                                if (on) setLegacySpotifyMode(false)
                            },
                        )
                    },
                ),
            )

            MuzoSectionHeading(stringResource(R.string.svc_sync_section_title))
            MuzoGroup(
                listOf(
                    @Composable {
                        MuzoSwitchRow(
                            title = stringResource(R.string.svc_sync_auto_title),
                            description = stringResource(R.string.svc_sync_auto_desc),
                            checked = autoSync,
                            onCheckedChange = setAutoSync,
                        )
                    },
                    @Composable {
                        MuzoSwitchRow(
                            title = stringResource(R.string.svc_sync_history_title),
                            description = stringResource(R.string.svc_sync_history_desc),
                            checked = syncHistory,
                            onCheckedChange = setSyncHistory,
                        )
                    },
                    @Composable {
                        MuzoSwitchRow(
                            title = stringResource(R.string.svc_sync_likes_title),
                            description = stringResource(R.string.svc_sync_likes_desc),
                            checked = syncLikes,
                            onCheckedChange = setSyncLikes,
                        )
                    },
                    @Composable {
                        MuzoSwitchRow(
                            title = stringResource(R.string.svc_sync_playlists_title),
                            description = stringResource(R.string.svc_sync_playlists_desc),
                            checked = syncPlaylists,
                            onCheckedChange = setSyncPlaylists,
                        )
                    },
                ),
            )
        },
    )
}
