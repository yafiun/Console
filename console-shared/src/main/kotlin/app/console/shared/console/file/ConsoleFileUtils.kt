package app.console.shared.console.file

import android.content.Context
import android.os.Environment
import app.console.shared.android.AndroidUtils
import app.console.shared.errors.Error
import app.console.shared.file.FileUtils
import app.console.shared.file.FileUtilsErrno
import app.console.shared.logger.Logger
import app.console.shared.markdown.MarkdownUtils
import app.console.shared.shell.command.ExecutionCommand
import app.console.shared.shell.command.runner.app.AppShell
import app.console.shared.console.ConsoleConstants
import app.console.shared.console.ConsoleUtils
import app.console.shared.console.shell.command.environment.ConsoleShellEnvironment
import java.util.regex.Pattern

object ConsoleFileUtils {

    private const val LOG_TAG = "ConsoleFileUtils"

    /**
     * Replace "$PREFIX/" or "~/" prefix with console absolute paths.
     *
     * @param paths The `paths` to expand.
     * @return Returns the `expand paths`.
     */
    @JvmStatic
    fun getExpandedConsolePaths(paths: List<String>?): List<String>? {
        if (paths == null) return null
        return paths.mapNotNull { getExpandedConsolePath(it) }
    }

    /**
     * Replace "$PREFIX/" or "~/" prefix with console absolute paths.
     *
     * @param path The `path` to expand.
     * @return Returns the `expand path`.
     */
    @JvmStatic
    fun getExpandedConsolePath(path: String?): String? {
        var result = path
        if (!result.isNullOrEmpty()) {
            result = result.replace(Regex("^\\\$PREFIX$"), ConsoleConstants.CONSOLE_PREFIX_DIR_PATH)
            result = result.replace(Regex("^\\\$PREFIX/"), ConsoleConstants.CONSOLE_PREFIX_DIR_PATH + "/")
            result = result.replace(Regex("^~/$"), ConsoleConstants.CONSOLE_HOME_DIR_PATH)
            result = result.replace(Regex("^~/"), ConsoleConstants.CONSOLE_HOME_DIR_PATH + "/")
        }
        return result
    }

    /**
     * Replace console absolute paths with "$PREFIX/" or "~/" prefix.
     *
     * @param paths The `paths` to unexpand.
     * @return Returns the `unexpand paths`.
     */
    @JvmStatic
    fun getUnExpandedConsolePaths(paths: List<String>?): List<String>? {
        if (paths == null) return null
        return paths.mapNotNull { getUnExpandedConsolePath(it) }
    }

    /**
     * Replace console absolute paths with "$PREFIX/" or "~/" prefix.
     *
     * @param path The `path` to unexpand.
     * @return Returns the `unexpand path`.
     */
    @JvmStatic
    fun getUnExpandedConsolePath(path: String?): String? {
        var result = path
        if (!result.isNullOrEmpty()) {
            result = result.replace(Regex("^${Pattern.quote(ConsoleConstants.CONSOLE_PREFIX_DIR_PATH)}/"), "\$PREFIX/")
            result = result.replace(Regex("^${Pattern.quote(ConsoleConstants.CONSOLE_HOME_DIR_PATH)}/"), "~/")
        }
        return result
    }

    /**
     * Get canonical path.
     *
     * @param path The `path` to convert.
     * @param prefixForNonAbsolutePath Optional prefix path to prefix before non-absolute paths.
     * @param expandPath The `boolean` that decides if input path is first attempted to be expanded.
     * @return Returns the `canonical path`.
     */
    @JvmStatic
    fun getCanonicalPath(path: String?, prefixForNonAbsolutePath: String?, expandPath: Boolean): String {
        var result = path ?: ""
        if (expandPath) {
            result = getExpandedConsolePath(result) ?: ""
        }
        return FileUtils.getCanonicalPath(result, prefixForNonAbsolutePath)
    }

    /**
     * Check if `path` is under the allowed console working directory paths.
     *
     * @param path The `path` to check.
     * @return Returns the allowed path if `path` is under it, otherwise [ConsoleConstants.CONSOLE_FILES_DIR_PATH].
     */
    @JvmStatic
    fun getMatchedAllowedConsoleWorkingDirectoryParentPathForPath(path: String?): String {
        if (path.isNullOrEmpty()) return ConsoleConstants.CONSOLE_FILES_DIR_PATH

        return when {
            path.startsWith(ConsoleConstants.CONSOLE_STORAGE_HOME_DIR_PATH + "/") -> 
                ConsoleConstants.CONSOLE_STORAGE_HOME_DIR_PATH
            path.startsWith(Environment.getExternalStorageDirectory().absolutePath + "/") -> 
                Environment.getExternalStorageDirectory().absolutePath
            path.startsWith("/sdcard/") -> "/sdcard"
            else -> ConsoleConstants.CONSOLE_FILES_DIR_PATH
        }
    }

