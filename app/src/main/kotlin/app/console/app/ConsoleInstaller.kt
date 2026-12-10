package app.console.app

import android.app.Activity
import android.content.Context
import android.os.Build
import android.os.Environment
import android.system.Os
import app.console.R
import app.console.shared.console.ConsoleConstants
import app.console.shared.logger.Logger
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Installs and maintains the Ubuntu (proot) environment used by Console.
 *
 * This mirrors the Xed-Editor approach:
 *  - `libproot.so`, its loaders and `liblink2symlink.so` are bundled as native libraries and
 *    executed through the Android linker (no runtime download of proot).
 *  - A stock Ubuntu base root filesystem is downloaded on first run and extracted *inside*
 *    proot (`-r /` with the Android `tar`) so hardlinks, symlinks and ownership are handled by
 *    proot. If that fails, a direct extraction with liblink2symlink is used as a fallback.
 *  - Host-side helper scripts (`init`, `sandbox`, `setup`, `utils`) live in
 *    [ConsoleConstants.CONSOLE_SCRIPTS_DIR_PATH] and are used to enter the container.
 */
object ConsoleInstaller {

    private const val LOG_TAG = "ConsoleInstaller"

    // Official Ubuntu upstream base images (not a GitHub mirror).
    private const val UBUNTU_BASE_URL = "https://cdimage.ubuntu.com/ubuntu-base/releases"
    private const val DOWNLOAD_ATTEMPTS = 3

    private data class ArchInfo(
        val ubuntuArch: String,
        val ubuntuVersion: String,
        val ubuntuSeries: String
    )

    private class DpkgInterruptedException(message: String) : IOException(message)

    /** Progress callback surface shared by the bootstrap dialog and the setup wizard. */
    interface BootstrapListener {
        fun onStatus(text: String)
        fun onLog(text: String)
        fun onProgress(value: Float)
        fun onDownload(downloadedBytes: Long, totalBytes: Long)
    }

    /**
     * Run the Ubuntu install on a background thread, reporting progress through [listener].
     * Callbacks may be invoked from a background thread.
     */
    @JvmStatic
    fun installBootstrap(
        context: Context,
        listener: BootstrapListener,
        onComplete: () -> Unit,
        onError: (String) -> Unit
    ) {
        Thread {
            try {
                performInstall(context, listener)
                onComplete()
            } catch (e: Exception) {
                Logger.logStackTraceWithMessage(LOG_TAG, "Ubuntu bootstrap installation failed", e)
                onError("${e.javaClass.simpleName}: ${e.message}")
            }
        }.start()
    }

    private fun performInstall(context: Context, listener: BootstrapListener) {
        ensureTerminalFiles(context)

        val arch = archInfo()
        Logger.logInfo(LOG_TAG, "Installing Ubuntu ${arch.ubuntuVersion} (${arch.ubuntuArch}).")

        listener.onLog("Preparing Ubuntu installation…")

        deleteRecursively(File(ConsoleConstants.CONSOLE_PREFIX_DIR_PATH))
        deleteRecursively(File(ConsoleConstants.CONSOLE_STAGING_PREFIX_DIR_PATH))
        deleteRecursively(File(ConsoleConstants.CONSOLE_SCRIPTS_DIR_PATH))
        deleteRecursively(ConsoleConstants.CONSOLE_TERMINAL_TMP_DIR)
        ConsoleConstants.CONSOLE_TERMINAL_INSTALL_MARKER.delete()
        ConsoleConstants.CONSOLE_TERMINAL_DEGRADED_MARKER.delete()

        ensureTerminalFiles(context)
        ConsoleConstants.CONSOLE_TERMINAL_TMP_DIR.mkdirs()

        val rootfsUrl = "$UBUNTU_BASE_URL/${arch.ubuntuSeries}/release/" +
            "ubuntu-base-${arch.ubuntuVersion}-base-${arch.ubuntuArch}.tar.gz"
        val archive = File(ConsoleConstants.CONSOLE_TERMINAL_TMP_DIR_PATH, "sandbox.tar.gz")
        archive.delete()

        listener.onStatus("Downloading Linux rootfs…")
        listener.onLog("Linux rootfs: ${arch.ubuntuArch} (${arch.ubuntuVersion})")
        downloadWithRetry(rootfsUrl, archive, listener, 0.02f, 0.60f)

        listener.onStatus("Extracting the Ubuntu container…")
        listener.onLog("Extracting root filesystem…")
        listener.onProgress(0.65f)
        runSetupScript(context, listener)
        listener.onProgress(0.97f)

        if (!isBootstrapInstalled(context)) {
            throw IOException("Ubuntu root filesystem is incomplete after setup")
        }

        runCatching {
            app.console.shared.console.shell.command.environment.ConsoleShellEnvironment
                .writeEnvironmentToFile(context)
        }

        listener.onStatus("Finishing setup…")
        listener.onLog("Installation complete.")
        listener.onProgress(1f)
    }

