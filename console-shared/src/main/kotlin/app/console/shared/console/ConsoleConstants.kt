@file:Suppress("MemberVisibilityCanBePrivate")

package app.console.shared.console

import android.annotation.SuppressLint
import java.io.File

/**
 * A class that defines shared constants of the Console app and its plugins.
 * Version: v0.53.0
 */
object ConsoleConstants {

    /*
     * Console organization variables.
     */

    /** Console GitHub organization name */
    @JvmField val CONSOLE_GITHUB_ORGANIZATION_NAME = "console"
    /** Console GitHub organization url */
    @JvmField val CONSOLE_GITHUB_ORGANIZATION_URL = "https://github.com/$CONSOLE_GITHUB_ORGANIZATION_NAME"

    /** F-Droid packages base url */
    @JvmField val FDROID_PACKAGES_BASE_URL = "https://f-droid.org/en/packages"

    /*
     * Console and its plugin app and package names and urls.
     */

    /** Console app name */
    @JvmField val CONSOLE_APP_NAME = "Console"
    /** Console package name */
    @JvmField val CONSOLE_PACKAGE_NAME = "app.console"
    /** Console GitHub repo name */
    @JvmField val CONSOLE_GITHUB_REPO_NAME = "console-app"
    /** Console GitHub repo url */
    @JvmField val CONSOLE_GITHUB_REPO_URL = "$CONSOLE_GITHUB_ORGANIZATION_URL/$CONSOLE_GITHUB_REPO_NAME"
    /** Console GitHub issues repo url */
    @JvmField val CONSOLE_GITHUB_ISSUES_REPO_URL = "$CONSOLE_GITHUB_REPO_URL/issues"
    /** Console F-Droid package url */
    @JvmField val CONSOLE_FDROID_PACKAGE_URL = "$FDROID_PACKAGES_BASE_URL/$CONSOLE_PACKAGE_NAME"


    /** Console:Boot app name */
    @JvmField val CONSOLE_BOOT_APP_NAME = "Console:Boot"
    /** Console:Boot app package name */
    @JvmField val CONSOLE_BOOT_PACKAGE_NAME = "$CONSOLE_PACKAGE_NAME.boot"
    /** Console:Boot GitHub repo name */
    @JvmField val CONSOLE_BOOT_GITHUB_REPO_NAME = "console-boot"
    /** Console:Boot GitHub repo url */
    @JvmField val CONSOLE_BOOT_GITHUB_REPO_URL = "$CONSOLE_GITHUB_ORGANIZATION_URL/$CONSOLE_BOOT_GITHUB_REPO_NAME"
    /** Console:Boot GitHub issues repo url */
    @JvmField val CONSOLE_BOOT_GITHUB_ISSUES_REPO_URL = "$CONSOLE_BOOT_GITHUB_REPO_URL/issues"
    /** Console:Boot F-Droid package url */
    @JvmField val CONSOLE_BOOT_FDROID_PACKAGE_URL = "$FDROID_PACKAGES_BASE_URL/$CONSOLE_BOOT_PACKAGE_NAME"

    /** Console:Float app name */
    @JvmField val CONSOLE_FLOAT_APP_NAME = "Console:Float"
    /** Console:Float app package name */
    @JvmField val CONSOLE_FLOAT_PACKAGE_NAME = "$CONSOLE_PACKAGE_NAME.window"
    /** Console:Float GitHub repo name */
    @JvmField val CONSOLE_FLOAT_GITHUB_REPO_NAME = "console-float"
    /** Console:Float GitHub repo url */
    @JvmField val CONSOLE_FLOAT_GITHUB_REPO_URL = "$CONSOLE_GITHUB_ORGANIZATION_URL/$CONSOLE_FLOAT_GITHUB_REPO_NAME"
    /** Console:Float GitHub issues repo url */
    @JvmField val CONSOLE_FLOAT_GITHUB_ISSUES_REPO_URL = "$CONSOLE_FLOAT_GITHUB_REPO_URL/issues"
    /** Console:Float F-Droid package url */
    @JvmField val CONSOLE_FLOAT_FDROID_PACKAGE_URL = "$FDROID_PACKAGES_BASE_URL/$CONSOLE_FLOAT_PACKAGE_NAME"

    /** Console:Styling app name */
    @JvmField val CONSOLE_STYLING_APP_NAME = "Console:Styling"
    /** Console:Styling app package name */
    @JvmField val CONSOLE_STYLING_PACKAGE_NAME = "$CONSOLE_PACKAGE_NAME.styling"
    /** Console:Styling GitHub repo name */
    @JvmField val CONSOLE_STYLING_GITHUB_REPO_NAME = "console-styling"
    /** Console:Styling GitHub repo url */
    @JvmField val CONSOLE_STYLING_GITHUB_REPO_URL = "$CONSOLE_GITHUB_ORGANIZATION_URL/$CONSOLE_STYLING_GITHUB_REPO_NAME"
    /** Console:Styling GitHub issues repo url */
    @JvmField val CONSOLE_STYLING_GITHUB_ISSUES_REPO_URL = "$CONSOLE_STYLING_GITHUB_REPO_URL/issues"
    /** Console:Styling F-Droid package url */
    @JvmField val CONSOLE_STYLING_FDROID_PACKAGE_URL = "$FDROID_PACKAGES_BASE_URL/$CONSOLE_STYLING_PACKAGE_NAME"

    /** Console:Tasker app name */
    @JvmField val CONSOLE_TASKER_APP_NAME = "Console:Tasker"
    /** Console:Tasker app package name */
    @JvmField val CONSOLE_TASKER_PACKAGE_NAME = "$CONSOLE_PACKAGE_NAME.tasker"
    /** Console:Tasker GitHub repo name */
    @JvmField val CONSOLE_TASKER_GITHUB_REPO_NAME = "console-tasker"
    /** Console:Tasker GitHub repo url */
    @JvmField val CONSOLE_TASKER_GITHUB_REPO_URL = "$CONSOLE_GITHUB_ORGANIZATION_URL/$CONSOLE_TASKER_GITHUB_REPO_NAME"
    /** Console:Tasker GitHub issues repo url */
    @JvmField val CONSOLE_TASKER_GITHUB_ISSUES_REPO_URL = "$CONSOLE_TASKER_GITHUB_REPO_URL/issues"
    /** Console:Tasker F-Droid package url */
    @JvmField val CONSOLE_TASKER_FDROID_PACKAGE_URL = "$FDROID_PACKAGES_BASE_URL/$CONSOLE_TASKER_PACKAGE_NAME"

