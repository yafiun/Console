package app.console.app.backup

import android.content.Context
import app.console.shared.console.ConsoleConstants
import app.console.shared.console.shell.ConsoleProcess
import app.console.shared.logger.Logger
import java.io.File

/**
 * tar-based backup/restore for the Linux environment (root filesystem), matching the
 * behaviour of the Xed-Editor terminal backup: the installed Linux rootfs is archived
 * (excluding mounts, tmp and caches), and restoring replaces it while keeping app-side
 * scripts and the user's home outside the rootfs.
 */
object TerminalBackupEngine {

    data class Result(val success: Boolean, val message: String)

    private const val LOG_TAG = "TerminalBackupEngine"
    private const val HOST_TAR = "/system/bin/tar"

    private val EXCLUDED_PATHS = listOf(
        "dev", "proc", "sys", "tmp", "run",
        "var/cache", "var/tmp", "lost+found",
        "home", "root"
    )

    fun backup(context: Context, archive: File): Result {
        val root = File(ConsoleConstants.CONSOLE_PREFIX_DIR_PATH)
        if (!root.isDirectory) return Result(false, "Linux environment is missing")

        archive.parentFile?.mkdirs()
        if (archive.exists()) archive.delete()

        val tarArgs = mutableListOf(
            "-czf", archive.absolutePath,
            "--numeric-owner",
            "-C", root.absolutePath
        )
        EXCLUDED_PATHS.forEach { tarArgs.add("--exclude=$it") }
        tarArgs.add(".")

        // Try the host tar first; do not trust its exit code (toybox returns non-zero for
        // harmless "file changed" warnings), validate the produced archive instead.
        val (hostExit, hostOutput) = hostTar(tarArgs)
        if (isValidBackup(archive)) {
            return Result(true, "Linux environment backup created")
        }

        // Fallback: use the container's GNU tar, which handles large trees and hard links.
        val (gnuExit, gnuOutput) = containerTar(tarArgs)
        if (isValidBackup(archive)) {
            return Result(true, "Linux environment backup created")
        }

        archive.delete()
        val detail = (gnuOutput.ifBlank { hostOutput }).takeLast(600)
        Logger.logWarn(LOG_TAG, "Backup failed (host=$hostExit, gnu=$gnuExit): $detail")
        return Result(false, "Backup failed: $detail")
    }

    fun validate(context: Context, archive: File): Result {
        if (isValidBackup(archive)) {
            return Result(true, "Backup archive is valid")
        }
        return Result(false, "This archive is not a Linux environment backup")
    }

    private fun isValidBackup(archive: File): Boolean {
        if (!archive.isFile || archive.length() == 0L) return false

        var listing = hostTar(listOf("-tzf", archive.absolutePath)).second
        if (listing.isBlank()) {
            listing = containerTar(listOf("-tzf", archive.absolutePath)).second
        }
        if (listing.isBlank()) return false

        return listing.lineSequence().any { entry ->
            val name = entry.removePrefix("./")
            name == "etc/os-release" || name == "bin/bash" || name == "usr/bin/bash"
        }
    }

    /**
     * Extract to a staging directory first (with link2symlink emulation for filesystems that
     * do not support hard links), then swap it into place. This avoids leaving a broken
     * rootfs if extraction fails.
     */
    fun restore(context: Context, archive: File): Result {
        val staging = File(ConsoleConstants.CONSOLE_STAGING_PREFIX_DIR_PATH)
        staging.deleteRecursively()
        staging.mkdirs()

        val command = "cd '${staging.absolutePath}' && tar -xzf '${archive.absolutePath}'"
        val preload = File(ConsoleConstants.CONSOLE_NATIVE_LIB_DIR_PATH, "liblink2symlink.so")
        val processBuilder = ProcessBuilder("/system/bin/sh", "-c", command).redirectErrorStream(true)
        processBuilder.environment().apply {
            put("TMPDIR", context.cacheDir.absolutePath)
            if (preload.isFile) put("LD_PRELOAD", preload.absolutePath)
        }
        val process = processBuilder.start()
        var output = process.inputStream.bufferedReader().use { it.readText() }
        process.waitFor()

        if (!File(staging, "etc/os-release").exists()) {
            // Fallback: GNU tar inside the container (it emulates hard links).
            staging.deleteRecursively()
            staging.mkdirs()
            val (exit, gnuOutput) = containerTar(
                listOf("-xzf", archive.absolutePath, "--numeric-owner", "-C", staging.absolutePath)
            )
            output = gnuOutput
            if (exit != 0 && !File(staging, "etc/os-release").exists()) {
                staging.deleteRecursively()
                return Result(false, "Restore failed: ${output.takeLast(600)}")
            }
        }

        if (!File(staging, "etc/os-release").exists()) {
            staging.deleteRecursively()
            return Result(false, "Restore failed: archive did not contain a Linux environment")
        }

        val root = File(ConsoleConstants.CONSOLE_PREFIX_DIR_PATH)
        root.deleteRecursively()
        if (!staging.renameTo(root)) {
            staging.deleteRecursively()
            return Result(false, "Could not move restored environment into place")
        }

        // Recreate mount points that were excluded from the archive.
        EXCLUDED_PATHS.forEach { File(root, it).mkdirs() }

        // The install marker lives outside the rootfs; keep it present.
        runCatching {
            val marker = ConsoleConstants.CONSOLE_TERMINAL_INSTALL_MARKER
            marker.parentFile?.mkdirs()
            if (!marker.exists()) marker.writeText("")
        }

        return Result(true, "Linux environment restored")
    }

    private fun hostTar(args: List<String>): Pair<Int, String> {
        return try {
            val process = ProcessBuilder(HOST_TAR, *args.toTypedArray())
                .redirectErrorStream(true)
                .start()
            val output = process.inputStream.bufferedReader().use { it.readText() }
            process.waitFor() to output.trim()
        } catch (e: Exception) {
            Logger.logWarn(LOG_TAG, "host tar failed: ${e.message}")
            -1 to (e.message ?: "tar failed")
        }
    }

    private fun containerTar(args: List<String>): Pair<Int, String> {
        return try {
            ConsoleProcess.runCapture(command = listOf("tar") + args)
        } catch (e: Exception) {
            Logger.logWarn(LOG_TAG, "container tar failed: ${e.message}")
            -1 to (e.message ?: "tar failed")
        }
    }
}
