package app.console.app.terminal

import app.console.app.ConsoleService
import app.console.shared.console.terminal.ConsoleTerminalSessionClientBase
import app.console.terminal.TerminalSession

/**
 * The [app.console.terminal.TerminalSessionClient] implementation that may require
 * a [android.app.Service] for its interface methods.
 */
class ConsoleTerminalSessionServiceClient(
    private val service: ConsoleService
) : ConsoleTerminalSessionClientBase() {

    override fun setTerminalShellPid(session: TerminalSession, pid: Int) {
        val consoleSession = service.getConsoleSessionForTerminalSession(session)
        consoleSession?.executionCommand?.mPid = pid
    }

    companion object {
        private const val LOG_TAG = "ConsoleTerminalSessionServiceClient"
    }
}
