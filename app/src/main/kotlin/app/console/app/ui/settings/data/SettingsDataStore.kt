package app.console.app.ui.settings.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "console_settings"
)

@Singleton
class SettingsDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    object Keys {
        val FONT_SIZE = intPreferencesKey("font_size")
        val FONT_FAMILY = stringPreferencesKey("font_family")
        val CURSOR_STYLE = stringPreferencesKey("terminal_cursor_style")
        val SCROLLBACK_ROWS = intPreferencesKey("terminal_scrollback_rows")
        val CLIPBOARD_KEYBINDINGS = booleanPreferencesKey("terminal_clipboard_keybindings")
        val THEME_PALETTE_COLOR = stringPreferencesKey("theme_palette_color")
        val THEME_PALETTE_STYLE = stringPreferencesKey("theme_palette_style")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_THEME = booleanPreferencesKey("dynamic_theme_enabled")
        val ORIGINAL_TERMINAL_COLORS = booleanPreferencesKey("original_terminal_colors")
    }

    val settingsFlow: Flow<ConsoleSettings> = context.settingsDataStore.data
        .catch { emit(androidx.datastore.preferences.core.emptyPreferences()) }
        .map { prefs -> prefs.toConsoleSettings() }

    suspend fun <T> updateSetting(key: Preferences.Key<T>, value: T) {
        context.settingsDataStore.edit { prefs -> prefs[key] = value }
    }

    suspend fun updateSettings(block: MutablePreferences.() -> Unit) {
        context.settingsDataStore.edit { prefs -> prefs.block() }
    }

    private fun Preferences.toConsoleSettings(): ConsoleSettings {
        return ConsoleSettings(
            fontSize = this[Keys.FONT_SIZE] ?: ConsoleSettings.Defaults.FONT_SIZE,
            fontFamily = this[Keys.FONT_FAMILY] ?: ConsoleSettings.Defaults.FONT_FAMILY,
            cursorStyle = this[Keys.CURSOR_STYLE] ?: ConsoleSettings.Defaults.CURSOR_STYLE,
            scrollbackRows = this[Keys.SCROLLBACK_ROWS] ?: ConsoleSettings.Defaults.SCROLLBACK_ROWS,
            clipboardKeybindings = this[Keys.CLIPBOARD_KEYBINDINGS] ?: ConsoleSettings.Defaults.CLIPBOARD_KEYBINDINGS,
            themePaletteColor = this[Keys.THEME_PALETTE_COLOR] ?: ConsoleSettings.Defaults.THEME_PALETTE_COLOR,
            themePaletteStyle = this[Keys.THEME_PALETTE_STYLE] ?: ConsoleSettings.Defaults.THEME_PALETTE_STYLE,
            themeMode = this[Keys.THEME_MODE] ?: ConsoleSettings.Defaults.THEME_MODE,
            dynamicThemeEnabled = this[Keys.DYNAMIC_THEME] ?: ConsoleSettings.Defaults.DYNAMIC_THEME_ENABLED,
            originalTerminalColors = this[Keys.ORIGINAL_TERMINAL_COLORS] ?: ConsoleSettings.Defaults.ORIGINAL_TERMINAL_COLORS
        )
    }
}

data class ConsoleSettings(
    val fontSize: Int,
    val fontFamily: String,
    val cursorStyle: String,
    val scrollbackRows: Int,
    val clipboardKeybindings: Boolean,
    val themePaletteColor: String,
    val themePaletteStyle: String,
    val themeMode: String,
    val dynamicThemeEnabled: Boolean,
    val originalTerminalColors: Boolean
) {
    object Defaults {
        const val FONT_SIZE = 13
        const val FONT_FAMILY = "google_sans_code"
        const val CURSOR_STYLE = "block"
        const val SCROLLBACK_ROWS = 5000
        const val CLIPBOARD_KEYBINDINGS = true
        const val THEME_PALETTE_COLOR = "default"
        const val THEME_PALETTE_STYLE = "TONAL_SPOT"
        const val THEME_MODE = "system"
        const val DYNAMIC_THEME_ENABLED = true
        const val ORIGINAL_TERMINAL_COLORS = false
    }
}
