package com.mochyy.mochymusic.ui.screens.settings.importsync

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.ui.component.DefaultDialog
import com.mochyy.mochymusic.ui.component.LocalZoomOutOverlayState
import com.mochyy.mochymusic.ui.screens.devices.rememberDevicesLink
import com.mochyy.mochymusic.ui.screens.devices.showDeviceIntegration
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoGroup
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoRow
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSectionHeading
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSettingsPage
import com.mochyy.mochymusic.viewmodels.ImportSyncViewModel
import java.time.LocalDate

/** experimental hub: import from other services, sync a youtube account, tunemymusic csv, and backup */
@Composable
fun ImportSyncScreen(
    navController: NavController,
    viewModel: ImportSyncViewModel = hiltViewModel(),
) {
    val progress by viewModel.importProgress.collectAsStateWithLifecycle()
    val exportMessage by viewModel.exportMessage.collectAsStateWithLifecycle()
    val signedIn = rememberYouTubeSignedIn()
    val sheets = LocalZoomOutOverlayState.current
    val devices = rememberDevicesLink()

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) viewModel.export(uri)
    }

    MuzoSettingsPage(
        title = stringResource(R.string.import_sync_title),
        onBack = { navController.navigateUp() },
    ) {
        if (progress.isRunning || progress.isDone) {
            val resync = progress.resync
            ImportInfoCard {
                Text(
                    text = when {
                        resync != null && progress.isRunning -> stringResource(R.string.import_sync_progress_resyncing, resync.playlistName)
                        progress.isRunning -> stringResource(
                                    R.string.import_sync_progress_importing_count,
                                    progress.processedTracks,
                                    progress.totalTracks,
                                )
                        progress.cancelled -> stringResource(R.string.import_sync_progress_stopped)
                        resync != null && resync.failed.size < resync.playlists -> {
                            val countText = if (resync.added == 1) {
                                stringResource(R.string.import_sync_progress_new_songs_single)
                            } else {
                                stringResource(R.string.import_sync_progress_new_songs_multiple, resync.added)
                            }
                            if (resync.playlists == 1) {
                                stringResource(R.string.import_sync_progress_resynced_single, resync.playlistName, countText)
                            } else {
                                stringResource(R.string.import_sync_progress_resynced_multiple, resync.playlists, countText)
                            }
                        }
                        progress.error != null -> stringResource(R.string.import_sync_progress_failed)
                        else -> stringResource(R.string.import_sync_progress_finished_count, progress.matchedTracks, progress.totalTracks)
                    },
                    style = MaterialTheme.typography.titleMedium,
                )
                if (progress.isRunning && progress.totalTracks > 0) {
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { progress.processedTracks.toFloat() / progress.totalTracks },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            MuzoGroup(
                listOf(
                    {
                        MuzoRow(
                            title = if (progress.isRunning) "See progress" else "See results",
                            icon = R.drawable.playlist_play,
                            onClick = { navController.navigate(ImportProgressRoute) { launchSingleTop = true } },
                        )
                    },
                ),
            )
            Spacer(Modifier.height(16.dp))
        }

        MuzoGroup(
            listOf(
                {
                    MuzoRow(
                        title = stringResource(R.string.import_sync_import_title),
                        icon = R.drawable.playlist_add,
                        searchKey = "Import",
                        onClick = { navController.navigate(ImportProvidersRoute) },
                    )
                },
                {
                    MuzoRow(
                        title = stringResource(R.string.import_sync_sync_title),
                        description = if (signedIn) stringResource(R.string.import_sync_sync_desc_connected) else null,
                        icon = R.drawable.sync,
                        searchKey = "Sync",
                        onClick = { navController.navigate(YouTubeSyncRoute) },
                    )
                },
                {
                    MuzoRow(
                        title = stringResource(R.string.devices_title),
                        icon = R.drawable.smartphone,
                        searchKey = "Device integration",
                        onClick = { sheets.showDeviceIntegration(devices) },
                    )
                },
                {
                    MuzoRow(
                        title = stringResource(R.string.import_sync_tunemymusic_title),
                        icon = R.drawable.web_link,
                        searchKey = "TuneMyMusic CSV",
                        onClick = { navController.navigate(ImportTuneMyMusicRoute) },
                    )
                },
            ),
        )

        Spacer(Modifier.height(16.dp))

        MuzoSectionHeading(stringResource(R.string.import_sync_backup_title))
        MuzoGroup(
            listOf(
                {
                    MuzoRow(
                        title = stringResource(R.string.import_sync_export_csv_title),
                        icon = R.drawable.backup,
                        searchKey = "Export to Mochy CSV",
                        onClick = { exportLauncher.launch("mochy-library-${LocalDate.now()}.csv") },
                    )
                },
            ),
        )
    }

    exportMessage?.let { message ->
        val working = message == "Exporting…"
        DefaultDialog(
            onDismiss = { if (!working) viewModel.clearExportMessage() },
            buttons = {
                if (!working) TextButton(onClick = viewModel::clearExportMessage) { Text(stringResource(R.string.import_sync_btn_ok)) }
            },
        ) {
            Text(if (working) stringResource(R.string.import_sync_exporting) else message, style = MaterialTheme.typography.bodyLarge)
        }
    }
}
