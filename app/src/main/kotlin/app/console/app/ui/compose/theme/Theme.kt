package app.console.app.ui.compose.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Material3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.expressiveLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.Font as ComposeFont
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import app.console.app.ui.settings.data.SettingsDataStore
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import androidx.core.view.WindowCompat

/**
 * Shell Material 3 Expressive color scheme (light).
 */
private val ShellLightColorScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF386A20),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFB7F397),
    onPrimaryContainer = Color(0xFF0B2000),
    inversePrimary = Color(0xFF9CD67D),
    secondary = Color(0xFF55624C),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD9E7CB),
    onSecondaryContainer = Color(0xFF131F0D),
    tertiary = Color(0xFF3A656E),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFBEEAF4),
    onTertiaryContainer = Color(0xFF001F25),
    background = Color(0xFFF8FAF1),
    onBackground = Color(0xFF1A1C18),
    surface = Color(0xFFF8FAF1),
    onSurface = Color(0xFF1A1C18),
    surfaceVariant = Color(0xFFDEE5D5),
    onSurfaceVariant = Color(0xFF424940),
    surfaceTint = Color(0xFF386A20),
    inverseSurface = Color(0xFF2F312C),
    inverseOnSurface = Color(0xFFF0F1E9),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    outline = Color(0xFF72796E),
    outlineVariant = Color(0xFFC2C9BB),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFF8FAF1),
    surfaceDim = Color(0xFFD8DAD2),
    surfaceContainer = Color(0xFFECEFE6),
    surfaceContainerHigh = Color(0xFFE6E9E0),
    surfaceContainerHighest = Color(0xFFE1E3DB),
    surfaceContainerLow = Color(0xFFF2F4EB),
    surfaceContainerLowest = Color(0xFFFFFFFF)
)

/**
 * Shell Material 3 Expressive color scheme (dark).
 */
private val ShellDarkColorScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFF9CD67D),
    onPrimary = Color(0xFF0B2000),
    primaryContainer = Color(0xFF215800),
    onPrimaryContainer = Color(0xFFB7F397),
    inversePrimary = Color(0xFF386A20),
    secondary = Color(0xFFBDCBB0),
    onSecondary = Color(0xFF283420),
    secondaryContainer = Color(0xFF3E4A36),
    onSecondaryContainer = Color(0xFFD9E7CB),
    tertiary = Color(0xFFA2CED8),
    onTertiary = Color(0xFF003640),
    tertiaryContainer = Color(0xFF204E57),
    onTertiaryContainer = Color(0xFFBEEAF4),
    background = Color(0xFF11140E),
    onBackground = Color(0xFFE2E4DB),
    surface = Color(0xFF11140E),
    onSurface = Color(0xFFE2E4DB),
    surfaceVariant = Color(0xFF424940),
    onSurfaceVariant = Color(0xFFC2C9BB),
    surfaceTint = Color(0xFF9CD67D),
    inverseSurface = Color(0xFFE2E4DB),
    inverseOnSurface = Color(0xFF2F312C),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF8C9387),
    outlineVariant = Color(0xFF424940),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF373A32),
    surfaceDim = Color(0xFF11140E),
    surfaceContainer = Color(0xFF1D201A),
    surfaceContainerHigh = Color(0xFF272A24),
    surfaceContainerHighest = Color(0xFF32352E),
    surfaceContainerLow = Color(0xFF191C16),
    surfaceContainerLowest = Color(0xFF0C0F09)
)

@OptIn(Material3ExpressiveApi::class)
private val ShellExpressiveLightColorScheme: ColorScheme = run {
    val expressive = expressiveLightColorScheme()
    expressive.copy(
        primary = ShellLightColorScheme.primary,
        onPrimary = ShellLightColorScheme.onPrimary,
        primaryContainer = ShellLightColorScheme.primaryContainer,
        onPrimaryContainer = ShellLightColorScheme.onPrimaryContainer,
        secondary = ShellLightColorScheme.secondary,
        onSecondary = ShellLightColorScheme.onSecondary,
        secondaryContainer = ShellLightColorScheme.secondaryContainer,
        onSecondaryContainer = ShellLightColorScheme.onSecondaryContainer,
        tertiary = ShellLightColorScheme.tertiary,
        onTertiary = ShellLightColorScheme.onTertiary,
        tertiaryContainer = ShellLightColorScheme.tertiaryContainer,
        onTertiaryContainer = ShellLightColorScheme.onTertiaryContainer
    )
}

private const val GoogleSansFlexRond = 100f

@OptIn(ExperimentalTextApi::class)
private val ShellFontFamily = FontFamily(
    ComposeFont(
        resId = app.console.shared.R.font.gflex_variable,
        weight = FontWeight.Light,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(FontWeight.Light.weight),
            FontVariation.Setting("ROND", GoogleSansFlexRond)
        )
    ),
    ComposeFont(
        resId = app.console.shared.R.font.gflex_variable,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(FontWeight.Normal.weight),
            FontVariation.Setting("ROND", GoogleSansFlexRond)
        )
    ),
    ComposeFont(
        resId = app.console.shared.R.font.gflex_variable,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(FontWeight.Medium.weight),
            FontVariation.Setting("ROND", GoogleSansFlexRond)
        )
    ),
    ComposeFont(
        resId = app.console.shared.R.font.gflex_variable,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(FontWeight.SemiBold.weight),
            FontVariation.Setting("ROND", GoogleSansFlexRond)
        )
    ),
    ComposeFont(
        resId = app.console.shared.R.font.gflex_variable,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(FontWeight.Bold.weight),
            FontVariation.Setting("ROND", GoogleSansFlexRond)
        )
    )
)

