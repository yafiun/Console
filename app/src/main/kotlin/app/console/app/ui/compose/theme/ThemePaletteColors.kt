package app.console.app.ui.compose.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color

data class ThemePaletteColor(val id: String, val label: String, val seed: Color)

val ThemePaletteColors = listOf(
    ThemePaletteColor("default", "Default", Color(0xFF4259C3)),
    ThemePaletteColor("rose", "Rose", Color(0xFFBA6475)),
    ThemePaletteColor("coral", "Coral", Color(0xFFC67455)),
    ThemePaletteColor("amber", "Amber", Color(0xFFAF832C)),
    ThemePaletteColor("leaf", "Leaf", Color(0xFF687D47)),
    ThemePaletteColor("jade", "Jade", Color(0xFF368575)),
    ThemePaletteColor("lake", "Lake", Color(0xFF3C8299)),
    ThemePaletteColor("blue", "Blue", Color(0xFF4C72B0)),
    ThemePaletteColor("violet", "Violet", Color(0xFF8666AE)),
    ThemePaletteColor("orchid", "Orchid", Color(0xFFAC638C)),
    ThemePaletteColor("sand", "Sand", Color(0xFF96775A)),
    ThemePaletteColor("slate", "Slate", Color(0xFF687980))
)

fun themePaletteSeed(id: String): Color =
    ThemePaletteColors.firstOrNull { it.id == id }?.seed ?: ThemePaletteColors.first().seed

fun themePaletteLabel(id: String): String =
    ThemePaletteColors.firstOrNull { it.id == id }?.label ?: ThemePaletteColors.first().label

fun themePaletteColorScheme(palette: ThemePalette, darkTheme: Boolean): ColorScheme =
    generateM3ColorScheme(themePaletteSeed(palette.colorId), darkTheme, palette.style)