    /** Console:Widget app name */
    @JvmField val CONSOLE_WIDGET_APP_NAME = "Console:Widget"
    /** Console:Widget app package name */
    @JvmField val CONSOLE_WIDGET_PACKAGE_NAME = "$CONSOLE_PACKAGE_NAME.widget"
    /** Console:Widget GitHub repo name */
    @JvmField val CONSOLE_WIDGET_GITHUB_REPO_NAME = "console-widget"
    /** Console:Widget GitHub repo url */
    @JvmField val CONSOLE_WIDGET_GITHUB_REPO_URL = "$CONSOLE_GITHUB_ORGANIZATION_URL/$CONSOLE_WIDGET_GITHUB_REPO_NAME"
    /** Console:Widget GitHub issues repo url */
    @JvmField val CONSOLE_WIDGET_GITHUB_ISSUES_REPO_URL = "$CONSOLE_WIDGET_GITHUB_REPO_URL/issues"
    /** Console:Widget F-Droid package url */
    @JvmField val CONSOLE_WIDGET_FDROID_PACKAGE_URL = "$FDROID_PACKAGES_BASE_URL/$CONSOLE_WIDGET_PACKAGE_NAME"

    /*
     * Console plugin apps lists.
     */

    @JvmField val CONSOLE_PLUGIN_APP_NAMES_LIST: List<String> = listOf(
        CONSOLE_BOOT_APP_NAME,
        CONSOLE_FLOAT_APP_NAME,
        CONSOLE_STYLING_APP_NAME,
        CONSOLE_TASKER_APP_NAME,
        CONSOLE_WIDGET_APP_NAME
    )

    @JvmField val CONSOLE_PLUGIN_APP_PACKAGE_NAMES_LIST: List<String> = listOf(
        CONSOLE_BOOT_PACKAGE_NAME,
        CONSOLE_FLOAT_PACKAGE_NAME,
        CONSOLE_STYLING_PACKAGE_NAME,
        CONSOLE_TASKER_PACKAGE_NAME,
        CONSOLE_WIDGET_PACKAGE_NAME
    )

    /*
     * Console APK releases.
     */

    /** F-Droid APK release */
    @JvmField val APK_RELEASE_FDROID = "F-Droid"
    @JvmField val APK_RELEASE_FDROID_SIGNING_CERTIFICATE_SHA256_DIGEST = "228FB2CFE90831C1499EC3CCAF61E96E8E1CE70766B9474672CE427334D41C42"

    /** GitHub APK release */
    @JvmField val APK_RELEASE_GITHUB = "Github"
    @JvmField val APK_RELEASE_GITHUB_SIGNING_CERTIFICATE_SHA256_DIGEST = "B6DA01480EEFD5FBF2CD3771B8D1021EC791304BDD6C4BF41D3FAABAD48EE5E1"

    /** Google Play Store APK release */
    @JvmField val APK_RELEASE_GOOGLE_PLAYSTORE = "Google Play Store"
    @JvmField val APK_RELEASE_GOOGLE_PLAYSTORE_SIGNING_CERTIFICATE_SHA256_DIGEST = "738F0A30A04D3C8A1BE304AF18D0779BCF3EA88FB60808F657A3521861C2EBF9"

    /** Console Devs APK release */
    @JvmField val APK_RELEASE_CONSOLE_DEVS = "Console Devs"
    @JvmField val APK_RELEASE_CONSOLE_DEVS_SIGNING_CERTIFICATE_SHA256_DIGEST = "F7A038EB551F1BE8FDF388686B784ABAB4552A5D82DF423E3D8F1B5CBE1C69AE"

    /*
     * Console packages urls.
     */

    @JvmField val CONSOLE_PACKAGES_GITHUB_REPO_NAME = "console-packages"
    @JvmField val CONSOLE_PACKAGES_GITHUB_REPO_URL = "$CONSOLE_GITHUB_ORGANIZATION_URL/$CONSOLE_PACKAGES_GITHUB_REPO_NAME"
    @JvmField val CONSOLE_PACKAGES_GITHUB_ISSUES_REPO_URL = "$CONSOLE_PACKAGES_GITHUB_REPO_URL/issues"


    /*
     * Console miscellaneous urls.
     */

    @JvmField val CONSOLE_SITE = "$CONSOLE_APP_NAME Site"
    @JvmField val CONSOLE_SITE_URL = "https://console.dev"
    @JvmField val CONSOLE_WIKI = "$CONSOLE_APP_NAME Wiki"
    @JvmField val CONSOLE_WIKI_URL = "https://wiki.console.com"
    @JvmField val CONSOLE_GITHUB_WIKI_REPO_URL = "$CONSOLE_GITHUB_REPO_URL/wiki"
    @JvmField val CONSOLE_PACKAGES_GITHUB_WIKI_REPO_URL = "$CONSOLE_PACKAGES_GITHUB_REPO_URL/wiki"

    @JvmField val CONSOLE_SUPPORT_EMAIL_URL = "support@console.dev"
    @JvmField val CONSOLE_SUPPORT_EMAIL_MAILTO_URL = "mailto:$CONSOLE_SUPPORT_EMAIL_URL"

    @JvmField val CONSOLE_REDDIT_SUBREDDIT = "r/console"
    @JvmField val CONSOLE_REDDIT_SUBREDDIT_URL = "https://www.reddit.com/r/console"

    @JvmField val CONSOLE_DONATE_URL = "$CONSOLE_SITE_URL/donate"

    /*
     * Console app core directory paths.
     */

    @SuppressLint("SdCardPath")
    @JvmField val CONSOLE_INTERNAL_PRIVATE_APP_DATA_DIR_PATH = "/data/data/$CONSOLE_PACKAGE_NAME"
    @JvmField val CONSOLE_INTERNAL_PRIVATE_APP_DATA_DIR = File(CONSOLE_INTERNAL_PRIVATE_APP_DATA_DIR_PATH)

