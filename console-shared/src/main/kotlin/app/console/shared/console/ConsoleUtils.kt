package app.console.shared.console

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import app.console.shared.R
import app.console.shared.android.AndroidUtils
import app.console.shared.android.PackageUtils
import app.console.shared.data.DataUtils
import app.console.shared.errors.Error
import app.console.shared.logger.Logger
import app.console.shared.markdown.MarkdownUtils
import app.console.shared.reflection.ReflectionUtils
import app.console.shared.shell.command.ExecutionCommand
import app.console.shared.shell.command.runner.app.AppShell
import app.console.shared.console.ConsoleConstants.CONSOLE_APP
import app.console.shared.console.file.ConsoleFileUtils
import app.console.shared.console.shell.command.environment.ConsoleShellEnvironment
import org.apache.commons.io.IOUtils
import java.io.IOException
import java.nio.charset.Charset
import java.util.regex.Pattern

object ConsoleUtils {

    /** The modes used by [getAppInfoMarkdownString]. */
    enum class AppInfoMode {
        /** Get info for Console app only. */
        CONSOLE_PACKAGE,
        /** Get info for Console app and plugin app if context is of plugin app. */
        CONSOLE_AND_PLUGIN_PACKAGE,
        /** Get info for Console app and its plugins listed in [ConsoleConstants.CONSOLE_PLUGIN_APP_PACKAGE_NAMES_LIST]. */
        CONSOLE_AND_PLUGIN_PACKAGES,
        /* Get info for all the Console app plugins listed in [ConsoleConstants.CONSOLE_PLUGIN_APP_PACKAGE_NAMES_LIST]. */
        CONSOLE_PLUGIN_PACKAGES,
        /* Get info for Console app and the calling package that called a Console API. */
        CONSOLE_AND_CALLING_PACKAGE
    }

    private const val LOG_TAG = "ConsoleUtils"

    /**
     * Get the [Context] for [ConsoleConstants.CONSOLE_PACKAGE_NAME] package with the
     * [Context.CONTEXT_RESTRICTED] flag.
     *
     * @param context The [Context] to use to get the [Context] of the package.
     * @return Returns the [Context]. This will `null` if an exception is raised.
     */
    @JvmStatic
    fun getConsolePackageContext(context: Context): Context? {
        return PackageUtils.getContextForPackage(context, ConsoleConstants.CONSOLE_PACKAGE_NAME)
    }

    /**
     * Get the [Context] for [ConsoleConstants.CONSOLE_PACKAGE_NAME] package with the
     * [Context.CONTEXT_INCLUDE_CODE] flag.
     *
     * @param context The [Context] to use to get the [Context] of the package.
     * @return Returns the [Context]. This will `null` if an exception is raised.
     */
    @JvmStatic
    fun getConsolePackageContextWithCode(context: Context): Context? {
        return PackageUtils.getContextForPackage(context, ConsoleConstants.CONSOLE_PACKAGE_NAME, Context.CONTEXT_INCLUDE_CODE)
    }


    /**
     * Get the [Context] for [ConsoleConstants.CONSOLE_BOOT_PACKAGE_NAME] package.
     *
     * @param context The [Context] to use to get the [Context] of the package.
     * @return Returns the [Context]. This will `null` if an exception is raised.
     */
    @JvmStatic
    fun getConsoleBootPackageContext(context: Context): Context? {
        return PackageUtils.getContextForPackage(context, ConsoleConstants.CONSOLE_BOOT_PACKAGE_NAME)
    }

    /**
     * Get the [Context] for [ConsoleConstants.CONSOLE_FLOAT_PACKAGE_NAME] package.
     *
     * @param context The [Context] to use to get the [Context] of the package.
     * @return Returns the [Context]. This will `null` if an exception is raised.
     */
    @JvmStatic
    fun getConsoleFloatPackageContext(context: Context): Context? {
        return PackageUtils.getContextForPackage(context, ConsoleConstants.CONSOLE_FLOAT_PACKAGE_NAME)
    }

