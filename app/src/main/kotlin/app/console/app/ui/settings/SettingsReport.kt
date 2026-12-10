package app.console.app.ui.settings

import android.content.Context
import android.os.Environment
import android.widget.Toast
import app.console.R
import app.console.app.models.UserAction
import app.console.shared.activities.ReportActivity
import app.console.shared.android.AndroidUtils
import app.console.shared.file.FileUtils
import app.console.shared.models.ReportInfo
import app.console.shared.console.ConsoleBootstrap
import app.console.shared.console.ConsoleConstants
import app.console.shared.console.ConsoleUtils

fun reportIssueFromSettings(context: Context) {
    Toast.makeText(context, R.string.msg_generating_report, Toast.LENGTH_LONG).show()

    Thread {
        val reportString = StringBuilder()
        val title = "${ConsoleConstants.CONSOLE_APP_NAME} Report Issue"

        reportString.append(
            ConsoleUtils.getAppInfoMarkdownString(
                context,
                ConsoleUtils.AppInfoMode.CONSOLE_AND_PLUGIN_PACKAGES
            ) ?: ""
        )
        reportString.append("\n\n").append(AndroidUtils.getDeviceInfoMarkdownString(context, true))

        if (ConsoleBootstrap.isAppPackageManagerAPT()) {
            ConsoleUtils.geAPTInfoMarkdownString(context)?.let {
                reportString.append("\n\n").append(it)
            }
        }

        ConsoleUtils.getConsoleDebugMarkdownString(context)?.let {
            reportString.append("\n\n").append(it)
        }

        val userActionName = UserAction.REPORT_ISSUE_FROM_SETTINGS.name
        val reportInfo = ReportInfo(
            userActionName,
            ConsoleConstants.CONSOLE_APP.CONSOLE_SETTINGS_ACTIVITY_NAME,
            title
        )
        reportInfo.setReportString(reportString.toString())
        reportInfo.setReportStringSuffix("\n\n" + ConsoleUtils.getReportIssueMarkdownString(context))
        reportInfo.setReportSaveFileLabelAndPath(
            userActionName,
            Environment.getExternalStorageDirectory().toString() + "/" +
                FileUtils.sanitizeFileName(
                    "${ConsoleConstants.CONSOLE_APP_NAME}-$userActionName.log",
                    true,
                    true
                )
        )

        ReportActivity.startReportActivity(context, reportInfo)
    }.start()
}