    /** Performs Ubuntu bootstrap setup if necessary, using the expressive dialog. */
    @JvmStatic
    fun setupBootstrapIfNeeded(activity: Activity, whenDone: Runnable) {
        ensureTerminalFiles(activity)

        if (isBootstrapInstalled(activity)) {
            whenDone.run()
            return
        }

        val dialog = BootstrapProgressDialog(activity)
        dialog.show()
        dialog.appendLog("Preparing Ubuntu installation…")

        val listener = object : BootstrapListener {
            override fun onStatus(text: String) = dialog.setStatus(text)
            override fun onLog(text: String) = dialog.appendLog(text)
            override fun onProgress(value: Float) = dialog.setProgress(value)
            override fun onDownload(downloadedBytes: Long, totalBytes: Long) =
                dialog.updateDownload(downloadedBytes, totalBytes)
        }

        installBootstrap(
            context = activity,
            listener = listener,
            onComplete = {
                activity.runOnUiThread {
                    runCatching { dialog.dismiss() }
                    whenDone.run()
                }
            },
            onError = { message ->
                activity.runOnUiThread {
                    dialog.appendLog("Error: $message")
                    dialog.showError(
                        title = activity.getString(R.string.bootstrap_error_title),
                        message = activity.getString(R.string.bootstrap_error_body) + "\n\n" + message.takeLast(2000),
                        retryLabel = activity.getString(R.string.bootstrap_error_try_again),
                        abortLabel = activity.getString(R.string.bootstrap_error_abort),
                        onRetry = {
                            dialog.dismiss()
                            deleteRecursively(File(ConsoleConstants.CONSOLE_PREFIX_DIR_PATH))
                            deleteRecursively(ConsoleConstants.CONSOLE_TERMINAL_TMP_DIR)
                            ConsoleConstants.CONSOLE_TERMINAL_INSTALL_MARKER.delete()
                            ConsoleConstants.CONSOLE_TERMINAL_DEGRADED_MARKER.delete()
                            setupBootstrapIfNeeded(activity, whenDone)
                        },
                        onAbort = {
                            dialog.dismiss()
                            activity.finish()
                        }
                    )
                }
            }
        )
    }

    /** Is a completed Ubuntu root filesystem and the bundled proot runtime present. */
    @JvmStatic
    fun isBootstrapInstalled(context: Context): Boolean {
        val nativeLibDir = File(context.applicationInfo.nativeLibraryDir)
        val proot = File(nativeLibDir, "libproot.so")
        val loader = File(nativeLibDir, "libloader.so")
        val bash = File(ConsoleConstants.CONSOLE_PREFIX_DIR_PATH, "bin/bash")

        return ConsoleConstants.CONSOLE_TERMINAL_INSTALL_MARKER.isFile &&
            proot.isFile && loader.isFile && bash.exists()
    }

