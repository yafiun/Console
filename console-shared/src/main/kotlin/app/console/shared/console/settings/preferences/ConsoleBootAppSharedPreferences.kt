package app.console.shared.console.settings.preferences

import android.content.Context
import app.console.shared.logger.Logger
import app.console.shared.android.PackageUtils
import app.console.shared.settings.preferences.AppSharedPreferences
import app.console.shared.settings.preferences.SharedPreferenceUtils
import app.console.shared.console.ConsoleUtils
import app.console.shared.console.settings.preferences.ConsolePreferenceConstants.CONSOLE_BOOT_APP
import app.console.shared.console.ConsoleConstants

class ConsoleBootAppSharedPreferences private constructor(context: Context) : AppSharedPreferences(
    context,
    SharedPreferenceUtils.getPrivateSharedPreferences(
        context,
        ConsoleConstants.CONSOLE_BOOT_DEFAULT_PREFERENCES_FILE_BASENAME_WITHOUT_EXTENSION
    ),
    SharedPreferenceUtils.getPrivateAndMultiProcessSharedPreferences(
        context,
        ConsoleConstants.CONSOLE_BOOT_DEFAULT_PREFERENCES_FILE_BASENAME_WITHOUT_EXTENSION
    )
) {
    fun getLogLevel(readFromFile: Boolean): Int {
        return if (readFromFile) {
            SharedPreferenceUtils.getInt(mMultiProcessSharedPreferences, CONSOLE_BOOT_APP.KEY_LOG_LEVEL, Logger.DEFAULT_LOG_LEVEL)
        } else {
            SharedPreferenceUtils.getInt(mSharedPreferences, CONSOLE_BOOT_APP.KEY_LOG_LEVEL, Logger.DEFAULT_LOG_LEVEL)
        }
    }

    fun setLogLevel(context: Context?, logLevel: Int, commitToFile: Boolean) {
        val level = Logger.setLogLevel(context, logLevel)
        SharedPreferenceUtils.setInt(mSharedPreferences, CONSOLE_BOOT_APP.KEY_LOG_LEVEL, level, commitToFile)
    }

    companion object {
        private const val LOG_TAG = "ConsoleBootAppSharedPreferences"

        /**
         * Get [ConsoleBootAppSharedPreferences].
         *
         * @param context The [Context] to use to get the [Context] of the
         *                [ConsoleConstants.CONSOLE_BOOT_PACKAGE_NAME].
         * @return Returns the [ConsoleBootAppSharedPreferences]. This will be null if an exception is raised.
         */
        @JvmStatic
        fun build(context: Context): ConsoleBootAppSharedPreferences? {
            // Console:Boot is built-in since v2.0.5 - use current app context
            // First try the external package (for backwards compatibility), then fall back to current context
            val consoleBootPackageContext = PackageUtils.getContextForPackage(context, ConsoleConstants.CONSOLE_BOOT_PACKAGE_NAME)
                ?: context  // Use current app context since Boot is built-in
            return ConsoleBootAppSharedPreferences(consoleBootPackageContext)
        }

        /**
         * Get [ConsoleBootAppSharedPreferences].
         *
         * @param context The [Context] to use to get the [Context] of the
         *                [ConsoleConstants.CONSOLE_BOOT_PACKAGE_NAME].
         * @param exitAppOnError If true and failed to get package context, then a dialog will
         *                       be shown which when dismissed will exit the app.
         * @return Returns the [ConsoleBootAppSharedPreferences]. This will be null if an exception is raised.
         */
        @JvmStatic
        fun build(context: Context, exitAppOnError: Boolean): ConsoleBootAppSharedPreferences? {
            // Console:Boot is built-in since v2.0.5 - use current app context if external package not found
            val consoleBootPackageContext = PackageUtils.getContextForPackage(context, ConsoleConstants.CONSOLE_BOOT_PACKAGE_NAME)
                ?: context  // Use current app context since Boot is built-in
            return ConsoleBootAppSharedPreferences(consoleBootPackageContext)
        }
    }
}
