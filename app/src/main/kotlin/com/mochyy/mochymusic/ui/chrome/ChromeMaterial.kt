// The one material choice for the app chrome. Acrylic and Frosted live in their own packages and never import each other;
// only this file picks between them.

package com.mochyy.mochymusic.ui.chrome

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.datastore.preferences.core.stringPreferencesKey
import com.mochyy.mochymusic.constants.AcrylicBlurKey
import com.mochyy.mochymusic.constants.FrostedGlassKey
import com.mochyy.mochymusic.constants.GlassEnabledKey
import com.mochyy.mochymusic.ui.chrome.acrylic.acrylicChrome
import com.mochyy.mochymusic.ui.chrome.acrylic.rememberAcrylicSpec
import com.mochyy.mochymusic.ui.chrome.frosted.frostedChrome
import com.mochyy.mochymusic.ui.chrome.frosted.rememberFrostedSpec
import com.mochyy.mochymusic.ui.component.liquid.glassChromeSurface
import com.mochyy.mochymusic.utils.dataStore
import com.mochyy.mochymusic.utils.rememberPreference

enum class ChromeMaterial { OFF, LIQUID, ACRYLIC, FROSTED }

val ChromeMaterialKey = stringPreferencesKey("chromeMaterial")

/** writes the choice and the matching legacy switches in one edit, so the bars' existing gating agrees with it */
fun setChromeMaterial(context: android.content.Context, material: ChromeMaterial) {
    com.mochyy.mochymusic.utils.PreferencesCache.edit(context.applicationContext.dataStore) {
        it[ChromeMaterialKey] = material.name
        it[AcrylicBlurKey] = material == ChromeMaterial.ACRYLIC || material == ChromeMaterial.FROSTED
        it[FrostedGlassKey] = material == ChromeMaterial.FROSTED
        it[GlassEnabledKey] = material == ChromeMaterial.LIQUID
        it[com.mochyy.mochymusic.constants.DisableBlurKey] = material == ChromeMaterial.OFF
    }
}

/** the stored choice; never picked yet, it follows the old switches, so anyone with acrylic on stays on Acrylic blur */
@Composable
fun rememberChromeMaterial(): ChromeMaterial {
    val stored by rememberPreference(ChromeMaterialKey, "")
    val acrylic by rememberPreference(AcrylicBlurKey, false)
    val frosted by rememberPreference(FrostedGlassKey, false)
    val liquid by rememberPreference(GlassEnabledKey, false)
    return chromeMaterialOf(stored, acrylic, frosted, liquid)
}

/** pure: the stored name wins; otherwise the old switches decide */
internal fun chromeMaterialOf(stored: String, acrylic: Boolean, frosted: Boolean, liquid: Boolean): ChromeMaterial =
    ChromeMaterial.entries.firstOrNull { it.name == stored } ?: when {
        frosted && acrylic -> ChromeMaterial.FROSTED
        acrylic -> ChromeMaterial.ACRYLIC
        liquid -> ChromeMaterial.LIQUID
        else -> ChromeMaterial.OFF
    }

/** the one surface for a chrome bar; the nav bar and the mini player both call this, so they always match */
@Composable
fun Modifier.chromeMaterialSurface(shape: CornerBasedShape): Modifier {
    // read every time, in a fixed order, whatever the material: the branch below only picks between values
    val material = rememberChromeMaterial()
    val acrylicSpec = rememberAcrylicSpec()
    val frostedSpec = rememberFrostedSpec()
    return when (material) {
        ChromeMaterial.ACRYLIC -> acrylicChrome(shape, acrylicSpec)
        ChromeMaterial.FROSTED -> frostedChrome(shape, frostedSpec)
        else -> glassChromeSurface(shape)
    }
}