    /**
     * Get the [Context] for [ConsoleConstants.CONSOLE_STYLING_PACKAGE_NAME] package.
     *
     * @param context The [Context] to use to get the [Context] of the package.
     * @return Returns the [Context]. This will `null` if an exception is raised.
     */
    @JvmStatic
    fun getConsoleStylingPackageContext(context: Context): Context? {
        return PackageUtils.getContextForPackage(context, ConsoleConstants.CONSOLE_STYLING_PACKAGE_NAME)
    }

    /**
     * Get the [Context] for [ConsoleConstants.CONSOLE_TASKER_PACKAGE_NAME] package.
     *
     * @param context The [Context] to use to get the [Context] of the package.
     * @return Returns the [Context]. This will `null` if an exception is raised.
     */
    @JvmStatic
    fun getConsoleTaskerPackageContext(context: Context): Context? {
        return PackageUtils.getContextForPackage(context, ConsoleConstants.CONSOLE_TASKER_PACKAGE_NAME)
    }

    /**
     * Get the [Context] for [ConsoleConstants.CONSOLE_WIDGET_PACKAGE_NAME] package.
     *
     * @param context The [Context] to use to get the [Context] of the package.
     * @return Returns the [Context]. This will `null` if an exception is raised.
     */
    @JvmStatic
    fun getConsoleWidgetPackageContext(context: Context): Context? {
        return PackageUtils.getContextForPackage(context, ConsoleConstants.CONSOLE_WIDGET_PACKAGE_NAME)
    }

    /** Wrapper for [PackageUtils.getContextForPackageOrExitApp]. */
    @JvmStatic
    fun getContextForPackageOrExitApp(context: Context, packageName: String?, exitAppOnError: Boolean): Context? {
        return PackageUtils.getContextForPackageOrExitApp(context, packageName, exitAppOnError, ConsoleConstants.CONSOLE_GITHUB_REPO_URL)
    }

    /**
     * Check if Console app is installed and enabled. This can be used by external apps that don't
     * share `sharedUserId` with the Console app.
     *
     * If your third-party app is targeting sdk `30` (android `11`), then it needs to add `app.console`
     * package to the `queries` element or request `QUERY_ALL_PACKAGES` permission in its
     * `AndroidManifest.xml`. Otherwise it will get `PackageSetting{...... app.console/......} BLOCKED`
     * errors in `logcat` and `RUN_COMMAND` won't work.
     *
     * @param context The context for operations.
     * @return Returns `errmsg` if [ConsoleConstants.CONSOLE_PACKAGE_NAME] is not installed
     * or disabled, otherwise `null`.
     */
    @JvmStatic
    fun isConsoleAppInstalled(context: Context): String? {
        return PackageUtils.isAppInstalled(context, ConsoleConstants.CONSOLE_APP_NAME, ConsoleConstants.CONSOLE_PACKAGE_NAME)
    }


    /**
     * Check if Console app is installed and accessible. This can only be used by apps that share
     * `sharedUserId` with the Console app.
     *
     * @param currentPackageContext The context of current package.
     * @return Returns `errmsg` if failed to get console package [Context] or
     * [ConsoleConstants.CONSOLE_PREFIX_DIR_PATH] is accessible, otherwise `null`.
     */
    @JvmStatic
    fun isConsoleAppAccessible(currentPackageContext: Context): String? {
        var errmsg = isConsoleAppInstalled(currentPackageContext)
        if (errmsg == null) {
            val consolePackageContext = getConsolePackageContext(currentPackageContext)
            // If failed to get Console app package context
            if (consolePackageContext == null)
                errmsg = currentPackageContext.getString(R.string.error_console_app_package_context_not_accessible)

            if (errmsg == null) {
                // If ConsoleConstants.CONSOLE_PREFIX_DIR_PATH is not a directory or does not have required permissions
                val error = ConsoleFileUtils.isConsolePrefixDirectoryAccessible(false, false)
                if (error != null)
                    errmsg = currentPackageContext.getString(
                        R.string.error_console_prefix_dir_path_not_accessible,
                        PackageUtils.getAppNameForPackage(currentPackageContext)
                    )
            }
        }

        return if (errmsg != null)
            "$errmsg " + currentPackageContext.getString(
                R.string.msg_console_app_required_by_app,
                PackageUtils.getAppNameForPackage(currentPackageContext)
            )
        else
            null
    }

