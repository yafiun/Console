package app.console.shared.console.settings.preferences

import android.content.Context
import android.util.TypedValue
import app.console.shared.android.PackageUtils
import app.console.shared.settings.preferences.AppSharedPreferences
import app.console.shared.settings.preferences.SharedPreferenceUtils
import app.console.shared.console.ConsoleConstants
import app.console.shared.logger.Logger
import app.console.shared.data.DataUtils
import app.console.shared.console.ConsoleUtils
import app.console.shared.console.settings.preferences.ConsolePreferenceConstants.CONSOLE_APP

class ConsoleAppSharedPreferences private constructor(context: Context) : AppSharedPreferences(
    context,
    SharedPreferenceUtils.getPrivateSharedPreferences(
        context,
        ConsoleConstants.CONSOLE_DEFAULT_PREFERENCES_FILE_BASENAME_WITHOUT_EXTENSION
    ),
    SharedPreferenceUtils.getPrivateAndMultiProcessSharedPreferences(
        context,
        ConsoleConstants.CONSOLE_DEFAULT_PREFERENCES_FILE_BASENAME_WITHOUT_EXTENSION
    )
) {

    private var MIN_FONTSIZE: Int = 0
    private var MAX_FONTSIZE: Int = 0
    private var DEFAULT_FONTSIZE: Int = 0

    init {
        setFontVariables(context)
    }

    fun shouldShowTerminalToolbar(): Boolean {
        return SharedPreferenceUtils.getBoolean(mSharedPreferences, CONSOLE_APP.KEY_SHOW_TERMINAL_TOOLBAR, CONSOLE_APP.DEFAULT_VALUE_SHOW_TERMINAL_TOOLBAR)
    }

    fun setShowTerminalToolbar(value: Boolean) {
        SharedPreferenceUtils.setBoolean(mSharedPreferences, CONSOLE_APP.KEY_SHOW_TERMINAL_TOOLBAR, value, false)
    }

    fun toogleShowTerminalToolbar(): Boolean {
        val currentValue = shouldShowTerminalToolbar()
        setShowTerminalToolbar(!currentValue)
        return !currentValue
    }

    fun isTerminalMarginAdjustmentEnabled(): Boolean {
        return SharedPreferenceUtils.getBoolean(mSharedPreferences, CONSOLE_APP.KEY_TERMINAL_MARGIN_ADJUSTMENT, CONSOLE_APP.DEFAULT_TERMINAL_MARGIN_ADJUSTMENT)
    }

    fun setTerminalMarginAdjustment(value: Boolean) {
        SharedPreferenceUtils.setBoolean(mSharedPreferences, CONSOLE_APP.KEY_TERMINAL_MARGIN_ADJUSTMENT, value, false)
    }

    fun isSoftKeyboardEnabled(): Boolean {
        return SharedPreferenceUtils.getBoolean(mSharedPreferences, CONSOLE_APP.KEY_SOFT_KEYBOARD_ENABLED, CONSOLE_APP.DEFAULT_VALUE_KEY_SOFT_KEYBOARD_ENABLED)
    }

    fun setSoftKeyboardEnabled(value: Boolean) {
        SharedPreferenceUtils.setBoolean(mSharedPreferences, CONSOLE_APP.KEY_SOFT_KEYBOARD_ENABLED, value, false)
    }

    fun isSoftKeyboardEnabledOnlyIfNoHardware(): Boolean {
        return SharedPreferenceUtils.getBoolean(mSharedPreferences, CONSOLE_APP.KEY_SOFT_KEYBOARD_ENABLED_ONLY_IF_NO_HARDWARE, CONSOLE_APP.DEFAULT_VALUE_KEY_SOFT_KEYBOARD_ENABLED_ONLY_IF_NO_HARDWARE)
    }

    fun setSoftKeyboardEnabledOnlyIfNoHardware(value: Boolean) {
        SharedPreferenceUtils.setBoolean(mSharedPreferences, CONSOLE_APP.KEY_SOFT_KEYBOARD_ENABLED_ONLY_IF_NO_HARDWARE, value, false)
    }

    fun shouldKeepScreenOn(): Boolean {
        return SharedPreferenceUtils.getBoolean(mSharedPreferences, CONSOLE_APP.KEY_KEEP_SCREEN_ON, CONSOLE_APP.DEFAULT_VALUE_KEEP_SCREEN_ON)
    }

    fun setKeepScreenOn(value: Boolean) {
        SharedPreferenceUtils.setBoolean(mSharedPreferences, CONSOLE_APP.KEY_KEEP_SCREEN_ON, value, false)
    }

    fun setFontVariables(context: Context) {
        val sizes = getDefaultFontSizes(context)

        DEFAULT_FONTSIZE = sizes[0]
        MIN_FONTSIZE = sizes[1]
        MAX_FONTSIZE = sizes[2]
    }

    fun getFontSize(): Int {
        val fontSize = SharedPreferenceUtils.getIntStoredAsString(mSharedPreferences, CONSOLE_APP.KEY_FONTSIZE, DEFAULT_FONTSIZE)
        return DataUtils.clamp(fontSize, MIN_FONTSIZE, MAX_FONTSIZE)
    }

    fun setFontSize(value: Int) {
        SharedPreferenceUtils.setIntStoredAsString(mSharedPreferences, CONSOLE_APP.KEY_FONTSIZE, value, false)
    }

    fun changeFontSize(increase: Boolean) {
        var fontSize = getFontSize()

        fontSize += (if (increase) 1 else -1) * 2
        fontSize = Math.max(MIN_FONTSIZE, Math.min(fontSize, MAX_FONTSIZE))

        setFontSize(fontSize)
    }

    fun getTerminalFontFamily(): String {
        return SharedPreferenceUtils.getString(
            mSharedPreferences,
            CONSOLE_APP.KEY_TERMINAL_FONT_FAMILY,
            CONSOLE_APP.DEFAULT_VALUE_TERMINAL_FONT_FAMILY,
            true
        ) ?: CONSOLE_APP.DEFAULT_VALUE_TERMINAL_FONT_FAMILY
    }

    fun setTerminalFontFamily(value: String) {
        SharedPreferenceUtils.setString(mSharedPreferences, CONSOLE_APP.KEY_TERMINAL_FONT_FAMILY, value, false)
    }

    fun getTerminalCursorStyle(): String {
        return SharedPreferenceUtils.getString(
            mSharedPreferences,
            CONSOLE_APP.KEY_TERMINAL_CURSOR_STYLE,
            CONSOLE_APP.DEFAULT_VALUE_TERMINAL_CURSOR_STYLE,
            true
        ) ?: CONSOLE_APP.DEFAULT_VALUE_TERMINAL_CURSOR_STYLE
    }

    fun setTerminalCursorStyle(value: String) {
        SharedPreferenceUtils.setString(mSharedPreferences, CONSOLE_APP.KEY_TERMINAL_CURSOR_STYLE, value, false)
    }

    fun getTerminalScrollbackRows(): Int {
        val value = SharedPreferenceUtils.getIntStoredAsString(
            mSharedPreferences,
            CONSOLE_APP.KEY_TERMINAL_SCROLLBACK_ROWS,
            CONSOLE_APP.DEFAULT_VALUE_TERMINAL_SCROLLBACK_ROWS
        )
        return DataUtils.clamp(value, 100, 50000)
    }

    fun setTerminalScrollbackRows(value: Int) {
        SharedPreferenceUtils.setIntStoredAsString(
            mSharedPreferences,
            CONSOLE_APP.KEY_TERMINAL_SCROLLBACK_ROWS,
            DataUtils.clamp(value, 100, 50000),
            false
        )
    }

    fun areTerminalClipboardKeybindingsEnabled(): Boolean {
        return SharedPreferenceUtils.getBoolean(
            mSharedPreferences,
            CONSOLE_APP.KEY_TERMINAL_CLIPBOARD_KEYBINDINGS,
            CONSOLE_APP.DEFAULT_VALUE_TERMINAL_CLIPBOARD_KEYBINDINGS
        )
    }

    fun setTerminalClipboardKeybindingsEnabled(value: Boolean) {
        SharedPreferenceUtils.setBoolean(
            mSharedPreferences,
            CONSOLE_APP.KEY_TERMINAL_CLIPBOARD_KEYBINDINGS,
            value,
            false
        )
    }

    fun getSeccompMode(): String {
        return SharedPreferenceUtils.getString(
            mSharedPreferences,
            CONSOLE_APP.KEY_SECCOMP_MODE,
            CONSOLE_APP.DEFAULT_VALUE_SECCOMP_MODE,
            true
        ) ?: CONSOLE_APP.DEFAULT_VALUE_SECCOMP_MODE
    }

    fun setSeccompMode(value: String) {
        SharedPreferenceUtils.setString(
            mSharedPreferences,
            CONSOLE_APP.KEY_SECCOMP_MODE,
            value,
            false
        )
    }

    fun getCurrentSession(): String? {
        return SharedPreferenceUtils.getString(mSharedPreferences, CONSOLE_APP.KEY_CURRENT_SESSION, null, true)
    }

    fun setCurrentSession(value: String?) {
        SharedPreferenceUtils.setString(mSharedPreferences, CONSOLE_APP.KEY_CURRENT_SESSION, value, false)
    }

    fun getLogLevel(): Int {
        return SharedPreferenceUtils.getInt(mSharedPreferences, CONSOLE_APP.KEY_LOG_LEVEL, Logger.DEFAULT_LOG_LEVEL)
    }

    fun setLogLevel(context: Context?, logLevel: Int) {
        val adjustedLogLevel = Logger.setLogLevel(context, logLevel)
        SharedPreferenceUtils.setInt(mSharedPreferences, CONSOLE_APP.KEY_LOG_LEVEL, adjustedLogLevel, false)
    }

    fun getLastNotificationId(): Int {
        return SharedPreferenceUtils.getInt(mSharedPreferences, CONSOLE_APP.KEY_LAST_NOTIFICATION_ID, CONSOLE_APP.DEFAULT_VALUE_KEY_LAST_NOTIFICATION_ID)
    }

    fun setLastNotificationId(notificationId: Int) {
        SharedPreferenceUtils.setInt(mSharedPreferences, CONSOLE_APP.KEY_LAST_NOTIFICATION_ID, notificationId, false)
    }

    @Synchronized
    fun getAndIncrementAppShellNumberSinceBoot(): Int {
        // Keep value at MAX_VALUE on integer overflow and not 0, since not first shell
        return SharedPreferenceUtils.getAndIncrementInt(
            mSharedPreferences, CONSOLE_APP.KEY_APP_SHELL_NUMBER_SINCE_BOOT,
            CONSOLE_APP.DEFAULT_VALUE_APP_SHELL_NUMBER_SINCE_BOOT, true, Int.MAX_VALUE
        )
    }

    @Synchronized
    fun resetAppShellNumberSinceBoot() {
        SharedPreferenceUtils.setInt(
            mSharedPreferences, CONSOLE_APP.KEY_APP_SHELL_NUMBER_SINCE_BOOT,
            CONSOLE_APP.DEFAULT_VALUE_APP_SHELL_NUMBER_SINCE_BOOT, true
        )
    }

    @Synchronized
    fun getAndIncrementTerminalSessionNumberSinceBoot(): Int {
        // Keep value at MAX_VALUE on integer overflow and not 0, since not first shell
        return SharedPreferenceUtils.getAndIncrementInt(
            mSharedPreferences, CONSOLE_APP.KEY_TERMINAL_SESSION_NUMBER_SINCE_BOOT,
            CONSOLE_APP.DEFAULT_VALUE_TERMINAL_SESSION_NUMBER_SINCE_BOOT, true, Int.MAX_VALUE
        )
    }

    @Synchronized
    fun resetTerminalSessionNumberSinceBoot() {
        SharedPreferenceUtils.setInt(
            mSharedPreferences, CONSOLE_APP.KEY_TERMINAL_SESSION_NUMBER_SINCE_BOOT,
            CONSOLE_APP.DEFAULT_VALUE_TERMINAL_SESSION_NUMBER_SINCE_BOOT, true
        )
    }

    fun isTerminalViewKeyLoggingEnabled(): Boolean {
        return SharedPreferenceUtils.getBoolean(mSharedPreferences, CONSOLE_APP.KEY_TERMINAL_VIEW_KEY_LOGGING_ENABLED, CONSOLE_APP.DEFAULT_VALUE_TERMINAL_VIEW_KEY_LOGGING_ENABLED)
    }

    fun setTerminalViewKeyLoggingEnabled(value: Boolean) {
        SharedPreferenceUtils.setBoolean(mSharedPreferences, CONSOLE_APP.KEY_TERMINAL_VIEW_KEY_LOGGING_ENABLED, value, false)
    }

    fun arePluginErrorNotificationsEnabled(readFromFile: Boolean): Boolean {
        return if (readFromFile)
            SharedPreferenceUtils.getBoolean(mMultiProcessSharedPreferences, CONSOLE_APP.KEY_PLUGIN_ERROR_NOTIFICATIONS_ENABLED, CONSOLE_APP.DEFAULT_VALUE_PLUGIN_ERROR_NOTIFICATIONS_ENABLED)
        else
            SharedPreferenceUtils.getBoolean(mSharedPreferences, CONSOLE_APP.KEY_PLUGIN_ERROR_NOTIFICATIONS_ENABLED, CONSOLE_APP.DEFAULT_VALUE_PLUGIN_ERROR_NOTIFICATIONS_ENABLED)
    }

    fun setPluginErrorNotificationsEnabled(value: Boolean) {
        SharedPreferenceUtils.setBoolean(mSharedPreferences, CONSOLE_APP.KEY_PLUGIN_ERROR_NOTIFICATIONS_ENABLED, value, false)
    }

    fun areCrashReportNotificationsEnabled(readFromFile: Boolean): Boolean {
        return if (readFromFile)
            SharedPreferenceUtils.getBoolean(mMultiProcessSharedPreferences, CONSOLE_APP.KEY_CRASH_REPORT_NOTIFICATIONS_ENABLED, CONSOLE_APP.DEFAULT_VALUE_CRASH_REPORT_NOTIFICATIONS_ENABLED)
        else
            SharedPreferenceUtils.getBoolean(mSharedPreferences, CONSOLE_APP.KEY_CRASH_REPORT_NOTIFICATIONS_ENABLED, CONSOLE_APP.DEFAULT_VALUE_CRASH_REPORT_NOTIFICATIONS_ENABLED)
    }

    fun setCrashReportNotificationsEnabled(value: Boolean) {
        SharedPreferenceUtils.setBoolean(mSharedPreferences, CONSOLE_APP.KEY_CRASH_REPORT_NOTIFICATIONS_ENABLED, value, false)
    }

    companion object {
        private const val LOG_TAG = "ConsoleAppSharedPreferences"

        /**
         * Get [ConsoleAppSharedPreferences].
         *
         * @param context The [Context] to use to get the [Context] of the
         *                [ConsoleConstants.CONSOLE_PACKAGE_NAME].
         * @return Returns the [ConsoleAppSharedPreferences]. This will `null` if an exception is raised.
         */
        @JvmStatic
        fun build(context: Context): ConsoleAppSharedPreferences? {
            val consolePackageContext = PackageUtils.getContextForPackage(context, ConsoleConstants.CONSOLE_PACKAGE_NAME)
                ?: return null
            return ConsoleAppSharedPreferences(consolePackageContext)
        }

        /**
         * Get [ConsoleAppSharedPreferences].
         *
         * @param context The [Context] to use to get the [Context] of the
         *                [ConsoleConstants.CONSOLE_PACKAGE_NAME].
         * @param exitAppOnError If `true` and failed to get package context, then a dialog will
         *                       be shown which when dismissed will exit the app.
         * @return Returns the [ConsoleAppSharedPreferences]. This will `null` if an exception is raised.
         */
        @JvmStatic
        fun build(context: Context, exitAppOnError: Boolean): ConsoleAppSharedPreferences? {
            val consolePackageContext = ConsoleUtils.getContextForPackageOrExitApp(context, ConsoleConstants.CONSOLE_PACKAGE_NAME, exitAppOnError)
                ?: return null
            return ConsoleAppSharedPreferences(consolePackageContext)
        }

        @JvmStatic
        fun getDefaultFontSizes(context: Context): IntArray {
            val dipInPixels = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 1f, context.resources.displayMetrics)

            val sizes = IntArray(3)

            // This is a bit arbitrary and sub-optimal. We want to give a sensible default for minimum font size
            // to prevent invisible text due to zoom be mistake:
            sizes[1] = (4f * dipInPixels).toInt() // min

            // http://www.google.com/design/spec/style/typography.html#typography-line-height
            var defaultFontSize = Math.round(12 * dipInPixels)
            // Make it divisible by 2 since that is the minimal adjustment step:
            if (defaultFontSize % 2 == 1) defaultFontSize--

            sizes[0] = defaultFontSize // default

            sizes[2] = 256 // max

            return sizes
        }
    }
}
