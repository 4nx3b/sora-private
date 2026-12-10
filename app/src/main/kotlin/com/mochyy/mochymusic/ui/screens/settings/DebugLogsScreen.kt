package com.mochyy.mochymusic.ui.screens.settings

import com.mochyy.mochymusic.ui.theme.Space
import androidx.compose.material3.MaterialTheme
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import kotlinx.coroutines.flow.sample
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.navigation.NavController
import com.mochyy.mochymusic.BuildConfig
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.constants.DebugLogsCapacityKey
import com.mochyy.mochymusic.constants.DebugLogsEnabledKey
import com.mochyy.mochymusic.ui.screens.settings.mornye.MornyeSwitch
import com.mochyy.mochymusic.ui.component.rememberSettingsHaptics
import com.mochyy.mochymusic.ui.motion.pressScale
import com.mochyy.mochymusic.ui.screens.muzo.MuzoColors
import com.mochyy.mochymusic.ui.screens.muzo.MuzoPillButton
import com.mochyy.mochymusic.utils.logs.InAppLog
import com.mochyy.mochymusic.utils.logs.filterLogs
import com.mochyy.mochymusic.utils.logs.formatLog
import com.mochyy.mochymusic.utils.logs.levelLetter
import com.mochyy.mochymusic.utils.rememberPreference
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

const val DebugLogsRoute = "debug_logs"

private const val ShownLines = 400

private val Levels = listOf(Log.VERBOSE, Log.DEBUG, Log.INFO, Log.WARN, Log.ERROR, Log.ASSERT)

private val Capacities = listOf(2000, 5000, 10000)

@Composable
fun DebugLogsScreen(navController: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = rememberSettingsHaptics()
    val (enabled, setEnabled) = rememberPreference(DebugLogsEnabledKey, defaultValue = false)
    val (capacity, setCapacity) = rememberPreference(DebugLogsCapacityKey, defaultValue = 5000)
    @OptIn(kotlinx.coroutines.FlowPreview::class)
    val sampledVersion = remember { InAppLog.version.sample(com.mochyy.mochymusic.utils.logs.LogSampleMs) }
    val version by sampledVersion.collectAsState(InAppLog.version.value)
    var levels by remember { mutableStateOf(emptySet<Int>()) }
    var query by remember { mutableStateOf("") }
    var confirmClear by remember { mutableStateOf(false) }
    val shown by androidx.compose.runtime.produceState(emptyList<com.mochyy.mochymusic.utils.logs.LogLine>(), version, levels, query) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { filterLogs(InAppLog.snapshot(), levels, query) }
    }

    fun exportText(): String {
        val header = buildString {
            appendLine("sora ${BuildConfig.VERSION_NAME}")
            appendLine("device ${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT}), ABI ${Build.SUPPORTED_ABIS.firstOrNull().orEmpty()}")
            appendLine()
        }
        return header + shown.joinToString("\n") { formatLog(it) }
    }

    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) scope.launch {
            val text = exportText()
            withContext(Dispatchers.IO) {
                runCatching { context.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) } }
            }
        }
    }

    fun stamp() = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())

    com.mochyy.mochymusic.ui.screens.settings.muzostyle.MuzoSettingsPage(
        title = stringResource(R.string.debug_logs_title),
        onBack = { navController.navigateUp() },
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = Space.l), verticalArrangement = Arrangement.spacedBy(Space.m)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(16.dp)).background(MuzoColors.Field).padding(horizontal = Space.l),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.debug_logs_capture), color = MuzoColors.Text, style = MaterialTheme.typography.bodyLarge)
                    Text(stringResource(R.string.debug_logs_capture_desc), color = MuzoColors.Muted, style = MaterialTheme.typography.bodyMedium)
                }
                MornyeSwitch(checked = enabled, onCheckedChange = { setEnabled(it) })
            }
            Text(stringResource(R.string.debug_logs_keep), color = MuzoColors.Muted, style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                Capacities.forEach { n ->
                    LogChip(label = "${n / 1000}k", selected = capacity == n) { haptics.tick(); setCapacity(n) }
                }
            }
            Text(stringResource(R.string.debug_logs_levels), color = MuzoColors.Muted, style = MaterialTheme.typography.bodyMedium)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                LogChip(label = stringResource(R.string.debug_logs_all), selected = levels.isEmpty()) { haptics.tick(); levels = emptySet() }
                Levels.forEach { p ->
                    LogChip(label = levelName(p), selected = p in levels) {
                        haptics.tick()
                        levels = if (p in levels) levels - p else levels + p
                    }
                }
            }
            Text(stringResource(R.string.debug_logs_search), color = MuzoColors.Muted, style = MaterialTheme.typography.bodyMedium)
            BasicTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                textStyle = TextStyle(color = MuzoColors.Text, fontSize = 15.sp),
                cursorBrush = SolidColor(MuzoColors.Text),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(24.dp)).background(MuzoColors.Field).padding(horizontal = Space.l, vertical = 14.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                MuzoPillButton(stringResource(R.string.debug_logs_export), true, { haptics.tick(); exporter.launch("sora-logs-${stamp()}.txt") })
                MuzoPillButton(stringResource(R.string.debug_logs_share), false, {
                    haptics.tick()
                    scope.launch {
                        val text = exportText()
                        val file = withContext(Dispatchers.IO) {
                            File(context.cacheDir, "logs").apply { mkdirs() }.resolve("sora-logs-${stamp()}.txt").also { it.writeText(text) }
                        }
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.FileProvider", file)
                        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                })
                MuzoPillButton(stringResource(R.string.debug_logs_clear), false, { haptics.tick(); confirmClear = true })
            }
            Text(
                if (shown.isEmpty()) stringResource(R.string.debug_logs_empty) else stringResource(R.string.debug_logs_count, shown.size),
                color = MuzoColors.Muted,
                style = MaterialTheme.typography.bodyMedium,
            )
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MuzoColors.Field).padding(Space.m),
                verticalArrangement = Arrangement.spacedBy(Space.xs),
            ) {
                shown.takeLast(ShownLines).forEach { line ->
                    Text(
                        formatLog(line),
                        color = when (line.priority) {
                            Log.WARN -> MuzoColors.LogWarn
                            Log.ERROR, Log.ASSERT -> MuzoColors.LogError
                            Log.INFO -> MuzoColors.Text
                            else -> MuzoColors.Muted
                        },
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.debug_logs_clear_title)) },
            confirmButton = { TextButton(onClick = { InAppLog.clear(); confirmClear = false }) { Text(stringResource(R.string.debug_logs_clear)) } },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text(stringResource(android.R.string.cancel)) } },
        )
    }
}

@Composable
private fun levelName(priority: Int): String = when (priority) {
    Log.VERBOSE -> stringResource(R.string.debug_logs_verbose)
    Log.DEBUG -> stringResource(R.string.debug_logs_debug)
    Log.INFO -> stringResource(R.string.debug_logs_info)
    Log.WARN -> stringResource(R.string.debug_logs_warning)
    Log.ERROR -> stringResource(R.string.debug_logs_error)
    else -> stringResource(R.string.debug_logs_assert)
} + " (" + levelLetter(priority) + ")"

@Composable
private fun LogChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Text(
        label,
        color = MuzoColors.Text,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier
            .pressScale(interaction)
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(percent = 50))
            .background(if (selected) MuzoColors.Raised else MuzoColors.Field)
            .clickable(interactionSource = interaction, indication = androidx.compose.foundation.LocalIndication.current, role = Role.Checkbox, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 15.dp),
    )
}