    /**
     * Validate the existence and permissions of directory file at path as a working directory for console app.
     */
    @JvmStatic
    fun validateDirectoryFileExistenceAndPermissions(
        label: String?,
        filePath: String,
        createDirectoryIfMissing: Boolean,
        setPermissions: Boolean,
        setMissingPermissionsOnly: Boolean,
        ignoreErrorsIfPathIsInParentDirPath: Boolean,
        ignoreIfNotExecutable: Boolean
    ): Error? {
        return FileUtils.validateDirectoryFileExistenceAndPermissions(
            label, filePath,
            getMatchedAllowedConsoleWorkingDirectoryParentPathForPath(filePath),
            createDirectoryIfMissing,
            FileUtils.APP_WORKING_DIRECTORY_PERMISSIONS,
            setPermissions, setMissingPermissionsOnly,
            ignoreErrorsIfPathIsInParentDirPath, ignoreIfNotExecutable
        )
    }

    /**
     * Validate if [ConsoleConstants.CONSOLE_FILES_DIR_PATH] exists and has
     * [FileUtils.APP_WORKING_DIRECTORY_PERMISSIONS] permissions.
     */
    @JvmStatic
    fun isConsoleFilesDirectoryAccessible(
        context: Context,
        createDirectoryIfMissing: Boolean,
        setMissingPermissions: Boolean
    ): Error? {
        if (createDirectoryIfMissing) context.filesDir

        if (!FileUtils.directoryFileExists(ConsoleConstants.CONSOLE_FILES_DIR_PATH, true))
            return FileUtilsErrno.ERRNO_FILE_NOT_FOUND_AT_PATH.getError(
                "console files directory", ConsoleConstants.CONSOLE_FILES_DIR_PATH
            )

        if (setMissingPermissions)
            FileUtils.setMissingFilePermissions(
                "console files directory", ConsoleConstants.CONSOLE_FILES_DIR_PATH,
                FileUtils.APP_WORKING_DIRECTORY_PERMISSIONS
            )

        return FileUtils.checkMissingFilePermissions(
            "console files directory", ConsoleConstants.CONSOLE_FILES_DIR_PATH,
            FileUtils.APP_WORKING_DIRECTORY_PERMISSIONS, false
        )
    }

    /**
     * Validate if [ConsoleConstants.CONSOLE_PREFIX_DIR_PATH] exists and has
     * [FileUtils.APP_WORKING_DIRECTORY_PERMISSIONS] permissions.
     */
    @JvmStatic
    fun isConsolePrefixDirectoryAccessible(
        createDirectoryIfMissing: Boolean,
        setMissingPermissions: Boolean
    ): Error? {
        return FileUtils.validateDirectoryFileExistenceAndPermissions(
            "console prefix directory", ConsoleConstants.CONSOLE_PREFIX_DIR_PATH,
            null, createDirectoryIfMissing,
            FileUtils.APP_WORKING_DIRECTORY_PERMISSIONS, setMissingPermissions, true,
            false, false
        )
    }

    /**
     * Validate if [ConsoleConstants.CONSOLE_STAGING_PREFIX_DIR_PATH] exists and has
     * [FileUtils.APP_WORKING_DIRECTORY_PERMISSIONS] permissions.
     */
    @JvmStatic
    fun isConsolePrefixStagingDirectoryAccessible(
        createDirectoryIfMissing: Boolean,
        setMissingPermissions: Boolean
    ): Error? {
        return FileUtils.validateDirectoryFileExistenceAndPermissions(
            "console prefix staging directory", ConsoleConstants.CONSOLE_STAGING_PREFIX_DIR_PATH,
            null, createDirectoryIfMissing,
            FileUtils.APP_WORKING_DIRECTORY_PERMISSIONS, setMissingPermissions, true,
            false, false
        )
    }

    /**
     * Validate if [ConsoleConstants.CONSOLE_APP.APPS_DIR_PATH] exists and has
     * [FileUtils.APP_WORKING_DIRECTORY_PERMISSIONS] permissions.
     */
    @JvmStatic
    fun isAppsConsoleAppDirectoryAccessible(
        createDirectoryIfMissing: Boolean,
        setMissingPermissions: Boolean
    ): Error? {
        return FileUtils.validateDirectoryFileExistenceAndPermissions(
            "apps/console-app directory", ConsoleConstants.CONSOLE_APP.APPS_DIR_PATH,
            null, createDirectoryIfMissing,
            FileUtils.APP_WORKING_DIRECTORY_PERMISSIONS, setMissingPermissions, true,
            false, false
        )
    }