    /**
     * Get a field value from the [CONSOLE_APP.BUILD_CONFIG_CLASS_NAME] class of the Console app
     * APK installed on the device.
     * This can only be used by apps that share `sharedUserId` with the Console app.
     *
     * @param currentPackageContext The context of current package.
     * @param fieldName The name of the field to get.
     * @return Returns the field value, otherwise `null` if an exception was raised or failed
     * to get console app package context.
     */
    @JvmStatic
    fun getConsoleAppAPKBuildConfigClassField(currentPackageContext: Context, fieldName: String): Any? {
        return getConsoleAppAPKClassField(currentPackageContext, CONSOLE_APP.BUILD_CONFIG_CLASS_NAME, fieldName)
    }

    /**
     * Get a field value from a class of the Console app APK installed on the device.
     * This can only be used by apps that share `sharedUserId` with the Console app.
     *
     * @param currentPackageContext The context of current package.
     * @param clazzName The name of the class from which to get the field.
     * @param fieldName The name of the field to get.
     * @return Returns the field value, otherwise `null` if an exception was raised or failed
     * to get console app package context.
     */
    @JvmStatic
    fun getConsoleAppAPKClassField(currentPackageContext: Context, clazzName: String, fieldName: String): Any? {
        return try {
            val consolePackageContext = getConsolePackageContextWithCode(currentPackageContext) ?: return null
            val clazz = consolePackageContext.classLoader?.loadClass(clazzName) ?: return null
            ReflectionUtils.invokeField(clazz, fieldName, null).value
        } catch (e: Exception) {
            Logger.logStackTraceWithMessage(LOG_TAG, "Failed to get \"$fieldName\" value from \"$clazzName\" class", e)
            null
        }
    }

    /** Returns `true` if [Uri] has `package:` scheme for [ConsoleConstants.CONSOLE_PACKAGE_NAME] or its sub plugin package. */
    @JvmStatic
    fun isUriDataForConsoleOrPluginPackage(data: Uri): Boolean {
        return data.toString() == "package:${ConsoleConstants.CONSOLE_PACKAGE_NAME}" ||
            data.toString().startsWith("package:${ConsoleConstants.CONSOLE_PACKAGE_NAME}.")
    }

    /** Returns `true` if [Uri] has `package:` scheme for [ConsoleConstants.CONSOLE_PACKAGE_NAME] sub plugin package. */
    @JvmStatic
    fun isUriDataForConsolePluginPackage(data: Uri): Boolean {
        return data.toString().startsWith("package:${ConsoleConstants.CONSOLE_PACKAGE_NAME}.")
    }

    /**
     * Send the [ConsoleConstants.BROADCAST_CONSOLE_OPENED] broadcast to notify apps that Console
     * app has been opened.
     *
     * @param context The Context to send the broadcast.
     */
    @JvmStatic
    fun sendConsoleOpenedBroadcast(context: Context) {
        val broadcast = Intent(ConsoleConstants.BROADCAST_CONSOLE_OPENED)
        val matches = context.packageManager.queryBroadcastReceivers(broadcast, 0)

        // send broadcast to registered Console receivers
        // this technique is needed to work around broadcast changes that Oreo introduced
        for (info in matches) {
            val explicitBroadcast = Intent(broadcast)
            val cname = ComponentName(
                info.activityInfo.applicationInfo.packageName,
                info.activityInfo.name
            )
            explicitBroadcast.component = cname
            context.sendBroadcast(explicitBroadcast)
        }
    }

    /**
     * Wrapper for [getAppInfoMarkdownString].
     *
     * @param currentPackageContext The context of current package.
     * @param appInfoMode The [AppInfoMode] to decide the app info required.
     * @return Returns the markdown [String].
     */
    @JvmStatic
    fun getAppInfoMarkdownString(currentPackageContext: Context, appInfoMode: AppInfoMode): String? {
        return getAppInfoMarkdownString(currentPackageContext, appInfoMode, null)
    }

