package app.console.app

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.net.wifi.WifiManager
import android.os.Binder
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import app.console.R
import app.console.app.event.SystemEventReceiver
import app.console.app.terminal.ConsoleTerminalSessionActivityClient
import app.console.app.terminal.ConsoleTerminalSessionServiceClient
import app.console.shared.android.PermissionUtils
import app.console.shared.data.DataUtils
import app.console.shared.data.IntentUtils
import app.console.shared.errors.Errno
import app.console.shared.logger.Logger
import app.console.shared.net.uri.UriUtils
import app.console.shared.notification.NotificationUtils
import app.console.shared.shell.ShellUtils
import app.console.shared.shell.command.ExecutionCommand
import app.console.shared.shell.command.ExecutionCommand.Runner
import app.console.shared.shell.command.ExecutionCommand.ShellCreateMode
import app.console.shared.shell.command.runner.app.AppShell
import app.console.shared.console.ConsoleConstants
import app.console.shared.console.ConsoleConstants.CONSOLE_APP.CONSOLE_ACTIVITY
import app.console.shared.console.ConsoleConstants.CONSOLE_APP.CONSOLE_SERVICE
import app.console.shared.console.plugins.ConsolePluginUtils
import app.console.shared.console.settings.preferences.ConsoleAppSharedPreferences
import app.console.shared.console.settings.properties.ConsoleAppSharedProperties
import app.console.shared.console.shell.ConsoleShellManager
import app.console.shared.console.shell.ConsoleShellUtils
import app.console.shared.console.shell.command.environment.ConsoleShellEnvironment
import app.console.shared.console.shell.command.runner.terminal.ConsoleSession
import app.console.shared.console.terminal.ConsoleTerminalSessionClientBase
import app.console.terminal.TerminalSession

/**
 * A service holding a list of [ConsoleSession] in [ConsoleShellManager.mConsoleSessions] and background [AppShell]
 * in [ConsoleShellManager.mConsoleTasks], showing a foreground notification while running so that it is not terminated.
 * The user interacts with the session through [ConsoleActivity], but this service may outlive
 * the activity when the user or the system disposes of the activity. In that case the user may
 * restart [ConsoleActivity] later to yet again access the sessions.
 *
 * In order to keep both terminal sessions and spawned processes (who may outlive the terminal sessions) alive as long
 * as wanted by the user this service is a foreground service, [Service.startForeground].
 *
 * Optionally may hold a wake and a wifi lock, in which case that is shown in the notification - see
 * [buildNotification].
 */
class ConsoleService : Service(), AppShell.AppShellClient, ConsoleSession.ConsoleSessionClient {

    /** This service is only bound from inside the same process and never uses IPC. */
    inner class LocalBinder : Binder() {
        val service: ConsoleService = this@ConsoleService
    }

    private val mBinder: IBinder = LocalBinder()
    private val mHandler = Handler(Looper.getMainLooper())

    /**
     * The full implementation of the [app.console.terminal.TerminalSessionClient] interface to be used by [TerminalSession]
     * that holds activity references for activity related functions.
     * Note that the service may often outlive the activity, so need to clear this reference.
     */
    private var mConsoleTerminalSessionActivityClient: ConsoleTerminalSessionActivityClient? = null

    /**
     * The basic implementation of the [app.console.terminal.TerminalSessionClient] interface to be used by [TerminalSession]
     * that does not hold activity references and only a service reference.
     */
    private val mConsoleTerminalSessionServiceClient = ConsoleTerminalSessionServiceClient(this)

    /** Console app shared properties manager, loaded from console.properties */
    private lateinit var mProperties: ConsoleAppSharedProperties

    /** Console app shell manager */
    private lateinit var mShellManager: ConsoleShellManager

    /** The wake lock and wifi lock are always acquired and released together. */
    private var mWakeLock: PowerManager.WakeLock? = null
    private var mWifiLock: WifiManager.WifiLock? = null

    /** If the user has executed the [CONSOLE_SERVICE.ACTION_STOP_SERVICE] intent. */
    var mWantsToStop = false

    override fun onCreate() {
        Logger.logVerbose(LOG_TAG, "onCreate")

        // Get Console app SharedProperties without loading from disk since ConsoleApplication handles
        // load and ConsoleActivity handles reloads
        val properties = ConsoleAppSharedProperties.getProperties()
        if (properties == null) {
            Logger.logError(LOG_TAG, "Failed to get ConsoleAppSharedProperties - properties is null")
            stopSelf()
            return
        }
        mProperties = properties
        
        val shellManager = ConsoleShellManager.getShellManager()
        if (shellManager == null) {
            Logger.logError(LOG_TAG, "Failed to get ConsoleShellManager - shellManager is null")
            stopSelf()
            return
        }
        mShellManager = shellManager

        runStartForeground()
        SystemEventReceiver.registerPackageUpdateEvents(this)
    }

    @SuppressLint("Wakelock")
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Logger.logDebug(LOG_TAG, "onStartCommand")

        // Run again in case service is already started and onCreate() is not called
        runStartForeground()

