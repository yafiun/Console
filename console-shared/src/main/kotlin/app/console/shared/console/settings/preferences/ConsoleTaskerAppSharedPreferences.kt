package app.console.shared.console.settings.preferences

import android.content.Context
import app.console.shared.android.PackageUtils
import app.console.shared.settings.preferences.AppSharedPreferences
import app.console.shared.settings.preferences.SharedPreferenceUtils
import app.console.shared.console.ConsoleConstants
import app.console.shared.console.ConsoleUtils
import app.console.shared.console.settings.preferences.ConsolePreferenceConstants.CONSOLE_TASKER_APP
import app.console.shared.logger.Logger

class ConsoleTaskerAppSharedPreferences private constructor(context: Context) : AppSharedPreferences(
    context,
    SharedPreferenceUtils.getPrivateSharedPreferences(
        context,
        ConsoleConstants.CONSOLE_TASKER_DEFAULT_PREFERENCES_FILE_BASENAME_WITHOUT_EXTENSION
    ),
    SharedPreferenceUtils.getPrivateAndMultiProcessSharedPreferences(
        context,
        ConsoleConstants.CONSOLE_TASKER_DEFAULT_PREFERENCES_FILE_BASENAME_WITHOUT_EXTENSION
    )
) {
    fun getLogLevel(readFromFile: Boolean): Int {
        return if (readFromFile) {
            SharedPreferenceUtils.getInt(mMultiProcessSharedPreferences, CONSOLE_TASKER_APP.KEY_LOG_LEVEL, Logger.DEFAULT_LOG_LEVEL)
        } else {
            SharedPreferenceUtils.getInt(mSharedPreferences, CONSOLE_TASKER_APP.KEY_LOG_LEVEL, Logger.DEFAULT_LOG_LEVEL)
        }
    }

    fun setLogLevel(context: Context?, logLevel: Int, commitToFile: Boolean) {
        val level = Logger.setLogLevel(context, logLevel)
        SharedPreferenceUtils.setInt(mSharedPreferences, CONSOLE_TASKER_APP.KEY_LOG_LEVEL, level, commitToFile)
    }

    val lastPendingIntentRequestCode: Int
        get() = SharedPreferenceUtils.getInt(mSharedPreferences, CONSOLE_TASKER_APP.KEY_LAST_PENDING_INTENT_REQUEST_CODE, CONSOLE_TASKER_APP.DEFAULT_VALUE_KEY_LAST_PENDING_INTENT_REQUEST_CODE)

    fun setLastPendingIntentRequestCode(lastPendingIntentRequestCode: Int) {
        SharedPreferenceUtils.setInt(mSharedPreferences, CONSOLE_TASKER_APP.KEY_LAST_PENDING_INTENT_REQUEST_CODE, lastPendingIntentRequestCode, false)
    }

    companion object {
        private const val LOG_TAG = "ConsoleTaskerAppSharedPreferences"

        @JvmStatic
        fun build(context: Context): ConsoleTaskerAppSharedPreferences? {
            val consoleTaskerPackageContext = PackageUtils.getContextForPackage(context, ConsoleConstants.CONSOLE_TASKER_PACKAGE_NAME)
                ?: return null
            return ConsoleTaskerAppSharedPreferences(consoleTaskerPackageContext)
        }

        @JvmStatic
        fun build(context: Context, exitAppOnError: Boolean): ConsoleTaskerAppSharedPreferences? {
            val consoleTaskerPackageContext = ConsoleUtils.getContextForPackageOrExitApp(context, ConsoleConstants.CONSOLE_TASKER_PACKAGE_NAME, exitAppOnError)
                ?: return null
            return ConsoleTaskerAppSharedPreferences(consoleTaskerPackageContext)
        }
    }
}