    /**
     * Get a markdown [String] for the apps info of console app, its installed plugin apps or
     * external apps that called a Console API depending on [AppInfoMode] passed.
     *
     * @param currentPackageContext The context of current package.
     * @param appInfoMode The [AppInfoMode] to decide the app info required.
     * @param callingPackageName The optional package name for a plugin or external app.
     * @return Returns the markdown [String].
     */
    @JvmStatic
    fun getAppInfoMarkdownString(currentPackageContext: Context, appInfoMode: AppInfoMode?, callingPackageName: String?): String? {
        if (appInfoMode == null) return null

        val appInfo = StringBuilder()
        return when (appInfoMode) {
            AppInfoMode.CONSOLE_PACKAGE -> getAppInfoMarkdownString(currentPackageContext, false)

            AppInfoMode.CONSOLE_AND_PLUGIN_PACKAGE -> getAppInfoMarkdownString(currentPackageContext, true)

            AppInfoMode.CONSOLE_AND_PLUGIN_PACKAGES -> {
                appInfo.append(getAppInfoMarkdownString(currentPackageContext, false))
                val consolePluginAppsInfo = getConsolePluginAppsInfoMarkdownString(currentPackageContext)
                if (consolePluginAppsInfo != null)
                    appInfo.append("\n\n").append(consolePluginAppsInfo)
                appInfo.toString()
            }

            AppInfoMode.CONSOLE_PLUGIN_PACKAGES -> getConsolePluginAppsInfoMarkdownString(currentPackageContext)

            AppInfoMode.CONSOLE_AND_CALLING_PACKAGE -> {
                appInfo.append(getAppInfoMarkdownString(currentPackageContext, false))
                if (!DataUtils.isNullOrEmpty(callingPackageName)) {
                    var callingPackageAppInfo: String? = null
                    if (ConsoleConstants.CONSOLE_PLUGIN_APP_PACKAGE_NAMES_LIST.contains(callingPackageName)) {
                        val consolePluginAppContext = PackageUtils.getContextForPackage(currentPackageContext, callingPackageName!!)
                        if (consolePluginAppContext != null)
                            appInfo.append(getAppInfoMarkdownString(consolePluginAppContext, false))
                        else
                            callingPackageAppInfo = AndroidUtils.getAppInfoMarkdownString(currentPackageContext, callingPackageName) ?: ""
                    } else {
                        callingPackageAppInfo = AndroidUtils.getAppInfoMarkdownString(currentPackageContext, callingPackageName!!) ?: ""
                    }

                    if (callingPackageAppInfo != null && callingPackageAppInfo.isNotEmpty()) {
                        val applicationInfo = PackageUtils.getApplicationInfoForPackage(currentPackageContext, callingPackageName!!)
                        if (applicationInfo != null) {
                            appInfo.append("\n\n## ").append(PackageUtils.getAppNameForPackage(currentPackageContext, applicationInfo)).append(" App Info\n")
                            appInfo.append(callingPackageAppInfo)
                            appInfo.append("\n##\n")
                        }
                    }
                }
                appInfo.toString()
            }
        }
    }

    /**
     * Get a markdown [String] for the apps info of all/any console plugin apps installed.
     *
     * @param currentPackageContext The context of current package.
     * @return Returns the markdown [String].
     */
    @JvmStatic
    fun getConsolePluginAppsInfoMarkdownString(currentPackageContext: Context?): String? {
        if (currentPackageContext == null) return "null"

        val markdownString = StringBuilder()

        val consolePluginAppPackageNamesList = ConsoleConstants.CONSOLE_PLUGIN_APP_PACKAGE_NAMES_LIST

        for (i in consolePluginAppPackageNamesList.indices) {
            val consolePluginAppPackageName = consolePluginAppPackageNamesList[i]
            val consolePluginAppContext = PackageUtils.getContextForPackage(currentPackageContext, consolePluginAppPackageName)
            // If the package context for the plugin app is not null, then assume its installed and get its info
            if (consolePluginAppContext != null) {
                if (i != 0)
                    markdownString.append("\n\n")
                markdownString.append(getAppInfoMarkdownString(consolePluginAppContext, false))
            }
        }

        return if (markdownString.isEmpty()) null else markdownString.toString()
    }