    @JvmField val CONSOLE_FILES_DIR_PATH = "$CONSOLE_INTERNAL_PRIVATE_APP_DATA_DIR_PATH/files"
    @JvmField val CONSOLE_FILES_DIR = File(CONSOLE_FILES_DIR_PATH)

    @JvmField val CONSOLE_PREFIX_DIR_PATH = "$CONSOLE_FILES_DIR_PATH/usr"
    @JvmField val CONSOLE_PREFIX_DIR = File(CONSOLE_PREFIX_DIR_PATH)

    @JvmField val CONSOLE_BIN_PREFIX_DIR_PATH = "$CONSOLE_PREFIX_DIR_PATH/bin"
    @JvmField val CONSOLE_BIN_PREFIX_DIR = File(CONSOLE_BIN_PREFIX_DIR_PATH)

    @JvmField val CONSOLE_ETC_PREFIX_DIR_PATH = "$CONSOLE_PREFIX_DIR_PATH/etc"
    @JvmField val CONSOLE_ETC_PREFIX_DIR = File(CONSOLE_ETC_PREFIX_DIR_PATH)

    @JvmField val CONSOLE_INCLUDE_PREFIX_DIR_PATH = "$CONSOLE_PREFIX_DIR_PATH/include"
    @JvmField val CONSOLE_INCLUDE_PREFIX_DIR = File(CONSOLE_INCLUDE_PREFIX_DIR_PATH)

    @JvmField val CONSOLE_LIB_PREFIX_DIR_PATH = "$CONSOLE_PREFIX_DIR_PATH/lib"
    @JvmField val CONSOLE_LIB_PREFIX_DIR = File(CONSOLE_LIB_PREFIX_DIR_PATH)

    @JvmField val CONSOLE_LIBEXEC_PREFIX_DIR_PATH = "$CONSOLE_PREFIX_DIR_PATH/libexec"
    @JvmField val CONSOLE_LIBEXEC_PREFIX_DIR = File(CONSOLE_LIBEXEC_PREFIX_DIR_PATH)

    @JvmField val CONSOLE_SHARE_PREFIX_DIR_PATH = "$CONSOLE_PREFIX_DIR_PATH/share"
    @JvmField val CONSOLE_SHARE_PREFIX_DIR = File(CONSOLE_SHARE_PREFIX_DIR_PATH)

    @JvmField val CONSOLE_TMP_PREFIX_DIR_PATH = "$CONSOLE_PREFIX_DIR_PATH/tmp"
    @JvmField val CONSOLE_TMP_PREFIX_DIR = File(CONSOLE_TMP_PREFIX_DIR_PATH)

    @JvmField val CONSOLE_VAR_PREFIX_DIR_PATH = "$CONSOLE_PREFIX_DIR_PATH/var"
    @JvmField val CONSOLE_VAR_PREFIX_DIR = File(CONSOLE_VAR_PREFIX_DIR_PATH)

    @JvmField val CONSOLE_STAGING_PREFIX_DIR_PATH = "$CONSOLE_FILES_DIR_PATH/usr-staging"
    @JvmField val CONSOLE_STAGING_PREFIX_DIR = File(CONSOLE_STAGING_PREFIX_DIR_PATH)

    @JvmField val CONSOLE_HOME_DIR_PATH = "$CONSOLE_FILES_DIR_PATH/home"
    @JvmField val CONSOLE_HOME_DIR = File(CONSOLE_HOME_DIR_PATH)

    @JvmField val CONSOLE_CONFIG_HOME_DIR_PATH = "$CONSOLE_HOME_DIR_PATH/.config/console"
    @JvmField val CONSOLE_CONFIG_HOME_DIR = File(CONSOLE_CONFIG_HOME_DIR_PATH)

    @JvmField val CONSOLE_CONFIG_PREFIX_DIR_PATH = "$CONSOLE_ETC_PREFIX_DIR_PATH/console"
    @JvmField val CONSOLE_CONFIG_PREFIX_DIR = File(CONSOLE_CONFIG_PREFIX_DIR_PATH)

    @JvmField val CONSOLE_DATA_HOME_DIR_PATH = "$CONSOLE_HOME_DIR_PATH/.console"
    @JvmField val CONSOLE_DATA_HOME_DIR = File(CONSOLE_DATA_HOME_DIR_PATH)

    @JvmField val CONSOLE_STORAGE_HOME_DIR_PATH = "$CONSOLE_HOME_DIR_PATH/storage"
    @JvmField val CONSOLE_STORAGE_HOME_DIR = File(CONSOLE_STORAGE_HOME_DIR_PATH)

    @JvmField val CONSOLE_APPS_DIR_PATH = "$CONSOLE_FILES_DIR_PATH/apps"
    @JvmField val CONSOLE_APPS_DIR = File(CONSOLE_APPS_DIR_PATH)

    /*
     * Ubuntu (proot) bootstrap paths.
     *
     * The Ubuntu root filesystem is extracted directly into CONSOLE_PREFIX_DIR_PATH
     * (files/usr). The proot binary and its native libraries live outside the rootfs
     * so they are not visible to the guest and can be executed natively by Android.
     */

    @JvmField val CONSOLE_PROOT_DIR_PATH = "$CONSOLE_FILES_DIR_PATH/proot"
    @JvmField val CONSOLE_PROOT_DIR = File(CONSOLE_PROOT_DIR_PATH)

    @JvmField val CONSOLE_PROOT_BIN_DIR_PATH = "$CONSOLE_PROOT_DIR_PATH/bin"
    @JvmField val CONSOLE_PROOT_BIN_DIR = File(CONSOLE_PROOT_BIN_DIR_PATH)

    @JvmField val CONSOLE_PROOT_BIN_PATH = "$CONSOLE_PROOT_BIN_DIR_PATH/proot"
    @JvmField val CONSOLE_PROOT_BIN = File(CONSOLE_PROOT_BIN_PATH)

