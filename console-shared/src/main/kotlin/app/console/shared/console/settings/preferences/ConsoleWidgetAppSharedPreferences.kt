package app.console.shared.console.settings.preferences

import android.content.Context
import app.console.shared.logger.Logger
import app.console.shared.android.PackageUtils
import app.console.shared.settings.preferences.AppSharedPreferences
import app.console.shared.settings.preferences.SharedPreferenceUtils
import app.console.shared.console.ConsoleUtils
import app.console.shared.console.settings.preferences.ConsolePreferenceConstants.CONSOLE_WIDGET_APP
import app.console.shared.console.ConsoleConstants
import java.util.UUID

class ConsoleWidgetAppSharedPreferences private constructor(context: Context) : AppSharedPreferences(
    context,
    SharedPreferenceUtils.getPrivateSharedPreferences(
        context,
        ConsoleConstants.CONSOLE_WIDGET_DEFAULT_PREFERENCES_FILE_BASENAME_WITHOUT_EXTENSION
    ),
    SharedPreferenceUtils.getPrivateAndMultiProcessSharedPreferences(
        context,
        ConsoleConstants.CONSOLE_WIDGET_DEFAULT_PREFERENCES_FILE_BASENAME_WITHOUT_EXTENSION
    )
) {
    val generatedToken: String
        get() {
            var token = SharedPreferenceUtils.getString(mSharedPreferences, CONSOLE_WIDGET_APP.KEY_TOKEN, null, true)
            if (token == null) {
                token = UUID.randomUUID().toString()
                SharedPreferenceUtils.setString(mSharedPreferences, CONSOLE_WIDGET_APP.KEY_TOKEN, token, true)
            }
            return token
        }

    fun getLogLevel(readFromFile: Boolean): Int {
        return if (readFromFile) {
            SharedPreferenceUtils.getInt(mMultiProcessSharedPreferences, CONSOLE_WIDGET_APP.KEY_LOG_LEVEL, Logger.DEFAULT_LOG_LEVEL)
        } else {
            SharedPreferenceUtils.getInt(mSharedPreferences, CONSOLE_WIDGET_APP.KEY_LOG_LEVEL, Logger.DEFAULT_LOG_LEVEL)
        }
    }

    fun setLogLevel(context: Context?, logLevel: Int, commitToFile: Boolean) {
        val level = Logger.setLogLevel(context, logLevel)
        SharedPreferenceUtils.setInt(mSharedPreferences, CONSOLE_WIDGET_APP.KEY_LOG_LEVEL, level, commitToFile)
    }

    companion object {
        private const val LOG_TAG = "ConsoleWidgetAppSharedPreferences"

        @JvmStatic
        fun getGeneratedToken(context: Context): String? {
            val preferences = build(context, true) ?: return null
            return preferences.generatedToken
        }

        @JvmStatic
        fun build(context: Context): ConsoleWidgetAppSharedPreferences? {
            // Console:Widget is built-in since v2.0.5 - use current app context
            // First try the external package (for backwards compatibility), then fall back to current context
            val consoleWidgetPackageContext = PackageUtils.getContextForPackage(context, ConsoleConstants.CONSOLE_WIDGET_PACKAGE_NAME)
                ?: context  // Use current app context since Widget is built-in
            return ConsoleWidgetAppSharedPreferences(consoleWidgetPackageContext)
        }

        @JvmStatic
        fun build(context: Context, exitAppOnError: Boolean): ConsoleWidgetAppSharedPreferences? {
            // Console:Widget is built-in since v2.0.5 - use current app context if external package not found
            val consoleWidgetPackageContext = PackageUtils.getContextForPackage(context, ConsoleConstants.CONSOLE_WIDGET_PACKAGE_NAME)
                ?: context  // Use current app context since Widget is built-in
            return ConsoleWidgetAppSharedPreferences(consoleWidgetPackageContext)
        }
    }
}