    /**
     * Get a markdown [String] for the app info. If the `context` passed is different
     * from the [ConsoleConstants.CONSOLE_PACKAGE_NAME] package context, then this function
     * must have been called by a different package like a plugin, so we return info for both packages
     * if `returnConsolePackageInfoToo` is `true`.
     *
     * @param currentPackageContext The context of current package.
     * @param returnConsolePackageInfoToo If set to `true`, then will return info of the
     * [ConsoleConstants.CONSOLE_PACKAGE_NAME] package as well if its different from current package.
     * @return Returns the markdown [String].
     */
    @JvmStatic
    fun getAppInfoMarkdownString(currentPackageContext: Context?, returnConsolePackageInfoToo: Boolean): String? {
        if (currentPackageContext == null) return "null"

        val markdownString = StringBuilder()

        val consolePackageContext = getConsolePackageContext(currentPackageContext)

        var consolePackageName: String? = null
        var consoleAppName: String? = null
        if (consolePackageContext != null) {
            consolePackageName = PackageUtils.getPackageNameForPackage(consolePackageContext)
            consoleAppName = PackageUtils.getAppNameForPackage(consolePackageContext)
        }

        val currentPackageName = PackageUtils.getPackageNameForPackage(currentPackageContext)
        val currentAppName = PackageUtils.getAppNameForPackage(currentPackageContext)

        val isConsolePackage = consolePackageName != null && consolePackageName == currentPackageName

        if (returnConsolePackageInfoToo && !isConsolePackage)
            markdownString.append("## ").append(currentAppName).append(" App Info (Current)\n")
        else
            markdownString.append("## ").append(currentAppName).append(" App Info\n")
        markdownString.append(getAppInfoMarkdownStringInner(currentPackageContext))
        markdownString.append("\n##\n")

        if (returnConsolePackageInfoToo && consolePackageContext != null && !isConsolePackage) {
            markdownString.append("\n\n## ").append(consoleAppName).append(" App Info\n")
            markdownString.append(getAppInfoMarkdownStringInner(consolePackageContext))
            markdownString.append("\n##\n")
        }

        return markdownString.toString()
    }

    /**
     * Get a markdown [String] for the app info for the package associated with the `context`.
     *
     * @param context The context for operations for the package.
     * @return Returns the markdown [String].
     */
    @JvmStatic
    fun getAppInfoMarkdownStringInner(context: Context): String {
        val markdownString = StringBuilder()

        markdownString.append(AndroidUtils.getAppInfoMarkdownString(context))

        if (context.packageName == ConsoleConstants.CONSOLE_PACKAGE_NAME) {
            AndroidUtils.appendPropertyToMarkdown(markdownString, "CONSOLE_APP_PACKAGE_MANAGER", ConsoleBootstrap.CONSOLE_APP_PACKAGE_MANAGER)
            AndroidUtils.appendPropertyToMarkdown(markdownString, "CONSOLE_APP_PACKAGE_VARIANT", ConsoleBootstrap.CONSOLE_APP_PACKAGE_VARIANT)
        }

        val error = ConsoleFileUtils.isConsoleFilesDirectoryAccessible(context, true, true)
        if (error != null) {
            AndroidUtils.appendPropertyToMarkdown(markdownString, "CONSOLE_FILES_DIR", ConsoleConstants.CONSOLE_FILES_DIR_PATH)
            AndroidUtils.appendPropertyToMarkdown(markdownString, "IS_CONSOLE_FILES_DIR_ACCESSIBLE", "false - " + Error.getMinimalErrorString(error))
        }

        val signingCertificateSHA256Digest = PackageUtils.getSigningCertificateSHA256DigestForPackage(context)
        if (signingCertificateSHA256Digest != null) {
            AndroidUtils.appendPropertyToMarkdown(markdownString, "APK_RELEASE", getAPKRelease(signingCertificateSHA256Digest))
            AndroidUtils.appendPropertyToMarkdown(markdownString, "SIGNING_CERTIFICATE_SHA256_DIGEST", signingCertificateSHA256Digest)
        }

        return markdownString.toString()
    }

