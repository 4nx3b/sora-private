// CustomisationFont.kt

package com.mochyy.mochymusic.ui.screens.gesture

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.ui.component.LocalMenuState
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoGroup
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoRow
import com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSectionHeading
import com.mochyy.mochymusic.ui.theme.AppFonts
import com.mochyy.mochymusic.ui.theme.FontRole
import com.mochyy.mochymusic.ui.theme.RoleFontConfig
import kotlinx.coroutines.launch

internal const val FontHighlightKey = "Font"

// hoisted above the customize search filter so an in-flight font import survives search edits and recreation
@Stable
internal class FontSectionState(
    busyState: () -> Boolean,
    pickingState: () -> Boolean,
    errorState: () -> AppFonts.Error?,
    val openPickerFor: (FontRole) -> Unit,
    val updateRole: (FontRole, (RoleFontConfig) -> RoleFontConfig) -> Unit,
    val resetRole: (FontRole) -> Unit,
    val deleteCustomFont: (String) -> Unit,
) {
    val busy: Boolean get() = busyState()
    val picking: Boolean get() = pickingState()
    val error: AppFonts.Error? get() = errorState()

    private val busyState = busyState
    private val pickingState = pickingState
    private val errorState = errorState
}

@Composable
internal fun rememberFontSectionState(): FontSectionState {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    var picking by rememberSaveable { mutableStateOf(false) }
    var pendingRoleName by rememberSaveable { mutableStateOf(FontRole.GLOBAL.name) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<AppFonts.Error?>(null) }

    fun perform(action: suspend () -> AppFonts.Error?) {
        if (busy) return
        busy = true
        error = null
        scope.launch {
            try {
                error = action()
            } finally {
                busy = false
            }
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        picking = false
        val targetRole = FontRole.entries.firstOrNull { it.name == pendingRoleName } ?: FontRole.GLOBAL
        if (uri != null) perform { AppFonts.importFont(context, uri, assignToRole = targetRole) }
    }

    return remember(picker, context) {
        FontSectionState(
            busyState = { busy },
            pickingState = { picking },
            errorState = { error },
            openPickerFor = { role ->
                if (!busy && !picking) {
                    pendingRoleName = role.name
                    picking = true
                    try {
                        // some android file providers expose valid ttf and otf files as octet-stream
                        picker.launch(arrayOf("*/*"))
                    } catch (_: ActivityNotFoundException) {
                        picking = false
                        error = AppFonts.Error.Storage
                    }
                }
            },
            updateRole = { role, transform -> perform { AppFonts.updateRole(context, role, transform) } },
            resetRole = { role -> perform { AppFonts.resetRole(context, role) } },
            deleteCustomFont = { id -> perform { AppFonts.deleteCustomFont(context, id) } },
        )
    }
}

// the customize page's font section: a Mornye row that opens the font customizer sheet, carrying the setup now in use
@Composable
internal fun FontSection(state: FontSectionState) {
    val sheets = LocalMenuState.current
    val fontState = AppFonts.state
    val globalName = remember(fontState.config.global.fontId, fontState.options) {
        fontState.options.firstOrNull { it.id == fontState.config.global.fontId }?.name ?: "Inter"
    }
    val hasRoleOverrides = !fontState.config.heading.isDefaultFor(FontRole.HEADING) ||
        !fontState.config.subheading.isDefaultFor(FontRole.SUBHEADING)
    val summaryText = if (hasRoleOverrides) {
        stringResource(R.string.customise_font_summary_custom, globalName)
    } else {
        globalName
    }

    Column {
        MuzoSectionHeading(stringResource(R.string.customise_font))
        MuzoGroup(
            listOf(
                {
                    MuzoRow(
                        title = stringResource(R.string.customise_font_open_customizer),
                        description = summaryText,
                        onClick = { sheets.showFontCustomizerSheet(state) },
                    )
                },
            ),
        )
    }
}