private fun Typography.withShellFont(): Typography = copy(
    displayLarge = displayLarge.copy(fontFamily = ShellFontFamily),
    displayMedium = displayMedium.copy(fontFamily = ShellFontFamily),
    displaySmall = displaySmall.copy(fontFamily = ShellFontFamily),
    headlineLarge = headlineLarge.copy(fontFamily = ShellFontFamily),
    headlineMedium = headlineMedium.copy(fontFamily = ShellFontFamily),
    headlineSmall = headlineSmall.copy(fontFamily = ShellFontFamily),
    titleLarge = titleLarge.copy(fontFamily = ShellFontFamily),
    titleMedium = titleMedium.copy(fontFamily = ShellFontFamily),
    titleSmall = titleSmall.copy(fontFamily = ShellFontFamily),
    bodyLarge = bodyLarge.copy(fontFamily = ShellFontFamily),
    bodyMedium = bodyMedium.copy(fontFamily = ShellFontFamily),
    bodySmall = bodySmall.copy(fontFamily = ShellFontFamily),
    labelLarge = labelLarge.copy(fontFamily = ShellFontFamily),
    labelMedium = labelMedium.copy(fontFamily = ShellFontFamily),
    labelSmall = labelSmall.copy(fontFamily = ShellFontFamily),
    displayLargeEmphasized = displayLargeEmphasized.copy(fontFamily = ShellFontFamily),
    displayMediumEmphasized = displayMediumEmphasized.copy(fontFamily = ShellFontFamily),
    displaySmallEmphasized = displaySmallEmphasized.copy(fontFamily = ShellFontFamily),
    headlineLargeEmphasized = headlineLargeEmphasized.copy(fontFamily = ShellFontFamily),
    headlineMediumEmphasized = headlineMediumEmphasized.copy(fontFamily = ShellFontFamily),
    headlineSmallEmphasized = headlineSmallEmphasized.copy(fontFamily = ShellFontFamily),
    titleLargeEmphasized = titleLargeEmphasized.copy(fontFamily = ShellFontFamily),
    titleMediumEmphasized = titleMediumEmphasized.copy(fontFamily = ShellFontFamily),
    titleSmallEmphasized = titleSmallEmphasized.copy(fontFamily = ShellFontFamily),
    bodyLargeEmphasized = bodyLargeEmphasized.copy(fontFamily = ShellFontFamily),
    bodyMediumEmphasized = bodyMediumEmphasized.copy(fontFamily = ShellFontFamily),
    bodySmallEmphasized = bodySmallEmphasized.copy(fontFamily = ShellFontFamily),
    labelLargeEmphasized = labelLargeEmphasized.copy(fontFamily = ShellFontFamily),
    labelMediumEmphasized = labelMediumEmphasized.copy(fontFamily = ShellFontFamily),
    labelSmallEmphasized = labelSmallEmphasized.copy(fontFamily = ShellFontFamily)
)

/** Expressive typography (uses M3 Expressive emphasized styles). */
private val ShellTypography: Typography = Typography().withShellFont()

/** Expressive shape scale. */
private val ShellShapes: Shapes = Shapes()

@EntryPoint
@InstallIn(SingletonComponent::class)
interface ShellThemeEntryPoint {
    fun settingsDataStore(): SettingsDataStore
}

/**
 * Applies the Shell Material 3 Expressive theme to all Compose content.
 */
@OptIn(Material3ExpressiveApi::class)
@Composable
fun ShellExpressiveTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val settingsDataStore = remember(context) {
        EntryPointAccessors.fromApplication(
            context.applicationContext,
            ShellThemeEntryPoint::class.java
        ).settingsDataStore()
    }
    val settings by settingsDataStore.settingsFlow.collectAsState(initial = null)
    val palette = remember(settings?.themePaletteColor, settings?.themePaletteStyle) {
        val style = runCatching {
            ThemePaletteStyle.valueOf(settings?.themePaletteStyle ?: ThemePaletteStyle.TONAL_SPOT.name)
        }.getOrDefault(ThemePaletteStyle.TONAL_SPOT)
        ThemePalette(
            colorId = settings?.themePaletteColor ?: "default",
            style = style
        )
    }
    val useDarkTheme = when (settings?.themeMode) {
        "light" -> false
        "dark" -> true
        else -> darkTheme
    }
    val dynamicEnabled = settings?.dynamicThemeEnabled ?: true
    val colorScheme = remember(useDarkTheme, palette, dynamicEnabled) {
        if (dynamicEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (useDarkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else {
            themePaletteColorScheme(palette, useDarkTheme)
        }
    }
    AppThemeState.set(colorScheme)
    AppThemeState.setOriginalTerminalColors(settings?.originalTerminalColors ?: false)
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = Color.Transparent.toArgb()
            window.navigationBarColor = Color.Transparent.toArgb()
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !useDarkTheme
                isAppearanceLightNavigationBars = !useDarkTheme
            }
        }
    }

    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        shapes = ShellShapes,
        typography = ShellTypography,
        content = content
    )
}

/**
 * Backwards-compatible alias used by older Compose screens.
 */
@Composable
fun ConsoleTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    ShellExpressiveTheme(
        darkTheme = darkTheme,
        dynamicColor = dynamicColor,
        content = content
    )
}
