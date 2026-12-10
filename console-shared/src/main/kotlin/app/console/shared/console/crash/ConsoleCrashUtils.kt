package app.console.shared.console.crash

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Environment

import app.console.shared.activities.ReportActivity
import app.console.shared.android.AndroidUtils
import app.console.shared.crash.CrashHandler
import app.console.shared.data.DataUtils
import app.console.shared.errors.Error
import app.console.shared.file.FileUtils
import app.console.shared.logger.Logger
import app.console.shared.markdown.MarkdownUtils
import app.console.shared.models.ReportInfo
import app.console.shared.notification.NotificationUtils
import app.console.shared.console.ConsoleConstants
import app.console.shared.console.ConsoleConstants.CONSOLE_APP
import app.console.shared.console.ConsoleUtils
import app.console.shared.console.models.UserAction
import app.console.shared.console.notification.ConsoleNotificationUtils
import app.console.shared.console.settings.preferences.ConsoleAppSharedPreferences
import app.console.shared.console.settings.preferences.ConsolePreferenceConstants

import java.nio.charset.Charset

class ConsoleCrashUtils private constructor(private val mType: TYPE) : CrashHandler.CrashHandlerClient {

    enum class TYPE {
        UNCAUGHT_EXCEPTION,
        CAUGHT_EXCEPTION
    }

    override fun onPreLogCrash(context: Context, thread: Thread, throwable: Throwable): Boolean = false

    override fun onPostLogCrash(context: Context, thread: Thread, throwable: Throwable) {
        val currentPackageName = context.packageName

        // Do not notify if is a non-console app
        val consoleContext = ConsoleUtils.getConsolePackageContext(context)
        if (consoleContext == null) {
            Logger.logWarn(LOG_TAG, "Ignoring call to onPostLogCrash() since failed to get \"${ConsoleConstants.CONSOLE_PACKAGE_NAME}\" package context from \"$currentPackageName\" context")
            return
        }

        // If an uncaught exception, then do not notify since the console app itself would be crashing
        if (TYPE.UNCAUGHT_EXCEPTION == mType && ConsoleConstants.CONSOLE_PACKAGE_NAME == currentPackageName)
            return

        val message = "${CONSOLE_APP.CONSOLE_ACTIVITY_NAME} that \"$currentPackageName\" app crashed"

        try {
            Logger.logInfo(LOG_TAG, "Sending broadcast to notify $message")
            val intent = Intent(CONSOLE_APP.CONSOLE_ACTIVITY.ACTION_NOTIFY_APP_CRASH)
            intent.setPackage(ConsoleConstants.CONSOLE_PACKAGE_NAME)
            consoleContext.sendBroadcast(intent)
        } catch (e: Exception) {
            Logger.logStackTraceWithMessage(LOG_TAG, "Failed to notify $message", e)
        }
    }

    override fun getCrashLogFilePath(context: Context): String = ConsoleConstants.CONSOLE_CRASH_LOG_FILE_PATH

    override fun getAppInfoMarkdownString(context: Context): String? =
        ConsoleUtils.getAppInfoMarkdownString(context, true)

