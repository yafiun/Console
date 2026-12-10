package app.console.app.ui.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.console.app.backup.TerminalBackupEngine
import app.console.app.terminal.SessionSnapshotStore
import app.console.app.ui.settings.data.SettingsDataStore
import app.console.app.ui.settings.data.ConsoleSettings
import app.console.shared.console.ConsoleConstants
import app.console.shared.console.shell.ConsoleShellManager
import app.console.shared.console.settings.preferences.ConsoleAppSharedPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import kotlin.math.roundToInt

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    private fun consolePreferences(): ConsoleAppSharedPreferences? =
        ConsoleAppSharedPreferences.build(context)

    val settings: StateFlow<ConsoleSettings?> = settingsDataStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _keepScreenOn = MutableStateFlow(consolePreferences()?.shouldKeepScreenOn() == true)
    val keepScreenOn: StateFlow<Boolean> = _keepScreenOn.asStateFlow()

    private val _fontSizeDp = MutableStateFlow(readFontSizeDp())
    val fontSizeDp: StateFlow<Int> = _fontSizeDp.asStateFlow()

    private val _uiState = MutableStateFlow<SettingsUiState>(SettingsUiState.Loading)
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            settings.collect { s ->
                _uiState.value = if (s != null) SettingsUiState.Ready(s) else SettingsUiState.Loading
            }
        }
    }

    fun updateFontSize(size: Int) {
        val clamped = size.coerceIn(MIN_FONT_SIZE_DP, MAX_FONT_SIZE_DP)
        _fontSizeDp.value = clamped
        viewModelScope.launch {
            settingsDataStore.updateSetting(SettingsDataStore.Keys.FONT_SIZE, clamped)
            val sizeInPx = (clamped * context.resources.displayMetrics.density).roundToInt()
            consolePreferences()?.setFontSize(sizeInPx)
        }
    }

    fun refreshFontSize() {
        _fontSizeDp.value = readFontSizeDp()
    }

    private fun readFontSizeDp(): Int {
        val pixels = consolePreferences()?.getFontSize() ?: return DEFAULT_FONT_SIZE_DP
        val density = context.resources.displayMetrics.density
        return (pixels / density).roundToInt().coerceIn(MIN_FONT_SIZE_DP, MAX_FONT_SIZE_DP)
    }

    fun updateFontFamily(family: String) {
        viewModelScope.launch {
            settingsDataStore.updateSetting(SettingsDataStore.Keys.FONT_FAMILY, family)
            consolePreferences()?.setTerminalFontFamily(family)
        }
    }

    fun updateCursorStyle(style: String) {
        viewModelScope.launch {
            settingsDataStore.updateSetting(SettingsDataStore.Keys.CURSOR_STYLE, style)
            consolePreferences()?.setTerminalCursorStyle(style)
        }
    }

    fun updateScrollbackRows(rows: Int) {
        viewModelScope.launch {
            settingsDataStore.updateSetting(SettingsDataStore.Keys.SCROLLBACK_ROWS, rows)
            consolePreferences()?.setTerminalScrollbackRows(rows)
        }
    }

    fun updateKeepScreenOn(enabled: Boolean) {
        consolePreferences()?.setKeepScreenOn(enabled)
        _keepScreenOn.value = enabled
    }

    fun updateClipboardKeybindings(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.updateSetting(SettingsDataStore.Keys.CLIPBOARD_KEYBINDINGS, enabled)
            consolePreferences()?.setTerminalClipboardKeybindingsEnabled(enabled)
        }
    }

    fun updateThemePaletteColor(colorId: String) {
        viewModelScope.launch {
            settingsDataStore.updateSettings {
                this[SettingsDataStore.Keys.THEME_PALETTE_COLOR] = colorId
                this[SettingsDataStore.Keys.DYNAMIC_THEME] = false
            }
        }
    }

    fun updateOriginalTerminalColors(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.updateSetting(SettingsDataStore.Keys.ORIGINAL_TERMINAL_COLORS, enabled)
        }
    }

    fun updateDynamicTheme(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.updateSetting(SettingsDataStore.Keys.DYNAMIC_THEME, enabled)
        }
    }

    fun updateThemeMode(mode: String) {
        viewModelScope.launch {
            settingsDataStore.updateSetting(SettingsDataStore.Keys.THEME_MODE, mode)
        }
    }



    fun updateThemePaletteStyle(style: String) {
        viewModelScope.launch {
            settingsDataStore.updateSetting(SettingsDataStore.Keys.THEME_PALETTE_STYLE, style)
        }
    }


    fun createTerminalBackup(uri: Uri, onResult: (String) -> Unit) {
        viewModelScope.launch {
            val message = withContext(Dispatchers.IO) {
                runCatching {
                    val root = File(ConsoleConstants.CONSOLE_PREFIX_DIR_PATH)
                    require(root.isDirectory && File(root, "bin/bash").exists()) { "Linux environment is missing" }

                    val cacheFile = File(context.cacheDir, "shell-terminal-backup.tar.gz")
                    if (cacheFile.exists()) cacheFile.delete()

                    val result = TerminalBackupEngine.backup(context, cacheFile)
                    if (!result.success) {
                        cacheFile.delete()
                        error(result.message)
                    }

                    context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                        cacheFile.inputStream().use { inputStream -> inputStream.copyTo(outputStream) }
                    } ?: error("Could not open backup destination")

                    cacheFile.delete()
                    result.message
                }.getOrElse { "Backup failed: ${it.message}" }
            }
            onResult(message)
        }
    }

    fun restoreTerminalBackup(uri: Uri, onResult: (String) -> Unit) {
        viewModelScope.launch {
            val message = withContext(Dispatchers.IO) {
                runCatching {
                    val cacheFile = File(context.cacheDir, "shell-terminal-restore.tar.gz")
                    if (cacheFile.exists()) cacheFile.delete()
                    context.contentResolver.openInputStream(uri)?.use { inputStream ->
                        cacheFile.outputStream().use { outputStream -> inputStream.copyTo(outputStream) }
                    } ?: error("Could not open backup file")

                    val validation = TerminalBackupEngine.validate(context, cacheFile)
                    if (!validation.success) {
                        cacheFile.delete()
                        error(validation.message)
                    }

                    if (!closeActiveTerminalSessions()) {
                        cacheFile.delete()
                        error("Could not close all terminal sessions")
                    }
                    SessionSnapshotStore.clear(context)

                    val result = TerminalBackupEngine.restore(context, cacheFile)
                    cacheFile.delete()
                    if (!result.success) error(result.message)
                    result.message + ". Active sessions were closed."
                }.getOrElse { "Restore failed: ${it.message}" }
            }
            onResult(message)
        }
    }

    private suspend fun closeActiveTerminalSessions(): Boolean {
        val shellManager = ConsoleShellManager.getShellManager() ?: return true
        val sessions = withContext(Dispatchers.Main) {
            shellManager.mConsoleSessions.toList().also { activeSessions ->
                activeSessions.forEach { it.killIfExecuting(context, true) }
            }
        }
        if (sessions.isEmpty()) return true

        repeat(50) {
            val closed = withContext(Dispatchers.Main) { shellManager.mConsoleSessions.isEmpty() }
            if (closed) return true
            delay(100)
        }
        return false
    }

    fun resetTerminalData(onResult: (String) -> Unit) {
        viewModelScope.launch {
            val message = withContext(Dispatchers.IO) {
                runCatching {
                    val home = File(ConsoleConstants.CONSOLE_HOME_DIR_PATH)
                    val tmp = File(ConsoleConstants.CONSOLE_TMP_PREFIX_DIR_PATH)
                    require(home.exists()) { "Terminal home directory is missing" }

                    home.listFiles()?.forEach { file ->
                        if (file.name == "storage") return@forEach
                        if (isSymlink(file)) file.delete() else file.deleteRecursively()
                    }
                    home.mkdirs()

                    if (tmp.exists()) {
                        tmp.listFiles()?.forEach { file ->
                            if (isSymlink(file)) file.delete() else file.deleteRecursively()
                        }
                    }
                    tmp.mkdirs()
                    "Terminal data reset. Bootstrap and storage access were kept."
                }.getOrElse { "Reset failed: ${it.message}" }
            }
            onResult(message)
        }
    }

    private fun isSymlink(file: File): Boolean = runCatching {
        android.system.OsConstants.S_ISLNK(android.system.Os.lstat(file.absolutePath).st_mode)
    }.getOrDefault(false)

    companion object {
        private const val MIN_FONT_SIZE_DP = 5
        private const val MAX_FONT_SIZE_DP = 25
        private const val DEFAULT_FONT_SIZE_DP = 13
    }
}

sealed class SettingsUiState {
    data object Loading : SettingsUiState()
    data class Ready(val settings: ConsoleSettings) : SettingsUiState()
    data class Error(val message: String) : SettingsUiState()
}
