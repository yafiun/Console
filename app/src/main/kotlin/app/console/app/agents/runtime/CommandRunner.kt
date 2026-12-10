package app.console.app.agents.runtime

import app.console.app.agents.models.CommandResult
import app.console.shared.logger.Logger
import app.console.shared.console.ConsoleConstants
import app.console.shared.console.shell.ConsoleProcess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Safe command execution for agents.
 * All subprocess calls go through this class.
 */
class CommandRunner(
    private val prefix: String = ConsoleConstants.CONSOLE_PREFIX_DIR_PATH,
    private val homeDir: String = ConsoleConstants.CONSOLE_HOME_DIR_PATH
) {
    companion object {
        private const val LOG_TAG = "CommandRunner"
        private const val DEFAULT_TIMEOUT_MS = 60_000L  // 1 minute default
    }
    
    /**
     * Run a command with timeout and capture output
     */
    suspend fun run(
        command: List<String>,
        workingDir: File? = null,
        env: Map<String, String> = emptyMap(),
        timeout: Long = DEFAULT_TIMEOUT_MS,
        captureStderr: Boolean = true
    ): CommandResult = withContext(Dispatchers.IO) {
        val startTime = System.currentTimeMillis()
        
        try {
            val containerWorkDir = when {
                workingDir == null -> "/home"
                workingDir.absolutePath.startsWith(homeDir) ->
                    "/home" + workingDir.absolutePath.removePrefix(homeDir)
                else -> workingDir.absolutePath
            }

            Logger.logDebug(LOG_TAG, "Running in Ubuntu: ${command.joinToString(" ")}")

            val process = ConsoleProcess.start(
                command = command,
                workingDir = containerWorkDir,
                extraEnv = env + mapOf("PREFIX" to "/usr", "CONSOLE_PREFIX" to "/usr"),
                mergeErrorStream = captureStderr
            )
            
            val result = withTimeoutOrNull(timeout) {
                val stdout = process.inputStream.bufferedReader().readText()
                val stderr = if (!captureStderr) {
                    process.errorStream.bufferedReader().readText()
                } else ""
                
                val exitCode = process.waitFor()
                val duration = System.currentTimeMillis() - startTime
                
                CommandResult(
                    exitCode = exitCode,
                    stdout = stdout,
                    stderr = stderr,
                    durationMs = duration
                )
            }
            
            if (result == null) {
                // Timeout - kill process
                process.destroyForcibly()
                val duration = System.currentTimeMillis() - startTime
                Logger.logWarn(LOG_TAG, "Command timed out after ${timeout}ms")
                CommandResult(
                    exitCode = -1,
                    stdout = "",
                    stderr = "Command timed out after ${timeout}ms",
                    durationMs = duration
                )
            } else {
                if (result.exitCode != 0) {
                    Logger.logDebug(LOG_TAG, "Command exited with code ${result.exitCode}")
                }
                result
            }
        } catch (e: Exception) {
            val duration = System.currentTimeMillis() - startTime
            Logger.logError(LOG_TAG, "Command failed: ${e.message}")
            CommandResult(
                exitCode = -1,
                stdout = "",
                stderr = "Exception: ${e.message}",
                durationMs = duration
            )
        }
    }
    
    /**
     * Run a shell command string
     */
    suspend fun runShell(
        command: String,
        workingDir: File? = null,
        env: Map<String, String> = emptyMap(),
        timeout: Long = DEFAULT_TIMEOUT_MS
    ): CommandResult {
        return run(
            command = listOf("/bin/bash", "-c", command),
            workingDir = workingDir,
            env = env,
            timeout = timeout
        )
    }
    
    /**
     * Check if a binary exists
     */
    fun binaryExists(name: String): Boolean {
        return File("$prefix/bin/$name").exists()
    }
    
    /**
     * Get the full path to a binary
     */
    fun getBinaryPath(name: String): String? {
        val path = File("$prefix/bin/$name")
        return if (path.exists()) path.absolutePath else null
    }
}