    @JvmField val CONSOLE_PROOT_LOGIN_PATH = "$CONSOLE_PROOT_BIN_DIR_PATH/login"
    @JvmField val CONSOLE_PROOT_LOGIN = File(CONSOLE_PROOT_LOGIN_PATH)

    @JvmField val CONSOLE_PROOT_LIB_DIR_PATH = "$CONSOLE_PROOT_DIR_PATH/lib"
    @JvmField val CONSOLE_PROOT_LIB_DIR = File(CONSOLE_PROOT_LIB_DIR_PATH)

    @JvmField val CONSOLE_PROOT_LIBEXEC_DIR_PATH = "$CONSOLE_PROOT_DIR_PATH/libexec/proot"
    @JvmField val CONSOLE_PROOT_LOADER_PATH = "$CONSOLE_PROOT_LIBEXEC_DIR_PATH/loader"
    @JvmField val CONSOLE_PROOT_LOADER32_PATH = "$CONSOLE_PROOT_LIBEXEC_DIR_PATH/loader32"

    @JvmField val CONSOLE_PROOT_TMP_DIR_PATH = "$CONSOLE_PROOT_DIR_PATH/tmp"

    /** Marker file that identifies a completed Ubuntu root filesystem installation. */
    @JvmField val CONSOLE_UBUNTU_INSTALLED_MARKER_PATH = "$CONSOLE_PREFIX_DIR_PATH/etc/os-release"

    /** Ubuntu version installed by the bootstrap. */
    @JvmField val CONSOLE_UBUNTU_VERSION = "26.04.1"
    @JvmField val CONSOLE_UBUNTU_CODENAME = "resolute"

    /** Ubuntu home directory inside the root filesystem, bind-mounted from CONSOLE_HOME_DIR. */
    @JvmField val CONSOLE_UBUNTU_ROOT_HOME_PATH = "$CONSOLE_PREFIX_DIR_PATH/root"

    /*
     * Host-side terminal helper scripts and markers (outside the Ubuntu root filesystem).
     */

    @JvmField val CONSOLE_SCRIPTS_DIR_PATH = "$CONSOLE_FILES_DIR_PATH/bin"
    @JvmField val CONSOLE_SCRIPTS_DIR = File(CONSOLE_SCRIPTS_DIR_PATH)

    /** Writable copy of the bundled proot/loader/link2symlink libraries (executable bit set). */
    @JvmField var CONSOLE_NATIVE_LIB_DIR_PATH = "$CONSOLE_FILES_DIR_PATH/native"
    @JvmField var CONSOLE_NATIVE_LIB_DIR = File(CONSOLE_NATIVE_LIB_DIR_PATH)

    @JvmField val CONSOLE_TERMINAL_TMP_DIR_PATH = "$CONSOLE_FILES_DIR_PATH/.terminal-tmp"
    @JvmField val CONSOLE_TERMINAL_TMP_DIR = File(CONSOLE_TERMINAL_TMP_DIR_PATH)

    @JvmField val CONSOLE_TERMINAL_INSTALL_MARKER_PATH = "$CONSOLE_FILES_DIR_PATH/.terminal_setup_ok"
    @JvmField val CONSOLE_TERMINAL_INSTALL_MARKER = File(CONSOLE_TERMINAL_INSTALL_MARKER_PATH)

    @JvmField val CONSOLE_TERMINAL_DEGRADED_MARKER_PATH = "$CONSOLE_FILES_DIR_PATH/.sandbox_degraded"
    @JvmField val CONSOLE_TERMINAL_DEGRADED_MARKER = File(CONSOLE_TERMINAL_DEGRADED_MARKER_PATH)

    @JvmField val CONSOLE_TERMINAL_SANDBOX_SCRIPT_PATH = "$CONSOLE_SCRIPTS_DIR_PATH/sandbox"
    @JvmField val CONSOLE_TERMINAL_SETUP_SCRIPT_PATH = "$CONSOLE_SCRIPTS_DIR_PATH/setup"
    @JvmField val CONSOLE_TERMINAL_INIT_SCRIPT_PATH = "$CONSOLE_SCRIPTS_DIR_PATH/init"
    @JvmField val CONSOLE_TERMINAL_UTILS_SCRIPT_PATH = "$CONSOLE_SCRIPTS_DIR_PATH/utils"
    @JvmField val CONSOLE_TERMINAL_LOGIN_PATH = "$CONSOLE_SCRIPTS_DIR_PATH/login"

    @JvmField val CONSOLE_ENV_FILE_PATH = "$CONSOLE_CONFIG_PREFIX_DIR_PATH/console.env"
    @JvmField val CONSOLE_ENV_TEMP_FILE_PATH = "$CONSOLE_CONFIG_PREFIX_DIR_PATH/console.env.tmp"

    @JvmField val CONSOLE_PREFIX_DIR_IGNORED_SUB_FILES_PATHS_TO_CONSIDER_AS_EMPTY: List<String> = listOf(
        CONSOLE_TMP_PREFIX_DIR_PATH, CONSOLE_ENV_TEMP_FILE_PATH, CONSOLE_ENV_FILE_PATH
    )

    /*
     * Console app and plugin preferences and properties file paths.
     */

    @JvmField val CONSOLE_DEFAULT_PREFERENCES_FILE_BASENAME_WITHOUT_EXTENSION = "${CONSOLE_PACKAGE_NAME}_preferences"
    @JvmField val CONSOLE_BOOT_DEFAULT_PREFERENCES_FILE_BASENAME_WITHOUT_EXTENSION = "${CONSOLE_BOOT_PACKAGE_NAME}_preferences"
    @JvmField val CONSOLE_FLOAT_DEFAULT_PREFERENCES_FILE_BASENAME_WITHOUT_EXTENSION = "${CONSOLE_FLOAT_PACKAGE_NAME}_preferences"
    @JvmField val CONSOLE_STYLING_DEFAULT_PREFERENCES_FILE_BASENAME_WITHOUT_EXTENSION = "${CONSOLE_STYLING_PACKAGE_NAME}_preferences"
    @JvmField val CONSOLE_TASKER_DEFAULT_PREFERENCES_FILE_BASENAME_WITHOUT_EXTENSION = "${CONSOLE_TASKER_PACKAGE_NAME}_preferences"
    @JvmField val CONSOLE_WIDGET_DEFAULT_PREFERENCES_FILE_BASENAME_WITHOUT_EXTENSION = "${CONSOLE_WIDGET_PACKAGE_NAME}_preferences"

