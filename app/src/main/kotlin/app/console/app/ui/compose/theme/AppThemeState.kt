package app.console.app.ui.compose.theme

import androidx.compose.material3.ColorScheme

/** Latest app color scheme, used to color the terminal outside Compose. */
object AppThemeState {
    @Volatile
    private var current: ColorScheme? = null

    @Volatile
    private var originalTerminalColors: Boolean = false

    fun set(colorScheme: ColorScheme) {
        current = colorScheme
    }

    fun get(): ColorScheme? = current

    fun setOriginalTerminalColors(enabled: Boolean) {
        originalTerminalColors = enabled
    }

    fun useOriginalTerminalColors(): Boolean = originalTerminalColors
}