        var action: String? = null
        if (intent != null) {
            Logger.logVerboseExtended(LOG_TAG, "Intent Received:\n" + IntentUtils.getIntentString(intent))
            action = intent.action
        }

        if (action != null) {
            when (action) {
                CONSOLE_SERVICE.ACTION_STOP_SERVICE -> {
                    Logger.logDebug(LOG_TAG, "ACTION_STOP_SERVICE intent received")
                    actionStopService()
                }
                CONSOLE_SERVICE.ACTION_WAKE_LOCK -> {
                    Logger.logDebug(LOG_TAG, "ACTION_WAKE_LOCK intent received")
                    actionAcquireWakeLock()
                }
                CONSOLE_SERVICE.ACTION_WAKE_UNLOCK -> {
                    Logger.logDebug(LOG_TAG, "ACTION_WAKE_UNLOCK intent received")
                    actionReleaseWakeLock(true)
                }
                CONSOLE_SERVICE.ACTION_SERVICE_EXECUTE -> {
                    Logger.logDebug(LOG_TAG, "ACTION_SERVICE_EXECUTE intent received")
                    actionServiceExecute(intent!!)
                }
                else -> Logger.logError(LOG_TAG, "Invalid action: \"$action\"")
            }
        }

        // If this service really do get killed, there is no point restarting it automatically
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        Logger.logVerbose(LOG_TAG, "onDestroy")

        ConsoleShellUtils.clearConsoleTMPDIR(true)

        actionReleaseWakeLock(false)
        if (!mWantsToStop) killAllConsoleExecutionCommands()

        ConsoleShellManager.onAppExit(this)
        SystemEventReceiver.unregisterPackageUpdateEvents(this)

