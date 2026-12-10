package app.console.shared.console.models

/**
 * User actions that can be performed in console-shared.
 */
enum class UserAction(val actionName: String) {
    CRASH_REPORT("crash report"),
    PLUGIN_EXECUTION_COMMAND("plugin execution command");

    // For Java interop
    fun getName(): String = actionName
}
