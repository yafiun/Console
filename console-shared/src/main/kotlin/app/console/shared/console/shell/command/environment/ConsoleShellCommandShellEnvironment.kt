package app.console.shared.console.shell.command.environment

import android.content.Context
import app.console.shared.shell.command.ExecutionCommand
import app.console.shared.shell.command.environment.ShellCommandShellEnvironment
import app.console.shared.shell.command.environment.ShellEnvironmentUtils
import app.console.shared.console.settings.preferences.ConsoleAppSharedPreferences
import app.console.shared.console.shell.ConsoleShellManager

/**
 * Environment for Console [ExecutionCommand].
 */
class ConsoleShellCommandShellEnvironment : ShellCommandShellEnvironment() {

    /** Get shell environment containing info for Console [ExecutionCommand]. */
    override fun getEnvironment(
        currentPackageContext: Context,
        executionCommand: ExecutionCommand
    ): HashMap<String, String> {
        val environment = super.getEnvironment(currentPackageContext, executionCommand)

        val preferences = ConsoleAppSharedPreferences.build(currentPackageContext) ?: return environment

        when {
            ExecutionCommand.Runner.APP_SHELL.equalsRunner(executionCommand.runner) -> {
                ShellEnvironmentUtils.putToEnvIfSet(
                    environment,
                    ENV_SHELL_CMD__APP_SHELL_NUMBER_SINCE_BOOT,
                    preferences.getAndIncrementAppShellNumberSinceBoot().toString()
                )
                ShellEnvironmentUtils.putToEnvIfSet(
                    environment,
                    ENV_SHELL_CMD__APP_SHELL_NUMBER_SINCE_APP_START,
                    ConsoleShellManager.getAndIncrementAppShellNumberSinceAppStart().toString()
                )
            }
            ExecutionCommand.Runner.TERMINAL_SESSION.equalsRunner(executionCommand.runner) -> {
                ShellEnvironmentUtils.putToEnvIfSet(
                    environment,
                    ENV_SHELL_CMD__TERMINAL_SESSION_NUMBER_SINCE_BOOT,
                    preferences.getAndIncrementTerminalSessionNumberSinceBoot().toString()
                )
                ShellEnvironmentUtils.putToEnvIfSet(
                    environment,
                    ENV_SHELL_CMD__TERMINAL_SESSION_NUMBER_SINCE_APP_START,
                    ConsoleShellManager.getAndIncrementTerminalSessionNumberSinceAppStart().toString()
                )
            }
            else -> return environment
        }

        return environment
    }
}