    @JvmField val CONSOLE_PROPERTIES_PRIMARY_FILE_PATH = "$CONSOLE_DATA_HOME_DIR_PATH/console.properties"
    @JvmField val CONSOLE_PROPERTIES_PRIMARY_FILE = File(CONSOLE_PROPERTIES_PRIMARY_FILE_PATH)
    @JvmField val CONSOLE_PROPERTIES_SECONDARY_FILE_PATH = "$CONSOLE_CONFIG_HOME_DIR_PATH/console.properties"
    @JvmField val CONSOLE_PROPERTIES_SECONDARY_FILE = File(CONSOLE_PROPERTIES_SECONDARY_FILE_PATH)
    @JvmField val CONSOLE_PROPERTIES_FILE_PATHS_LIST: List<String> = listOf(
        CONSOLE_PROPERTIES_PRIMARY_FILE_PATH, CONSOLE_PROPERTIES_SECONDARY_FILE_PATH
    )

    @JvmField val CONSOLE_FLOAT_PROPERTIES_PRIMARY_FILE_PATH = "$CONSOLE_DATA_HOME_DIR_PATH/console.float.properties"
    @JvmField val CONSOLE_FLOAT_PROPERTIES_PRIMARY_FILE = File(CONSOLE_FLOAT_PROPERTIES_PRIMARY_FILE_PATH)
    @JvmField val CONSOLE_FLOAT_PROPERTIES_SECONDARY_FILE_PATH = "$CONSOLE_CONFIG_HOME_DIR_PATH/console.float.properties"
    @JvmField val CONSOLE_FLOAT_PROPERTIES_SECONDARY_FILE = File(CONSOLE_FLOAT_PROPERTIES_SECONDARY_FILE_PATH)
    @JvmField val CONSOLE_FLOAT_PROPERTIES_FILE_PATHS_LIST: List<String> = listOf(
        CONSOLE_FLOAT_PROPERTIES_PRIMARY_FILE_PATH, CONSOLE_FLOAT_PROPERTIES_SECONDARY_FILE_PATH
    )

    @JvmField val CONSOLE_COLOR_PROPERTIES_FILE_PATH = "$CONSOLE_DATA_HOME_DIR_PATH/colors.properties"
    @JvmField val CONSOLE_COLOR_PROPERTIES_FILE = File(CONSOLE_COLOR_PROPERTIES_FILE_PATH)
    @JvmField val CONSOLE_FONT_FILE_PATH = "$CONSOLE_DATA_HOME_DIR_PATH/font.ttf"
    @JvmField val CONSOLE_FONT_FILE = File(CONSOLE_FONT_FILE_PATH)

    @JvmField val CONSOLE_CRASH_LOG_FILE_PATH = "$CONSOLE_HOME_DIR_PATH/crash_log.md"
    @JvmField val CONSOLE_CRASH_LOG_BACKUP_FILE_PATH = "$CONSOLE_HOME_DIR_PATH/crash_log_backup.md"

    /*
     * Console app plugin specific paths.
     */

    @JvmField val CONSOLE_BOOT_SCRIPTS_DIR_PATH = "$CONSOLE_DATA_HOME_DIR_PATH/boot"
    @JvmField val CONSOLE_BOOT_SCRIPTS_DIR = File(CONSOLE_BOOT_SCRIPTS_DIR_PATH)

    @JvmField val CONSOLE_SHORTCUT_SCRIPTS_DIR_PATH = "$CONSOLE_HOME_DIR_PATH/.shortcuts"
    @JvmField val CONSOLE_SHORTCUT_SCRIPTS_DIR = File(CONSOLE_SHORTCUT_SCRIPTS_DIR_PATH)

    @JvmField val CONSOLE_SHORTCUT_TASKS_SCRIPTS_DIR_BASENAME = "tasks"
    @JvmField val CONSOLE_SHORTCUT_TASKS_SCRIPTS_DIR_PATH = "$CONSOLE_SHORTCUT_SCRIPTS_DIR_PATH/$CONSOLE_SHORTCUT_TASKS_SCRIPTS_DIR_BASENAME"
    @JvmField val CONSOLE_SHORTCUT_TASKS_SCRIPTS_DIR = File(CONSOLE_SHORTCUT_TASKS_SCRIPTS_DIR_PATH)

    @JvmField val CONSOLE_SHORTCUT_SCRIPT_ICONS_DIR_BASENAME = "icons"
    @JvmField val CONSOLE_SHORTCUT_SCRIPT_ICONS_DIR_PATH = "$CONSOLE_SHORTCUT_SCRIPTS_DIR_PATH/$CONSOLE_SHORTCUT_SCRIPT_ICONS_DIR_BASENAME"
    @JvmField val CONSOLE_SHORTCUT_SCRIPT_ICONS_DIR = File(CONSOLE_SHORTCUT_SCRIPT_ICONS_DIR_PATH)

    @JvmField val CONSOLE_TASKER_SCRIPTS_DIR_PATH = "$CONSOLE_DATA_HOME_DIR_PATH/tasker"
    @JvmField val CONSOLE_TASKER_SCRIPTS_DIR = File(CONSOLE_TASKER_SCRIPTS_DIR_PATH)

    /*
     * Console app and plugins notification variables.
     */

    @JvmField val CONSOLE_APP_NOTIFICATION_CHANNEL_ID = "console_notification_channel"
    @JvmField val CONSOLE_APP_NOTIFICATION_CHANNEL_NAME = "$CONSOLE_APP_NAME App"
    const val CONSOLE_APP_NOTIFICATION_ID = 1337

    @JvmField val CONSOLE_RUN_COMMAND_NOTIFICATION_CHANNEL_ID = "console_run_command_notification_channel"
    @JvmField val CONSOLE_RUN_COMMAND_NOTIFICATION_CHANNEL_NAME = "$CONSOLE_APP_NAME RunCommandService"
    const val CONSOLE_RUN_COMMAND_NOTIFICATION_ID = 1338

