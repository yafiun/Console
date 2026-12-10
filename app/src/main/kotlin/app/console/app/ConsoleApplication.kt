package app.console.app

import android.app.Application
import android.content.Context
import app.console.BuildConfig
import com.google.android.material.color.DynamicColors
import app.console.shared.errors.Error
import app.console.shared.logger.Logger
import app.console.shared.console.ConsoleBootstrap
import app.console.shared.console.ConsoleConstants
import app.console.shared.console.crash.ConsoleCrashUtils
import app.console.shared.console.file.ConsoleFileUtils
import app.console.shared.console.settings.preferences.ConsoleAppSharedPreferences
import app.console.shared.console.settings.properties.ConsoleAppSharedProperties
import app.console.shared.console.shell.command.environment.ConsoleShellEnvironment
import app.console.shared.console.shell.ConsoleShellManager
import app.console.shared.console.theme.ConsoleThemeUtils
import dagger.hilt.android.HiltAndroidApp
import java.io.File

@HiltAndroidApp
class ConsoleApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        val context = applicationContext

        // Execute proot and its loader directly from the APK's native library directory.
        // Files there are executable in the app's SELinux context; app-home copies are not.
        val nativeLibDir = applicationInfo.nativeLibraryDir
        if (!nativeLibDir.isNullOrEmpty() && File(nativeLibDir, "libproot.so").isFile) {
            ConsoleConstants.CONSOLE_NATIVE_LIB_DIR_PATH = nativeLibDir
            ConsoleConstants.CONSOLE_NATIVE_LIB_DIR = File(nativeLibDir)
        }

        // Set crash handler for the app
        ConsoleCrashUtils.setDefaultCrashHandler(this)

        // Set log config for the app
        setLogConfig(context)

        Logger.logDebug("Starting Application")

        // Set ConsoleBootstrap.CONSOLE_APP_PACKAGE_MANAGER and ConsoleBootstrap.CONSOLE_APP_PACKAGE_VARIANT
        ConsoleBootstrap.setConsolePackageManagerAndVariant(BuildConfig.CONSOLE_PACKAGE_VARIANT)

        // Init app wide SharedProperties loaded from console.properties
        val properties = ConsoleAppSharedProperties.init(context)

        // Init app wide shell manager
        val shellManager = ConsoleShellManager.init(context)


        // Set NightMode.APP_NIGHT_MODE
        ConsoleThemeUtils.setAppNightMode(properties.getNightMode())

        // Apply Material You dynamic colors to all Activities when available
        DynamicColors.applyToActivitiesIfAvailable(this)

        // Check and create console files directory. If failed to access it like in case of secondary
        // user or external sd card installation, then don't run files directory related code
        var error: Error? = ConsoleFileUtils.isConsoleFilesDirectoryAccessible(this, true, true)
        val isConsoleFilesDirectoryAccessible = error == null
        if (isConsoleFilesDirectoryAccessible) {
            Logger.logInfo(LOG_TAG, "Console files directory is accessible")

            error = ConsoleFileUtils.isAppsConsoleAppDirectoryAccessible(true, true)
            if (error != null) {
                Logger.logErrorExtended(LOG_TAG, "Create apps/console-app directory failed\n$error")
                return
            }

        } else {
            Logger.logErrorExtended(LOG_TAG, "Console files directory is not accessible\n$error")
        }

        // Init ConsoleShellEnvironment constants and caches after everything has been setup including console-am-socket server
        ConsoleShellEnvironment.init(this)

        if (isConsoleFilesDirectoryAccessible) {
            ConsoleShellEnvironment.writeEnvironmentToFile(this)
            ConsoleInstaller.ensureLoginScriptFixed(this)
            ConsoleInstaller.ensureDpkgWrapperInstalled(this)
            TerminalPathRepair.repairOnce(this)
            removeLegacyTerminalThemes(this)
            
            // The agent daemon is disabled: stop any instance left over from older builds
            // and cancel its periodic alarms so the persistent notification is not shown.
            stopAgentService(context)
        }
    }
    
    private fun removeLegacyTerminalThemes(context: Context) {
        val prefs = context.getSharedPreferences("shell_theme_cleanup", Context.MODE_PRIVATE)
        if (prefs.getBoolean("done", false)) return

        runCatching {
            val consoleDir = File(ConsoleConstants.CONSOLE_HOME_DIR_PATH, ".console")
            File(consoleDir, "colors.properties").delete()
            File(consoleDir, "colors").deleteRecursively()
            File(File(context.filesDir, "datastore"), "console_styling.preferences_pb").delete()
        }

        prefs.edit().putBoolean("done", true).apply()
    }

    private fun stopAgentService(context: Context) {
        try {
            AgentService.stopAgentService(context)
            app.console.app.agents.daemon.AgentWorker.cancelPeriodicWork(context)
        } catch (e: Exception) {
            Logger.logError(LOG_TAG, "Failed to stop agent service: ${e.message}")
        }
    }

    companion object {
        private const val LOG_TAG = "ConsoleApplication"

        @JvmStatic
        fun setLogConfig(context: Context) {
            Logger.setDefaultLogTag(ConsoleConstants.CONSOLE_APP_NAME)

            // Load the log level from shared preferences and set it to the Logger.CURRENT_LOG_LEVEL
            val preferences = ConsoleAppSharedPreferences.build(context) ?: return
            preferences.setLogLevel(null, preferences.getLogLevel())
        }
    }
}
