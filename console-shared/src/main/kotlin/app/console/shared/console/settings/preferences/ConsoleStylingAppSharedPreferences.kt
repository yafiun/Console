package app.console.shared.console.settings.preferences

import android.content.Context
import app.console.shared.logger.Logger
import app.console.shared.android.PackageUtils
import app.console.shared.settings.preferences.AppSharedPreferences
import app.console.shared.settings.preferences.SharedPreferenceUtils
import app.console.shared.console.ConsoleUtils
import app.console.shared.console.settings.preferences.ConsolePreferenceConstants.CONSOLE_STYLING_APP
import app.console.shared.console.ConsoleConstants

class ConsoleStylingAppSharedPreferences private constructor(context: Context) : AppSharedPreferences(
    context,
    SharedPreferenceUtils.getPrivateSharedPreferences(
        context,
        ConsoleConstants.CONSOLE_STYLING_DEFAULT_PREFERENCES_FILE_BASENAME_WITHOUT_EXTENSION
    ),
    SharedPreferenceUtils.getPrivateAndMultiProcessSharedPreferences(
        context,
        ConsoleConstants.CONSOLE_STYLING_DEFAULT_PREFERENCES_FILE_BASENAME_WITHOUT_EXTENSION
    )
) {
    fun getLogLevel(readFromFile: Boolean): Int {
        return if (readFromFile) {
            SharedPreferenceUtils.getInt(mMultiProcessSharedPreferences, CONSOLE_STYLING_APP.KEY_LOG_LEVEL, Logger.DEFAULT_LOG_LEVEL)
        } else {
            SharedPreferenceUtils.getInt(mSharedPreferences, CONSOLE_STYLING_APP.KEY_LOG_LEVEL, Logger.DEFAULT_LOG_LEVEL)
        }
    }

    fun setLogLevel(context: Context?, logLevel: Int, commitToFile: Boolean) {
        val level = Logger.setLogLevel(context, logLevel)
        SharedPreferenceUtils.setInt(mSharedPreferences, CONSOLE_STYLING_APP.KEY_LOG_LEVEL, level, commitToFile)
    }

    companion object {
        private const val LOG_TAG = "ConsoleStylingAppSharedPreferences"

        @JvmStatic
        fun build(context: Context): ConsoleStylingAppSharedPreferences? {
            // Console:Styling is built-in since v2.0.5 - use current app context
            // First try the external package (for backwards compatibility), then fall back to current context
            val consoleStylingPackageContext = PackageUtils.getContextForPackage(context, ConsoleConstants.CONSOLE_STYLING_PACKAGE_NAME)
                ?: context  // Use current app context since Styling is built-in
            return ConsoleStylingAppSharedPreferences(consoleStylingPackageContext)
        }

        @JvmStatic
        fun build(context: Context, exitAppOnError: Boolean): ConsoleStylingAppSharedPreferences? {
            // Console:Styling is built-in since v2.0.5 - use current app context if external package not found
            val consoleStylingPackageContext = PackageUtils.getContextForPackage(context, ConsoleConstants.CONSOLE_STYLING_PACKAGE_NAME)
                ?: context  // Use current app context since Styling is built-in
            return ConsoleStylingAppSharedPreferences(consoleStylingPackageContext)
        }
    }
}
