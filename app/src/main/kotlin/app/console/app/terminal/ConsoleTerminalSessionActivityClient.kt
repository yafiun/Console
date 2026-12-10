package app.console.app.terminal

import android.annotation.SuppressLint
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import android.graphics.Typeface
import android.media.AudioAttributes
import android.media.SoundPool
import android.text.TextUtils
import androidx.core.content.res.ResourcesCompat
import app.console.R
import app.console.app.ConsoleActivity
import app.console.app.ui.compose.theme.AppThemeState
import app.console.app.ui.compose.theme.TerminalThemeMapper
import app.console.app.ConsoleService
import app.console.shared.interact.ShareUtils
import app.console.shared.logger.Logger
import app.console.shared.console.ConsoleConstants
import app.console.shared.console.interact.TextInputDialogUtils
import app.console.shared.console.settings.properties.ConsolePropertyConstants
import app.console.shared.console.shell.command.runner.terminal.ConsoleSession
import app.console.shared.console.terminal.ConsoleTerminalSessionClientBase
import app.console.shared.console.terminal.io.BellHandler
import app.console.terminal.TerminalColors
import app.console.terminal.TerminalEmulator
import app.console.terminal.TerminalSession
import app.console.terminal.TextStyle
import java.io.File
import java.io.FileInputStream
import java.util.Properties

/** The [TerminalSessionClient] implementation that may require an [Activity] for its interface methods. */
class ConsoleTerminalSessionActivityClient(private val mActivity: ConsoleActivity) : ConsoleTerminalSessionClientBase() {

    private var mBellSoundPool: SoundPool? = null
    private var mBellSoundId: Int = 0

    /**
     * Should be called when mActivity.onCreate() is called
     */
    fun onCreate() {
        // Set terminal fonts and colors
        checkForFontAndColors()
    }

    /**
     * Should be called when mActivity.onStart() is called
     */
    fun onStart() {
        // The service has connected, but data may have changed since we were last in the foreground.
        if (mActivity.consoleService != null) {
            setCurrentSession(currentStoredSessionOrLast)
            consoleSessionListNotifyUpdated()
        }

        // The current terminal session may have changed while being away
        mActivity.terminalView.onScreenUpdated()
    }

    /**
     * Should be called when mActivity.onResume() is called
     */
    fun onResume() {
        loadBellSoundPool()
    }

    /**
     * Should be called when mActivity.onStop() is called
     */
    fun onStop() {
        setCurrentStoredSession()
        releaseBellSoundPool()
    }

    /**
     * Should be called when mActivity.reloadActivityStyling() is called
     */
    fun onReloadActivityStyling() {
        checkForFontAndColors()
    }

    override fun onTextChanged(changedSession: TerminalSession) {
        if (!mActivity.isVisible) return

        if (mActivity.currentSession === changedSession) mActivity.terminalView.onScreenUpdated()
    }

    override fun onTitleChanged(updatedSession: TerminalSession) {
        if (!mActivity.isVisible) return

        if (updatedSession !== mActivity.currentSession) {
            mActivity.showToast(toToastTitle(updatedSession), true)
        }

        consoleSessionListNotifyUpdated()
        mActivity.updateTerminalHeader()
    }