    /** Remove proot runtime copies left in app-home storage by older versions. */
    private fun copyNativeLibraries(context: Context) {
        // proot and its loader now run from applicationInfo.nativeLibraryDir, where Android
        // allows execution in this app's SELinux context. Remove stale app-home copies from
        // older versions so nothing can accidentally execute them.
        val legacyDir = File(ConsoleConstants.CONSOLE_FILES_DIR_PATH, "native")
        listOf(
            "libproot.so", "libloader.so", "libloader32.so", "liblink2symlink.so",
            "libtalloc.so", "libtalloc.so.2", "libandroid-shmem.so"
        ).forEach { name -> runCatching { File(legacyDir, name).delete() } }
    }

    /** Are the one-time additional packages installed inside the Linux rootfs. */
    @JvmStatic
    fun isPackagesInstalled(context: Context): Boolean {
        return File(ConsoleConstants.CONSOLE_PREFIX_DIR_PATH, ".cache/.packages_ensured_v3").isFile
    }

    /** Is dpkg's journal non-empty, meaning a previous dpkg/apt run was interrupted. */
    private fun hasInterruptedDpkg(context: Context): Boolean {
        val updates = File(ConsoleConstants.CONSOLE_PREFIX_DIR_PATH, "var/lib/dpkg/updates")
        return updates.isDirectory && updates.listFiles()?.isNotEmpty() == true
    }

    /**
     * Ensure the one-time packages are installed before opening a terminal session.
     * This covers existing installs created before packages were installed during setup,
     * so the download never happens inside the terminal itself.
     */
    @JvmStatic
    fun ensurePackagesIfNeeded(activity: Activity, whenDone: Runnable) {
        ensureTerminalFiles(activity)
        if (!isBootstrapInstalled(activity) || isPackagesInstalled(activity)) {
            whenDone.run()
            return
        }

        val dialog = BootstrapProgressDialog(activity)
        dialog.show()
        dialog.setStatus("Installing additional packages…")
        dialog.appendLog("Installing additional packages…")

        val listener = object : BootstrapListener {
            override fun onStatus(text: String) = dialog.setStatus(text)
            override fun onLog(text: String) = dialog.appendLog(text)
            override fun onProgress(value: Float) = dialog.setProgress(value)
            override fun onDownload(downloadedBytes: Long, totalBytes: Long) = Unit
        }

        fun showError(error: Exception) {
            Logger.logStackTraceWithMessage(LOG_TAG, "Package installation failed", error)
            val message = "${error.javaClass.simpleName}: ${error.message}"
            activity.runOnUiThread {
                dialog.appendLog("Error: $message")
                dialog.showError(
                    title = activity.getString(R.string.bootstrap_error_title),
                    message = activity.getString(R.string.bootstrap_error_body) + "\n\n" + message.takeLast(2000),
                    retryLabel = activity.getString(R.string.bootstrap_error_try_again),
                    abortLabel = activity.getString(R.string.bootstrap_error_abort),
                    onRetry = {
                        dialog.dismiss()
                        ensurePackagesIfNeeded(activity, whenDone)
                    },
                    onAbort = {
                        dialog.dismiss()
                        whenDone.run()
                    }
                )
            }
        }

        Thread {
            try {
                if (hasInterruptedDpkg(activity)) {
                    listener.onStatus("Repairing Linux environment…")
                    listener.onLog("Detected an interrupted dpkg state; reinstalling the Linux root filesystem (your home is kept)…")
                    performInstall(activity, listener)
                    if (!isPackagesInstalled(activity)) {
                        throw IOException("Additional packages did not install after repair (network or dpkg problem)")
                    }
                } else {
                    runPackagesScript(activity, listener)
                }
                activity.runOnUiThread {
                    runCatching { dialog.dismiss() }
                    whenDone.run()
                }
            } catch (e: Exception) {
                if (e is DpkgInterruptedException) {
                    // The dpkg database is stuck. Rebuild a fresh Linux rootfs on top of the
                    // existing home directory, which reliably clears the interrupted state.
                    try {
                        listener.onStatus("Repairing Linux environment…")
                        listener.onLog("dpkg is in an interrupted state; reinstalling the Linux root filesystem (your home is kept)…")
                        performInstall(activity, listener)
                        activity.runOnUiThread {
                            runCatching { dialog.dismiss() }
                            whenDone.run()
                        }
                    } catch (repairError: Exception) {
                        showError(repairError)
                    }
                } else {
                    showError(e)
                }
            }
        }.start()
    }