    /**
     * If [ConsoleConstants.CONSOLE_PREFIX_DIR_PATH] doesn't exist, is empty or only contains
     * files in [ConsoleConstants.CONSOLE_PREFIX_DIR_IGNORED_SUB_FILES_PATHS_TO_CONSIDER_AS_EMPTY].
     */
    @JvmStatic
    fun isConsolePrefixDirectoryEmpty(): Boolean {
        val error = FileUtils.validateDirectoryFileEmptyOrOnlyContainsSpecificFiles(
            "console prefix",
            ConsoleConstants.CONSOLE_PREFIX_DIR_PATH,
            ConsoleConstants.CONSOLE_PREFIX_DIR_IGNORED_SUB_FILES_PATHS_TO_CONSIDER_AS_EMPTY,
            true
        )
        if (error == null) return true

        if (!FileUtilsErrno.ERRNO_NON_EMPTY_DIRECTORY_FILE.equalsErrorTypeAndCode(error))
            Logger.logErrorExtended(LOG_TAG, "Failed to check if console prefix directory is empty:\n" + error.errorLogString)
        return false
    }

    /**
     * Get a markdown [String] for stat output for various Console app files paths.
     *
     * @param context The context for operations.
     * @return Returns the markdown [String].
     */
    @JvmStatic
    fun getConsoleFilesStatMarkdownString(context: Context): String? {
        val consolePackageContext = ConsoleUtils.getConsolePackageContext(context) ?: return null

        // Also ensures that console files directory is created if it does not already exist
        val filesDir = consolePackageContext.filesDir.absolutePath

        // Build script
        val statScript = StringBuilder().apply {
            append("echo 'ls info:'\n")
            append("/system/bin/ls -lhdZ")
            append(" '/data/data'")
            append(" '/data/user/0'")
            append(" '${ConsoleConstants.CONSOLE_INTERNAL_PRIVATE_APP_DATA_DIR_PATH}'")
            append(" '/data/user/0/${ConsoleConstants.CONSOLE_PACKAGE_NAME}'")
            append(" '${ConsoleConstants.CONSOLE_FILES_DIR_PATH}'")
            append(" '$filesDir'")
            append(" '/data/user/0/${ConsoleConstants.CONSOLE_PACKAGE_NAME}/files'")
            append(" '/data/user/${ConsoleConstants.CONSOLE_PACKAGE_NAME}/files'")
            append(" '${ConsoleConstants.CONSOLE_STAGING_PREFIX_DIR_PATH}'")
            append(" '${ConsoleConstants.CONSOLE_PREFIX_DIR_PATH}'")
            append(" '${ConsoleConstants.CONSOLE_HOME_DIR_PATH}'")
            append(" '${ConsoleConstants.CONSOLE_BIN_PREFIX_DIR_PATH}/login'")
            append(" 2>&1")
            append("\necho; echo 'mount info:'\n")
            append("/system/bin/grep -E '( /data )|( /data/data )|( /data/user/[0-9]+ )' /proc/self/mountinfo 2>&1 | /system/bin/grep -v '/data_mirror' 2>&1")
        }

        // Run script
        val executionCommand = ExecutionCommand(
            -1, "/system/bin/sh", null,
            statScript.toString() + "\n", "/",
            ExecutionCommand.Runner.APP_SHELL.getName(), true
        ).apply {
            commandLabel = "${ConsoleConstants.CONSOLE_APP_NAME} Files Stat Command"
            backgroundCustomLogLevel = Logger.LOG_LEVEL_OFF
        }
        
        val appShell = AppShell.execute(context, executionCommand, null, ConsoleShellEnvironment(), null, true)
        if (appShell == null || !executionCommand.isSuccessful()) {
            Logger.logErrorExtended(LOG_TAG, executionCommand.toString())
            return null
        }

        // Build script output
        val statOutput = StringBuilder().apply {
            append("$ ").append(statScript.toString())
            append("\n\n").append(executionCommand.resultData.stdout.toString())

            val stderrSet = executionCommand.resultData.stderr.toString().isNotEmpty()
            if (executionCommand.resultData.exitCode != 0 || stderrSet) {
                Logger.logErrorExtended(LOG_TAG, executionCommand.toString())
                if (stderrSet) append("\n").append(executionCommand.resultData.stderr.toString())
                append("\n").append("exit code: ").append(executionCommand.resultData.exitCode.toString())
            }
        }

        // Build markdown output
        return StringBuilder().apply {
            append("## ").append(ConsoleConstants.CONSOLE_APP_NAME).append(" Files Info\n\n")
            AndroidUtils.appendPropertyToMarkdown(this, "CONSOLE_REQUIRED_FILES_DIR_PATH (\$PREFIX)", ConsoleConstants.CONSOLE_FILES_DIR_PATH)
            AndroidUtils.appendPropertyToMarkdown(this, "ANDROID_ASSIGNED_FILES_DIR_PATH", filesDir)
            append("\n\n").append(MarkdownUtils.getMarkdownCodeForString(statOutput.toString(), true))
            append("\n##\n")
        }.toString()
    }
}
