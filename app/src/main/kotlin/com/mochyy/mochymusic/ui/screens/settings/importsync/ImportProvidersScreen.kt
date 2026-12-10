package com.mochyy.mochymusic.ui.screens.settings.importsync

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.importer.LinkSource
import com.mochyy.mochymusic.importer.account.AccountService
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoGroup
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoRow
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSectionHeading
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSettingsPage
import com.mochyy.mochymusic.viewmodels.ImportSyncViewModel

@Composable
fun ImportProvidersScreen(
    navController: NavController,
    viewModel: ImportSyncViewModel = hiltViewModel(),
) {
    var linkSource by rememberSaveable { mutableStateOf<LinkSource?>(null) }

    // some file managers label .csv as text/plain or octet-stream, so don't filter too hard
    val backupPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) viewModel.loadFile(uri, sourceLabel = "Mochy backup")
        }

    MuzoSettingsPage(
        title = stringResource(R.string.import_sync_import_title),
        onBack = { navController.navigateUp() },
    ) {
        MuzoSectionHeading(stringResource(R.string.import_providers_signin_header))
        MuzoGroup(
            listOf(
                AccountService.SPOTIFY,
                AccountService.APPLE_MUSIC,
                AccountService.YOUTUBE_MUSIC,
                AccountService.TIDAL,
            ).map { service ->
                @Composable {
                    MuzoRow(
                        title = service.label,
                        icon = R.drawable.login,
                        searchKey = "${service.label} account",
                        onClick = { navController.navigate(accountImportRoute(service)) },
                    )
                }
            },
        )

        Spacer(Modifier.height(16.dp))

        MuzoSectionHeading(stringResource(R.string.import_providers_link_header))
        MuzoGroup(
            LinkSource.entries.map { source ->
                @Composable {
                    MuzoRow(
                        title = source.label,
                        icon = R.drawable.link,
                        searchKey = source.label,
                        onClick = { linkSource = source },
                    )
                }
            },
        )

        Spacer(Modifier.height(16.dp))

        MuzoSectionHeading(stringResource(R.string.import_providers_file_header))
        MuzoGroup(
            listOf(
                {
                    MuzoRow(
                        title = stringResource(R.string.import_mochy_backup_title),
                        icon = R.drawable.backup,
                        searchKey = "Mochy backup",
                        onClick = {
                            backupPicker.launch(
                                arrayOf("text/*", "application/csv", "application/vnd.ms-excel", "application/octet-stream"),
                            )
                        },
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

        MuzoSectionHeading(stringResource(R.string.import_providers_other_header))
        MuzoGroup(
            listOf(
                {
                    MuzoRow(
                        title = stringResource(R.string.import_other_services_title),
                        icon = R.drawable.library_music,
                        onClick = { navController.navigate(ImportTuneMyMusicRoute) },
                    )
                },
            ),
        )
    }

    linkSource?.let { source ->
        LinkInputDialog(
            source = source,
            onDismiss = { linkSource = null },
            onSubmit = { link ->
                linkSource = null
                viewModel.loadLink(link)
            },
        )
    }

    PendingImportHost(viewModel = viewModel, navController = navController)
}
