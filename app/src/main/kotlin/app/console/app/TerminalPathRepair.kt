package app.console.app

import android.content.Context
import android.system.Os
import android.system.OsConstants
import app.console.shared.logger.Logger
import app.console.shared.console.ConsoleConstants
import java.io.File

/** One-time repair of app.console paths left by packages installed before the dpkg wrapper update. */
object TerminalPathRepair {

    private const val LOG_TAG = "TerminalPathRepair"
    private const val PREFS_NAME = "shell_path_repair"
    private const val KEY_DONE = "done_v1"
    private const val OLD = "/data/data/app.console"
    private const val NEW = "/data/data/app.console"
    private const val MAX_TEXT_FILE_SIZE = 2L * 1024L * 1024L

    fun repairOnce(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_DONE, false)) return

        Thread {
            runCatching {
                walk(File(ConsoleConstants.CONSOLE_PREFIX_DIR_PATH))
                walk(File(ConsoleConstants.CONSOLE_HOME_DIR_PATH))
                prefs.edit().putBoolean(KEY_DONE, true).apply()
            }.onFailure {
                Logger.logWarn(LOG_TAG, "Path repair failed: ${it.message}")
            }
        }.start()
    }

    private fun walk(file: File) {
        if (file.name == "storage") return

        if (isSymlink(file)) {
            val target = runCatching { Os.readlink(file.absolutePath) }.getOrNull() ?: return
            if (target.startsWith(OLD)) {
                val newTarget = NEW + target.removePrefix(OLD)
                runCatching {
                    file.delete()
                    Os.symlink(newTarget, file.absolutePath)
                    Logger.logInfo(LOG_TAG, "Fixed symlink ${file.absolutePath} -> $newTarget")
                }
            }
            return
        }

        if (file.isDirectory) {
            file.listFiles()?.forEach { walk(it) }
            return
        }

        if (!file.isFile || file.length() <= 0L || file.length() > MAX_TEXT_FILE_SIZE) return

        val path = file.absolutePath
        if (path.startsWith(ConsoleConstants.CONSOLE_PREFIX_DIR_PATH + "/var/lib/dpkg") ||
            path.startsWith(ConsoleConstants.CONSOLE_PREFIX_DIR_PATH + "/var/lib/apt/lists") ||
            path.startsWith(ConsoleConstants.CONSOLE_PREFIX_DIR_PATH + "/var/cache")
        ) {
            return
        }

        val bytes = runCatching { file.readBytes() }.getOrNull() ?: return
        val head = bytes.take(minOf(bytes.size, 8192))
        if (head.any { it == 0.toByte() }) return
        if (!bytes.containsOldPrefix()) return

        val text = bytes.toString(Charsets.UTF_8)
        val replaced = text.replace(OLD, NEW)
        if (replaced != text) {
            runCatching {
                file.writeText(replaced)
                Logger.logInfo(LOG_TAG, "Fixed paths in $path")
            }
        }
    }

    private fun ByteArray.containsOldPrefix(): Boolean {
        val prefix = OLD.toByteArray(Charsets.UTF_8)
        if (size < prefix.size) return false
        for (index in 0..(size - prefix.size)) {
            var matches = true
            for (offset in prefix.indices) {
                if (this[index + offset] != prefix[offset]) {
                    matches = false
                    break
                }
            }
            if (matches) return true
        }
        return false
    }

    private fun isSymlink(file: File): Boolean = runCatching {
        OsConstants.S_ISLNK(Os.lstat(file.absolutePath).st_mode)
    }.getOrDefault(false)
}
