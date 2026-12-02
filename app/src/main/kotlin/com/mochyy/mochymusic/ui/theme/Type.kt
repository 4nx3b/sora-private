// Type.kt

package com.mochyy.mochymusic.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.R

internal val BundledInter = FontFamily(
    Font(R.font.inter_thin, FontWeight.Thin),
    Font(R.font.inter_extralight, FontWeight.ExtraLight),
    Font(R.font.inter_light, FontWeight.Light),
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

// only swapped in when the user explicitly turns on bold for inter so stock screens stay identical
internal val InterBoldOverride = FontFamily(
    Font(R.font.inter_thin, FontWeight.Thin),
    Font(R.font.inter_extralight, FontWeight.ExtraLight),
    Font(R.font.inter_light, FontWeight.Light),
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
    Font(R.font.inter_extrabold, FontWeight.ExtraBold),
)

internal val BundledBbhBartle = FontFamily(
    Font(R.font.bbh_bartle_regular, FontWeight.Normal),
)

internal val BundledBricolage = FontFamily(
    Font(R.font.bricolage_grotesque_light, FontWeight.Light),
    Font(R.font.bricolage_grotesque_bold, FontWeight.Bold),
)

internal val BundledFigtree = FontFamily(
    Font(R.font.figtree_regular, FontWeight.Normal),
    Font(R.font.figtree_semibold, FontWeight.SemiBold),
)

/** a look module's font, standing in for inter across the app while that look is on; null is inter */
object LookFont {
    var family: FontFamily? by mutableStateOf(null)
}

/** the font picked in Settings > Customisation > Font (Neiro's font choice); null keeps inter. A look's own font still wins */
object UserFont {
    var family: FontFamily? by mutableStateOf(null)
}

// read through a state so text set in it follows a look's font, the picked font, or the
// global AppFonts role - look wins, then the user's pick, then the app font
val InterFontFamily: FontFamily
    get() = LookFont.family ?: UserFont.family ?: AppFonts.resolvedFor(FontRole.GLOBAL).family

// Neiro's own type: SF Pro Display, the five cuts bundled with the ported players
val SfProFamily = FontFamily(
    Font(R.font.sf_pro_display_regular, FontWeight.Normal),
    Font(R.font.sf_pro_display_medium, FontWeight.Medium),
    Font(R.font.sf_pro_display_semibold, FontWeight.SemiBold),
    Font(R.font.sf_pro_display_bold, FontWeight.Bold),
    Font(R.font.sf_pro_display_heavy, FontWeight.Black),
)

// caches a base style per role by pointer check so reading it on every recomposition allocates nothing
internal class RoleTextStyle(
    private val role: FontRole,
    rawBase: TextStyle,
) {
    private val base = if (rawBase.fontFamily == null) rawBase.copy(fontFamily = BundledInter) else rawBase
    @Volatile private var lastResolved: ResolvedRoleFont? = null
    @Volatile private var cached: TextStyle = base

    fun current(): TextStyle {
        val resolved = AppFonts.resolvedFor(role)
        if (resolved === lastResolved) return cached
        val next = resolved.applyTo(base)
        lastResolved = resolved
        cached = next
        return next
    }
}

internal fun headingTextStyle(base: TextStyle): RoleTextStyle = RoleTextStyle(FontRole.HEADING, base)

internal fun subheadingTextStyle(base: TextStyle): RoleTextStyle = RoleTextStyle(FontRole.SUBHEADING, base)

internal fun globalTextStyle(base: TextStyle): RoleTextStyle = RoleTextStyle(FontRole.GLOBAL, base)


/** the app's text styles in [font], kept for callers that pass a single family */
fun appTypography(font: FontFamily): Typography {
    val single = ResolvedRoleFont(fontId = BuiltinInterId, family = font, isDefaultInter = font === BundledInter)
    return appTypography(ResolvedFonts(heading = single, subheading = single, global = single))
}

/** the app's text styles with heading, subheading, and global roles applied */
internal fun appTypography(resolved: ResolvedFonts): Typography {
    fun style(role: ResolvedRoleFont, fallback: FontFamily, size: Float, line: Float, weight: FontWeight, tracking: Float): TextStyle {
        val base = TextStyle(
            fontFamily = role.family,
            fontWeight = weight,
            fontSize = size.sp,
            lineHeight = line.sp,
            letterSpacing = tracking.sp,
        )
        return if (role.isDefaultPassThrough && role.family === BundledInter) base.copy(fontFamily = fallback) else role.applyTo(base)
    }

    fun heading(size: Float, line: Float, weight: FontWeight = FontWeight.Bold, tracking: Float = -0.4f) =
        style(resolved.heading, BundledBricolage, size, line, weight, tracking)

    fun subheading(size: Float, line: Float) =
        style(resolved.subheading, BundledFigtree, size, line, FontWeight.SemiBold, -0.1f)

    fun body(size: Float, line: Float, weight: FontWeight = FontWeight.Normal, tracking: Float = 0f) =
        style(resolved.global, BundledFigtree, size, line, weight, tracking)

    return Typography(
        displayLarge = heading(48f, 54f, FontWeight.Light, -0.5f),
        displayMedium = heading(40f, 46f, FontWeight.Light, -0.5f),
        displaySmall = heading(34f, 40f, FontWeight.Light, -0.4f),
        headlineLarge = heading(32f, 38f, tracking = -0.5f),
        headlineMedium = heading(26f, 32f),
        headlineSmall = heading(24f, 30f),
        titleLarge = heading(22f, 28f, tracking = -0.3f),
        titleMedium = subheading(17f, 24f),
        titleSmall = subheading(15f, 20f),
        bodyLarge = body(16f, 24f),
        bodyMedium = body(14f, 21f),
        bodySmall = body(12.5f, 18f),
        labelLarge = body(14f, 20f, FontWeight.SemiBold),
        labelMedium = body(12f, 16f, FontWeight.SemiBold),
        labelSmall = body(11f, 14f, FontWeight.SemiBold, 0.2f),
    )
}
