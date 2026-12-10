package app.console.shared.console.settings.preferences

import android.content.Context
import app.console.shared.data.DataUtils
import app.console.shared.logger.Logger
import app.console.shared.android.PackageUtils
import app.console.shared.settings.preferences.AppSharedPreferences
import app.console.shared.settings.preferences.SharedPreferenceUtils
import app.console.shared.console.ConsoleUtils
import app.console.shared.console.settings.preferences.ConsolePreferenceConstants.CONSOLE_FLOAT_APP
import app.console.shared.console.ConsoleConstants

class ConsoleFloatAppSharedPreferences private constructor(context: Context) : AppSharedPreferences(
    context,
    SharedPreferenceUtils.getPrivateSharedPreferences(
        context,
        ConsoleConstants.CONSOLE_FLOAT_DEFAULT_PREFERENCES_FILE_BASENAME_WITHOUT_EXTENSION
    ),
    SharedPreferenceUtils.getPrivateAndMultiProcessSharedPreferences(
        context,
        ConsoleConstants.CONSOLE_FLOAT_DEFAULT_PREFERENCES_FILE_BASENAME_WITHOUT_EXTENSION
    )
) {
    private var MIN_FONTSIZE = 0
    private var MAX_FONTSIZE = 0
    private var DEFAULT_FONTSIZE = 0

    init {
        setFontVariables(context)
    }

    var windowX: Int
        get() = SharedPreferenceUtils.getInt(mSharedPreferences, CONSOLE_FLOAT_APP.KEY_WINDOW_X, 200)
        set(value) = SharedPreferenceUtils.setInt(mSharedPreferences, CONSOLE_FLOAT_APP.KEY_WINDOW_X, value, false)

    var windowY: Int
        get() = SharedPreferenceUtils.getInt(mSharedPreferences, CONSOLE_FLOAT_APP.KEY_WINDOW_Y, 200)
        set(value) = SharedPreferenceUtils.setInt(mSharedPreferences, CONSOLE_FLOAT_APP.KEY_WINDOW_Y, value, false)

    var windowWidth: Int
        get() = SharedPreferenceUtils.getInt(mSharedPreferences, CONSOLE_FLOAT_APP.KEY_WINDOW_WIDTH, 500)
        set(value) = SharedPreferenceUtils.setInt(mSharedPreferences, CONSOLE_FLOAT_APP.KEY_WINDOW_WIDTH, value, false)

    var windowHeight: Int
        get() = SharedPreferenceUtils.getInt(mSharedPreferences, CONSOLE_FLOAT_APP.KEY_WINDOW_HEIGHT, 500)
        set(value) = SharedPreferenceUtils.setInt(mSharedPreferences, CONSOLE_FLOAT_APP.KEY_WINDOW_HEIGHT, value, false)

    fun setFontVariables(context: Context) {
        val sizes = ConsoleAppSharedPreferences.getDefaultFontSizes(context)
        DEFAULT_FONTSIZE = sizes[0]
        MIN_FONTSIZE = sizes[1]
        MAX_FONTSIZE = sizes[2]
    }

    var fontSize: Int
        get() {
            val fontSize = SharedPreferenceUtils.getIntStoredAsString(
                mSharedPreferences, CONSOLE_FLOAT_APP.KEY_FONTSIZE, DEFAULT_FONTSIZE
            )
            return DataUtils.clamp(fontSize, MIN_FONTSIZE, MAX_FONTSIZE)
        }
        set(value) = SharedPreferenceUtils.setIntStoredAsString(
            mSharedPreferences, CONSOLE_FLOAT_APP.KEY_FONTSIZE, value, false
        )

    fun changeFontSize(increase: Boolean) {
        var currentFontSize = fontSize
        currentFontSize += (if (increase) 1 else -1) * 2
        currentFontSize = currentFontSize.coerceIn(MIN_FONTSIZE, MAX_FONTSIZE)
        fontSize = currentFontSize
    }

    fun getLogLevel(readFromFile: Boolean): Int {
        return if (readFromFile) {
            SharedPreferenceUtils.getInt(
                mMultiProcessSharedPreferences, CONSOLE_FLOAT_APP.KEY_LOG_LEVEL, Logger.DEFAULT_LOG_LEVEL
            )
        } else {
            SharedPreferenceUtils.getInt(
                mSharedPreferences, CONSOLE_FLOAT_APP.KEY_LOG_LEVEL, Logger.DEFAULT_LOG_LEVEL
            )
        }
    }

    fun setLogLevel(context: Context, logLevel: Int, commitToFile: Boolean) {
        val level = Logger.setLogLevel(context, logLevel)
        SharedPreferenceUtils.setInt(mSharedPreferences, CONSOLE_FLOAT_APP.KEY_LOG_LEVEL, level, commitToFile)
    }

    fun isTerminalViewKeyLoggingEnabled(readFromFile: Boolean): Boolean {
        return if (readFromFile) {
            SharedPreferenceUtils.getBoolean(
                mMultiProcessSharedPreferences,
                CONSOLE_FLOAT_APP.KEY_TERMINAL_VIEW_KEY_LOGGING_ENABLED,
                CONSOLE_FLOAT_APP.DEFAULT_VALUE_TERMINAL_VIEW_KEY_LOGGING_ENABLED
            )
        } else {
            SharedPreferenceUtils.getBoolean(
                mSharedPreferences,
                CONSOLE_FLOAT_APP.KEY_TERMINAL_VIEW_KEY_LOGGING_ENABLED,
                CONSOLE_FLOAT_APP.DEFAULT_VALUE_TERMINAL_VIEW_KEY_LOGGING_ENABLED
            )
        }
    }

    fun setTerminalViewKeyLoggingEnabled(value: Boolean, commitToFile: Boolean) {
        SharedPreferenceUtils.setBoolean(
            mSharedPreferences, CONSOLE_FLOAT_APP.KEY_TERMINAL_VIEW_KEY_LOGGING_ENABLED, value, commitToFile
        )
    }

    companion object {
        @Suppress("unused")
        private const val LOG_TAG = "ConsoleFloatAppSharedPreferences"

        /**
         * Get [ConsoleFloatAppSharedPreferences].
         *
         * @param context The [Context] to use to get the [Context] of the
         *                [ConsoleConstants.CONSOLE_FLOAT_PACKAGE_NAME].
         * @return Returns the [ConsoleFloatAppSharedPreferences]. This will be null if an exception is raised.
         */
        @JvmStatic
        fun build(context: Context): ConsoleFloatAppSharedPreferences? {
            val consoleFloatPackageContext = PackageUtils.getContextForPackage(
                context, ConsoleConstants.CONSOLE_FLOAT_PACKAGE_NAME
            ) ?: return null
            return ConsoleFloatAppSharedPreferences(consoleFloatPackageContext)
        }

        /**
         * Get [ConsoleFloatAppSharedPreferences].
         *
         * @param context The [Context] to use to get the [Context] of the
         *                [ConsoleConstants.CONSOLE_FLOAT_PACKAGE_NAME].
         * @param exitAppOnError If true and failed to get package context, then a dialog will
         *                       be shown which when dismissed will exit the app.
         * @return Returns the [ConsoleFloatAppSharedPreferences]. This will be null if an exception is raised.
         */
        @JvmStatic
        fun build(context: Context, exitAppOnError: Boolean): ConsoleFloatAppSharedPreferences? {
            val consoleFloatPackageContext = ConsoleUtils.getContextForPackageOrExitApp(
                context, ConsoleConstants.CONSOLE_FLOAT_PACKAGE_NAME, exitAppOnError
            ) ?: return null
            return ConsoleFloatAppSharedPreferences(consoleFloatPackageContext)
        }
    }
}
