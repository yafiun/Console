package app.console.shared.console.shell.command.environment

import android.content.Context
import android.os.Build
import app.console.shared.android.PackageUtils
import app.console.shared.android.SELinuxUtils
import app.console.shared.data.DataUtils
import app.console.shared.shell.command.environment.ShellEnvironmentUtils
import app.console.shared.console.ConsoleBootstrap
import app.console.shared.console.ConsoleConstants
import app.console.shared.console.ConsoleUtils

/**
 * Environment for [ConsoleConstants.CONSOLE_PACKAGE_NAME] app.
 */
object ConsoleAppShellEnvironment {

    /** Console app environment variables. */
    @JvmStatic
    var consoleAppEnvironment: HashMap<String, String>? = null
        private set

    /** Environment variable for the Console app version. */
    @JvmField val ENV_CONSOLE_VERSION = ConsoleConstants.CONSOLE_ENV_PREFIX_ROOT + "_VERSION"

    /** Environment variable prefix for the Console app. */
    @JvmField val CONSOLE_APP_ENV_PREFIX = ConsoleConstants.CONSOLE_ENV_PREFIX_ROOT + "_APP__"

    /** Environment variable for the Console app version name. */
    @JvmField val ENV_CONSOLE_APP__VERSION_NAME = CONSOLE_APP_ENV_PREFIX + "VERSION_NAME"
    /** Environment variable for the Console app version code. */
    @JvmField val ENV_CONSOLE_APP__VERSION_CODE = CONSOLE_APP_ENV_PREFIX + "VERSION_CODE"
    /** Environment variable for the Console app package name. */
    @JvmField val ENV_CONSOLE_APP__PACKAGE_NAME = CONSOLE_APP_ENV_PREFIX + "PACKAGE_NAME"
    /** Environment variable for the Console app process id. */
    @JvmField val ENV_CONSOLE_APP__PID = CONSOLE_APP_ENV_PREFIX + "PID"
    /** Environment variable for the Console app uid. */
    @JvmField val ENV_CONSOLE_APP__UID = CONSOLE_APP_ENV_PREFIX + "UID"
    /** Environment variable for the Console app targetSdkVersion. */
    @JvmField val ENV_CONSOLE_APP__TARGET_SDK = CONSOLE_APP_ENV_PREFIX + "TARGET_SDK"
    /** Environment variable for the Console app is debuggable apk build. */
    @JvmField val ENV_CONSOLE_APP__IS_DEBUGGABLE_BUILD = CONSOLE_APP_ENV_PREFIX + "IS_DEBUGGABLE_BUILD"
    /** Environment variable for the Console app [ConsoleConstants] APK_RELEASE_*. */
    @JvmField val ENV_CONSOLE_APP__APK_RELEASE = CONSOLE_APP_ENV_PREFIX + "APK_RELEASE"
    /** Environment variable for the Console app install path. */
    @JvmField val ENV_CONSOLE_APP__APK_PATH = CONSOLE_APP_ENV_PREFIX + "APK_PATH"
    /** Environment variable for the Console app is installed on external/portable storage. */
    @JvmField val ENV_CONSOLE_APP__IS_INSTALLED_ON_EXTERNAL_STORAGE = CONSOLE_APP_ENV_PREFIX + "IS_INSTALLED_ON_EXTERNAL_STORAGE"

    /** Environment variable for the Console app process selinux context. */
    @JvmField val ENV_CONSOLE_APP__SE_PROCESS_CONTEXT = CONSOLE_APP_ENV_PREFIX + "SE_PROCESS_CONTEXT"
    /** Environment variable for the Console app data files selinux context. */
    @JvmField val ENV_CONSOLE_APP__SE_FILE_CONTEXT = CONSOLE_APP_ENV_PREFIX + "SE_FILE_CONTEXT"
    /** Environment variable for the Console app seInfo tag. */
    @JvmField val ENV_CONSOLE_APP__SE_INFO = CONSOLE_APP_ENV_PREFIX + "SE_INFO"
    /** Environment variable for the Console app user id. */
    @JvmField val ENV_CONSOLE_APP__USER_ID = CONSOLE_APP_ENV_PREFIX + "USER_ID"
    /** Environment variable for the Console app profile owner. */
    @JvmField val ENV_CONSOLE_APP__PROFILE_OWNER = CONSOLE_APP_ENV_PREFIX + "PROFILE_OWNER"

    /** Environment variable for the Console app [ConsoleBootstrap.CONSOLE_APP_PACKAGE_MANAGER]. */
    @JvmField val ENV_CONSOLE_APP__PACKAGE_MANAGER = CONSOLE_APP_ENV_PREFIX + "PACKAGE_MANAGER"
    /** Environment variable for the Console app [ConsoleBootstrap.CONSOLE_APP_PACKAGE_VARIANT]. */
    @JvmField val ENV_CONSOLE_APP__PACKAGE_VARIANT = CONSOLE_APP_ENV_PREFIX + "PACKAGE_VARIANT"
    /** Environment variable for the Console app files directory. */
    @JvmField val ENV_CONSOLE_APP__FILES_DIR = CONSOLE_APP_ENV_PREFIX + "FILES_DIR"

    /** Environment variable for the Console app AM socket server enabled. */

    /** Get shell environment for Console app. */
    @JvmStatic
    fun getEnvironment(currentPackageContext: Context): HashMap<String, String>? {
        setConsoleAppEnvironment(currentPackageContext)
        return consoleAppEnvironment
    }