    /**
     * Get a markdown [String] for reporting an issue.
     *
     * @param context The context for operations.
     * @return Returns the markdown [String].
     */
    @JvmStatic
    fun getReportIssueMarkdownString(context: Context): String {
        val markdownString = StringBuilder()

        markdownString.append("## Where To Report An Issue")

        markdownString.append("\n\n").append(context.getString(R.string.msg_report_issue, ConsoleConstants.CONSOLE_WIKI_URL)).append("\n")

        markdownString.append("\n\n### Email\n")
        markdownString.append("\n").append(MarkdownUtils.getLinkMarkdownString(ConsoleConstants.CONSOLE_SUPPORT_EMAIL_URL, ConsoleConstants.CONSOLE_SUPPORT_EMAIL_MAILTO_URL)).append("  ")

        markdownString.append("\n\n### Reddit\n")
        markdownString.append("\n").append(MarkdownUtils.getLinkMarkdownString(ConsoleConstants.CONSOLE_REDDIT_SUBREDDIT, ConsoleConstants.CONSOLE_REDDIT_SUBREDDIT_URL)).append("  ")

        markdownString.append("\n\n### GitHub Issues for Console apps\n")
        markdownString.append("\n").append(MarkdownUtils.getLinkMarkdownString(ConsoleConstants.CONSOLE_APP_NAME, ConsoleConstants.CONSOLE_GITHUB_ISSUES_REPO_URL)).append("  ")
        markdownString.append("\n").append(MarkdownUtils.getLinkMarkdownString(ConsoleConstants.CONSOLE_BOOT_APP_NAME, ConsoleConstants.CONSOLE_BOOT_GITHUB_ISSUES_REPO_URL)).append("  ")
        markdownString.append("\n").append(MarkdownUtils.getLinkMarkdownString(ConsoleConstants.CONSOLE_FLOAT_APP_NAME, ConsoleConstants.CONSOLE_FLOAT_GITHUB_ISSUES_REPO_URL)).append("  ")
        markdownString.append("\n").append(MarkdownUtils.getLinkMarkdownString(ConsoleConstants.CONSOLE_STYLING_APP_NAME, ConsoleConstants.CONSOLE_STYLING_GITHUB_ISSUES_REPO_URL)).append("  ")
        markdownString.append("\n").append(MarkdownUtils.getLinkMarkdownString(ConsoleConstants.CONSOLE_TASKER_APP_NAME, ConsoleConstants.CONSOLE_TASKER_GITHUB_ISSUES_REPO_URL)).append("  ")
        markdownString.append("\n").append(MarkdownUtils.getLinkMarkdownString(ConsoleConstants.CONSOLE_WIDGET_APP_NAME, ConsoleConstants.CONSOLE_WIDGET_GITHUB_ISSUES_REPO_URL)).append("  ")

        markdownString.append("\n\n### GitHub Issues for Console packages\n")
        markdownString.append("\n").append(MarkdownUtils.getLinkMarkdownString(ConsoleConstants.CONSOLE_PACKAGES_GITHUB_REPO_NAME, ConsoleConstants.CONSOLE_PACKAGES_GITHUB_ISSUES_REPO_URL)).append("  ")

        markdownString.append("\n##\n")

        return markdownString.toString()
    }