    companion object {
        private const val LOG_TAG = "ConsoleCrashUtils"

        /**
         * Set default uncaught crash handler of the app to [CrashHandler] for Console app
         * and its plugins to log crashes at [ConsoleConstants.CONSOLE_CRASH_LOG_FILE_PATH].
         */
        @JvmStatic
        fun setDefaultCrashHandler(context: Context) {
            CrashHandler.setDefaultCrashHandler(context, ConsoleCrashUtils(TYPE.UNCAUGHT_EXCEPTION))
        }

        /**
         * Set uncaught crash handler of current non-main thread to [CrashHandler] for Console app
         * and its plugins to log crashes at [ConsoleConstants.CONSOLE_CRASH_LOG_FILE_PATH].
         */
        @JvmStatic
        fun setCrashHandler(context: Context) {
            CrashHandler.setCrashHandler(context, ConsoleCrashUtils(TYPE.CAUGHT_EXCEPTION))
        }

        /**
         * Get [CrashHandler] for Console app and its plugins that can be set as the uncaught
         * crash handler of a non-main thread to log crashes at [ConsoleConstants.CONSOLE_CRASH_LOG_FILE_PATH].
         */
        @JvmStatic
        fun getCrashHandler(context: Context): CrashHandler =
            CrashHandler.getCrashHandler(context, ConsoleCrashUtils(TYPE.CAUGHT_EXCEPTION))

        /**
         * Log a crash to [ConsoleConstants.CONSOLE_CRASH_LOG_FILE_PATH] and notify console app
         * by sending it the [CONSOLE_APP.CONSOLE_ACTIVITY.ACTION_NOTIFY_APP_CRASH] broadcast.
         */
        @JvmStatic
        fun logCrash(context: Context, throwable: Throwable?) {
            if (throwable == null) return
            CrashHandler.logCrash(context, ConsoleCrashUtils(TYPE.CAUGHT_EXCEPTION), Thread.currentThread(), throwable)
        }

        /**
         * Notify the user of an app crash by reading the crash info from the crash log file
         * at [ConsoleConstants.CONSOLE_CRASH_LOG_FILE_PATH].
         */
        @JvmStatic
        fun notifyAppCrashFromCrashLogFile(currentPackageContext: Context?, logTagParam: String?) {
            if (currentPackageContext == null) return
            val currentPackageName = currentPackageContext.packageName

            val context = ConsoleUtils.getConsolePackageContext(currentPackageContext)
            if (context == null) {
                Logger.logWarn(LOG_TAG, "Ignoring call to notifyAppCrash() since failed to get \"${ConsoleConstants.CONSOLE_PACKAGE_NAME}\" package context from \"$currentPackageName\" context")
                return
            }

            val preferences = ConsoleAppSharedPreferences.build(context) ?: return

            // If user has disabled notifications for crashes
            if (!preferences.areCrashReportNotificationsEnabled(false)) return

            Thread {
                notifyAppCrashFromCrashLogFileInner(context, logTagParam)
            }.start()
        }

        @Synchronized
        private fun notifyAppCrashFromCrashLogFileInner(context: Context, logTagParam: String?) {
            val logTag = DataUtils.getDefaultIfNull(logTagParam, LOG_TAG)

            if (!FileUtils.regularFileExists(ConsoleConstants.CONSOLE_CRASH_LOG_FILE_PATH, false)) return

            val reportStringBuilder = StringBuilder()

            // Read report string from crash log file
            var error = FileUtils.readTextFromFile("crash log", ConsoleConstants.CONSOLE_CRASH_LOG_FILE_PATH, Charset.defaultCharset(), reportStringBuilder, false)
            if (error != null) {
                Logger.logErrorExtended(logTag ?: "", error.toString())
                return
            }

            // Move crash log file to backup location if it exists
            error = FileUtils.moveRegularFile("crash log", ConsoleConstants.CONSOLE_CRASH_LOG_FILE_PATH, ConsoleConstants.CONSOLE_CRASH_LOG_BACKUP_FILE_PATH, true)
            if (error != null) {
                Logger.logErrorExtended(logTag ?: "", error.toString())
            }

            val reportString = reportStringBuilder.toString()
            if (reportString.isEmpty()) return

            Logger.logDebug(logTag ?: "", "A crash log file found at \"${ConsoleConstants.CONSOLE_CRASH_LOG_FILE_PATH}\".")

            sendCrashReportNotification(context, logTag, null, null, reportString, false, false, null, false)
        }

        /**
         * Send a crash report notification.
         */
        @JvmStatic
        fun sendCrashReportNotification(
            currentPackageContext: Context?,
            logTag: String?,
            title: CharSequence?,
            message: String?,
            throwable: Throwable
        ) {
            sendCrashReportNotification(
                currentPackageContext, logTag,
                title, message,
                MarkdownUtils.getMarkdownCodeForString(Logger.getMessageAndStackTraceString(message, throwable), true),
                false, false, true
            )
        }

        /**
         * Send a crash report notification.
         */
        @JvmStatic
        fun sendCrashReportNotification(
            currentPackageContext: Context?,
            logTag: String?,
            title: CharSequence?,
            notificationTextString: String?,
            message: String?
        ) {
            sendCrashReportNotification(
                currentPackageContext, logTag,
                title, notificationTextString, message,
                false, false, true
            )
        }

        /**
         * Send a crash report notification.
         */
        @JvmStatic
        fun sendCrashReportNotification(
            currentPackageContext: Context?,
            logTag: String?,
            title: CharSequence?,
            notificationTextString: String?,
            message: String?,
            forceNotification: Boolean,
            showToast: Boolean,
            addDeviceInfo: Boolean
        ) {
            sendCrashReportNotification(
                currentPackageContext, logTag,
                title, notificationTextString, "## $title\n\n$message\n\n",
                forceNotification, showToast, ConsoleUtils.AppInfoMode.CONSOLE_AND_PLUGIN_PACKAGE, addDeviceInfo
            )
        }

        /**
         * Send a crash report notification.
         */
        @JvmStatic
        fun sendCrashReportNotification(
            currentPackageContext: Context?,
            logTag: String?,
            title: CharSequence?,
            notificationTextString: String?,
            message: String?,
            forceNotification: Boolean,
            showToast: Boolean,
            appInfoMode: ConsoleUtils.AppInfoMode?,
            addDeviceInfo: Boolean
        ) {
            if (currentPackageContext == null) return
            val currentPackageName = currentPackageContext.packageName

            val consolePackageContext = ConsoleUtils.getConsolePackageContext(currentPackageContext)
            if (consolePackageContext == null) {
                Logger.logWarn(LOG_TAG, "Ignoring call to sendCrashReportNotification() since failed to get \"${ConsoleConstants.CONSOLE_PACKAGE_NAME}\" package context from \"$currentPackageName\" context")
                return
            }

            val preferences = ConsoleAppSharedPreferences.build(consolePackageContext) ?: return

            // If user has disabled notifications for crashes
            if (!preferences.areCrashReportNotificationsEnabled(true) && !forceNotification) return

            val effectiveLogTag = DataUtils.getDefaultIfNull(logTag, LOG_TAG)

            if (showToast)
                Logger.showToast(currentPackageContext, notificationTextString, true)

            // Send notification
            var effectiveTitle = title
            if (effectiveTitle == null || effectiveTitle.toString().isEmpty())
                effectiveTitle = "${ConsoleConstants.CONSOLE_APP_NAME} Crash Report"

            Logger.logDebug(effectiveLogTag ?: "", "Sending \"$effectiveTitle\" notification.")

            val reportString = StringBuilder(message ?: "")

            if (appInfoMode != null)
                reportString.append("\n\n").append(ConsoleUtils.getAppInfoMarkdownString(currentPackageContext, appInfoMode, currentPackageName) ?: "")

            if (addDeviceInfo)
                reportString.append("\n\n").append(AndroidUtils.getDeviceInfoMarkdownString(currentPackageContext, true))

            val userActionName = UserAction.CRASH_REPORT.getName()

            val reportInfo = ReportInfo(userActionName, effectiveLogTag, effectiveTitle.toString()).apply {
                setReportString(reportString.toString())
                setReportStringSuffix("\n\n" + ConsoleUtils.getReportIssueMarkdownString(currentPackageContext))
                setAddReportInfoHeaderToMarkdown(true)
                setReportSaveFileLabelAndPath(
                    userActionName,
                    Environment.getExternalStorageDirectory().toString() + "/" +
                        FileUtils.sanitizeFileName("${ConsoleConstants.CONSOLE_APP_NAME}-$userActionName.log", true, true)
                )
            }

            val result = ReportActivity.newInstance(consolePackageContext, reportInfo)
            if (result.contentIntent == null) return

            val nextNotificationId = ConsoleNotificationUtils.getNextNotificationId(consolePackageContext)

            val contentIntent = PendingIntent.getActivity(
                consolePackageContext, nextNotificationId, result.contentIntent, PendingIntent.FLAG_UPDATE_CURRENT
            )

            val deleteIntent = result.deleteIntent?.let {
                PendingIntent.getBroadcast(consolePackageContext, nextNotificationId, it, PendingIntent.FLAG_UPDATE_CURRENT)
            }

            setupCrashReportsNotificationChannel(consolePackageContext)

            val notificationTextCharSequence = MarkdownUtils.getSpannedMarkdownText(consolePackageContext, notificationTextString)

            val builder = getCrashReportsNotificationBuilder(
                currentPackageContext, consolePackageContext,
                effectiveTitle, notificationTextCharSequence, notificationTextCharSequence,
                contentIntent, deleteIntent, NotificationUtils.NOTIFICATION_MODE_VIBRATE
            ) ?: return

            NotificationUtils.getNotificationManager(consolePackageContext)?.notify(nextNotificationId, builder.build())
        }

        /**
         * Get [Notification.Builder] for crash reports notification channel.
         */
        @JvmStatic
        fun getCrashReportsNotificationBuilder(
            currentPackageContext: Context,
            consolePackageContext: Context,
            title: CharSequence,
            notificationText: CharSequence?,
            notificationBigText: CharSequence?,
            contentIntent: PendingIntent?,
            deleteIntent: PendingIntent?,
            notificationMode: Int
        ): Notification.Builder? {
            return ConsoleNotificationUtils.getConsoleOrPluginAppNotificationBuilder(
                currentPackageContext, consolePackageContext,
                ConsoleConstants.CONSOLE_CRASH_REPORTS_NOTIFICATION_CHANNEL_ID, Notification.PRIORITY_HIGH,
                title, notificationText, notificationBigText, contentIntent, deleteIntent, notificationMode
            )
        }

        /**
         * Setup the notification channel for crash reports.
         */
        @JvmStatic
        fun setupCrashReportsNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            NotificationUtils.setupNotificationChannel(
                context, ConsoleConstants.CONSOLE_CRASH_REPORTS_NOTIFICATION_CHANNEL_ID,
                ConsoleConstants.CONSOLE_CRASH_REPORTS_NOTIFICATION_CHANNEL_NAME, NotificationManager.IMPORTANCE_HIGH
            )
        }
    }
}