    @JvmField val CONSOLE_PLUGIN_COMMAND_ERRORS_NOTIFICATION_CHANNEL_ID = "console_plugin_command_errors_notification_channel"
    @JvmField val CONSOLE_PLUGIN_COMMAND_ERRORS_NOTIFICATION_CHANNEL_NAME = "$CONSOLE_APP_NAME Plugin Commands Errors"

    @JvmField val CONSOLE_CRASH_REPORTS_NOTIFICATION_CHANNEL_ID = "console_crash_reports_notification_channel"
    @JvmField val CONSOLE_CRASH_REPORTS_NOTIFICATION_CHANNEL_NAME = "$CONSOLE_APP_NAME Crash Reports"

    @JvmField val CONSOLE_FLOAT_APP_NOTIFICATION_CHANNEL_ID = "console_float_notification_channel"
    @JvmField val CONSOLE_FLOAT_APP_NOTIFICATION_CHANNEL_NAME = "$CONSOLE_FLOAT_APP_NAME App"
    const val CONSOLE_FLOAT_APP_NOTIFICATION_ID = 1339

    /*
     * Console app and plugins miscellaneous variables.
     */

    @JvmField val PERMISSION_RUN_COMMAND = "$CONSOLE_PACKAGE_NAME.permission.RUN_COMMAND"
    @JvmField val PROP_ALLOW_EXTERNAL_APPS = "allow-external-apps"
    @JvmField val PROP_DEFAULT_VALUE_ALLOW_EXTERNAL_APPS = "false"

    @JvmField val BROADCAST_CONSOLE_OPENED = "$CONSOLE_PACKAGE_NAME.app.OPENED"
    @JvmField val CONSOLE_FILE_SHARE_URI_AUTHORITY = "$CONSOLE_PACKAGE_NAME.files"

    @JvmField val COMMA_NORMAL = ","
    @JvmField val COMMA_ALTERNATIVE = "‚"

    @JvmField val CONSOLE_ENV_PREFIX_ROOT = "CONSOLE"

    /**
     * Console app constants.
     */
    object CONSOLE_APP {
        @JvmField val APPS_DIR_PATH = "$CONSOLE_APPS_DIR_PATH/$CONSOLE_PACKAGE_NAME"

        @JvmField val BUILD_CONFIG_CLASS_NAME = "$CONSOLE_PACKAGE_NAME.BuildConfig"
        @JvmField val FILE_SHARE_RECEIVER_ACTIVITY_CLASS_NAME = "$CONSOLE_PACKAGE_NAME.app.api.file.FileShareReceiverActivity"
        @JvmField val FILE_VIEW_RECEIVER_ACTIVITY_CLASS_NAME = "$CONSOLE_PACKAGE_NAME.app.api.file.FileViewReceiverActivity"

        @JvmField val CONSOLE_ACTIVITY_NAME = "$CONSOLE_PACKAGE_NAME.app.ConsoleActivity"

        /**
         * Console app core activity.
         */
        object CONSOLE_ACTIVITY {
            @JvmField val EXTRA_FAILSAFE_SESSION = "$CONSOLE_PACKAGE_NAME.app.failsafe_session"
            @JvmField val ACTION_NOTIFY_APP_CRASH = "$CONSOLE_PACKAGE_NAME.app.notify_app_crash"
            @JvmField val ACTION_RELOAD_STYLE = "$CONSOLE_PACKAGE_NAME.app.reload_style"
            @Deprecated("Deprecated in original Java code")
            @JvmField val EXTRA_RELOAD_STYLE = "$CONSOLE_PACKAGE_NAME.app.reload_style"
            @JvmField val EXTRA_RECREATE_ACTIVITY = "$CONSOLE_ACTIVITY_NAME.EXTRA_RECREATE_ACTIVITY"
            @JvmField val ACTION_REQUEST_PERMISSIONS = "$CONSOLE_PACKAGE_NAME.app.request_storage_permissions"
        }

        @JvmField val CONSOLE_SETTINGS_ACTIVITY_NAME = "$CONSOLE_PACKAGE_NAME.app.activities.SettingsActivity"
        @JvmField val CONSOLE_SERVICE_NAME = "$CONSOLE_PACKAGE_NAME.app.ConsoleService"

        /**
         * Console app core service.
         */
        object CONSOLE_SERVICE {
            @JvmField val ACTION_STOP_SERVICE = "$CONSOLE_PACKAGE_NAME.service_stop"
            @JvmField val ACTION_WAKE_LOCK = "$CONSOLE_PACKAGE_NAME.service_wake_lock"
            @JvmField val ACTION_WAKE_UNLOCK = "$CONSOLE_PACKAGE_NAME.service_wake_unlock"
            @JvmField val ACTION_SERVICE_EXECUTE = "$CONSOLE_PACKAGE_NAME.service_execute"