    /** Set Console app environment variables in [consoleAppEnvironment]. */
    @JvmStatic
    @Synchronized
    fun setConsoleAppEnvironment(currentPackageContext: Context) {
        val isConsoleApp = ConsoleConstants.CONSOLE_PACKAGE_NAME == currentPackageContext.packageName

        // If current package context is of console app and its environment is already set, then no need to set again
        if (consoleAppEnvironment != null && isConsoleApp) return

        consoleAppEnvironment = null

        val packageName = ConsoleConstants.CONSOLE_PACKAGE_NAME
        val packageInfo = PackageUtils.getPackageInfoForPackage(currentPackageContext, packageName) ?: return
        val applicationInfo = PackageUtils.getApplicationInfoForPackage(currentPackageContext, packageName)
        if (applicationInfo == null || !applicationInfo.enabled) return

        val environment = HashMap<String, String>()

        ShellEnvironmentUtils.putToEnvIfSet(environment, ENV_CONSOLE_VERSION, PackageUtils.getVersionNameForPackage(packageInfo))
        ShellEnvironmentUtils.putToEnvIfSet(environment, ENV_CONSOLE_APP__VERSION_NAME, PackageUtils.getVersionNameForPackage(packageInfo))
        ShellEnvironmentUtils.putToEnvIfSet(environment, ENV_CONSOLE_APP__VERSION_CODE, PackageUtils.getVersionCodeForPackage(packageInfo).toString())

        ShellEnvironmentUtils.putToEnvIfSet(environment, ENV_CONSOLE_APP__PACKAGE_NAME, packageName)
        ShellEnvironmentUtils.putToEnvIfSet(environment, ENV_CONSOLE_APP__PID, ConsoleUtils.getConsoleAppPID(currentPackageContext))
        ShellEnvironmentUtils.putToEnvIfSet(environment, ENV_CONSOLE_APP__UID, PackageUtils.getUidForPackage(applicationInfo).toString())
        ShellEnvironmentUtils.putToEnvIfSet(environment, ENV_CONSOLE_APP__TARGET_SDK, PackageUtils.getTargetSDKForPackage(applicationInfo).toString())
        ShellEnvironmentUtils.putToEnvIfSet(environment, ENV_CONSOLE_APP__IS_DEBUGGABLE_BUILD, PackageUtils.isAppForPackageADebuggableBuild(applicationInfo))
        ShellEnvironmentUtils.putToEnvIfSet(environment, ENV_CONSOLE_APP__APK_PATH, PackageUtils.getBaseAPKPathForPackage(applicationInfo))
        ShellEnvironmentUtils.putToEnvIfSet(environment, ENV_CONSOLE_APP__IS_INSTALLED_ON_EXTERNAL_STORAGE, PackageUtils.isAppInstalledOnExternalStorage(applicationInfo))

        putConsoleAPKSignature(currentPackageContext, environment)

        val consolePackageContext = ConsoleUtils.getConsolePackageContext(currentPackageContext)
        if (consolePackageContext != null) {
            ConsoleBootstrap.CONSOLE_APP_PACKAGE_MANAGER?.let {
                environment[ENV_CONSOLE_APP__PACKAGE_MANAGER] = it.getName()
            }
            ConsoleBootstrap.CONSOLE_APP_PACKAGE_VARIANT?.let {
                environment[ENV_CONSOLE_APP__PACKAGE_VARIANT] = it.getName()
            }

            val filesDirPath = currentPackageContext.filesDir.absolutePath
            ShellEnvironmentUtils.putToEnvIfSet(environment, ENV_CONSOLE_APP__FILES_DIR, filesDirPath)

            ShellEnvironmentUtils.putToEnvIfSet(environment, ENV_CONSOLE_APP__SE_PROCESS_CONTEXT, SELinuxUtils.getContext())
            ShellEnvironmentUtils.putToEnvIfSet(environment, ENV_CONSOLE_APP__SE_FILE_CONTEXT, SELinuxUtils.getFileContext(filesDirPath))

            val seInfoUser = PackageUtils.getApplicationInfoSeInfoUserForPackage(applicationInfo)
            ShellEnvironmentUtils.putToEnvIfSet(environment, ENV_CONSOLE_APP__SE_INFO, PackageUtils.getApplicationInfoSeInfoForPackage(applicationInfo) +
                (if (DataUtils.isNullOrEmpty(seInfoUser)) "" else seInfoUser))

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N)
                ShellEnvironmentUtils.putToEnvIfSet(environment, ENV_CONSOLE_APP__USER_ID, PackageUtils.getUserIdForPackage(currentPackageContext).toString())
            ShellEnvironmentUtils.putToEnvIfSet(environment, ENV_CONSOLE_APP__PROFILE_OWNER, PackageUtils.getProfileOwnerPackageNameForUser(currentPackageContext))
        }

        consoleAppEnvironment = environment
    }

    /** Put [ENV_CONSOLE_APP__APK_RELEASE] in [environment]. */
    @JvmStatic
    fun putConsoleAPKSignature(currentPackageContext: Context, environment: HashMap<String, String>) {
        val signingCertificateSHA256Digest = PackageUtils.getSigningCertificateSHA256DigestForPackage(
            currentPackageContext, ConsoleConstants.CONSOLE_PACKAGE_NAME
        )
        if (signingCertificateSHA256Digest != null) {
            ShellEnvironmentUtils.putToEnvIfSet(environment, ENV_CONSOLE_APP__APK_RELEASE,
                ConsoleUtils.getAPKRelease(signingCertificateSHA256Digest).replace(Regex("[^a-zA-Z]"), "_").uppercase())
        }
    }

}