    /**
     * Get a markdown [String] for important links.
     *
     * @param context The context for operations.
     * @return Returns the markdown [String].
     */
    @JvmStatic
    fun getImportantLinksMarkdownString(context: Context): String {
        val markdownString = StringBuilder()

        markdownString.append("## Important Links")

        markdownString.append("\n\n### GitHub\n")
        markdownString.append("\n").append(MarkdownUtils.getLinkMarkdownString(ConsoleConstants.CONSOLE_APP_NAME, ConsoleConstants.CONSOLE_GITHUB_REPO_URL)).append("  ")
        markdownString.append("\n").append(MarkdownUtils.getLinkMarkdownString(ConsoleConstants.CONSOLE_BOOT_APP_NAME, ConsoleConstants.CONSOLE_BOOT_GITHUB_REPO_URL)).append("  ")
        markdownString.append("\n").append(MarkdownUtils.getLinkMarkdownString(ConsoleConstants.CONSOLE_FLOAT_APP_NAME, ConsoleConstants.CONSOLE_FLOAT_GITHUB_REPO_URL)).append("  ")
        markdownString.append("\n").append(MarkdownUtils.getLinkMarkdownString(ConsoleConstants.CONSOLE_STYLING_APP_NAME, ConsoleConstants.CONSOLE_STYLING_GITHUB_REPO_URL)).append("  ")
        markdownString.append("\n").append(MarkdownUtils.getLinkMarkdownString(ConsoleConstants.CONSOLE_TASKER_APP_NAME, ConsoleConstants.CONSOLE_TASKER_GITHUB_REPO_URL)).append("  ")
        markdownString.append("\n").append(MarkdownUtils.getLinkMarkdownString(ConsoleConstants.CONSOLE_WIDGET_APP_NAME, ConsoleConstants.CONSOLE_WIDGET_GITHUB_REPO_URL)).append("  ")
        markdownString.append("\n").append(MarkdownUtils.getLinkMarkdownString(ConsoleConstants.CONSOLE_PACKAGES_GITHUB_REPO_NAME, ConsoleConstants.CONSOLE_PACKAGES_GITHUB_REPO_URL)).append("  ")

        markdownString.append("\n\n### Email\n")
        markdownString.append("\n").append(MarkdownUtils.getLinkMarkdownString(ConsoleConstants.CONSOLE_SUPPORT_EMAIL_URL, ConsoleConstants.CONSOLE_SUPPORT_EMAIL_MAILTO_URL)).append("  ")

        markdownString.append("\n\n### Reddit\n")
        markdownString.append("\n").append(MarkdownUtils.getLinkMarkdownString(ConsoleConstants.CONSOLE_REDDIT_SUBREDDIT, ConsoleConstants.CONSOLE_REDDIT_SUBREDDIT_URL)).append("  ")

        markdownString.append("\n\n### Wiki\n")
        markdownString.append("\n").append(MarkdownUtils.getLinkMarkdownString(ConsoleConstants.CONSOLE_WIKI, ConsoleConstants.CONSOLE_WIKI_URL)).append("  ")
        markdownString.append("\n").append(MarkdownUtils.getLinkMarkdownString(ConsoleConstants.CONSOLE_APP_NAME, ConsoleConstants.CONSOLE_GITHUB_WIKI_REPO_URL)).append("  ")
        markdownString.append("\n").append(MarkdownUtils.getLinkMarkdownString(ConsoleConstants.CONSOLE_PACKAGES_GITHUB_REPO_NAME, ConsoleConstants.CONSOLE_PACKAGES_GITHUB_WIKI_REPO_URL)).append("  ")

        markdownString.append("\n##\n")

        return markdownString.toString()
    }

    /**
     * Get a markdown [String] for APT info of the app.
     *
     * This will take a few seconds to run due to running `apt update` command.
     *
     * @param context The context for operations.
     * @return Returns the markdown [String].
     */
    @JvmStatic
    fun geAPTInfoMarkdownString(context: Context): String? {
        val inputStream = context.resources.openRawResource(R.raw.apt_info_script)
        val aptInfoScript: String
        try {
            aptInfoScript = IOUtils.toString(inputStream, Charset.defaultCharset())
        } catch (e: IOException) {
            Logger.logError(LOG_TAG, "Failed to get APT info script: ${e.message}")
            return null
        }

        IOUtils.closeQuietly(inputStream)

        if (aptInfoScript.isEmpty()) {
            Logger.logError(LOG_TAG, "The APT info script is null or empty")
            return null
        }

        val processedScript = aptInfoScript.replace(Pattern.quote("@CONSOLE_PREFIX@").toRegex(), ConsoleConstants.CONSOLE_PREFIX_DIR_PATH)

        val executionCommand = ExecutionCommand(
            -1,
            "${ConsoleConstants.CONSOLE_BIN_PREFIX_DIR_PATH}/bash",
            null,
            processedScript,
            null,
            ExecutionCommand.Runner.APP_SHELL.getName(),
            false
        )
        executionCommand.commandLabel = "APT Info Command"
        executionCommand.backgroundCustomLogLevel = Logger.LOG_LEVEL_OFF
        val appShell = AppShell.execute(context, executionCommand, null, ConsoleShellEnvironment(), null, true)
        if (appShell == null || !executionCommand.isSuccessful() || executionCommand.resultData.exitCode != 0) {
            Logger.logErrorExtended(LOG_TAG, executionCommand.toString())
            return null
        }

        if (executionCommand.resultData.stderr.toString().isNotEmpty())
            Logger.logErrorExtended(LOG_TAG, executionCommand.toString())

        val markdownString = StringBuilder()

        markdownString.append("## ").append(ConsoleConstants.CONSOLE_APP_NAME).append(" APT Info\n\n")
        markdownString.append(executionCommand.resultData.stdout.toString())
        markdownString.append("\n##\n")

        return markdownString.toString()
    }