            @JvmField val URI_SCHEME_SERVICE_EXECUTE = "$CONSOLE_PACKAGE_NAME.file"
            @JvmField val EXTRA_ARGUMENTS = "$CONSOLE_PACKAGE_NAME.execute.arguments"
            @JvmField val EXTRA_STDIN = "$CONSOLE_PACKAGE_NAME.execute.stdin"
            @JvmField val EXTRA_WORKDIR = "$CONSOLE_PACKAGE_NAME.execute.cwd"
            @Deprecated("Use EXTRA_RUNNER instead")
            @JvmField val EXTRA_BACKGROUND = "$CONSOLE_PACKAGE_NAME.execute.background"
            @JvmField val EXTRA_RUNNER = "$CONSOLE_PACKAGE_NAME.execute.runner"
            @JvmField val EXTRA_BACKGROUND_CUSTOM_LOG_LEVEL = "$CONSOLE_PACKAGE_NAME.execute.background_custom_log_level"
            @JvmField val EXTRA_SESSION_ACTION = "$CONSOLE_PACKAGE_NAME.execute.session_action"
            @JvmField val EXTRA_SHELL_NAME = "$CONSOLE_PACKAGE_NAME.execute.shell_name"
            @JvmField val EXTRA_SHELL_CREATE_MODE = "$CONSOLE_PACKAGE_NAME.execute.shell_create_mode"
            @JvmField val EXTRA_COMMAND_LABEL = "$CONSOLE_PACKAGE_NAME.execute.command_label"
            @JvmField val EXTRA_COMMAND_DESCRIPTION = "$CONSOLE_PACKAGE_NAME.execute.command_description"
            @JvmField val EXTRA_COMMAND_HELP = "$CONSOLE_PACKAGE_NAME.execute.command_help"
            @JvmField val EXTRA_PLUGIN_API_HELP = "$CONSOLE_PACKAGE_NAME.execute.plugin_api_help"
            @JvmField val EXTRA_PENDING_INTENT = "pendingIntent"
            @JvmField val EXTRA_RESULT_DIRECTORY = "$CONSOLE_PACKAGE_NAME.execute.result_directory"
            @JvmField val EXTRA_RESULT_SINGLE_FILE = "$CONSOLE_PACKAGE_NAME.execute.result_single_file"
            @JvmField val EXTRA_RESULT_FILE_BASENAME = "$CONSOLE_PACKAGE_NAME.execute.result_file_basename"
            @JvmField val EXTRA_RESULT_FILE_OUTPUT_FORMAT = "$CONSOLE_PACKAGE_NAME.execute.result_file_output_format"
            @JvmField val EXTRA_RESULT_FILE_ERROR_FORMAT = "$CONSOLE_PACKAGE_NAME.execute.result_file_error_format"
            @JvmField val EXTRA_RESULT_FILES_SUFFIX = "$CONSOLE_PACKAGE_NAME.execute.result_files_suffix"

            const val VALUE_EXTRA_SESSION_ACTION_SWITCH_TO_NEW_SESSION_AND_OPEN_ACTIVITY = 0
            const val VALUE_EXTRA_SESSION_ACTION_KEEP_CURRENT_SESSION_AND_OPEN_ACTIVITY = 1
            const val VALUE_EXTRA_SESSION_ACTION_SWITCH_TO_NEW_SESSION_AND_DONT_OPEN_ACTIVITY = 2
            const val VALUE_EXTRA_SESSION_ACTION_KEEP_CURRENT_SESSION_AND_DONT_OPEN_ACTIVITY = 3

            const val MIN_VALUE_EXTRA_SESSION_ACTION = VALUE_EXTRA_SESSION_ACTION_SWITCH_TO_NEW_SESSION_AND_OPEN_ACTIVITY
            const val MAX_VALUE_EXTRA_SESSION_ACTION = VALUE_EXTRA_SESSION_ACTION_KEEP_CURRENT_SESSION_AND_DONT_OPEN_ACTIVITY

            @JvmField val EXTRA_PLUGIN_RESULT_BUNDLE = "result"
            @JvmField val EXTRA_PLUGIN_RESULT_BUNDLE_STDOUT = "stdout"
            @JvmField val EXTRA_PLUGIN_RESULT_BUNDLE_STDOUT_ORIGINAL_LENGTH = "stdout_original_length"
            @JvmField val EXTRA_PLUGIN_RESULT_BUNDLE_STDERR = "stderr"
            @JvmField val EXTRA_PLUGIN_RESULT_BUNDLE_STDERR_ORIGINAL_LENGTH = "stderr_original_length"
            @JvmField val EXTRA_PLUGIN_RESULT_BUNDLE_EXIT_CODE = "exitCode"
            @JvmField val EXTRA_PLUGIN_RESULT_BUNDLE_ERR = "err"
            @JvmField val EXTRA_PLUGIN_RESULT_BUNDLE_ERRMSG = "errmsg"
        }

        @JvmField val RUN_COMMAND_SERVICE_NAME = "$CONSOLE_PACKAGE_NAME.app.RunCommandService"

        /**
         * Console app run command service.
         */
        object RUN_COMMAND_SERVICE {
            @JvmField val RUN_COMMAND_API_HELP_URL = "$CONSOLE_GITHUB_WIKI_REPO_URL/RUN_COMMAND-Intent"

