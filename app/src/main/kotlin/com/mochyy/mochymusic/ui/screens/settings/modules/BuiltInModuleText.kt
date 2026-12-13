package com.mochyy.mochymusic.ui.screens.settings.modules

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.module.ModuleChoice
import com.mochyy.mochymusic.module.ServiceIds
import com.mochyy.mochymusic.module.spotify.SpotifyModule
import com.mochyy.mochymusic.module.navidrome.NavidromeModule
import com.mochyy.mochymusic.module.jiosaavn.JioSaavnModule
import com.mochyy.mochymusic.module.soundcloud.SoundCloudModule
import com.mochyy.mochymusic.modules.ModuleEntry
import com.mochyy.mochymusic.modules.ModuleOrigin
import java.util.Locale

// translated text for bundled and official service modules on screen only, their ids and saved picks stay the same
@Composable
internal fun builtInModuleDescription(entry: ModuleEntry): String {
    val isBuiltInOrOfficial = entry.origin == ModuleOrigin.BuiltIn || (entry.origin is ModuleOrigin.Pack && entry.origin.official)
    if (!isBuiltInOrOfficial) return entry.module.info.description
    val resource = when (entry.module) {
        is com.mochyy.mochymusic.module.spotify.SpotifyModule -> R.string.builtin_module_spotify_description
        is com.mochyy.mochymusic.module.navidrome.NavidromeModule -> R.string.integration_navidrome_desc
        is JioSaavnModule -> R.string.builtin_module_jiosaavn_description
        is SoundCloudModule -> R.string.builtin_module_soundcloud_description
        else -> return entry.module.info.description
    }
    return stringResource(resource)
}

// outside modules and choices we don't know keep their own text, new options included
@Composable
internal fun builtInModuleChoice(entry: ModuleEntry, choice: ModuleChoice): ModuleChoice {
    val isBuiltInOrOfficial = entry.origin == ModuleOrigin.BuiltIn || (entry.origin is ModuleOrigin.Pack && entry.origin.official)
    if (!isBuiltInOrOfficial) return choice
    val saavn = entry.id == JioSaavnModule.Id
    if (!saavn) return choice
    if (choice.id == "quality") {
        val options = choice.options.map { option ->
            val description = when {
                saavn && option.id == JioSaavnModule.Option320 -> R.string.builtin_module_saavn_320_description
                saavn && option.id == JioSaavnModule.Option160 -> R.string.builtin_module_saavn_160_description
                saavn && option.id == JioSaavnModule.Option96 -> R.string.builtin_module_saavn_96_description
                else -> null
            }
            if (description == null) option else option.copy(description = stringResource(description))
        }
        return choice.copy(label = stringResource(R.string.builtin_module_stream), options = options)
    }
    return choice
}