    private fun runPackagesScript(context: Context, listener: BootstrapListener) {
        val script = File(ConsoleConstants.CONSOLE_SCRIPTS_DIR_PATH, "packages")
        if (!script.isFile) throw IOException("Package installer script is missing")

        val processBuilder = ProcessBuilder("/system/bin/sh", script.absolutePath)
            .redirectErrorStream(true)
        processBuilder.environment().putAll(buildTerminalEnvironment(context))

        val process = processBuilder.start()
        var progress = 0f
        var lastProgressUpdate = 0L
        val output = StringBuilder()
        listener.onProgress(0f)

        process.inputStream.bufferedReader().useLines { lines ->
            lines.forEach { line ->
                if (line.isNotBlank()) {
                    listener.onLog(line)
                    output.appendLine(line)
                    val now = System.currentTimeMillis()
                    if (now - lastProgressUpdate > 200 && progress < 0.94f) {
                        progress = (progress + (0.94f - progress) * 0.06f).coerceAtMost(0.94f)
                        listener.onProgress(progress)
                        lastProgressUpdate = now
                    }
                }
            }
        }
        val exit = process.waitFor()
        if (exit != 0) {
            val detail = output.toString().takeLast(1500)
            if (output.contains("dpkg", ignoreCase = true)) {
                throw DpkgInterruptedException("dpkg state error (exit $exit): $detail")
            }
            throw IOException("Package installation failed (exit $exit): $detail")
        }
        listener.onProgress(1f)
    }

    /**
     * Install only the additional packages (no rootfs download). If dpkg is broken,
     * rebuild the rootfs once (home is kept). Used by the wizard retry.
     */
    @JvmStatic
    fun installPackages(
        context: Context,
        listener: BootstrapListener,
        onComplete: () -> Unit,
        onError: (String) -> Unit
    ) {
        Thread {
            try {
                if (hasInterruptedDpkg(context)) {
                    listener.onStatus("Repairing Linux environment…")
                    listener.onLog("Detected an interrupted dpkg state; reinstalling the Linux root filesystem (your home is kept)…")
                    performInstall(context, listener)
                    if (!isPackagesInstalled(context)) {
                        throw IOException("Additional packages did not install after repair (network or dpkg problem)")
                    }
                } else {
                    runPackagesScript(context, listener)
                }
                onComplete()
            } catch (e: Exception) {
                onError("${e.javaClass.simpleName}: ${e.message}")
            }
        }.start()
    }