    /**
     * Get a markdown [String] for info for console debugging.
     *
     * @param context The context for operations.
     * @return Returns the markdown [String].
     */
    @JvmStatic
    fun getConsoleDebugMarkdownString(context: Context): String? {
        val statInfo = ConsoleFileUtils.getConsoleFilesStatMarkdownString(context)
        val logcatInfo = getLogcatDumpMarkdownString(context)

        return when {
            statInfo != null && logcatInfo != null -> "$statInfo\n\n$logcatInfo"
            statInfo != null -> statInfo
            else -> logcatInfo
        }
    }

    /**
     * Get a markdown [String] for logcat command dump.
     *
     * @param context The context for operations.
     * @return Returns the markdown [String].
     */
    @JvmStatic
    fun getLogcatDumpMarkdownString(context: Context): String? {
        // Build script
        val logcatScript = "/system/bin/logcat -d -t 3000 2>&1"

        // Run script
        val executionCommand = ExecutionCommand(
            -1, "/system/bin/sh",
            null, "$logcatScript\n", "/", ExecutionCommand.Runner.APP_SHELL.getName(), true
        )
        executionCommand.commandLabel = "Logcat dump command"
        executionCommand.backgroundCustomLogLevel = Logger.LOG_LEVEL_OFF
        val appShell = AppShell.execute(context, executionCommand, null, ConsoleShellEnvironment(), null, true)
        if (appShell == null || !executionCommand.isSuccessful()) {
            Logger.logErrorExtended(LOG_TAG, executionCommand.toString())
            return null
        }

        // Build script output
        val logcatOutput = StringBuilder()
        logcatOutput.append("$ ").append(logcatScript)
        logcatOutput.append("\n").append(executionCommand.resultData.stdout.toString())

        val stderrSet = executionCommand.resultData.stderr.toString().isNotEmpty()
        if (executionCommand.resultData.exitCode != 0 || stderrSet) {
            Logger.logErrorExtended(LOG_TAG, executionCommand.toString())
            if (stderrSet)
                logcatOutput.append("\n").append(executionCommand.resultData.stderr.toString())
            logcatOutput.append("\n").append("exit code: ").append(executionCommand.resultData.exitCode.toString())
        }

        // Build markdown output
        val markdownString = StringBuilder()
        markdownString.append("## Logcat Dump\n\n")
        markdownString.append("\n\n").append(MarkdownUtils.getMarkdownCodeForString(logcatOutput.toString(), true))
        markdownString.append("\n##\n")

        return markdownString.toString()
    }

    @JvmStatic
    fun getAPKRelease(signingCertificateSHA256Digest: String?): String {
        if (signingCertificateSHA256Digest == null) return "null"

        return when (signingCertificateSHA256Digest.uppercase()) {
            ConsoleConstants.APK_RELEASE_FDROID_SIGNING_CERTIFICATE_SHA256_DIGEST -> ConsoleConstants.APK_RELEASE_FDROID
            ConsoleConstants.APK_RELEASE_GITHUB_SIGNING_CERTIFICATE_SHA256_DIGEST -> ConsoleConstants.APK_RELEASE_GITHUB
            ConsoleConstants.APK_RELEASE_GOOGLE_PLAYSTORE_SIGNING_CERTIFICATE_SHA256_DIGEST -> ConsoleConstants.APK_RELEASE_GOOGLE_PLAYSTORE
            ConsoleConstants.APK_RELEASE_CONSOLE_DEVS_SIGNING_CERTIFICATE_SHA256_DIGEST -> ConsoleConstants.APK_RELEASE_CONSOLE_DEVS
            else -> "Unknown"
        }
    }

    /**
     * Get a process id of the main app process of the [ConsoleConstants.CONSOLE_PACKAGE_NAME]
     * package.
     *
     * @param context The context for operations.
     * @return Returns the process if found and running, otherwise `null`.
     */
    @JvmStatic
    fun getConsoleAppPID(context: Context): String? {
        return PackageUtils.getPackagePID(context, ConsoleConstants.CONSOLE_PACKAGE_NAME)
    }
}