            @JvmField val ACTION_RUN_COMMAND = "$CONSOLE_PACKAGE_NAME.RUN_COMMAND"
            @JvmField val EXTRA_COMMAND_PATH = "$CONSOLE_PACKAGE_NAME.RUN_COMMAND_PATH"
            @JvmField val EXTRA_ARGUMENTS = "$CONSOLE_PACKAGE_NAME.RUN_COMMAND_ARGUMENTS"
            @JvmField val EXTRA_REPLACE_COMMA_ALTERNATIVE_CHARS_IN_ARGUMENTS = "$CONSOLE_PACKAGE_NAME.RUN_COMMAND_REPLACE_COMMA_ALTERNATIVE_CHARS_IN_ARGUMENTS"
            @JvmField val EXTRA_COMMA_ALTERNATIVE_CHARS_IN_ARGUMENTS = "$CONSOLE_PACKAGE_NAME.RUN_COMMAND_COMMA_ALTERNATIVE_CHARS_IN_ARGUMENTS"
            @JvmField val EXTRA_STDIN = "$CONSOLE_PACKAGE_NAME.RUN_COMMAND_STDIN"
            @JvmField val EXTRA_WORKDIR = "$CONSOLE_PACKAGE_NAME.RUN_COMMAND_WORKDIR"
            @Deprecated("Use EXTRA_RUNNER instead")
            @JvmField val EXTRA_BACKGROUND = "$CONSOLE_PACKAGE_NAME.RUN_COMMAND_BACKGROUND"
            @JvmField val EXTRA_RUNNER = "$CONSOLE_PACKAGE_NAME.RUN_COMMAND_RUNNER"
            @JvmField val EXTRA_BACKGROUND_CUSTOM_LOG_LEVEL = "$CONSOLE_PACKAGE_NAME.RUN_COMMAND_BACKGROUND_CUSTOM_LOG_LEVEL"
            @JvmField val EXTRA_SESSION_ACTION = "$CONSOLE_PACKAGE_NAME.RUN_COMMAND_SESSION_ACTION"
            @JvmField val EXTRA_SHELL_NAME = "$CONSOLE_PACKAGE_NAME.RUN_COMMAND_SHELL_NAME"
            @JvmField val EXTRA_SHELL_CREATE_MODE = "$CONSOLE_PACKAGE_NAME.RUN_COMMAND_SHELL_CREATE_MODE"
            @JvmField val EXTRA_COMMAND_LABEL = "$CONSOLE_PACKAGE_NAME.RUN_COMMAND_COMMAND_LABEL"
            @JvmField val EXTRA_COMMAND_DESCRIPTION = "$CONSOLE_PACKAGE_NAME.RUN_COMMAND_COMMAND_DESCRIPTION"
            @JvmField val EXTRA_COMMAND_HELP = "$CONSOLE_PACKAGE_NAME.RUN_COMMAND_COMMAND_HELP"
            @JvmField val EXTRA_PENDING_INTENT = "$CONSOLE_PACKAGE_NAME.RUN_COMMAND_PENDING_INTENT"
            @JvmField val EXTRA_RESULT_DIRECTORY = "$CONSOLE_PACKAGE_NAME.RUN_COMMAND_RESULT_DIRECTORY"
            @JvmField val EXTRA_RESULT_SINGLE_FILE = "$CONSOLE_PACKAGE_NAME.RUN_COMMAND_RESULT_SINGLE_FILE"
            @JvmField val EXTRA_RESULT_FILE_BASENAME = "$CONSOLE_PACKAGE_NAME.RUN_COMMAND_RESULT_FILE_BASENAME"
            @JvmField val EXTRA_RESULT_FILE_OUTPUT_FORMAT = "$CONSOLE_PACKAGE_NAME.RUN_COMMAND_RESULT_FILE_OUTPUT_FORMAT"
            @JvmField val EXTRA_RESULT_FILE_ERROR_FORMAT = "$CONSOLE_PACKAGE_NAME.RUN_COMMAND_RESULT_FILE_ERROR_FORMAT"
            @JvmField val EXTRA_RESULT_FILES_SUFFIX = "$CONSOLE_PACKAGE_NAME.RUN_COMMAND_RESULT_FILES_SUFFIX"
        }
    }


    /**
     * Console:Boot app constants.
     */
    object CONSOLE_BOOT_APP {
        @JvmField val CONSOLE_BOOT_MAIN_ACTIVITY_NAME = "$CONSOLE_BOOT_PACKAGE_NAME.activities.ConsoleBootMainActivity"
        @JvmField val CONSOLE_BOOT_LAUNCHER_ACTIVITY_NAME = "$CONSOLE_BOOT_PACKAGE_NAME.activities.ConsoleBootLauncherActivity"
    }

    /**
     * Console:Float app constants.
     */
    object CONSOLE_FLOAT_APP {
        @JvmField val CONSOLE_FLOAT_ACTIVITY_NAME = "$CONSOLE_FLOAT_PACKAGE_NAME.ConsoleFloatActivity"
        @JvmField val CONSOLE_FLOAT_SERVICE_NAME = "$CONSOLE_FLOAT_PACKAGE_NAME.ConsoleFloatService"

        /**
         * Console:Float app core service.
         */
        object CONSOLE_FLOAT_SERVICE {
            @JvmField val ACTION_STOP_SERVICE = "$CONSOLE_FLOAT_PACKAGE_NAME.ACTION_STOP_SERVICE"
            @JvmField val ACTION_SHOW = "$CONSOLE_FLOAT_PACKAGE_NAME.ACTION_SHOW"
            @JvmField val ACTION_HIDE = "$CONSOLE_FLOAT_PACKAGE_NAME.ACTION_HIDE"
        }
    }

    /**
     * Console:Styling app constants.
     */
    object CONSOLE_STYLING_APP {
        @JvmField val CONSOLE_STYLING_ACTIVITY_NAME = "$CONSOLE_STYLING_PACKAGE_NAME.ConsoleStyleActivity"
        @JvmField val CONSOLE_STYLING_MAIN_ACTIVITY_NAME = "$CONSOLE_STYLING_PACKAGE_NAME.activities.ConsoleStylingMainActivity"
        @JvmField val CONSOLE_STYLING_LAUNCHER_ACTIVITY_NAME = "$CONSOLE_STYLING_PACKAGE_NAME.activities.ConsoleStylingLauncherActivity"
    }

    /**
     * Console:Tasker app constants.
     */
    object CONSOLE_TASKER_APP {
        @JvmField val CONSOLE_TASKER_MAIN_ACTIVITY_NAME = "$CONSOLE_TASKER_PACKAGE_NAME.activities.ConsoleTaskerMainActivity"
        @JvmField val CONSOLE_TASKER_LAUNCHER_ACTIVITY_NAME = "$CONSOLE_TASKER_PACKAGE_NAME.activities.ConsoleTaskerLauncherActivity"
    }

    /**
     * Console:Widget app constants.
     */
    object CONSOLE_WIDGET_APP {
        @JvmField val CONSOLE_WIDGET_MAIN_ACTIVITY_NAME = "$CONSOLE_WIDGET_PACKAGE_NAME.activities.ConsoleWidgetMainActivity"
        @JvmField val CONSOLE_WIDGET_LAUNCHER_ACTIVITY_NAME = "$CONSOLE_WIDGET_PACKAGE_NAME.activities.ConsoleWidgetLauncherActivity"

        @JvmField val EXTRA_TOKEN_NAME = "$CONSOLE_PACKAGE_NAME.shortcut.token"

        /**
         * Console:Widget app AppWidgetProvider class.
         */
        object CONSOLE_WIDGET_PROVIDER {
            @JvmField val ACTION_WIDGET_ITEM_CLICKED = "$CONSOLE_WIDGET_PACKAGE_NAME.ACTION_WIDGET_ITEM_CLICKED"
            @JvmField val ACTION_REFRESH_WIDGET = "$CONSOLE_WIDGET_PACKAGE_NAME.ACTION_REFRESH_WIDGET"
            @JvmField val EXTRA_FILE_CLICKED = "$CONSOLE_WIDGET_PACKAGE_NAME.EXTRA_FILE_CLICKED"
        }
    }
}
