package app.console.shared.console.shell.command.environment

import android.content.Context
import android.net.ConnectivityManager
import app.console.shared.errors.Error
import app.console.shared.file.FileUtils
import app.console.shared.logger.Logger
import app.console.shared.shell.command.environment.AndroidShellEnvironment
import app.console.shared.shell.command.environment.ShellEnvironmentUtils
import app.console.shared.console.ConsoleConstants
import app.console.shared.console.shell.ConsoleProcess
import app.console.shared.console.shell.ConsoleShellUtils
import app.console.shared.console.settings.preferences.ConsoleAppSharedPreferences
import java.io.File
import java.nio.charset.Charset

/**
 * Environment for Console.
 */
open class ConsoleShellEnvironment : AndroidShellEnvironment() {

    init {
        shellCommandShellEnvironment = ConsoleShellCommandShellEnvironment()
    }

    /** Get shell environment for Console. */
    override fun getEnvironment(currentPackageContext: Context, isFailSafe: Boolean): HashMap<String, String> {
        // Console environment builds upon the Android environment
        val environment = super.getEnvironment(currentPackageContext, isFailSafe)

        ConsoleAppShellEnvironment.getEnvironment(currentPackageContext)?.let {
            environment.putAll(it)
        }

        environment[ENV_HOME] = ConsoleConstants.CONSOLE_HOME_DIR_PATH
        environment[ENV_PREFIX] = ConsoleConstants.CONSOLE_PREFIX_DIR_PATH

        // If failsafe is not enabled, prepare the native proot runtime so the Ubuntu root
        // filesystem can be executed on Android without root. proot and its loaders are
        // bundled as native libraries and launched through the Android linker.
        if (!isFailSafe) {
            val nativeLibDir = currentPackageContext.applicationInfo.nativeLibraryDir
            val linker = if (File("/system/bin/linker64").exists()) {
                "/system/bin/linker64"
            } else {
                "/system/bin/linker"
            }

            environment[ENV_TMPDIR] = ConsoleConstants.CONSOLE_TERMINAL_TMP_DIR_PATH

            environment[ENV_PROOT_LOADER] = "$nativeLibDir/libloader.so"
            if (File("$nativeLibDir/libloader32.so").isFile) {
                environment[ENV_PROOT_LOADER_32] = "$nativeLibDir/libloader32.so"
            }
            environment[ENV_PROOT_TMP_DIR] = ConsoleConstants.CONSOLE_TERMINAL_TMP_DIR_PATH

            environment["PROOT"] = "$nativeLibDir/libproot.so"
            environment["LINKER"] = linker
            environment["NATIVE_LIB_DIR"] = nativeLibDir
            environment["ROOTFS"] = ConsoleConstants.CONSOLE_PREFIX_DIR_PATH
            environment["HOST_HOME"] = ConsoleConstants.CONSOLE_HOME_DIR_PATH
            environment["SCRIPTS_DIR"] = ConsoleConstants.CONSOLE_SCRIPTS_DIR_PATH
            environment["PRIVATE_DIR"] = ConsoleConstants.CONSOLE_FILES_DIR_PATH
            environment["TMP_DIR"] = ConsoleConstants.CONSOLE_TERMINAL_TMP_DIR_PATH
            environment["TMPDIR"] = ConsoleConstants.CONSOLE_TERMINAL_TMP_DIR_PATH
            environment["TMP"] = ConsoleConstants.CONSOLE_TERMINAL_TMP_DIR_PATH
            environment["TEMP"] = ConsoleConstants.CONSOLE_TERMINAL_TMP_DIR_PATH
            environment["WKDIR"] = "/home"
            environment["COLORTERM"] = "truecolor"
            environment["TERM"] = "xterm-256color"
            environment["LANG"] = "C.UTF-8"

            val dnsServers = getDeviceDnsServers(currentPackageContext)
            if (dnsServers.isNotEmpty()) {
                environment["CONSOLE_DNS_SERVERS"] = dnsServers.joinToString(" ")
            }

            File(ConsoleConstants.CONSOLE_TERMINAL_TMP_DIR_PATH).mkdirs()
        }


        return environment
    }

    override fun getDefaultWorkingDirectoryPath(): String {
        return ConsoleConstants.CONSOLE_HOME_DIR_PATH
    }

    override fun getDefaultBinPath(): String {
        // The terminal discovers its default shell by scanning this directory for known names.
        // A `login` symlink to /system/bin/sh is created during bootstrap; the sandbox script
        // is then launched instead of the raw shell.
        val scriptsDir = File(ConsoleConstants.CONSOLE_SCRIPTS_DIR_PATH)
        return if (scriptsDir.isDirectory) {
            ConsoleConstants.CONSOLE_SCRIPTS_DIR_PATH
        } else {
            ConsoleConstants.CONSOLE_BIN_PREFIX_DIR_PATH
        }
    }

