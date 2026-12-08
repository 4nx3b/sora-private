// MuzoEditProfileScreen.kt
// Threads-style Edit profile: one outlined card of rows. Name and username come from the Muzo account (read-only: the
// client has no profile-update call); the rest is stored on this device only (MuzoThreadsParts.kt keys).

package com.mochyy.mochymusic.ui.screens.muzo

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.muzo.MuzoProfile
import com.mochyy.mochymusic.muzo.MuzoSocialService
import com.mochyy.mochymusic.muzo.muzoCachedUser
import com.mochyy.mochymusic.utils.rememberPreference
import com.mochyy.mochymusic.constants.MuzoLocalBioKey
import com.mochyy.mochymusic.constants.MuzoLocalInterestsKey
import com.mochyy.mochymusic.constants.MuzoLocalLinksKey
import com.mochyy.mochymusic.constants.MuzoLocalFeaturedKey
import com.mochyy.mochymusic.constants.MuzoLocalBadgeKey
import com.mochyy.mochymusic.constants.MuzoLocalPrivateKey

const val MuzoEditProfileRoute = "muzo_edit_profile"

@Composable
fun MuzoEditProfileScreen(navController: NavController) {
    val context = LocalContext.current
    var profile by remember { mutableStateOf<MuzoProfile?>(null) }
    LaunchedEffect(Unit) {
        val me = muzoCachedUser(context)?.username ?: return@LaunchedEffect
        val l = MuzoSocialService.profile(context, me).orSignIn(navController)
        if (l is MuzoLoad.Ready) profile = l.value
    }
    var bio by rememberPreference(MuzoLocalBioKey, "")
    var interests by rememberPreference(MuzoLocalInterestsKey, "")
    var links by rememberPreference(MuzoLocalLinksKey, "")
    var featured by rememberPreference(MuzoLocalFeaturedKey, "")
    var badge by rememberPreference(MuzoLocalBadgeKey, false)
    var isPrivate by rememberPreference(MuzoLocalPrivateKey, false)
    // which text row is open for editing, and its draft (written once on Save)
    var editing by remember { mutableStateOf<String?>(null) }
    var draft by remember { mutableStateOf("") }

    MuzoPage {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars).padding(horizontal = MuzoGutter, vertical = 8.dp),
        ) {
            MuzoRoundIconButton(
                R.drawable.arrow_back_ios,
                stringResource(R.string.back_content_desc),
                { navController.navigateUp() },
                Modifier.align(Alignment.CenterStart),
            )
            Text(stringResource(R.string.muzo_edit_profile), style = MuzoThreads.Button)
        }
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = MuzoGutter, vertical = 12.dp)) {
            val shape = RoundedCornerShape(MuzoThreads.CardRadius)
            Column(Modifier.fillMaxWidth().border(1.dp, MuzoThreads.ControlOutline, shape).padding(horizontal = 16.dp)) {
                @Composable
                fun TextRow(key: String, label: String, value: String, placeholder: String, onSave: (String) -> Unit) {
                    if (editing == key) {
                        Column(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                            OutlinedTextField(
                                value = draft,
                                onValueChange = { draft = it },
                                label = { Text(label) },
                                shape = RoundedCornerShape(MuzoThreads.ButtonRadius),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                                ThreadsButton(stringResource(R.string.muzo_edit_cancel), filled = false, onClick = { editing = null }, modifier = Modifier.weight(1f))
                                ThreadsButton(stringResource(R.string.muzo_edit_save), filled = true, onClick = {
                                    onSave(draft.trim())
                                    editing = null
                                }, modifier = Modifier.weight(1f))
                            }
                        }
                    } else {
                        Column(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button) {
                                draft = value
                                editing = key
                            }.padding(vertical = 12.dp),
                        ) {
                            Text(label, style = MuzoThreads.Label)
                            Text(value.ifBlank { placeholder }, style = MuzoThreads.Handle)
                        }
                    }
                }

                @Composable
                fun Divider() = HorizontalDivider(thickness = 1.dp, color = MuzoThreads.Outline)

                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.muzo_edit_name), style = MuzoThreads.Label)
                        Text(profile?.name.orEmpty(), style = MuzoThreads.Handle)
                    }
                    MuzoAvatar(profile?.avatarUrl, 48.dp)
                }
                Divider()
                Column(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                    Text(stringResource(R.string.muzo_edit_username), style = MuzoThreads.Label)
                    Text(profile?.username.orEmpty(), style = MuzoThreads.Handle)
                }
                Divider()
                TextRow("bio", stringResource(R.string.muzo_edit_bio), bio, stringResource(R.string.muzo_edit_bio_add)) { bio = it }
                Divider()
                TextRow("interests", stringResource(R.string.muzo_edit_interests), interests, stringResource(R.string.muzo_edit_interests_add)) { interests = it }
                Divider()
                TextRow("links", stringResource(R.string.muzo_edit_links), links, stringResource(R.string.muzo_edit_links_add)) { links = it }
                Divider()
                TextRow("featured", stringResource(R.string.muzo_edit_featured), featured, stringResource(R.string.muzo_edit_featured_add)) { featured = it }
                Divider()
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                    Text(stringResource(R.string.muzo_edit_badge), style = MuzoThreads.Label, modifier = Modifier.weight(1f))
                    Switch(checked = badge, onCheckedChange = { badge = it })
                }
                Divider()
                Column(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button) { isPrivate = !isPrivate }.padding(vertical = 12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.muzo_edit_privacy), style = MuzoThreads.Label, modifier = Modifier.weight(1f))
                        Text(stringResource(if (isPrivate) R.string.muzo_edit_private else R.string.muzo_edit_public), style = MuzoThreads.Handle)
                    }
                    Spacer(Modifier.padding(top = 4.dp))
                    Text(stringResource(R.string.muzo_edit_privacy_note), style = MuzoThreads.Handle)
                }
            }
            Text(
                stringResource(R.string.muzo_edit_server_note),
                style = MuzoThreads.Handle,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }
}