    override fun onSessionFinished(finishedSession: TerminalSession) {
        val service = mActivity.consoleService

        if (service == null || service.wantsToStop()) {
            mActivity.finishActivityIfNotFinishing()
            return
        }

        val index = service.getIndexOfSession(finishedSession)

        var isPluginExecutionCommandWithPendingResult = false
        val consoleSession = service.getConsoleSession(index)
        if (consoleSession != null) {
            isPluginExecutionCommandWithPendingResult = consoleSession.executionCommand.isPluginExecutionCommandWithPendingResult()
            if (isPluginExecutionCommandWithPendingResult)
                Logger.logVerbose(LOG_TAG, "The \"${finishedSession.mSessionName}\" session will be force finished automatically since result in pending.")
        }

        if (mActivity.isVisible && finishedSession !== mActivity.currentSession) {
            if (index >= 0)
                mActivity.showToast(toToastTitle(finishedSession) + " - exited", true)
        }

        if (mActivity.packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_LEANBACK)) {
            if (service.consoleSessionsSize > 1 || isPluginExecutionCommandWithPendingResult) {
                removeFinishedSession(finishedSession)
            }
        } else {
            if (finishedSession.exitStatus == 0 || finishedSession.exitStatus == 130 || isPluginExecutionCommandWithPendingResult) {
                removeFinishedSession(finishedSession)
            }
        }
    }

    override fun onCopyTextToClipboard(session: TerminalSession, text: String?) {
        if (!mActivity.isVisible) return

        ShareUtils.copyTextToClipboard(mActivity, text)
    }

    override fun onPasteTextFromClipboard(session: TerminalSession?) {
        if (!mActivity.isVisible) return

        val text = ShareUtils.getTextStringFromClipboardIfSet(mActivity, true)
        if (text != null)
            mActivity.terminalView.mEmulator?.paste(text)
    }

    override fun onBell(session: TerminalSession) {
        if (!mActivity.isVisible) return

        when (mActivity.properties?.getBellBehaviour()) {
            ConsolePropertyConstants.IVALUE_BELL_BEHAVIOUR_VIBRATE ->
                BellHandler.getInstance(mActivity).doBell()
            ConsolePropertyConstants.IVALUE_BELL_BEHAVIOUR_BEEP -> {
                loadBellSoundPool()
                mBellSoundPool?.play(mBellSoundId, 1f, 1f, 1, 0, 1f)
            }
            ConsolePropertyConstants.IVALUE_BELL_BEHAVIOUR_IGNORE -> {
                // Ignore the bell character.
            }
        }
    }

    override fun onColorsChanged(changedSession: TerminalSession) {
        if (mActivity.currentSession === changedSession)
            updateBackgroundColor()
    }

    override fun onTerminalCursorStateChange(enabled: Boolean) {
        if (enabled && !mActivity.isVisible) {
            Logger.logVerbose(LOG_TAG, "Ignoring call to start cursor blinking since activity is not visible")
            return
        }

        mActivity.terminalView.setTerminalCursorBlinkerState(enabled, false)
    }

    override fun setTerminalShellPid(terminalSession: TerminalSession, pid: Int) {
        val service = mActivity.consoleService ?: return

        val consoleSession = service.getConsoleSessionForTerminalSession(terminalSession)
        if (consoleSession != null)
            consoleSession.executionCommand.mPid = pid
    }

    /**
     * Should be called when mActivity.onResetTerminalSession() is called
     */
    fun onResetTerminalSession() {
        mActivity.terminalView.setTerminalCursorBlinkerState(true, true)
    }

    override fun getTerminalCursorStyle(): Int? {
        return when (mActivity.preferences?.getTerminalCursorStyle()) {
            "bar" -> TerminalEmulator.TERMINAL_CURSOR_STYLE_BAR
            "underline" -> TerminalEmulator.TERMINAL_CURSOR_STYLE_UNDERLINE
            "block" -> TerminalEmulator.TERMINAL_CURSOR_STYLE_BLOCK
            else -> mActivity.properties?.getTerminalCursorStyle()
        }
    }

    /** Load mBellSoundPool */
    @Synchronized
    private fun loadBellSoundPool() {
        if (mBellSoundPool == null) {
            mBellSoundPool = SoundPool.Builder().setMaxStreams(1).setAudioAttributes(
                AudioAttributes.Builder().setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).build()
            ).build()

            try {
                mBellSoundId = mBellSoundPool!!.load(mActivity, app.console.shared.R.raw.bell, 1)
            } catch (e: Exception) {
                Logger.logStackTraceWithMessage(LOG_TAG, "Failed to load bell sound pool", e)
            }
        }
    }

    /** Release mBellSoundPool resources */
    @Synchronized
    private fun releaseBellSoundPool() {
        mBellSoundPool?.release()
        mBellSoundPool = null
    }

    /** Try switching to session. */
    fun setCurrentSession(session: TerminalSession?) {
        if (session == null) return

        mActivity.terminalView.attachSession(session)

        checkAndScrollToSession(session)
        updateBackgroundColor()
        mActivity.updateTerminalHeader()
    }

    fun switchToSession(forward: Boolean) {
        val service = mActivity.consoleService ?: return

        val currentTerminalSession = mActivity.currentSession
        var index = service.getIndexOfSession(currentTerminalSession)
        val size = service.consoleSessionsSize
        if (forward) {
            if (++index >= size) index = 0
        } else {
            if (--index < 0) index = size - 1
        }

        val consoleSession = service.getConsoleSession(index)
        if (consoleSession != null)
            setCurrentSession(consoleSession.terminalSession)
    }

    fun switchToSession(index: Int) {
        val service = mActivity.consoleService ?: return

        val consoleSession = service.getConsoleSession(index)
        if (consoleSession != null)
            setCurrentSession(consoleSession.terminalSession)
    }

    @SuppressLint("InflateParams")
    fun renameSession(sessionToRename: TerminalSession?) {
        if (sessionToRename == null) return

        TextInputDialogUtils.textInput(mActivity, R.string.title_rename_session, sessionToRename.mSessionName,
            R.string.action_rename_session_confirm, { text ->
                renameSession(sessionToRename, text)
                consoleSessionListNotifyUpdated()
                mActivity.updateTerminalHeader()
            }, -1, null, -1, null, null)
    }

    private fun renameSession(sessionToRename: TerminalSession?, text: String?) {
        if (sessionToRename == null) return
        sessionToRename.mSessionName = text
        val service = mActivity.consoleService
        if (service != null) {
            val consoleSession = service.getConsoleSessionForTerminalSession(sessionToRename)
            if (consoleSession != null)
                consoleSession.executionCommand.shellName = text
        }
    }

    fun addNewSession(isFailSafe: Boolean, sessionName: String?) {
        val service = mActivity.consoleService ?: return

        if (service.consoleSessionsSize >= MAX_SESSIONS) {
            MaterialAlertDialogBuilder(mActivity).setTitle(R.string.title_max_terminals_reached)
                .setMessage(R.string.msg_max_terminals_reached)
                .setPositiveButton(android.R.string.ok, null).show()
        } else {
            val currentSession = mActivity.currentSession

            val workingDirectory = if (currentSession == null) {
                mActivity.properties?.getDefaultWorkingDirectory()
            } else {
                currentSession.getCwd()
            }

            val newConsoleSession = service.createConsoleSession(null, null, null, workingDirectory, isFailSafe, sessionName)
                ?: return

            val newTerminalSession = newConsoleSession.terminalSession
            setCurrentSession(newTerminalSession)

            mActivity.closeDrawer()
        }
    }

    /** Recreate the sessions saved on the last app stop, preserving cwd, names and active tab. */
    fun restoreSessionsFromSnapshot(): Boolean {
        val service = mActivity.consoleService ?: return false
        if (!service.isConsoleSessionsEmpty) return false

        val state = SessionSnapshotStore.load(mActivity) ?: return false
        var selected: TerminalSession? = null

        state.sessions.take(MAX_SESSIONS).forEachIndexed { index, snapshot ->
            val cwd = snapshot.cwd?.takeIf { File(it).isDirectory }
                ?: mActivity.properties?.getDefaultWorkingDirectory()
            val restored = service.createConsoleSession(
                null, null, null, cwd, false, snapshot.name
            ) ?: return@forEachIndexed

            if (index == state.activeIndex) selected = restored.terminalSession
        }

        if (selected == null) selected = service.lastConsoleSession?.terminalSession
        if (selected == null) return false

        setCurrentSession(selected)
        mActivity.closeDrawer()
        return true
    }

    fun setCurrentStoredSession() {
        val currentSession = mActivity.currentSession
        if (currentSession != null)
            mActivity.preferences?.setCurrentSession(currentSession.mHandle)
        else
            mActivity.preferences?.setCurrentSession(null)
    }

    /** The current session as stored or the last one if that does not exist. */
    val currentStoredSessionOrLast: TerminalSession?
        get() {
            val stored = currentStoredSession

            return if (stored != null) {
                stored
            } else {
                val service = mActivity.consoleService ?: return null
                val consoleSession = service.lastConsoleSession
                consoleSession?.terminalSession
            }
        }

    private val currentStoredSession: TerminalSession?
        get() {
            val sessionHandle = mActivity.preferences?.getCurrentSession() ?: return null

            val service = mActivity.consoleService ?: return null
            return service.getTerminalSessionForHandle(sessionHandle)
        }

    fun removeFinishedSession(finishedSession: TerminalSession) {
        val service = mActivity.consoleService ?: return

        val index = service.removeConsoleSession(finishedSession)

        val size = service.consoleSessionsSize
        if (size == 0) {
            mActivity.finishActivityIfNotFinishing()
        } else {
            val newIndex = if (index >= size) size - 1 else index
            val consoleSession = service.getConsoleSession(newIndex)
            if (consoleSession != null)
                setCurrentSession(consoleSession.terminalSession)
        }
    }

    fun consoleSessionListNotifyUpdated() {
        mActivity.consoleSessionListNotifyUpdated()
    }

    fun checkAndScrollToSession(session: TerminalSession) {
        // The sessions drawer is rendered by Compose and keeps its own scroll state.
    }

    fun toToastTitle(session: TerminalSession?): String? {
        val service = mActivity.consoleService ?: return null

        val indexOfSession = service.getIndexOfSession(session)
        if (indexOfSession < 0) return null
        val toastTitle = StringBuilder("[${indexOfSession + 1}]")
        if (!TextUtils.isEmpty(session?.mSessionName)) {
            toastTitle.append(" ").append(session?.mSessionName)
        }
        val title = session?.title
        if (!TextUtils.isEmpty(title)) {
            toastTitle.append(if (session?.mSessionName == null) " " else "\n")
            toastTitle.append(title)
        }
        return toastTitle.toString()
    }

    fun checkForFontAndColors() {
        try {
            val colorsFile: File = ConsoleConstants.CONSOLE_COLOR_PROPERTIES_FILE
            val fontFile: File = ConsoleConstants.CONSOLE_FONT_FILE

            val props = Properties()
            val appTheme = AppThemeState.get()
            if (AppThemeState.useOriginalTerminalColors()) {
                // Keep the original black terminal palette and ANSI defaults.
            } else if (appTheme != null) {
                props.putAll(TerminalThemeMapper.toProperties(appTheme))
            } else if (colorsFile.isFile) {
                FileInputStream(colorsFile).use { input ->
                    props.load(input)
                }
            }

            TerminalColors.COLOR_SCHEME.updateWith(props)
            val session = mActivity.currentSession
            session?.emulator?.mColors?.reset()
            updateBackgroundColor()

            val newTypeface = if (fontFile.exists() && fontFile.length() > 0) {
                Typeface.createFromFile(fontFile)
            } else {
                val fontResId = when (mActivity.preferences?.getTerminalFontFamily()) {
                    "jetbrains_mono" -> R.font.jetbrains_mono
                    "fira_code" -> R.font.fira_code
                    "source_code_pro" -> R.font.source_code_pro
                    else -> R.font.google_sans_code
                }
                ResourcesCompat.getFont(mActivity, fontResId) ?: Typeface.MONOSPACE
            }
            mActivity.terminalView.setTypeface(newTypeface)
            mActivity.terminalView.invalidate()
        } catch (e: Exception) {
            Logger.logStackTraceWithMessage(LOG_TAG, "Error in checkForFontAndColors()", e)
        }
    }

    fun updateBackgroundColor() {
        if (!mActivity.isVisible) return
        val session = mActivity.currentSession
        if (session != null && session.emulator != null) {
            mActivity.window.decorView.setBackgroundColor(
                session.emulator!!.mColors.mCurrentColors[TextStyle.COLOR_INDEX_BACKGROUND]
            )
        }
    }

    companion object {
        private const val MAX_SESSIONS = 8
        private const val LOG_TAG = "ConsoleTerminalSessionActivityClient"
    }
}