        runStopForeground()
    }

    override fun onBind(intent: Intent): IBinder {
        Logger.logVerbose(LOG_TAG, "onBind")
        return mBinder
    }

    override fun onUnbind(intent: Intent): Boolean {
        Logger.logVerbose(LOG_TAG, "onUnbind")

        // Since we cannot rely on ConsoleActivity.onDestroy() to always complete,
        // we unset clients here as well if it failed, so that we do not leave service and session
        // clients with references to the activity.
        if (mConsoleTerminalSessionActivityClient != null) unsetConsoleTerminalSessionClient()
        return false
    }

    /** Make service run in foreground mode. */
    private fun runStartForeground() {
        setupNotificationChannel()
        val notification = buildNotification()
        if (notification == null) {
            Logger.logError(LOG_TAG, "Failed to build notification - cannot start foreground service")
            stopSelf()
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            // Android 14+ requires foreground service type
            startForeground(
                ConsoleConstants.CONSOLE_APP_NOTIFICATION_ID, notification,
                android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(ConsoleConstants.CONSOLE_APP_NOTIFICATION_ID, notification)
        }
    }

    /** Make service leave foreground mode. */
    private fun runStopForeground() {
        stopForeground(true)
    }

    /** Request to stop service. */
    private fun requestStopService() {
        Logger.logDebug(LOG_TAG, "Requesting to stop service")
        runStopForeground()
        stopSelf()
    }

    /** Process action to stop service. */
    private fun actionStopService() {
        mWantsToStop = true
        killAllConsoleExecutionCommands()
        requestStopService()
    }

    /**
     * Kill all ConsoleSessions and ConsoleTasks by sending SIGKILL to their processes.
     *
     * For ConsoleSessions, all sessions will be killed, whether user manually exited Console or if
     * onDestroy() was directly called because of unintended shutdown.
     *
     * For ConsoleTasks, only tasks that were started by a plugin which expects the result
     * back via a pending intent will be killed.
     */
    @Synchronized
    private fun killAllConsoleExecutionCommands() {
        Logger.logDebug(
            LOG_TAG, "Killing ConsoleSessions=${mShellManager.mConsoleSessions.size}, " +
                "ConsoleTasks=${mShellManager.mConsoleTasks.size}, " +
                "PendingPluginExecutionCommands=${mShellManager.mPendingPluginExecutionCommands.size}"
        )

        val consoleSessions = ArrayList(mShellManager.mConsoleSessions)
        val consoleTasks = ArrayList(mShellManager.mConsoleTasks)
        val pendingPluginExecutionCommands = ArrayList(mShellManager.mPendingPluginExecutionCommands)

        for (session in consoleSessions) {
            val executionCommand = session.executionCommand
            val processResult = mWantsToStop || executionCommand.isPluginExecutionCommandWithPendingResult()
            session.killIfExecuting(this, processResult)
            if (!processResult) mShellManager.mConsoleSessions.remove(session)
        }

        for (task in consoleTasks) {
            val executionCommand = task.executionCommand
            if (executionCommand.isPluginExecutionCommandWithPendingResult()) {
                task.killIfExecuting(this, true)
            } else {
                mShellManager.mConsoleTasks.remove(task)
            }
        }

        for (executionCommand in pendingPluginExecutionCommands) {
            if (!executionCommand.shouldNotProcessResults() && executionCommand.isPluginExecutionCommandWithPendingResult()) {
                if (executionCommand.setStateFailed(
                        Errno.ERRNO_CANCELLED.getCode(),
                        getString(app.console.shared.R.string.error_execution_cancelled)
                    )
                ) {
                    ConsolePluginUtils.processPluginExecutionCommandResult(this, LOG_TAG, executionCommand)
                }
            }
        }
    }

    /** Process action to acquire Power and Wi-Fi WakeLocks. */
    @SuppressLint("WakelockTimeout", "BatteryLife")
    private fun actionAcquireWakeLock() {
        if (mWakeLock != null) {
            Logger.logDebug(LOG_TAG, "Ignoring acquiring WakeLocks since they are already held")
            return
        }

        Logger.logDebug(LOG_TAG, "Acquiring WakeLocks")

        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        mWakeLock = pm.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            ConsoleConstants.CONSOLE_APP_NAME.lowercase() + ":service-wakelock"
        )
        mWakeLock?.acquire()

        val wm = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        mWifiLock = wm.createWifiLock(
            WifiManager.WIFI_MODE_FULL_HIGH_PERF,
            ConsoleConstants.CONSOLE_APP_NAME.lowercase()
        )
        mWifiLock?.acquire()

        if (!PermissionUtils.checkIfBatteryOptimizationsDisabled(this)) {
            PermissionUtils.requestDisableBatteryOptimizations(this)
        }

        updateNotification()
        Logger.logDebug(LOG_TAG, "WakeLocks acquired successfully")
    }

    /** Process action to release Power and Wi-Fi WakeLocks. */
    private fun actionReleaseWakeLock(updateNotification: Boolean) {
        if (mWakeLock == null && mWifiLock == null) {
            Logger.logDebug(LOG_TAG, "Ignoring releasing WakeLocks since none are already held")
            return
        }

        Logger.logDebug(LOG_TAG, "Releasing WakeLocks")

        mWakeLock?.release()
        mWakeLock = null

        mWifiLock?.release()
        mWifiLock = null

        if (updateNotification) updateNotification()
        Logger.logDebug(LOG_TAG, "WakeLocks released successfully")
    }

    /**
     * Process [CONSOLE_SERVICE.ACTION_SERVICE_EXECUTE] intent to execute a shell command in
     * a foreground ConsoleSession or in a background ConsoleTask.
     */
    private fun actionServiceExecute(intent: Intent) {
        val executionCommand = ExecutionCommand(ConsoleShellManager.getNextShellId())

        executionCommand.executableUri = intent.data
        executionCommand.isPluginExecutionCommand = true

        // If EXTRA_RUNNER is passed, use that, otherwise check EXTRA_BACKGROUND and default to Runner.TERMINAL_SESSION
        executionCommand.runner = IntentUtils.getStringExtraIfSet(
            intent, CONSOLE_SERVICE.EXTRA_RUNNER,
            if (intent.getBooleanExtra(CONSOLE_SERVICE.EXTRA_BACKGROUND, false))
                Runner.APP_SHELL.getName()
            else
                Runner.TERMINAL_SESSION.getName()
        )
        if (Runner.runnerOf(executionCommand.runner) == null) {
            val errmsg = getString(R.string.error_console_service_invalid_execution_command_runner, executionCommand.runner)
            executionCommand.setStateFailed(Errno.ERRNO_FAILED.getCode(), errmsg)
            ConsolePluginUtils.processPluginExecutionCommandError(this, LOG_TAG, executionCommand, false)
            return
        }

        if (executionCommand.executableUri != null) {
            Logger.logVerbose(
                LOG_TAG,
                "uri: \"${executionCommand.executableUri}\", path: \"${executionCommand.executableUri?.path}\", fragment: \"${executionCommand.executableUri?.fragment}\""
            )

            executionCommand.executable = UriUtils.getUriFilePathWithFragment(executionCommand.executableUri)
            executionCommand.arguments = IntentUtils.getStringArrayExtraIfSet(intent, CONSOLE_SERVICE.EXTRA_ARGUMENTS, null)
            if (Runner.APP_SHELL.equalsRunner(executionCommand.runner)) {
                executionCommand.stdin = IntentUtils.getStringExtraIfSet(intent, CONSOLE_SERVICE.EXTRA_STDIN, null)
            }
            executionCommand.backgroundCustomLogLevel = IntentUtils.getIntegerExtraIfSet(intent, CONSOLE_SERVICE.EXTRA_BACKGROUND_CUSTOM_LOG_LEVEL, null)
        }

        executionCommand.workingDirectory = IntentUtils.getStringExtraIfSet(intent, CONSOLE_SERVICE.EXTRA_WORKDIR, null)
        executionCommand.isFailsafe = intent.getBooleanExtra(CONSOLE_ACTIVITY.EXTRA_FAILSAFE_SESSION, false)
        executionCommand.sessionAction = intent.getStringExtra(CONSOLE_SERVICE.EXTRA_SESSION_ACTION)
        executionCommand.shellName = IntentUtils.getStringExtraIfSet(intent, CONSOLE_SERVICE.EXTRA_SHELL_NAME, null)
        executionCommand.shellCreateMode = IntentUtils.getStringExtraIfSet(intent, CONSOLE_SERVICE.EXTRA_SHELL_CREATE_MODE, null)
        executionCommand.commandLabel = IntentUtils.getStringExtraIfSet(intent, CONSOLE_SERVICE.EXTRA_COMMAND_LABEL, "Execution Intent Command")
        executionCommand.commandDescription = IntentUtils.getStringExtraIfSet(intent, CONSOLE_SERVICE.EXTRA_COMMAND_DESCRIPTION, null)
        executionCommand.commandHelp = IntentUtils.getStringExtraIfSet(intent, CONSOLE_SERVICE.EXTRA_COMMAND_HELP, null)
        executionCommand.pluginAPIHelp = IntentUtils.getStringExtraIfSet(intent, CONSOLE_SERVICE.EXTRA_PLUGIN_API_HELP, null)
        executionCommand.resultConfig.resultPendingIntent = intent.getParcelableExtra(CONSOLE_SERVICE.EXTRA_PENDING_INTENT)
        executionCommand.resultConfig.resultDirectoryPath = IntentUtils.getStringExtraIfSet(intent, CONSOLE_SERVICE.EXTRA_RESULT_DIRECTORY, null)
        if (executionCommand.resultConfig.resultDirectoryPath != null) {
            executionCommand.resultConfig.resultSingleFile = intent.getBooleanExtra(CONSOLE_SERVICE.EXTRA_RESULT_SINGLE_FILE, false)
            executionCommand.resultConfig.resultFileBasename = IntentUtils.getStringExtraIfSet(intent, CONSOLE_SERVICE.EXTRA_RESULT_FILE_BASENAME, null)
            executionCommand.resultConfig.resultFileOutputFormat = IntentUtils.getStringExtraIfSet(intent, CONSOLE_SERVICE.EXTRA_RESULT_FILE_OUTPUT_FORMAT, null)
            executionCommand.resultConfig.resultFileErrorFormat = IntentUtils.getStringExtraIfSet(intent, CONSOLE_SERVICE.EXTRA_RESULT_FILE_ERROR_FORMAT, null)
            executionCommand.resultConfig.resultFilesSuffix = IntentUtils.getStringExtraIfSet(intent, CONSOLE_SERVICE.EXTRA_RESULT_FILES_SUFFIX, null)
        }

        if (executionCommand.shellCreateMode == null) {
            executionCommand.shellCreateMode = ShellCreateMode.ALWAYS.getMode()
        }

        // Add the execution command to pending plugin execution commands list
        mShellManager.mPendingPluginExecutionCommands.add(executionCommand)

        when {
            Runner.APP_SHELL.equalsRunner(executionCommand.runner) -> executeConsoleTaskCommand(executionCommand)
            Runner.TERMINAL_SESSION.equalsRunner(executionCommand.runner) -> executeConsoleSessionCommand(executionCommand)
            else -> {
                val errmsg = getString(R.string.error_console_service_unsupported_execution_command_runner, executionCommand.runner)
                executionCommand.setStateFailed(Errno.ERRNO_FAILED.getCode(), errmsg)
                ConsolePluginUtils.processPluginExecutionCommandError(this, LOG_TAG, executionCommand, false)
            }
        }
    }

    /** Execute a shell command in background ConsoleTask. */
    private fun executeConsoleTaskCommand(executionCommand: ExecutionCommand?) {
        if (executionCommand == null) return

        Logger.logDebug(LOG_TAG, "Executing background \"${executionCommand.getCommandIdAndLabelLogString()}\" ConsoleTask command")

        // Transform executable path to shell/session name
        if (executionCommand.shellName == null && executionCommand.executable != null) {
            executionCommand.shellName = ShellUtils.getExecutableBasename(executionCommand.executable)
        }

        var newConsoleTask: AppShell? = null
        val shellCreateMode = processShellCreateMode(executionCommand) ?: return

        if (ShellCreateMode.NO_SHELL_WITH_NAME == shellCreateMode) {
            newConsoleTask = getConsoleTaskForShellName(executionCommand.shellName)
            if (newConsoleTask != null) {
                Logger.logVerbose(LOG_TAG, "Existing ConsoleTask with \"${executionCommand.shellName}\" shell name found for shell create mode \"${shellCreateMode.getMode()}\"")
            } else {
                Logger.logVerbose(LOG_TAG, "No existing ConsoleTask with \"${executionCommand.shellName}\" shell name found for shell create mode \"${shellCreateMode.getMode()}\"")
            }
        }

        if (newConsoleTask == null) createConsoleTask(executionCommand)
    }

    /** Create a ConsoleTask. */
    fun createConsoleTask(executablePath: String?, arguments: Array<String>?, stdin: String?, workingDirectory: String?): AppShell? {
        return createConsoleTask(
            ExecutionCommand(
                ConsoleShellManager.getNextShellId(), executablePath,
                arguments, stdin, workingDirectory, Runner.APP_SHELL.getName(), false
            )
        )
    }

    /** Create a ConsoleTask. */
    @Synchronized
    fun createConsoleTask(executionCommand: ExecutionCommand?): AppShell? {
        if (executionCommand == null) return null

        Logger.logDebug(LOG_TAG, "Creating \"${executionCommand.getCommandIdAndLabelLogString()}\" ConsoleTask")

        if (!Runner.APP_SHELL.equalsRunner(executionCommand.runner)) {
            Logger.logDebug(LOG_TAG, "Ignoring wrong runner \"${executionCommand.runner}\" command passed to createConsoleTask()")
            return null
        }

        executionCommand.setShellCommandShellEnvironment = true

        if (Logger.getLogLevel() >= Logger.LOG_LEVEL_VERBOSE) {
            Logger.logVerboseExtended(LOG_TAG, executionCommand.toString())
        }

        val newConsoleTask = AppShell.execute(
            this, executionCommand, this,
            ConsoleShellEnvironment(), null, false
        )
        if (newConsoleTask == null) {
            Logger.logError(LOG_TAG, "Failed to execute new ConsoleTask command for:\n${executionCommand.getCommandIdAndLabelLogString()}")
            if (executionCommand.isPluginExecutionCommand) {
                ConsolePluginUtils.processPluginExecutionCommandError(this, LOG_TAG, executionCommand, false)
            } else {
                Logger.logError(LOG_TAG, "Set log level to debug or higher to see error in logs")
                Logger.logErrorPrivateExtended(LOG_TAG, executionCommand.toString())
            }
            return null
        }

        mShellManager.mConsoleTasks.add(newConsoleTask)

        // Remove the execution command from the pending plugin execution commands list
        if (executionCommand.isPluginExecutionCommand) {
            mShellManager.mPendingPluginExecutionCommands.remove(executionCommand)
        }

        updateNotification()
        return newConsoleTask
    }

    /** Callback received when a ConsoleTask finishes. */
    override fun onAppShellExited(consoleTask: AppShell) {
        mHandler.post {
            val executionCommand = consoleTask.executionCommand

            Logger.logVerbose(LOG_TAG, "The onConsoleTaskExited() callback called for \"${executionCommand?.getCommandIdAndLabelLogString()}\" ConsoleTask command")

            if (executionCommand != null && executionCommand.isPluginExecutionCommand) {
                ConsolePluginUtils.processPluginExecutionCommandResult(this, LOG_TAG, executionCommand)
            }

            mShellManager.mConsoleTasks.remove(consoleTask)
            updateNotification()
        }
    }

    /** Execute a shell command in a foreground [ConsoleSession]. */
    private fun executeConsoleSessionCommand(executionCommand: ExecutionCommand?) {
        if (executionCommand == null) return

        Logger.logDebug(LOG_TAG, "Executing foreground \"${executionCommand.getCommandIdAndLabelLogString()}\" ConsoleSession command")

        // Transform executable path to shell/session name
        if (executionCommand.shellName == null && executionCommand.executable != null) {
            executionCommand.shellName = ShellUtils.getExecutableBasename(executionCommand.executable)
        }

        var newConsoleSession: ConsoleSession? = null
        val shellCreateMode = processShellCreateMode(executionCommand) ?: return

        if (ShellCreateMode.NO_SHELL_WITH_NAME == shellCreateMode) {
            newConsoleSession = getConsoleSessionForShellName(executionCommand.shellName)
            if (newConsoleSession != null) {
                Logger.logVerbose(LOG_TAG, "Existing ConsoleSession with \"${executionCommand.shellName}\" shell name found for shell create mode \"${shellCreateMode.getMode()}\"")
            } else {
                Logger.logVerbose(LOG_TAG, "No existing ConsoleSession with \"${executionCommand.shellName}\" shell name found for shell create mode \"${shellCreateMode.getMode()}\"")
            }
        }

        if (newConsoleSession == null) {
            newConsoleSession = createConsoleSession(executionCommand)
        }
        if (newConsoleSession == null) return

        handleSessionAction(
            DataUtils.getIntFromString(
                executionCommand.sessionAction,
                CONSOLE_SERVICE.VALUE_EXTRA_SESSION_ACTION_SWITCH_TO_NEW_SESSION_AND_OPEN_ACTIVITY
            ),
            newConsoleSession.terminalSession
        )
    }

    /**
     * Create a [ConsoleSession].
     * Currently called by [ConsoleTerminalSessionActivityClient.addNewSession] to add a new [ConsoleSession].
     */
    fun createConsoleSession(
        executablePath: String?,
        arguments: Array<String>?,
        stdin: String?,
        workingDirectory: String?,
        isFailSafe: Boolean,
        sessionName: String?
    ): ConsoleSession? {
        val executionCommand = ExecutionCommand(
            ConsoleShellManager.getNextShellId(),
            executablePath, arguments, stdin, workingDirectory, Runner.TERMINAL_SESSION.getName(), isFailSafe
        )
        executionCommand.shellName = sessionName
        return createConsoleSession(executionCommand)
    }

    /** Create a [ConsoleSession]. */
    @Synchronized
    fun createConsoleSession(executionCommand: ExecutionCommand?): ConsoleSession? {
        if (executionCommand == null) return null
        if (!TerminalSession.isNativeLibraryLoaded()) {
            Logger.logError(LOG_TAG, "Cannot create terminal session: ${TerminalSession.nativeLibraryLoadError()}")
            return null
        }

        Logger.logDebug(LOG_TAG, "Creating \"${executionCommand.getCommandIdAndLabelLogString()}\" ConsoleSession")

        if (!Runner.TERMINAL_SESSION.equalsRunner(executionCommand.runner)) {
            Logger.logDebug(LOG_TAG, "Ignoring wrong runner \"${executionCommand.runner}\" command passed to createConsoleSession()")
            return null
        }

        executionCommand.setShellCommandShellEnvironment = true
        executionCommand.terminalTranscriptRows =
            ConsoleAppSharedPreferences.build(this)?.getTerminalScrollbackRows()
                ?: mProperties.getTerminalTranscriptRows()

        if (Logger.getLogLevel() >= Logger.LOG_LEVEL_VERBOSE) {
            Logger.logVerboseExtended(LOG_TAG, executionCommand.toString())
        }

        val newConsoleSession = ConsoleSession.execute(
            this, executionCommand, consoleTerminalSessionClient,
            this, ConsoleShellEnvironment(), null, executionCommand.isPluginExecutionCommand
        )
        if (newConsoleSession == null) {
            Logger.logError(LOG_TAG, "Failed to execute new ConsoleSession command for:\n${executionCommand.getCommandIdAndLabelLogString()}")
            if (executionCommand.isPluginExecutionCommand) {
                ConsolePluginUtils.processPluginExecutionCommandError(this, LOG_TAG, executionCommand, false)
            } else {
                Logger.logError(LOG_TAG, "Set log level to debug or higher to see error in logs")
                Logger.logErrorPrivateExtended(LOG_TAG, executionCommand.toString())
            }
            return null
        }

        mShellManager.mConsoleSessions.add(newConsoleSession)

        // Remove the execution command from the pending plugin execution commands list
        if (executionCommand.isPluginExecutionCommand) {
            mShellManager.mPendingPluginExecutionCommands.remove(executionCommand)
        }

        // Notify ConsoleSessionsListViewController that sessions list has been updated
        mConsoleTerminalSessionActivityClient?.consoleSessionListNotifyUpdated()

        updateNotification()

        // No need to recreate the activity since it likely just started and theme should already have applied
        ConsoleActivity.updateConsoleActivityStyling(this, false)

        return newConsoleSession
    }

    /** Remove a ConsoleSession. */
    @Synchronized
    fun removeConsoleSession(sessionToRemove: TerminalSession?): Int {
        val index = getIndexOfSession(sessionToRemove)
        if (index >= 0) mShellManager.mConsoleSessions[index].finish()
        return index
    }

    /** Force remove a ConsoleSession, killing its process if it is still running. */
    @Synchronized
    fun forceRemoveConsoleSession(sessionToRemove: TerminalSession?): Int {
        val index = getIndexOfSession(sessionToRemove)
        if (index >= 0) {
            val consoleSession = mShellManager.mConsoleSessions.removeAt(index)
            if (consoleSession.terminalSession.isRunning) {
                consoleSession.terminalSession.finishIfRunning()
            }
            mConsoleTerminalSessionActivityClient?.consoleSessionListNotifyUpdated()
            updateNotification()
        }
        return index
    }

    /** Callback received when a [ConsoleSession] finishes. */
    override fun onConsoleSessionExited(consoleSession: ConsoleSession) {
        val executionCommand = consoleSession.executionCommand

        Logger.logVerbose(LOG_TAG, "The onConsoleSessionExited() callback called for \"${executionCommand?.getCommandIdAndLabelLogString()}\" ConsoleSession command")

        if (executionCommand != null && executionCommand.isPluginExecutionCommand) {
            ConsolePluginUtils.processPluginExecutionCommandResult(this, LOG_TAG, executionCommand)
        }

        mShellManager.mConsoleSessions.remove(consoleSession)
        mConsoleTerminalSessionActivityClient?.consoleSessionListNotifyUpdated()
        updateNotification()
    }

    private fun processShellCreateMode(executionCommand: ExecutionCommand): ShellCreateMode? {
        return when {
            ShellCreateMode.ALWAYS.equalsMode(executionCommand.shellCreateMode) -> ShellCreateMode.ALWAYS
            ShellCreateMode.NO_SHELL_WITH_NAME.equalsMode(executionCommand.shellCreateMode) -> {
                if (DataUtils.isNullOrEmpty(executionCommand.shellName)) {
                    ConsolePluginUtils.setAndProcessPluginExecutionCommandError(
                        this, LOG_TAG, executionCommand, false,
                        getString(R.string.error_console_service_execution_command_shell_name_unset, executionCommand.shellCreateMode)
                    )
                    null
                } else {
                    ShellCreateMode.NO_SHELL_WITH_NAME
                }
            }
            else -> {
                ConsolePluginUtils.setAndProcessPluginExecutionCommandError(
                    this, LOG_TAG, executionCommand, false,
                    getString(R.string.error_console_service_unsupported_execution_command_shell_create_mode, executionCommand.shellCreateMode)
                )
                null
            }
        }
    }

    /** Process session action for new session. */
    private fun handleSessionAction(sessionAction: Int, newTerminalSession: TerminalSession) {
        Logger.logDebug(LOG_TAG, "Processing sessionAction \"$sessionAction\" for session \"${newTerminalSession.mSessionName}\"")

        when (sessionAction) {
            CONSOLE_SERVICE.VALUE_EXTRA_SESSION_ACTION_SWITCH_TO_NEW_SESSION_AND_OPEN_ACTIVITY -> {
                setCurrentStoredTerminalSession(newTerminalSession)
                mConsoleTerminalSessionActivityClient?.setCurrentSession(newTerminalSession)
                startConsoleActivity()
            }
            CONSOLE_SERVICE.VALUE_EXTRA_SESSION_ACTION_KEEP_CURRENT_SESSION_AND_OPEN_ACTIVITY -> {
                if (consoleSessionsSize == 1) setCurrentStoredTerminalSession(newTerminalSession)
                startConsoleActivity()
            }
            CONSOLE_SERVICE.VALUE_EXTRA_SESSION_ACTION_SWITCH_TO_NEW_SESSION_AND_DONT_OPEN_ACTIVITY -> {
                setCurrentStoredTerminalSession(newTerminalSession)
                mConsoleTerminalSessionActivityClient?.setCurrentSession(newTerminalSession)
            }
            CONSOLE_SERVICE.VALUE_EXTRA_SESSION_ACTION_KEEP_CURRENT_SESSION_AND_DONT_OPEN_ACTIVITY -> {
                if (consoleSessionsSize == 1) setCurrentStoredTerminalSession(newTerminalSession)
            }
            else -> {
                Logger.logError(LOG_TAG, "Invalid sessionAction: \"$sessionAction\". Force using default sessionAction.")
                handleSessionAction(CONSOLE_SERVICE.VALUE_EXTRA_SESSION_ACTION_SWITCH_TO_NEW_SESSION_AND_OPEN_ACTIVITY, newTerminalSession)
            }
        }
    }

    /** Launch the ConsoleActivity to bring it to foreground. */
    private fun startConsoleActivity() {
        if (PermissionUtils.validateDisplayOverOtherAppsPermissionForPostAndroid10(this, true)) {
            ConsoleActivity.startConsoleActivity(this)
        } else {
            val preferences = ConsoleAppSharedPreferences.build(this) ?: return
            if (preferences.arePluginErrorNotificationsEnabled(false)) {
                Logger.showToast(this, getString(R.string.error_display_over_other_apps_permission_not_granted_to_start_terminal), true)
            }
        }
    }

    /**
     * If [ConsoleActivity] has not bound to the [ConsoleService] yet or is destroyed, then
     * interface functions requiring the activity should not be available to the terminal sessions.
     */
    val consoleTerminalSessionClient: ConsoleTerminalSessionClientBase
        @Synchronized get() = mConsoleTerminalSessionActivityClient ?: mConsoleTerminalSessionServiceClient

    /**
     * This should be called when [ConsoleActivity.onServiceConnected] is called to set the
     * [mConsoleTerminalSessionActivityClient] variable.
     */
    @Synchronized
    fun setConsoleTerminalSessionClient(consoleTerminalSessionActivityClient: ConsoleTerminalSessionActivityClient?) {
        mConsoleTerminalSessionActivityClient = consoleTerminalSessionActivityClient
        for (session in mShellManager.mConsoleSessions) {
            val client = mConsoleTerminalSessionActivityClient ?: mConsoleTerminalSessionServiceClient
            session.terminalSession.updateTerminalSessionClient(client)
        }
    }

    /**
     * This should be called when [ConsoleActivity] has been destroyed and in [onUnbind]
     * so that the [ConsoleService] and [TerminalSession] clients do not hold activity references.
     */
    @Synchronized
    fun unsetConsoleTerminalSessionClient() {
        for (session in mShellManager.mConsoleSessions) {
            session.terminalSession.updateTerminalSessionClient(mConsoleTerminalSessionServiceClient)
        }
        mConsoleTerminalSessionActivityClient = null
    }

    private fun buildNotification(): Notification? {
        val res = resources

        // Set pending intent to be launched when notification is clicked
        val notificationIntent = ConsoleActivity.newInstance(this)
        val contentIntent = PendingIntent.getActivity(this, 0, notificationIntent, PendingIntent.FLAG_IMMUTABLE)

        // Set notification text
        val sessionCount = consoleSessionsSize
        val taskCount = mShellManager.mConsoleTasks.size
        var notificationText = "$sessionCount session${if (sessionCount == 1) "" else "s"}"
        if (taskCount > 0) {
            notificationText += ", $taskCount task${if (taskCount == 1) "" else "s"}"
        }

        val wakeLockHeld = mWakeLock != null
        if (wakeLockHeld) notificationText += " (wake lock held)"

        // Set notification priority
        val priority = if (wakeLockHeld) Notification.PRIORITY_HIGH else Notification.PRIORITY_LOW

        // Build the notification
        val builder = NotificationUtils.geNotificationBuilder(
            this,
            ConsoleConstants.CONSOLE_APP_NOTIFICATION_CHANNEL_ID, priority,
            ConsoleConstants.CONSOLE_APP_NAME, notificationText, null,
            contentIntent, null, NotificationUtils.NOTIFICATION_MODE_SILENT
        ) ?: return null

        builder.setShowWhen(false)
        builder.setSmallIcon(R.drawable.taixu_notification)
        builder.setColor(0xFF607D8B.toInt())
        builder.setOngoing(true)

        // Set Exit button action
        val exitIntent = Intent(this, ConsoleService::class.java).setAction(CONSOLE_SERVICE.ACTION_STOP_SERVICE)
        builder.addAction(
            android.R.drawable.ic_delete,
            res.getString(R.string.notification_action_exit),
            PendingIntent.getService(this, 0, exitIntent, PendingIntent.FLAG_IMMUTABLE)
        )

        // Set Wakelock button actions
        val newWakeAction = if (wakeLockHeld) CONSOLE_SERVICE.ACTION_WAKE_UNLOCK else CONSOLE_SERVICE.ACTION_WAKE_LOCK
        val toggleWakeLockIntent = Intent(this, ConsoleService::class.java).setAction(newWakeAction)
        val actionTitle = res.getString(if (wakeLockHeld) R.string.notification_action_wake_unlock else R.string.notification_action_wake_lock)
        val actionIcon = if (wakeLockHeld) android.R.drawable.ic_lock_idle_lock else android.R.drawable.ic_lock_lock
        builder.addAction(actionIcon, actionTitle, PendingIntent.getService(this, 0, toggleWakeLockIntent, PendingIntent.FLAG_IMMUTABLE))

        return builder.build()
    }

    private fun setupNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        NotificationUtils.setupNotificationChannel(
            this, ConsoleConstants.CONSOLE_APP_NOTIFICATION_CHANNEL_ID,
            ConsoleConstants.CONSOLE_APP_NOTIFICATION_CHANNEL_NAME, NotificationManager.IMPORTANCE_LOW
        )
    }

    /** Update the shown foreground service notification after making any changes that affect it. */
    @SuppressLint("MissingPermission")
    @Synchronized
    private fun updateNotification() {
        if (mWakeLock == null && mShellManager.mConsoleSessions.isEmpty() && mShellManager.mConsoleTasks.isEmpty()) {
            requestStopService()
        } else {
            if (PermissionUtils.checkNotificationPermission(this)) {
                (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
                    .notify(ConsoleConstants.CONSOLE_APP_NOTIFICATION_ID, buildNotification())
            }
        }
    }

    private fun setCurrentStoredTerminalSession(terminalSession: TerminalSession?) {
        if (terminalSession == null) return
        val preferences = ConsoleAppSharedPreferences.build(this) ?: return
        preferences.setCurrentSession(terminalSession.mHandle)
    }

    val isConsoleSessionsEmpty: Boolean
        @Synchronized get() = mShellManager.mConsoleSessions.isEmpty()

    val consoleSessionsSize: Int
        @Synchronized get() = mShellManager.mConsoleSessions.size

    val consoleSessions: List<ConsoleSession>
        @Synchronized get() = mShellManager.mConsoleSessions

    @Synchronized
    fun getConsoleSession(index: Int): ConsoleSession? {
        return if (index >= 0 && index < mShellManager.mConsoleSessions.size) {
            mShellManager.mConsoleSessions[index]
        } else null
    }

    @Synchronized
    fun getConsoleSessionForTerminalSession(terminalSession: TerminalSession?): ConsoleSession? {
        if (terminalSession == null) return null
        return mShellManager.mConsoleSessions.find { it.terminalSession == terminalSession }
    }

    val lastConsoleSession: ConsoleSession?
        @Synchronized get() = mShellManager.mConsoleSessions.lastOrNull()

    @Synchronized
    fun getIndexOfSession(terminalSession: TerminalSession?): Int {
        if (terminalSession == null) return -1
        return mShellManager.mConsoleSessions.indexOfFirst { it.terminalSession == terminalSession }
    }

    @Synchronized
    fun getTerminalSessionForHandle(sessionHandle: String): TerminalSession? {
        return mShellManager.mConsoleSessions.find { it.terminalSession.mHandle == sessionHandle }?.terminalSession
    }

    @Synchronized
    fun getConsoleTaskForShellName(name: String?): AppShell? {
        if (DataUtils.isNullOrEmpty(name)) return null
        return mShellManager.mConsoleTasks.find { it.executionCommand.shellName == name }
    }

    @Synchronized
    fun getConsoleSessionForShellName(name: String?): ConsoleSession? {
        if (DataUtils.isNullOrEmpty(name)) return null
        return mShellManager.mConsoleSessions.find { it.executionCommand.shellName == name }
    }

    fun wantsToStop(): Boolean = mWantsToStop

    companion object {
        private const val LOG_TAG = "ConsoleService"
    }
}
