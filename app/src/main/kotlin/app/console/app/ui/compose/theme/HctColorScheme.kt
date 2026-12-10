package app.console.app.ui.compose.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.dynamiccolor.DynamicColor
import com.materialkolor.scheme.DynamicScheme
import com.materialkolor.dynamiccolor.MaterialDynamicColors
import com.materialkolor.hct.Hct
import com.materialkolor.scheme.SchemeExpressive
import com.materialkolor.scheme.SchemeNeutral
import com.materialkolor.scheme.SchemeTonalSpot
import com.materialkolor.scheme.SchemeVibrant

private val dynamicColors = MaterialDynamicColors()

/** Generate a full M3 Expressive scheme from a seed color using HCT. */
fun generateM3ColorScheme(
    seedColor: Color,
    darkTheme: Boolean,
    style: ThemePaletteStyle = ThemePaletteStyle.TONAL_SPOT
): ColorScheme {
    val source = Hct.fromInt(seedColor.toArgb())
    val scheme = when (style) {
        ThemePaletteStyle.TONAL_SPOT -> SchemeTonalSpot(
            source, darkTheme, 0.0,
            ColorSpec.SpecVersion.SPEC_2025, DynamicScheme.Platform.PHONE
        )
        ThemePaletteStyle.VIBRANT -> SchemeVibrant(
            source, darkTheme, 0.0,
            ColorSpec.SpecVersion.SPEC_2025, DynamicScheme.Platform.PHONE
        )
        ThemePaletteStyle.EXPRESSIVE -> SchemeExpressive(
            source, darkTheme, 0.0,
            ColorSpec.SpecVersion.SPEC_2025, DynamicScheme.Platform.PHONE
        )
        ThemePaletteStyle.NEUTRAL -> SchemeNeutral(
            source, darkTheme, 0.0,
            ColorSpec.SpecVersion.SPEC_2025, DynamicScheme.Platform.PHONE
        )
    }
    return scheme.toComposeColorScheme()
}

private fun DynamicScheme.roleColor(dynamicColor: DynamicColor): Color =
    Color(getArgb(dynamicColor))

private fun DynamicScheme.toComposeColorScheme(): ColorScheme {
    val base = if (isDark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = roleColor(dynamicColors.primary()),
        onPrimary = roleColor(dynamicColors.onPrimary()),
        primaryContainer = roleColor(dynamicColors.primaryContainer()),
        onPrimaryContainer = roleColor(dynamicColors.onPrimaryContainer()),
        inversePrimary = roleColor(dynamicColors.inversePrimary()),
        secondary = roleColor(dynamicColors.secondary()),
        onSecondary = roleColor(dynamicColors.onSecondary()),
        secondaryContainer = roleColor(dynamicColors.secondaryContainer()),
        onSecondaryContainer = roleColor(dynamicColors.onSecondaryContainer()),
        tertiary = roleColor(dynamicColors.tertiary()),
        onTertiary = roleColor(dynamicColors.onTertiary()),
        tertiaryContainer = roleColor(dynamicColors.tertiaryContainer()),
        onTertiaryContainer = roleColor(dynamicColors.onTertiaryContainer()),
        background = roleColor(dynamicColors.background()),
        onBackground = roleColor(dynamicColors.onBackground()),
        surface = roleColor(dynamicColors.surface()),
        onSurface = roleColor(dynamicColors.onSurface()),
        surfaceVariant = roleColor(dynamicColors.surfaceVariant()),
        onSurfaceVariant = roleColor(dynamicColors.onSurfaceVariant()),
        surfaceTint = roleColor(dynamicColors.surfaceTint()),
        inverseSurface = roleColor(dynamicColors.inverseSurface()),
        inverseOnSurface = roleColor(dynamicColors.inverseOnSurface()),
        error = roleColor(dynamicColors.error()),
        onError = roleColor(dynamicColors.onError()),
        errorContainer = roleColor(dynamicColors.errorContainer()),
        onErrorContainer = roleColor(dynamicColors.onErrorContainer()),
        outline = roleColor(dynamicColors.outline()),
        outlineVariant = roleColor(dynamicColors.outlineVariant()),
        scrim = roleColor(dynamicColors.scrim()),
        surfaceBright = roleColor(dynamicColors.surfaceBright()),
        surfaceDim = roleColor(dynamicColors.surfaceDim()),
        surfaceContainer = roleColor(dynamicColors.surfaceContainer()),
        surfaceContainerHigh = roleColor(dynamicColors.surfaceContainerHigh()),
        surfaceContainerHighest = roleColor(dynamicColors.surfaceContainerHighest()),
        surfaceContainerLow = roleColor(dynamicColors.surfaceContainerLow()),
        surfaceContainerLowest = roleColor(dynamicColors.surfaceContainerLowest()),
        primaryFixed = roleColor(dynamicColors.primaryFixed()),
        primaryFixedDim = roleColor(dynamicColors.primaryFixedDim()),
        onPrimaryFixed = roleColor(dynamicColors.onPrimaryFixed()),
        onPrimaryFixedVariant = roleColor(dynamicColors.onPrimaryFixedVariant()),
        secondaryFixed = roleColor(dynamicColors.secondaryFixed()),
        secondaryFixedDim = roleColor(dynamicColors.secondaryFixedDim()),
        onSecondaryFixed = roleColor(dynamicColors.onSecondaryFixed()),
        onSecondaryFixedVariant = roleColor(dynamicColors.onSecondaryFixedVariant()),
        tertiaryFixed = roleColor(dynamicColors.tertiaryFixed()),
        tertiaryFixedDim = roleColor(dynamicColors.tertiaryFixedDim()),
        onTertiaryFixed = roleColor(dynamicColors.onTertiaryFixed()),
        onTertiaryFixedVariant = roleColor(dynamicColors.onTertiaryFixedVariant())
    )
}