    override fun setupShellCommandArguments(executable: String, arguments: Array<String>?): Array<String> {
        if (isSandboxLauncher(executable)) {
            return arrayOf("/system/bin/sh", ConsoleConstants.CONSOLE_TERMINAL_SANDBOX_SCRIPT_PATH)
        }

        // Any command that lives inside the Ubuntu root filesystem must run through proot.
        if (ConsoleProcess.isGuestPath(executable) && ConsoleProcess.isReady()) {
            val command = ArrayList<String>()
            command.add(executable)
            if (arguments != null) command.addAll(arguments)
            val (linker, argv) = ConsoleProcess.buildArgv(command)
            return arrayOf(linker) + argv
        }

        return ConsoleShellUtils.setupShellCommandArguments(executable, arguments)
    }

    private fun isSandboxLauncher(executable: String): Boolean {
        return executable == ConsoleConstants.CONSOLE_TERMINAL_LOGIN_PATH
    }

    private fun getDeviceDnsServers(context: Context): List<String> {
        return runCatching {
            val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return emptyList()
            val network = manager.activeNetwork ?: return emptyList()
            manager.getLinkProperties(network)?.dnsServers
                ?.mapNotNull { it.hostAddress }
                ?.filter { it.isNotBlank() }
                ?: emptyList()
        }.getOrDefault(emptyList())
    }

    companion object {
        private const val LOG_TAG = "ConsoleShellEnvironment"

        /** Environment variable for the console [ConsoleConstants.CONSOLE_PREFIX_DIR_PATH]. */
        const val ENV_PREFIX = "PREFIX"

        /** Environment variable for preloading shared libraries (used by the compat shim). */
        const val ENV_LD_PRELOAD = "LD_PRELOAD"
        
        /** Environment variable for dpkg administrative directory (database location). */
        const val ENV_DPKG_ADMINDIR = "DPKG_ADMINDIR"
        
        /** Environment variable for dpkg data directory. */
        const val ENV_DPKG_DATADIR = "DPKG_DATADIR"
        
        /** Environment variable for terminal info database location. */
        const val ENV_TERMINFO = "TERMINFO"
        
        /** Environment variable for SSL certificate bundle (used by curl, wget, openssl). */
        const val ENV_SSL_CERT_FILE = "SSL_CERT_FILE"
        
        /** Environment variable for curl CA bundle path. */
        const val ENV_CURL_CA_BUNDLE = "CURL_CA_BUNDLE"

        /** proot environment variables. */
        const val ENV_PROOT_LOADER = "PROOT_LOADER"
        const val ENV_PROOT_LOADER_32 = "PROOT_LOADER_32"
        const val ENV_PROOT_TMP_DIR = "PROOT_TMP_DIR"
        const val ENV_PROOT_L2S_DIR = "PROOT_L2S_DIR"
        const val ENV_PROOT_NO_SECCOMP = "PROOT_NO_SECCOMP"
        const val ENV_SECCOMP = "SECCOMP"

        /** Init [ConsoleShellEnvironment] constants and caches. */
        @JvmStatic
        @Synchronized
        fun init(currentPackageContext: Context) {
            ConsoleAppShellEnvironment.setConsoleAppEnvironment(currentPackageContext)
        }

        /** Write environment to file. */
        @JvmStatic
        @Synchronized
        fun writeEnvironmentToFile(currentPackageContext: Context) {
            val environmentMap = ConsoleShellEnvironment().getEnvironment(currentPackageContext, false)
            val environmentString = ShellEnvironmentUtils.convertEnvironmentToDotEnvFile(environmentMap)

            // Write environment string to temp file and then move to final location since otherwise
            // writing may happen while file is being sourced/read
            var error: Error? = FileUtils.writeTextToFile(
                "console.env.tmp", ConsoleConstants.CONSOLE_ENV_TEMP_FILE_PATH,
                Charset.defaultCharset(), environmentString, false
            )
            if (error != null) {
                Logger.logErrorExtended(LOG_TAG, error.toString())
                return
            }

            error = FileUtils.moveRegularFile(
                "console.env.tmp", ConsoleConstants.CONSOLE_ENV_TEMP_FILE_PATH,
                ConsoleConstants.CONSOLE_ENV_FILE_PATH, true
            )
            if (error != null) {
                Logger.logErrorExtended(LOG_TAG, error.toString())
            }
        }
    }
}