    /** Copy the host-side terminal scripts and create the `login` entry used for shell discovery. */
    @JvmStatic
    fun ensureTerminalFiles(context: Context) {
        try {
            copyNativeLibraries(context)

            val scriptsDir = File(ConsoleConstants.CONSOLE_SCRIPTS_DIR_PATH)
            scriptsDir.mkdirs()

            listOf("init", "sandbox", "setup", "utils", "console-device", "packages").forEach { name ->
                val target = File(scriptsDir, name)
                context.assets.open("terminal/$name.sh").use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                }
                target.setExecutable(true, false)
            }

            val login = File(ConsoleConstants.CONSOLE_TERMINAL_LOGIN_PATH)
            if (login.exists()) login.delete()
            if (!login.exists()) {
                Os.symlink("/system/bin/sh", login.absolutePath)
            }

            ConsoleConstants.CONSOLE_TERMINAL_TMP_DIR.mkdirs()

            // Install the Linux-native device helper into an existing Ubuntu rootfs.
            if (File(ConsoleConstants.CONSOLE_PREFIX_DIR_PATH, "etc/os-release").isFile) {
                val deviceHelper = File(ConsoleConstants.CONSOLE_PREFIX_DIR_PATH, "usr/local/bin/console-device")
                deviceHelper.parentFile?.mkdirs()
                context.assets.open("terminal/console-device.sh").use { input ->
                    deviceHelper.outputStream().use { output -> input.copyTo(output) }
                }
                Os.chmod(deviceHelper.absolutePath, 0x1ED)
            }
        } catch (e: Exception) {
            Logger.logWarn(LOG_TAG, "Failed to install terminal helper scripts: ${e.message}")
        }
    }

    /** Environment shared by the setup script and terminal sessions. */
    @JvmStatic
    fun buildTerminalEnvironment(context: Context): MutableMap<String, String> {
        copyNativeLibraries(context)
        val nativeLibDir = context.applicationInfo.nativeLibraryDir
        val privateDir = ConsoleConstants.CONSOLE_FILES_DIR_PATH
        val linker = if (File("/system/bin/linker64").exists()) {
            "/system/bin/linker64"
        } else {
            "/system/bin/linker"
        }

        val dns = getDeviceDnsServers(context).ifEmpty {
            listOf("8.8.8.8", "1.1.1.1", "9.9.9.9")
        }

        return mutableMapOf(
            "PROOT" to "$nativeLibDir/libproot.so",
            "PROOT_LOADER" to "$nativeLibDir/libloader.so",
            "PROOT_LOADER_32" to "$nativeLibDir/libloader32.so",
            "PROOT_TMP_DIR" to ConsoleConstants.CONSOLE_TERMINAL_TMP_DIR_PATH,
            "LINKER" to linker,
            "NATIVE_LIB_DIR" to nativeLibDir,
            "ROOTFS" to ConsoleConstants.CONSOLE_PREFIX_DIR_PATH,
            "HOST_HOME" to ConsoleConstants.CONSOLE_HOME_DIR_PATH,
            "SCRIPTS_DIR" to ConsoleConstants.CONSOLE_SCRIPTS_DIR_PATH,
            "PRIVATE_DIR" to privateDir,
            "TMP_DIR" to ConsoleConstants.CONSOLE_TERMINAL_TMP_DIR_PATH,
            "TMPDIR" to ConsoleConstants.CONSOLE_TERMINAL_TMP_DIR_PATH,
            "TMP" to ConsoleConstants.CONSOLE_TERMINAL_TMP_DIR_PATH,
            "TEMP" to ConsoleConstants.CONSOLE_TERMINAL_TMP_DIR_PATH,
            "WKDIR" to "/home",
            "TERM" to "xterm-256color",
            "LANG" to "C.UTF-8",
            "COLORTERM" to "truecolor",
            "DNS_SERVERS" to dns.joinToString(" "),
            "PATH" to "/system/bin:/system/xbin:/product/bin:$nativeLibDir",
        )
    }

    private fun runSetupScript(context: Context, listener: BootstrapListener) {
        val setupScript = ConsoleConstants.CONSOLE_TERMINAL_SETUP_SCRIPT_PATH
        if (!File(setupScript).isFile) {
            throw IOException("Terminal setup script is missing")
        }

        val processBuilder = ProcessBuilder("/system/bin/sh", setupScript)
            .redirectErrorStream(true)
        processBuilder.environment().putAll(buildTerminalEnvironment(context))

        val process = processBuilder.start()
        val tail = ArrayDeque<String>()
        val logFile = File(context.filesDir, ".terminal-setup.log")
        runCatching { logFile.parentFile?.mkdirs(); logFile.writeText("") }

        var progress = 0.65f
        var lastProgressUpdate = 0L
        listener.onProgress(progress)

        process.inputStream.bufferedReader().useLines { lines ->
            lines.forEach { rawLine ->
                val line = rawLine.trimEnd()

                // Progress/status markers emitted by setup.sh.
                if (line.startsWith("@@PROGRESS:")) {
                    line.removePrefix("@@PROGRESS:").trim().toFloatOrNull()?.let { value ->
                        progress = value.coerceIn(0f, 0.99f)
                        listener.onProgress(progress)
                    }
                    return@forEach
                }
                if (line.startsWith("@@STATUS:")) {
                    listener.onStatus(line.removePrefix("@@STATUS:").trim())
                    return@forEach
                }

                if (line.isNotBlank()) {
                    listener.onLog(line)
                    tail.addLast(line)
                    if (tail.size > 40) tail.removeFirst()
                    runCatching { logFile.appendText(line + "\n") }

                    // Creep the progress forward while output is flowing (e.g. apt install).
                    val now = System.currentTimeMillis()
                    if (now - lastProgressUpdate > 200 && progress < 0.94f) {
                        progress = (progress + (0.94f - progress) * 0.06f).coerceAtMost(0.94f)
                        listener.onProgress(progress)
                        lastProgressUpdate = now
                    }
                }
            }
        }
        val exit = process.waitFor()
        if (exit != 0) {
            throw IOException(
                "Linux setup failed (exit $exit):\n" + tail.joinToString("\n")
            )
        }
        listener.onProgress(0.95f)
    }

    private fun getDeviceDnsServers(context: Context): List<String> {
        return runCatching {
            val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE)
                as? android.net.ConnectivityManager ?: return emptyList()
            val network = connectivityManager.activeNetwork ?: return emptyList()
            connectivityManager.getLinkProperties(network)?.dnsServers
                ?.mapNotNull { it.hostAddress }
                ?.filter { it.isNotBlank() }
                ?: emptyList()
        }.getOrDefault(emptyList())
    }

    /** Kept for compatibility with the application startup path. */
    @JvmStatic
    fun ensureLoginScriptFixed(context: Context) {
        ensureTerminalFiles(context)
    }

    /** Ubuntu manages its own dpkg, so no wrapper is required. */
    @JvmStatic
    fun ensureDpkgWrapperInstalled(context: Context) {
        ensureTerminalFiles(context)
    }


    /** Set up ~/storage symlinks (also available inside the container through /storage). */
    @JvmStatic
    fun setupStorageSymlinks(context: Context) {
        val logTag = "console-storage"
        Logger.logInfo(logTag, "Setting up storage symlinks.")

        Thread {
            try {
                val storageDir = ConsoleConstants.CONSOLE_STORAGE_HOME_DIR
                deleteRecursively(storageDir, keepRoot = true)

                val sharedDir = Environment.getExternalStorageDirectory()
                Os.symlink(sharedDir.absolutePath, File(storageDir, "shared").absolutePath)
                symlinkPublic(storageDir, Environment.DIRECTORY_DOCUMENTS, "documents")
                symlinkPublic(storageDir, Environment.DIRECTORY_DOWNLOADS, "downloads")
                symlinkPublic(storageDir, Environment.DIRECTORY_DCIM, "dcim")
                symlinkPublic(storageDir, Environment.DIRECTORY_PICTURES, "pictures")
                symlinkPublic(storageDir, Environment.DIRECTORY_MUSIC, "music")
                symlinkPublic(storageDir, Environment.DIRECTORY_MOVIES, "movies")
                symlinkPublic(storageDir, Environment.DIRECTORY_PODCASTS, "podcasts")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    symlinkPublic(storageDir, Environment.DIRECTORY_AUDIOBOOKS, "audiobooks")
                }

                context.getExternalFilesDirs(null)?.forEachIndexed { index, dir ->
                    if (dir != null) {
                        Os.symlink(dir.absolutePath, File(storageDir, "external-$index").absolutePath)
                    }
                }
                @Suppress("DEPRECATION")
                context.externalMediaDirs?.forEachIndexed { index, dir ->
                    if (dir != null) {
                        Os.symlink(dir.absolutePath, File(storageDir, "media-$index").absolutePath)
                    }
                }
                Logger.logInfo(logTag, "Storage symlinks created successfully.")
            } catch (e: Exception) {
                Logger.logStackTraceWithMessage(logTag, "Setup Storage Error", e)
            }
        }.start()
    }

    private fun symlinkPublic(storageDir: File, publicDirectory: String, name: String) {
        val target = Environment.getExternalStoragePublicDirectory(publicDirectory)
        Os.symlink(target.absolutePath, File(storageDir, name).absolutePath)
    }

    private fun archInfo(): ArchInfo {
        val abi = Build.SUPPORTED_ABIS.firstOrNull() ?: Build.CPU_ABI ?: "arm64-v8a"
        return when {
            abi.contains("arm64") -> ArchInfo("arm64", "26.04.1", "26.04")
            abi.contains("armeabi") || abi.contains("armv7") || abi == "arm" ->
                ArchInfo("armhf", "26.04.1", "26.04")
            abi.contains("x86_64") -> ArchInfo("amd64", "26.04.1", "26.04")
            // Ubuntu 26.04 no longer publishes 32-bit x86 (i386) base images, so use the
            // last official i386 base image for x86 devices.
            abi.contains("x86") -> ArchInfo("i386", "18.04.5", "18.04")
            else -> ArchInfo("arm64", "26.04.1", "26.04")
        }
    }

    private fun downloadWithRetry(
        url: String,
        destination: File,
        listener: BootstrapListener,
        startProgress: Float,
        endProgress: Float
    ) {
        var lastError: Exception? = null
        for (attempt in 1..DOWNLOAD_ATTEMPTS) {
            try {
                download(url, destination, listener, startProgress, endProgress)
                return
            } catch (e: Exception) {
                lastError = e
                Logger.logWarn(LOG_TAG, "Download attempt $attempt failed for $url: ${e.message}")
                destination.delete()
                if (attempt < DOWNLOAD_ATTEMPTS) {
                    listener.onLog("Retrying download ($attempt/${DOWNLOAD_ATTEMPTS - 1})…")
                    runCatching { Thread.sleep(1500L * attempt) }
                }
            }
        }
        throw lastError ?: IOException("Failed to download $url")
    }

    private fun download(
        url: String,
        destination: File,
        listener: BootstrapListener,
        startProgress: Float,
        endProgress: Float
    ) {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Console-Installer/1.0")
        }

        try {
            connection.connect()
            val code = connection.responseCode
            if (code !in 200..299) {
                throw IOException("HTTP $code while downloading $url")
            }
            val total = connection.contentLengthLong
            destination.parentFile?.mkdirs()

            BufferedInputStream(connection.inputStream).use { input ->
                FileOutputStream(destination).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var downloaded = 0L
                    var lastUpdate = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read

                        val now = System.currentTimeMillis()
                        if (now - lastUpdate > 200) {
                            val fraction = if (total > 0) downloaded.toFloat() / total else 0f
                            listener.onProgress(startProgress + (endProgress - startProgress) * fraction)
                            listener.onDownload(downloaded, total)
                            lastUpdate = now
                        }
                    }
                }
            }
            listener.onProgress(endProgress)
        } finally {
            connection.disconnect()
        }
    }

    private fun deleteRecursively(file: File, keepRoot: Boolean = false) {
        try {
            if (file.isDirectory && !isSymbolicLink(file)) {
                file.listFiles()?.forEach { deleteRecursively(it) }
                if (!keepRoot) file.delete()
            } else {
                file.delete()
            }
        } catch (_: Exception) {
        }
    }

    private fun isSymbolicLink(file: File): Boolean {
        return runCatching { Os.lstat(file.absolutePath) }.getOrNull()?.let {
            (it.st_mode and android.system.OsConstants.S_IFMT) == android.system.OsConstants.S_IFLNK
        } ?: false
    }
}
