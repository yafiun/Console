package app.console.shared.tools

import android.content.Context
import app.console.shared.console.ConsoleConstants
import app.console.shared.console.shell.ConsoleProcess
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader

/**
 * Kotlin interface for invoking Console userland tools.
 * Uses paths from ConsoleConstants for consistency.
 */
object ConsoleTools {
    
    private val CONSOLE_PREFIX: String get() = ConsoleConstants.CONSOLE_PREFIX_DIR_PATH
    private val CONSOLE_BIN: String get() = ConsoleConstants.CONSOLE_BIN_PREFIX_DIR_PATH
    private val CONSOLE_HOME: String get() = ConsoleConstants.CONSOLE_HOME_DIR_PATH
    
    /**
     * Execute a console tool by name using ProcessBuilder
     */
    fun executeTool(toolName: String, args: List<String> = emptyList()): ToolResult {
        val toolPath = "$CONSOLE_BIN/$toolName"
        val toolFile = File(toolPath)
        
        if (!toolFile.exists()) {
            return ToolResult(
                success = false,
                exitCode = -1,
                stdout = "",
                stderr = "Tool not found: $toolPath"
            )
        }
        
        return try {
            val process = ConsoleProcess.start(
                command = listOf(toolName) + args,
                extraEnv = mapOf("PREFIX" to "/usr", "CONSOLE_PREFIX" to "/usr")
            )
            
            val stdout = BufferedReader(InputStreamReader(process.inputStream)).readText()
            val stderr = BufferedReader(InputStreamReader(process.errorStream)).readText()
            val exitCode = process.waitFor()
            
            ToolResult(
                success = exitCode == 0,
                exitCode = exitCode,
                stdout = stdout,
                stderr = stderr
            )
        } catch (e: Exception) {
            ToolResult(
                success = false,
                exitCode = -1,
                stdout = "",
                stderr = e.message ?: "Unknown error"
            )
        }
    }
    
    /**
     * console-info: Get system and Console information
     */
    fun info(): ToolResult {
        return executeTool("console-info", listOf("--no-set-clipboard"))
    }
    
    /**
     * console-setup-storage: Request storage permissions
     */
    fun setupStorage(): ToolResult {
        return executeTool("console-setup-storage")
    }
    
    /**
     * console-change-repo: Change package repository
     */
    fun changeRepo(): ToolResult {
        return executeTool("console-change-repo")
    }
    
    /**
     * console-open: Open a file or URL using Android intents
     */
    fun open(path: String, sendIntent: Boolean = false, chooser: Boolean = false): ToolResult {
        val args = mutableListOf(path)
        if (sendIntent) args.add("--send")
        if (chooser) args.add("--chooser")
        return executeTool("console-open", args)
    }
    
    /**
     * console-open-url: Open a URL in the default browser
     */
    fun openUrl(url: String): ToolResult {
        return executeTool("console-open-url", listOf(url))
    }
    
    /**
     * console-reload-settings: Reload Console settings
     */
    fun reloadSettings(): ToolResult {
        return executeTool("console-reload-settings")
    }
    
    /**
     * console-reset: Reset Console to default state
     */
    fun reset(): ToolResult {
        return executeTool("console-reset")
    }
    
    /**
     * console-wake-lock: Acquire wake lock
     */
    fun wakeLock(): ToolResult {
        return executeTool("console-wake-lock")
    }
    
    /**
     * console-wake-unlock: Release wake lock
     */
    fun wakeUnlock(): ToolResult {
        return executeTool("console-wake-unlock")
    }
    
    /**
     * console-fix-shebang: Fix script shebangs to use Console paths
     */
    fun fixShebang(file: String): ToolResult {
        return executeTool("console-fix-shebang", listOf(file))
    }
    
    /**
     * console-backup: Create backup of Console home directory
     */
    fun backup(outputPath: String): ToolResult {
        return executeTool("console-backup", listOf(outputPath))
    }
    
    /**
     * console-restore: Restore Console from backup
     */
    fun restore(backupPath: String): ToolResult {
        return executeTool("console-restore", listOf(backupPath))
    }
    
    /**
     * Check if a tool exists
     */
    fun isToolAvailable(toolName: String): Boolean {
        return File("$CONSOLE_BIN/$toolName").exists()
    }
    
    /**
     * Get all available console-* tools
     */
    fun getAvailableTools(): List<String> {
        val binDir = File(CONSOLE_BIN)
        if (!binDir.exists()) return emptyList()
        
        return binDir.listFiles()
            ?.filter { it.name.startsWith("console-") && it.canExecute() }
            ?.map { it.name }
            ?.sorted()
            ?: emptyList()
    }
    
    /**
     * Get Console prefix path
     */
    fun getPrefix(): String = CONSOLE_PREFIX
    
    /**
     * Get Console home path
     */
    fun getHome(): String = CONSOLE_HOME
}

/**
 * Result of executing a Console tool
 */
data class ToolResult(
    val success: Boolean,
    val exitCode: Int,
    val stdout: String,
    val stderr: String
) {
    override fun toString(): String {
        return if (success) stdout else "Error: $stderr (exit code: $exitCode)"
    }
}
