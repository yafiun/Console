package app.console.shared.console.shell

import app.console.shared.console.ConsoleConstants
import java.io.File

/**
 * Runs one-off commands inside the Ubuntu (proot) container.
 *
 * This is the Linux-native replacement for the legacy Android app shell: any command whose
 * executable lives inside the Ubuntu root filesystem is wrapped so it runs through proot,
 * while Android system commands (e.g. `/system/bin/...`) keep running on the host.
 */
object ConsoleProcess {

    private val SYSTEM_BINDINGS = listOf(
        "/apex", "/odm", "/product", "/system", "/system_ext", "/vendor",
        "/linkerconfig/ld.config.txt", "/linkerconfig/com.android.art/ld.config.txt",
        "/plat_property_contexts", "/property_contexts"
    )

    private val DATA_BINDINGS = listOf("/sdcard", "/storage", "/dev", "/data", "/proc", "/sys")

    fun linkerPath(): String =
        if (File("/system/bin/linker64").exists()) "/system/bin/linker64" else "/system/bin/linker"

    /** Is [path] inside the Ubuntu root filesystem (i.e. a Linux binary/script). */
    fun isGuestPath(path: String): Boolean {
        val root = ConsoleConstants.CONSOLE_PREFIX_DIR_PATH
        return path == root || path.startsWith("$root/")
    }

    /** Is the Ubuntu root filesystem + bundled proot runtime ready. */
    fun isReady(): Boolean {
        val native = ConsoleConstants.CONSOLE_NATIVE_LIB_DIR
        return File(ConsoleConstants.CONSOLE_TERMINAL_INSTALL_MARKER_PATH).isFile &&
            File(native, "libproot.so").isFile &&
            File(native, "libloader.so").isFile &&
            File(ConsoleConstants.CONSOLE_PREFIX_DIR_PATH, "bin/bash").exists()
    }

    /**
     * Build the host executable + argv that enters the container and runs [command].
     *
     * @return `(linkerPath, argv)` where `argv[0]` is the proot binary.
     */
    fun buildArgv(
        command: List<String>,
        workingDir: String? = "/home",
        extraEnv: Map<String, String> = emptyMap()
    ): Pair<String, Array<String>> {
        require(command.isNotEmpty()) { "command must not be empty" }

        val native = ConsoleConstants.CONSOLE_NATIVE_LIB_DIR
        val proot = File(native, "libproot.so")
        val loader = File(native, "libloader.so")
        check(proot.isFile && loader.isFile) {
            "proot runtime not installed; complete the bootstrap first"
        }

        ConsoleConstants.CONSOLE_TERMINAL_TMP_DIR.mkdirs()
        File(ConsoleConstants.CONSOLE_PREFIX_DIR_PATH, "tmp").mkdirs()

        val args = mutableListOf<String>()
        args.add(proot.absolutePath)
        args.add("--kill-on-exit")
        args.add("-0")
        args.add("--link2symlink")
        args.add("--sysvipc")
        args.add("-L")

        if (!workingDir.isNullOrBlank()) {
            args.add("-w"); args.add(workingDir)
        }

        for (path in SYSTEM_BINDINGS) {
            if (File(path).exists()) { args.add("-b"); args.add(path) }
        }
        for (path in DATA_BINDINGS) {
            if (File(path).exists()) { args.add("-b"); args.add(path) }
        }
        if (File("/dev/urandom").exists()) {
            args.add("-b"); args.add("/dev/urandom:/dev/random")
        }

        args.add("-b"); args.add("${ConsoleConstants.CONSOLE_HOME_DIR_PATH}:/home")
        args.add("-b"); args.add("${ConsoleConstants.CONSOLE_HOME_DIR_PATH}:/root")
        args.add("-b"); args.add(ConsoleConstants.CONSOLE_FILES_DIR_PATH)
        args.add("-b"); args.add("${ConsoleConstants.CONSOLE_PREFIX_DIR_PATH}/tmp:/dev/shm")

        if (File("/proc/self/fd").exists()) { args.add("-b"); args.add("/proc/self/fd:/dev/fd") }
        if (File("/proc/self/fd/0").exists()) { args.add("-b"); args.add("/proc/self/fd/0:/dev/stdin") }
        if (File("/proc/self/fd/1").exists()) { args.add("-b"); args.add("/proc/self/fd/1:/dev/stdout") }
        if (File("/proc/self/fd/2").exists()) { args.add("-b"); args.add("/proc/self/fd/2:/dev/stderr") }

        args.add("-r"); args.add(ConsoleConstants.CONSOLE_PREFIX_DIR_PATH)

        args.add("/usr/bin/env")
        args.add("-i")
        args.add("HOME=/home")
        args.add("USER=root")
        args.add("LOGNAME=root")
        args.add("SHELL=/bin/bash")
        args.add("TERM=xterm-256color")
        args.add("LANG=C.UTF-8")
        args.add("PATH=/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin")
        for ((key, value) in extraEnv) {
            args.add("$key=$value")
        }
        args.addAll(command)

        return linkerPath() to args.toTypedArray()
    }

    /**
     * Start [command] inside the container.
     *
     * @param command The argv of the guest command (e.g. `["/bin/bash", "-c", "..."]` or
     *                `["git", "status"]`). Bare names are resolved using the container PATH.
     * @param workingDir Container working directory (defaults to `/home`).
     * @param extraEnv Additional guest environment variables (applied by `env -i`).
     */
    fun start(
        command: List<String>,
        workingDir: String? = "/home",
        extraEnv: Map<String, String> = emptyMap(),
        mergeErrorStream: Boolean = false
    ): Process {
        val (linker, argv) = buildArgv(command, workingDir, extraEnv)

        val native = ConsoleConstants.CONSOLE_NATIVE_LIB_DIR
        val processBuilder = ProcessBuilder(linker, *argv)
        processBuilder.redirectErrorStream(mergeErrorStream)
        processBuilder.environment().apply {
            put("PROOT", File(native, "libproot.so").absolutePath)
            put("PROOT_LOADER", File(native, "libloader.so").absolutePath)
            val loader32 = File(native, "libloader32.so")
            if (loader32.isFile) put("PROOT_LOADER_32", loader32.absolutePath)
            put("PROOT_TMP_DIR", ConsoleConstants.CONSOLE_TERMINAL_TMP_DIR_PATH)
            put("NATIVE_LIB_DIR", native.absolutePath)
            put("LD_LIBRARY_PATH", native.absolutePath)
            put("TMPDIR", ConsoleConstants.CONSOLE_TERMINAL_TMP_DIR_PATH)
            put("TMP", ConsoleConstants.CONSOLE_TERMINAL_TMP_DIR_PATH)
            put("TEMP", ConsoleConstants.CONSOLE_TERMINAL_TMP_DIR_PATH)
            putAll(extraEnv)
        }
        return processBuilder.start()
    }

    /** Run [command] and return `(exitCode, combinedOutput)`. */
    fun runCapture(
        command: List<String>,
        workingDir: String? = "/home",
        extraEnv: Map<String, String> = emptyMap()
    ): Pair<Int, String> {
        val process = start(command, workingDir, extraEnv, mergeErrorStream = true)
        val output = process.inputStream.bufferedReader().use { it.readText() }
        val exit = process.waitFor()
        return exit to output.trim()
    }
}
