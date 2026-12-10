package app.console.app

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.animation.ValueAnimator
import android.content.Intent
import android.content.IntentFilter
import android.content.ServiceConnection
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Looper
import android.os.IBinder
import android.view.ContextMenu
import android.view.ContextMenu.ContextMenuInfo
import android.view.Gravity
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.EditText
import android.widget.RelativeLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.ComposeView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsAnimationCompat
import androidx.core.view.WindowInsetsCompat
import androidx.viewpager.widget.ViewPager
import app.console.R
import app.console.icons.materialsymbols.MaterialSymbols
import app.console.icons.materialsymbols.rounded.Public
import app.console.icons.materialsymbols.rounded.Share
import app.console.icons.materialsymbols.rounded.TextFields
import app.console.app.ui.compose.theme.AppThemeState
import app.console.app.ui.compose.theme.ConsoleTheme
import app.console.app.ui.setup.SetupWizardActivity
import app.console.app.ui.setup.SetupWizardState
import app.console.app.ui.settings.ComposeSettingsActivity
import app.console.app.ui.terminal.TerminalEditorHeader
import app.console.app.ui.terminal.TerminalHeaderSession
import app.console.app.ui.terminal.TerminalContextMenuItem
import app.console.app.ui.terminal.TerminalContextMenuSheet
import app.console.app.ui.terminal.TerminalHeaderState
import app.console.app.ui.terminal.TerminalDrawerSession
import app.console.app.ui.terminal.TerminalDrawerState
import app.console.app.ui.terminal.TerminalSessionsDrawer
import app.console.app.ui.terminal.TerminalRightDrawer
import app.console.app.api.file.FileReceiverActivity
import app.console.app.terminal.ConsoleActivityRootView
import app.console.app.terminal.SessionSnapshot
import app.console.app.terminal.SessionSnapshotStore
import app.console.app.terminal.ConsoleTerminalSessionActivityClient
import app.console.app.terminal.ConsoleTerminalViewClient
import app.console.app.terminal.io.TerminalToolbarViewPager
import app.console.app.terminal.io.ConsoleTerminalExtraKeys
import app.console.shared.activities.ReportActivity
import app.console.shared.activity.ActivityUtils
import app.console.shared.activity.media.AppCompatActivityUtils
import app.console.shared.android.PermissionUtils
import app.console.shared.data.DataUtils
import app.console.shared.data.IntentUtils
import app.console.shared.logger.Logger
import app.console.shared.console.ConsoleConstants
import app.console.shared.console.ConsoleConstants.CONSOLE_APP.CONSOLE_ACTIVITY
import app.console.shared.console.ConsoleUtils
import app.console.shared.console.crash.ConsoleCrashUtils
import app.console.shared.console.extrakeys.ExtraKeysView
import app.console.shared.console.interact.TextInputDialogUtils
import app.console.shared.console.settings.preferences.ConsoleAppSharedPreferences
import app.console.shared.console.settings.properties.ConsoleAppSharedProperties
import app.console.shared.console.theme.ConsoleThemeUtils
import app.console.shared.theme.NightMode
import app.console.shared.view.ViewUtils
import app.console.terminal.TerminalSession
import app.console.view.TerminalView

/**
 * A terminal emulator activity.
 */
class ConsoleActivity : AppCompatActivity(), ServiceConnection {

    /** The connection to the [ConsoleService]. */
    var mConsoleService: ConsoleService? = null

    private lateinit var mTerminalHeaderState: TerminalHeaderState

    private var mImeAnimationRunning = false
    private var mImeAnimator: ValueAnimator? = null
    private var mPendingInsetsRunnable: Runnable? = null
    private val mDrawerState = DrawerState(DrawerValue.Closed)
    private val mTerminalDrawerState = TerminalDrawerState()
    private var mRightDrawerVisible by mutableStateOf(false)
    private val mPendingSessionDeletes = mutableSetOf<String>()
    private var mTerminalContextMenuVisible by mutableStateOf(false)
    private var mTerminalContextMenuItems by mutableStateOf<List<TerminalContextMenuItem>>(emptyList())

    /** The [TerminalView] shown in [ConsoleActivity] that displays the terminal. */
    lateinit var mTerminalView: TerminalView

    /** The [app.console.view.TerminalViewClient] interface implementation. */
    var mConsoleTerminalViewClient: ConsoleTerminalViewClient? = null

    /** The [app.console.terminal.TerminalSessionClient] interface implementation. */
    var mConsoleTerminalSessionActivityClient: ConsoleTerminalSessionActivityClient? = null

    /** Console app shared preferences manager. */
    private var mPreferences: ConsoleAppSharedPreferences? = null

    /** Console app SharedProperties loaded from console.properties */
    private var mProperties: ConsoleAppSharedProperties? = null

    /** The root view of the [ConsoleActivity]. */
    var mConsoleActivityRootView: ConsoleActivityRootView? = null

    /** The space at the bottom of mConsoleActivityRootView of the [ConsoleActivity]. */
    var mConsoleActivityBottomSpaceView: View? = null

    /** The terminal extra keys view. */
    var mExtraKeysView: ExtraKeysView? = null

    /** The client for the [mExtraKeysView]. */
    var mConsoleTerminalExtraKeys: ConsoleTerminalExtraKeys? = null

    var mExtraKeysView2: ExtraKeysView? = null

    /** The client for the [mExtraKeysView2]. */
    var mConsoleTerminalExtraKeys2: ConsoleTerminalExtraKeys? = null

    /** The [ConsoleActivity] broadcast receiver for various things like terminal style configuration changes. */
    private val mConsoleActivityBroadcastReceiver: BroadcastReceiver = ConsoleActivityBroadcastReceiver()

    /** The last toast shown, used cancel current toast before showing new in [showToast]. */
    var mLastToast: Toast? = null

    /** If between onResume() and onStop(). */
    private var mIsVisible = false

    /** If onResume() was called after onCreate(). */
    private var mIsOnResumeAfterOnCreate = false

    /** If activity was restarted like due to call to [recreate] after receiving [CONSOLE_ACTIVITY.ACTION_RELOAD_STYLE]. */
    private var mIsActivityRecreated = false

    /** The [ConsoleActivity] is in an invalid state and must not be run. */
    private var mIsInvalidState = false

    private var mNavBarHeight = 0

    private var mTerminalToolbarDefaultHeight = 0f

    override fun onCreate(savedInstanceState: Bundle?) {
        Logger.logDebug(LOG_TAG, "onCreate")
        mIsOnResumeAfterOnCreate = true

        if (savedInstanceState != null) {
            mIsActivityRecreated = savedInstanceState.getBoolean(ARG_ACTIVITY_RECREATED, false)
        }

        // Delete ReportInfo serialized object files from cache older than 14 days
        ReportActivity.deleteReportInfoFilesOlderThanXDays(this, 14, false)

        // Load Console app SharedProperties from disk
        mProperties = ConsoleAppSharedProperties.getProperties()
        reloadProperties()

        setActivityTheme()

        super.onCreate(savedInstanceState)

        if (!SetupWizardState.isCompleted(this)) {
            startActivity(Intent(this, SetupWizardActivity::class.java))
            finish()
            return
        }

        setContentView(R.layout.activity_console)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        // Load console shared preferences
        mPreferences = ConsoleAppSharedPreferences.build(this, true)
        if (mPreferences == null) {
            mIsInvalidState = true
            return
        }

        setMargins()

        mConsoleActivityRootView = findViewById(R.id.activity_console_root_view)
        mConsoleActivityRootView?.setActivity(this)
        mConsoleActivityBottomSpaceView = findViewById(R.id.activity_console_bottom_space_view)
        setupImeInsetsAnimation()

        val content = findViewById<View>(android.R.id.content)
        content.setOnApplyWindowInsetsListener { _, insets ->
            mNavBarHeight = insets.systemWindowInsetBottom
            insets
        }

        if (mProperties?.isUsingFullScreen() == true) {
            window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
        }

        setConsoleTerminalViewAndClients()
        setTerminalToolbarView(savedInstanceState)
        setTerminalHeaderView()
        setDrawerOverlayView()
        setRightDrawerOverlayView()
        setTerminalContextMenuView()

        registerForContextMenu(mTerminalView)

        FileReceiverActivity.updateFileReceiverActivityComponentsState(this)

        try {
            // Start the ConsoleService and make it run regardless of who is bound to it
            val serviceIntent = Intent(this, ConsoleService::class.java)
            startService(serviceIntent)

            // Attempt to bind to the service
            if (!bindService(serviceIntent, this, 0)) {
                throw RuntimeException("bindService() failed")
            }
        } catch (e: Exception) {
            Logger.logStackTraceWithMessage(LOG_TAG, "ConsoleActivity failed to start ConsoleService", e)
            Logger.showToast(
                this,
                getString(
                    if (e.message != null && e.message!!.contains("app is in background"))
                        R.string.error_console_service_start_failed_bg
                    else
                        R.string.error_console_service_start_failed_general
                ),
                true
            )
            mIsInvalidState = true
            return
        }

        // Send the BROADCAST_CONSOLE_OPENED broadcast to notify apps that Console app has been opened.
        ConsoleUtils.sendConsoleOpenedBroadcast(this)
    }

    override fun onStart() {
        super.onStart()
        Logger.logDebug(LOG_TAG, "onStart")

        if (mIsInvalidState) return

        mIsVisible = true

        mConsoleTerminalSessionActivityClient?.onStart()
        mConsoleTerminalViewClient?.onStart()

        registerConsoleActivityBroadcastReceiver()
    }

    override fun onResume() {
        super.onResume()
        Logger.logVerbose(LOG_TAG, "onResume")

        if (mIsInvalidState) return

        mConsoleTerminalSessionActivityClient?.onResume()
        mConsoleTerminalViewClient?.onResume()
        applyTerminalSettings()
        applyAppThemeToTerminalToolbar()
        updateTerminalHeader()

        // Check if a crash happened on last run
        ConsoleCrashUtils.notifyAppCrashFromCrashLogFile(this, LOG_TAG)

        mIsOnResumeAfterOnCreate = false
    }

    override fun onStop() {
        super.onStop()
        Logger.logDebug(LOG_TAG, "onStop")

        if (mIsInvalidState) return

        mIsVisible = false

        mConsoleTerminalSessionActivityClient?.onStop()
        mConsoleTerminalViewClient?.onStop()

        removeConsoleActivityRootViewGlobalLayoutListener()
        unregisterConsoleActivityBroadcastReceiver()
        closeDrawer()
        dismissRightDrawerImmediately()
        saveSessionSnapshot()
    }

    override fun onDestroy() {
        super.onDestroy()
        Logger.logDebug(LOG_TAG, "onDestroy")

        if (mIsInvalidState) return

        mConsoleService?.let {
            it.unsetConsoleTerminalSessionClient()
            mConsoleService = null
        }

        try {
            unbindService(this)
        } catch (e: Exception) {
            // ignore
        }
    }

    override fun onSaveInstanceState(savedInstanceState: Bundle) {
        Logger.logVerbose(LOG_TAG, "onSaveInstanceState")

        super.onSaveInstanceState(savedInstanceState)
        saveTerminalToolbarTextInput(savedInstanceState)
        savedInstanceState.putBoolean(ARG_ACTIVITY_RECREATED, true)
    }

    /**
     * Part of the [ServiceConnection] interface. The service is bound with
     * [bindService] in [onCreate] which will cause a call to this callback method.
     */
    override fun onServiceConnected(componentName: ComponentName, service: IBinder) {
        Logger.logDebug(LOG_TAG, "onServiceConnected")

        mConsoleService = (service as ConsoleService.LocalBinder).service
        
        val consoleService = mConsoleService
        if (consoleService == null) {
            Logger.logError(LOG_TAG, "onServiceConnected: mConsoleService is null after assignment")
            return
        }

        setConsoleSessionsListView()

        val intent = intent
        setIntent(null)

        if (consoleService.isConsoleSessionsEmpty) {
            if (mIsVisible) {
                ConsoleInstaller.setupBootstrapIfNeeded(this@ConsoleActivity) {
                    if (mConsoleService == null) return@setupBootstrapIfNeeded
                    try {
                        if (!TerminalSession.isNativeLibraryLoaded()) {
                            showTerminalEngineError()
                            return@setupBootstrapIfNeeded
                        }
                        var launchFailsafe = false
                        if (intent?.extras != null) {
                            launchFailsafe = intent.extras?.getBoolean(CONSOLE_ACTIVITY.EXTRA_FAILSAFE_SESSION, false) ?: false
                        }
                        val restored = !launchFailsafe &&
                            mConsoleTerminalSessionActivityClient?.restoreSessionsFromSnapshot() == true
                        if (!restored) {
                            mConsoleTerminalSessionActivityClient?.addNewSession(launchFailsafe, null)
                        }
                    } catch (e: WindowManager.BadTokenException) {
                        // Activity finished - ignore.
                    }
                }
            } else {
                finishActivityIfNotFinishing()
            }
        } else {
            if (!mIsActivityRecreated && intent != null && Intent.ACTION_RUN == intent.action) {
                val isFailSafe = intent.getBooleanExtra(CONSOLE_ACTIVITY.EXTRA_FAILSAFE_SESSION, false)
                mConsoleTerminalSessionActivityClient?.addNewSession(isFailSafe, null)
            } else {
                mConsoleTerminalSessionActivityClient?.setCurrentSession(
                    mConsoleTerminalSessionActivityClient?.currentStoredSessionOrLast
                )
            }
        }

        // Update the TerminalSession and TerminalEmulator clients
        mConsoleService?.setConsoleTerminalSessionClient(mConsoleTerminalSessionActivityClient)
    }

    override fun onServiceDisconnected(name: ComponentName) {
        Logger.logDebug(LOG_TAG, "onServiceDisconnected")
        finishActivityIfNotFinishing()
    }

    private fun showTerminalEngineError() {
        if (isFinishing || isDestroyed) return
        Logger.logError(LOG_TAG, "Terminal native library unavailable: ${TerminalSession.nativeLibraryLoadError()}")
        MaterialAlertDialogBuilder(this)
            .setTitle("Terminal engine unavailable")
            .setMessage(
                TerminalSession.nativeLibraryLoadError()
                    ?: "The terminal native library failed to load. Reinstall the app to restore it."
            )
            .setPositiveButton("Close") { _, _ -> finish() }
            .setCancelable(false)
            .show()
    }

    private fun saveSessionSnapshot() {
        val service = mConsoleService ?: return
        val sessions = service.consoleSessions.map { consoleSession ->
            val session = consoleSession.terminalSession
            SessionSnapshot(
                cwd = session.getCwd(),
                name = session.mSessionName
            )
        }
        val activeIndex = service.getIndexOfSession(currentSession).coerceAtLeast(0)
        SessionSnapshotStore.save(this, sessions, activeIndex)
    }

    private fun reloadProperties() {
        mProperties?.loadConsolePropertiesFromDisk()
        mConsoleTerminalViewClient?.onReloadProperties()
    }

    private fun applyTerminalSettings() {
        if (!::mTerminalView.isInitialized) return
        val view = mTerminalView
        view.setTextSize(mPreferences?.getFontSize() ?: 14)
        view.keepScreenOn = mPreferences?.shouldKeepScreenOn() == true
        mConsoleTerminalSessionActivityClient?.checkForFontAndColors()
        view.mEmulator?.setCursorStyle()
        view.invalidate()
    }

    private fun setActivityTheme() {
        // Update NightMode.APP_NIGHT_MODE
        ConsoleThemeUtils.setAppNightMode(mProperties?.getNightMode())

        // Set activity night mode
        AppCompatActivityUtils.setNightMode(this, NightMode.getAppNightMode().name, true)
    }

    private fun openDrawerFromHeader() {
        openDrawer()
    }

    fun openDrawer() {
        dismissRightDrawerImmediately()
        if (::mTerminalView.isInitialized) {
            mTerminalView.stopTextSelectionMode()
            mTerminalView.unsetStoredSelectedText()
        }
        val overlay = findViewById<View>(R.id.drawer_overlay_compose) ?: return
        overlay.visibility = View.VISIBLE
        mTerminalDrawerState.targetOpen = true
    }

    fun closeDrawer() {
        mTerminalDrawerState.targetOpen = false
        if (mDrawerState.currentValue == DrawerValue.Closed && mDrawerState.targetValue == DrawerValue.Closed) {
            findViewById<View>(R.id.drawer_overlay_compose)?.visibility = View.INVISIBLE
            findViewById<View>(R.id.activity_console_content)?.translationX = 0f
        }
    }

    fun isDrawerOpen(): Boolean = mTerminalDrawerState.targetOpen || mDrawerState.isOpen

    fun setDrawerGesturesEnabled(enabled: Boolean) {
        mTerminalDrawerState.gesturesEnabled = enabled
    }

    private fun setMargins() {
        val relativeLayout = findViewById<RelativeLayout>(R.id.activity_console_root_relative_layout)
        val terminalView = findViewById<View>(R.id.terminal_view)
        val marginHorizontal = mProperties?.getTerminalMarginHorizontal() ?: 0
        val marginVertical = mProperties?.getTerminalMarginVertical() ?: 0

        // Keep horizontal terminal margins on the terminal content only so the
        // shortcut panel can extend to the screen edges.
        ViewUtils.setLayoutMarginsInDp(relativeLayout, 0, marginVertical, 0, marginVertical)
        ViewUtils.setLayoutMarginsInDp(terminalView, marginHorizontal, 0, marginHorizontal, 0)
    }

    fun addConsoleActivityRootViewGlobalLayoutListener() {
        mConsoleActivityRootView?.viewTreeObserver?.addOnGlobalLayoutListener(mConsoleActivityRootView)
    }

    fun removeConsoleActivityRootViewGlobalLayoutListener() {
        mConsoleActivityRootView?.viewTreeObserver?.removeOnGlobalLayoutListener(mConsoleActivityRootView)
    }

    private fun setConsoleTerminalViewAndClients() {
        val consoleTerminalSessionActivityClient = ConsoleTerminalSessionActivityClient(this)
        mConsoleTerminalSessionActivityClient = consoleTerminalSessionActivityClient
        val consoleTerminalViewClient = ConsoleTerminalViewClient(this, consoleTerminalSessionActivityClient)
        mConsoleTerminalViewClient = consoleTerminalViewClient

        mTerminalView = findViewById(R.id.terminal_view)
        mTerminalView.setTerminalViewClient(consoleTerminalViewClient)

        consoleTerminalViewClient.onCreate()
        consoleTerminalSessionActivityClient.onCreate()
    }

    private fun setConsoleSessionsListView() {
        updateTerminalHeader()
    }

    private fun setTerminalToolbarView(savedInstanceState: Bundle?) {
        mConsoleTerminalExtraKeys = ConsoleTerminalExtraKeys(
            this, mTerminalView,
            mConsoleTerminalViewClient, mConsoleTerminalSessionActivityClient, 0
        )
        mConsoleTerminalExtraKeys2 = ConsoleTerminalExtraKeys(
            this, mTerminalView,
            mConsoleTerminalViewClient, mConsoleTerminalSessionActivityClient, 1
        )

        val terminalToolbarViewPager = terminalToolbarViewPager
        if (mPreferences?.shouldShowTerminalToolbar() == true) {
            terminalToolbarViewPager?.visibility = View.VISIBLE
        }

        val layoutParams = terminalToolbarViewPager?.layoutParams
        mTerminalToolbarDefaultHeight = layoutParams?.height?.toFloat() ?: 0f

        setTerminalToolbarHeight()

        var savedTextInput: String? = null
        if (savedInstanceState != null) {
            savedTextInput = savedInstanceState.getString(ARG_TERMINAL_TOOLBAR_TEXT_INPUT)
        }

        terminalToolbarViewPager?.adapter = TerminalToolbarViewPager.PageAdapter(this, savedTextInput)
        terminalToolbarViewPager?.addOnPageChangeListener(
            TerminalToolbarViewPager.OnPageChangeListener(this, terminalToolbarViewPager)
        )
    }

    fun setTerminalToolbarHeight() {
        val terminalToolbarViewPager = terminalToolbarViewPager ?: return

        val layoutParams = terminalToolbarViewPager.layoutParams
        val extraKeysInfo = if (terminalToolbarViewPager.currentItem == 0) {
            mConsoleTerminalExtraKeys?.getExtraKeysInfo()
        } else {
            mConsoleTerminalExtraKeys2?.getExtraKeysInfo()
        }
        val matrix = extraKeysInfo?.getMatrix()
        layoutParams.height = Math.round(
            mTerminalToolbarDefaultHeight *
                (matrix?.size ?: 0) *
                (mProperties?.getTerminalToolbarHeightScaleFactor() ?: 1f)
        ).toInt()
        terminalToolbarViewPager.layoutParams = layoutParams
    }

    fun toggleTerminalToolbar() {
        val terminalToolbarViewPager = terminalToolbarViewPager ?: return

        val showNow = mPreferences?.toogleShowTerminalToolbar() ?: false
        Logger.showToast(
            this,
            if (showNow) getString(R.string.msg_enabling_terminal_toolbar)
            else getString(R.string.msg_disabling_terminal_toolbar),
            true
        )
        terminalToolbarViewPager.visibility = if (showNow) View.VISIBLE else View.GONE
        if (showNow && isTerminalToolbarTextInputViewSelected) {
            findViewById<View>(R.id.terminal_toolbar_text_input).requestFocus()
        }
    }

    private fun saveTerminalToolbarTextInput(savedInstanceState: Bundle?) {
        if (savedInstanceState == null) return

        val textInputView = findViewById<EditText>(R.id.terminal_toolbar_text_input)
        if (textInputView != null) {
            val textInput = textInputView.text.toString()
            if (textInput.isNotEmpty()) {
                savedInstanceState.putString(ARG_TERMINAL_TOOLBAR_TEXT_INPUT, textInput)
            }
        }
    }

    private fun setTerminalContextMenuView() {
        findViewById<ComposeView>(R.id.terminal_context_menu_compose).setContent {
            ConsoleTheme {
                TerminalContextMenuSheet(
                    visible = mTerminalContextMenuVisible,
                    items = mTerminalContextMenuItems,
                    onDismiss = { hideTerminalContextMenu() },
                    onSelect = { id ->
                        hideTerminalContextMenu()
                        handleContextMenuAction(id)
                    }
                )
            }
        }
    }

    fun showTerminalContextMenu() {
        if (currentSession == null) return
        val selectedText = mTerminalView.storedSelectedText
        val autoFillEnabled = mTerminalView.isAutoFillEnabled
        val items = mutableListOf(
            TerminalContextMenuItem(CONTEXT_MENU_SELECT_URL_ID, getString(R.string.action_select_url), MaterialSymbols.Rounded.Public),
            TerminalContextMenuItem(CONTEXT_MENU_SHARE_TRANSCRIPT_ID, getString(R.string.action_share_transcript), MaterialSymbols.Rounded.Share)
        )
        if (!DataUtils.isNullOrEmpty(selectedText)) {
            items.add(TerminalContextMenuItem(CONTEXT_MENU_SHARE_SELECTED_TEXT, getString(R.string.action_share_selected_text), MaterialSymbols.Rounded.Share))
        }
        if (autoFillEnabled) {
            items.add(TerminalContextMenuItem(CONTEXT_MENU_AUTOFILL_USERNAME, getString(R.string.action_autofill_username), MaterialSymbols.Rounded.TextFields))
            items.add(TerminalContextMenuItem(CONTEXT_MENU_AUTOFILL_PASSWORD, getString(R.string.action_autofill_password), MaterialSymbols.Rounded.TextFields))
        }

        mTerminalContextMenuItems = items
        mTerminalContextMenuVisible = true
        findViewById<View>(R.id.terminal_context_menu_compose)?.visibility = View.VISIBLE
    }

    private fun hideTerminalContextMenu() {
        mTerminalContextMenuVisible = false
        findViewById<View>(R.id.terminal_context_menu_compose)?.visibility = View.INVISIBLE
    }

    private fun setDrawerOverlayView() {
        findViewById<ComposeView>(R.id.drawer_overlay_compose).setContent {
            ConsoleTheme {
                TerminalSessionsDrawer(
                    drawerState = mDrawerState,
                    state = mTerminalDrawerState,
                    onContentOffset = { offset ->
                        findViewById<View>(R.id.activity_console_content)?.translationX = offset
                    },
                    onClosed = {
                        mTerminalDrawerState.targetOpen = false
                        findViewById<View>(R.id.drawer_overlay_compose)?.visibility = View.INVISIBLE
                        findViewById<View>(R.id.activity_console_content)?.translationX = 0f
                    },
                    onNewSession = {
                        mConsoleTerminalSessionActivityClient?.addNewSession(false, null)
                    },
                    onNewSessionLongClick = {
                        showNewSessionDialog()
                    },
                    onSettingsClick = {
                        ActivityUtils.startActivity(this, Intent(this, ComposeSettingsActivity::class.java))
                    },
                    onSessionClick = { session ->
                        switchToSession(session.id)
                    },
                    onSessionDelete = { session ->
                        closeSession(session.id)
                    },
                    onSessionRename = { session, name ->
                        renameSessionFromDrawer(session, name)
                    }
                )
            }
        }
    }

    private fun setRightDrawerOverlayView() {
        findViewById<ComposeView>(R.id.right_drawer_compose).setContent {
            ConsoleTheme {
                TerminalRightDrawer(
                    visible = mRightDrawerVisible,
                    onDismiss = { closeRightDrawer() },
                    onClosed = {
                        findViewById<View>(R.id.right_drawer_compose)?.visibility = View.INVISIBLE
                        findViewById<View>(R.id.activity_console_content)?.translationX = 0f
                    },
                    onContentOffset = { offset ->
                        findViewById<View>(R.id.activity_console_content)?.translationX = offset
                    }
                )
            }
        }
    }

    fun openRightDrawer() {
        if (::mTerminalView.isInitialized) {
            mTerminalView.stopTextSelectionMode()
            mTerminalView.unsetStoredSelectedText()
        }
        closeDrawer()
        findViewById<View>(R.id.right_drawer_compose)?.visibility = View.VISIBLE
        mRightDrawerVisible = true
    }

    fun closeRightDrawer() {
        mRightDrawerVisible = false
    }

    private fun dismissRightDrawerImmediately() {
        mRightDrawerVisible = false
        findViewById<View>(R.id.right_drawer_compose)?.visibility = View.INVISIBLE
        findViewById<View>(R.id.activity_console_content)?.translationX = 0f
    }

    private fun showNewSessionDialog() {
        TextInputDialogUtils.textInput(
            this@ConsoleActivity, R.string.title_create_named_session, null,
            R.string.action_create_named_session_confirm, { text ->
                mConsoleTerminalSessionActivityClient?.addNewSession(false, text)
            },
            R.string.action_new_session_failsafe, { text ->
                mConsoleTerminalSessionActivityClient?.addNewSession(true, text)
            },
            -1, null, null
        )
    }

    private fun setupImeInsetsAnimation() {
        val root = mConsoleActivityRootView ?: return
        ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
            applyWindowInsets(insets)
            insets
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            ViewCompat.setWindowInsetsAnimationCallback(
                root,
                object : WindowInsetsAnimationCompat.Callback(DISPATCH_MODE_CONTINUE_ON_SUBTREE) {
                    override fun onPrepare(animation: WindowInsetsAnimationCompat) {
                        mImeAnimationRunning = true
                        mPendingInsetsRunnable?.let { root.removeCallbacks(it) }
                        mPendingInsetsRunnable = null
                    }

                    override fun onProgress(
                        insets: WindowInsetsCompat,
                        runningAnimations: MutableList<WindowInsetsAnimationCompat>
                    ): WindowInsetsCompat {
                        applyImeShiftForInsets(insets, animate = false)
                        return insets
                    }

                    override fun onEnd(animation: WindowInsetsAnimationCompat) {
                        mImeAnimationRunning = false
                        mPendingInsetsRunnable?.let { root.removeCallbacks(it) }
                        mPendingInsetsRunnable = null
                        val insets = ViewCompat.getRootWindowInsets(root) ?: return
                        applyImeShiftForInsets(insets, animate = false)
                    }
                }
            )
        }
    }

    private fun applyWindowInsets(insets: WindowInsetsCompat) {
        val root = mConsoleActivityRootView ?: return
        val statusTop = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top
        if (root.paddingTop != statusTop) {
            root.setPadding(0, statusTop, 0, 0)
        }

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            applyImeShiftForInsets(insets, animate = true)
            return
        }

        // The insets listener is called with the final IME insets before the
        // WindowInsetsAnimation callback starts. Defer applying them so the
        // animation frames can drive the shift without a pre-jump/flicker.
        mPendingInsetsRunnable?.let { root.removeCallbacks(it) }
        val runnable = Runnable {
            if (!mImeAnimationRunning) {
                applyImeShiftForInsets(insets, animate = false)
            }
        }
        mPendingInsetsRunnable = runnable
        root.postDelayed(runnable, 50L)
    }

    private fun applyImeShiftForInsets(insets: WindowInsetsCompat, animate: Boolean) {
        val imeBottom = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
        val navBottom = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
        applyImeShift(maxOf(imeBottom, navBottom), animate)
    }

    private fun applyImeShift(shift: Int, animate: Boolean) {
        val terminalContainer = findViewById<View>(R.id.drawer_layout) ?: return
        if (animate && Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            val startShift = (terminalContainer.layoutParams as ViewGroup.MarginLayoutParams)
                .bottomMargin.coerceAtLeast(0)
            mImeAnimator?.cancel()
            mImeAnimator = ValueAnimator.ofInt(startShift, shift).apply {
                duration = 220L
                interpolator = DecelerateInterpolator()
                addUpdateListener { animator ->
                    val value = animator.animatedValue as Int
                    val lp = terminalContainer.layoutParams as ViewGroup.MarginLayoutParams
                    if (lp.bottomMargin != value) {
                        lp.bottomMargin = value
                        terminalContainer.layoutParams = lp
                    }
                }
                start()
            }
        } else {
            val lp = terminalContainer.layoutParams as ViewGroup.MarginLayoutParams
            if (lp.bottomMargin != shift) {
                lp.bottomMargin = shift
                terminalContainer.layoutParams = lp
            }
        }
    }

    private fun setTerminalHeaderView() {
        mTerminalHeaderState = TerminalHeaderState()
        findViewById<ComposeView>(R.id.terminal_header_compose).setContent {
            ConsoleTheme {
                TerminalEditorHeader(
                    onMenuClick = { openDrawerFromHeader() },
                    onEnvironmentClick = { openRightDrawer() }
                )
            }
        }
        updateTerminalHeader()
    }

    fun updateTerminalHeader() {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            runOnUiThread { updateTerminalHeader() }
            return
        }
        if (!::mTerminalHeaderState.isInitialized) return

        val consoleSessions = consoleService?.consoleSessions ?: emptyList()
        val liveHandles = consoleSessions.mapTo(HashSet()) { it.terminalSession.mHandle }
        mPendingSessionDeletes.retainAll(liveHandles)

        val headerSessions = consoleSessions.mapNotNull { consoleSession ->
            val session = consoleSession.terminalSession
            TerminalHeaderSession(
                id = session.mHandle,
                title = session.mSessionName?.takeIf { it.isNotBlank() }
                    ?: session.title?.takeIf { it.isNotBlank() }
                    ?: "Session",
                running = session.isRunning
            )
        }
        mTerminalHeaderState.sessions = headerSessions
        mTerminalHeaderState.activeId = currentSession?.mHandle

        val activeId = currentSession?.mHandle
        val drawerSessions = consoleSessions.mapIndexed { index, consoleSession ->
            val session = consoleSession.terminalSession
            val name = session.mSessionName?.takeIf { it.isNotBlank() }
            val title = session.title?.takeIf { it.isNotBlank() }
            TerminalDrawerSession(
                id = session.mHandle,
                index = index + 1,
                name = name,
                title = title,
                running = session.isRunning,
                exitStatus = session.exitStatus,
                isCurrent = session.mHandle == activeId
            )
        }
        if (mTerminalDrawerState.sessions != drawerSessions) {
            mTerminalDrawerState.sessions = drawerSessions
        }
    }

    private fun switchToSession(id: String) {
        val terminalSession = consoleService?.consoleSessions
            ?.firstOrNull { it.terminalSession.mHandle == id }
            ?.terminalSession ?: return
        mConsoleTerminalSessionActivityClient?.setCurrentSession(terminalSession)
    }

    private fun renameSessionFromDrawer(session: TerminalDrawerSession, name: String) {
        val terminalSession = consoleService?.consoleSessions
            ?.firstOrNull { it.terminalSession.mHandle == session.id }
            ?.terminalSession ?: return
        val newName = name.takeIf { it.isNotBlank() }
        terminalSession.mSessionName = newName
        consoleService?.getConsoleSessionForTerminalSession(terminalSession)
            ?.executionCommand?.shellName = newName
        updateTerminalHeader()
    }

    private fun closeSession(id: String) {
        val service = consoleService ?: return
        val sessions = service.consoleSessions
        val index = sessions.indexOfFirst { it.terminalSession.mHandle == id }
        if (index < 0) return
        val terminalSession = sessions[index].terminalSession

        val exitAlreadyRequested = mPendingSessionDeletes.remove(id)
        if (terminalSession.isRunning && !exitAlreadyRequested) {
            mPendingSessionDeletes.add(id)
            terminalSession.finishIfRunning()
            return
        }

        val currentHandle = currentSession?.mHandle
        val wasCurrent = currentHandle == null || currentHandle == id

        if (terminalSession.isRunning) {
            terminalSession.finishIfRunning()
        }
        service.forceRemoveConsoleSession(terminalSession)

        if (wasCurrent) {
            val size = service.consoleSessionsSize
            if (size == 0) {
                finishActivityIfNotFinishing()
            } else {
                val newIndex = if (index >= size) size - 1 else index
                val nextSession = service.getConsoleSession(newIndex)
                if (nextSession != null) {
                    mConsoleTerminalSessionActivityClient?.setCurrentSession(nextSession.terminalSession)
                }
            }
        }
    }

    @Suppress("MissingSuperCall")
    @SuppressLint("RtlHardcoded")
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (isDrawerOpen()) {
            closeDrawer()
        } else {
            finishActivityIfNotFinishing()
        }
    }

    fun finishActivityIfNotFinishing() {
        if (!this@ConsoleActivity.isFinishing) {
            finish()
        }
    }

    /** Show a toast and dismiss the last one if still visible. */
    fun showToast(text: String?, longDuration: Boolean) {
        if (text.isNullOrEmpty()) return
        mLastToast?.cancel()
        mLastToast = Toast.makeText(
            this@ConsoleActivity, text,
            if (longDuration) Toast.LENGTH_LONG else Toast.LENGTH_SHORT
        )
        mLastToast?.setGravity(Gravity.TOP, 0, 0)
        mLastToast?.show()
    }

    override fun onCreateContextMenu(menu: ContextMenu, v: View, menuInfo: ContextMenuInfo?) {
        if (currentSession == null) return

        val autoFillEnabled = mTerminalView.isAutoFillEnabled

        menu.add(Menu.NONE, CONTEXT_MENU_SELECT_URL_ID, Menu.NONE, R.string.action_select_url)
        menu.add(Menu.NONE, CONTEXT_MENU_SHARE_TRANSCRIPT_ID, Menu.NONE, R.string.action_share_transcript)
        if (!DataUtils.isNullOrEmpty(mTerminalView.storedSelectedText)) {
            menu.add(Menu.NONE, CONTEXT_MENU_SHARE_SELECTED_TEXT, Menu.NONE, R.string.action_share_selected_text)
        }
        if (autoFillEnabled) {
            menu.add(Menu.NONE, CONTEXT_MENU_AUTOFILL_USERNAME, Menu.NONE, R.string.action_autofill_username)
        }
        if (autoFillEnabled) {
            menu.add(Menu.NONE, CONTEXT_MENU_AUTOFILL_PASSWORD, Menu.NONE, R.string.action_autofill_password)
        }
    }

    /** Hook system menu to show context menu instead. */
    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        mTerminalView.showContextMenu()
        return false
    }

    override fun onContextItemSelected(item: MenuItem): Boolean {
        return handleContextMenuAction(item.itemId)
    }

    private fun handleContextMenuAction(itemId: Int): Boolean {
        return when (itemId) {
            CONTEXT_MENU_SELECT_URL_ID -> {
                mConsoleTerminalViewClient?.showUrlSelection()
                true
            }
            CONTEXT_MENU_SHARE_TRANSCRIPT_ID -> {
                mConsoleTerminalViewClient?.shareSessionTranscript()
                true
            }
            CONTEXT_MENU_SHARE_SELECTED_TEXT -> {
                mConsoleTerminalViewClient?.shareSelectedText()
                true
            }
            CONTEXT_MENU_AUTOFILL_USERNAME -> {
                mTerminalView.requestAutoFillUsername()
                true
            }
            CONTEXT_MENU_AUTOFILL_PASSWORD -> {
                mTerminalView.requestAutoFillPassword()
                true
            }
            else -> false
        }
    }

    override fun onContextMenuClosed(menu: Menu) {
        super.onContextMenuClosed(menu)
        mTerminalView.onContextMenuClosed(menu)
    }

    /**
     * For processes to access primary external storage, console needs to be granted permissions
     * if targeting targetSdkVersion 30 (android 11) and running on sdk 30 (android 11) and higher.
     */
    fun requestStoragePermission(isPermissionCallback: Boolean) {
        Thread {
            val requestCode = if (isPermissionCallback) -1 else PermissionUtils.REQUEST_GRANT_STORAGE_PERMISSION

            if (PermissionUtils.checkAndRequestLegacyOrManageExternalStoragePermission(
                    this@ConsoleActivity, requestCode, !isPermissionCallback
                )
            ) {
                if (isPermissionCallback) {
                    Logger.logInfoAndShowToast(
                        this@ConsoleActivity, LOG_TAG,
                        getString(app.console.shared.R.string.msg_storage_permission_granted_on_request)
                    )
                }
                ConsoleInstaller.setupStorageSymlinks(this@ConsoleActivity)
            } else {
                if (isPermissionCallback) {
                    Logger.logInfoAndShowToast(
                        this@ConsoleActivity, LOG_TAG,
                        getString(app.console.shared.R.string.msg_storage_permission_not_granted_on_request)
                    )
                }
            }
        }.start()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        Logger.logVerbose(
            LOG_TAG, "onActivityResult: requestCode: $requestCode, resultCode: $resultCode, " +
                "data: ${IntentUtils.getIntentString(data)}"
        )
        if (requestCode == PermissionUtils.REQUEST_GRANT_STORAGE_PERMISSION) {
            requestStoragePermission(true)
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        Logger.logVerbose(
            LOG_TAG, "onRequestPermissionsResult: requestCode: $requestCode, permissions: ${permissions.contentToString()}, " +
                "grantResults: ${grantResults.contentToString()}"
        )
        if (requestCode == PermissionUtils.REQUEST_GRANT_STORAGE_PERMISSION) {
            requestStoragePermission(true)
        }
    }

    val navBarHeight: Int
        get() = mNavBarHeight

    val consoleActivityRootView: ConsoleActivityRootView?
        get() = mConsoleActivityRootView

    val consoleActivityBottomSpaceView: View?
        get() = mConsoleActivityBottomSpaceView

    val extraKeysView: ExtraKeysView?
        get() = mExtraKeysView

    val consoleTerminalExtraKeys: ConsoleTerminalExtraKeys?
        get() = mConsoleTerminalExtraKeys

    fun getConsoleTerminalExtraKeys(position: Int): ConsoleTerminalExtraKeys? {
        return if (position == 0) mConsoleTerminalExtraKeys else mConsoleTerminalExtraKeys2
    }

    fun getExtraKeysView(position: Int): ExtraKeysView? {
        return if (position == 0) mExtraKeysView else mExtraKeysView2
    }

    fun setExtraKeysView(extraKeysView: ExtraKeysView?, position: Int = 0) {
        if (position == 0) mExtraKeysView = extraKeysView else mExtraKeysView2 = extraKeysView
        extraKeysView?.let { view ->
            AppThemeState.get()?.let { scheme -> applyAppThemeToExtraKeys(view, scheme) }
        }
    }

    private fun applyAppThemeToExtraKeys(
        view: ExtraKeysView,
        scheme: androidx.compose.material3.ColorScheme
    ) {
        view.setButtonColors(
            scheme.onSurface.toArgb(),
            scheme.onPrimary.toArgb(),
            scheme.surfaceContainerHighest.toArgb(),
            scheme.surfaceContainerHigh.toArgb()
        )
        view.updateSpecialButtonActiveBackgroundColor(scheme.primary.toArgb())
    }

    private fun applyAppThemeToTerminalToolbar() {
        val scheme = AppThemeState.get() ?: return
        terminalToolbarViewPager?.setBackgroundColor(scheme.surfaceContainerLow.toArgb())
        mExtraKeysView?.let { view ->
            applyAppThemeToExtraKeys(view, scheme)
            view.reload(mConsoleTerminalExtraKeys?.getExtraKeysInfo(), terminalToolbarDefaultHeight)
        }
        mExtraKeysView2?.let { view ->
            applyAppThemeToExtraKeys(view, scheme)
            view.reload(mConsoleTerminalExtraKeys2?.getExtraKeysInfo(), terminalToolbarDefaultHeight)
        }
    }

    val terminalToolbarViewPager: ViewPager?
        get() = findViewById(R.id.terminal_toolbar_view_pager)

    val terminalToolbarDefaultHeight: Float
        get() = mTerminalToolbarDefaultHeight

    val isTerminalViewSelected: Boolean
        get() = terminalToolbarViewPager?.currentItem?.let { it == 0 || it == 1 } ?: false

    val isTerminalToolbarTextInputViewSelected: Boolean
        get() = terminalToolbarViewPager?.currentItem == 2

    fun consoleSessionListNotifyUpdated() {
        updateTerminalHeader()
    }

    val isVisible: Boolean
        get() = mIsVisible

    val isOnResumeAfterOnCreate: Boolean
        get() = mIsOnResumeAfterOnCreate

    val isActivityRecreated: Boolean
        get() = mIsActivityRecreated

    val consoleService: ConsoleService?
        get() = mConsoleService

    val terminalView: TerminalView
        get() = mTerminalView

    val consoleTerminalViewClient: ConsoleTerminalViewClient?
        get() = mConsoleTerminalViewClient

    val consoleTerminalSessionClient: ConsoleTerminalSessionActivityClient?
        get() = mConsoleTerminalSessionActivityClient

    val currentSession: TerminalSession?
        get() = mTerminalView.currentSession

    val preferences: ConsoleAppSharedPreferences?
        get() = mPreferences

    val properties: ConsoleAppSharedProperties?
        get() = mProperties

    private fun registerConsoleActivityBroadcastReceiver() {
        val intentFilter = IntentFilter()
        intentFilter.addAction(CONSOLE_ACTIVITY.ACTION_NOTIFY_APP_CRASH)
        intentFilter.addAction(CONSOLE_ACTIVITY.ACTION_RELOAD_STYLE)
        intentFilter.addAction(CONSOLE_ACTIVITY.ACTION_REQUEST_PERMISSIONS)

        // Android 14+ (API 34+) requires specifying RECEIVER_NOT_EXPORTED for internal receivers
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(mConsoleActivityBroadcastReceiver, intentFilter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(mConsoleActivityBroadcastReceiver, intentFilter)
        }
    }

    private fun unregisterConsoleActivityBroadcastReceiver() {
        unregisterReceiver(mConsoleActivityBroadcastReceiver)
    }

    private fun fixConsoleActivityBroadcastReceiverIntent(intent: Intent?) {
        if (intent == null) return

        val extraReloadStyle = intent.getStringExtra(CONSOLE_ACTIVITY.EXTRA_RELOAD_STYLE)
        if ("storage" == extraReloadStyle) {
            intent.removeExtra(CONSOLE_ACTIVITY.EXTRA_RELOAD_STYLE)
            intent.action = CONSOLE_ACTIVITY.ACTION_REQUEST_PERMISSIONS
        }
    }

    inner class ConsoleActivityBroadcastReceiver : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent?) {
            if (intent == null) return

            if (mIsVisible) {
                fixConsoleActivityBroadcastReceiverIntent(intent)

                when (intent.action) {
                    CONSOLE_ACTIVITY.ACTION_NOTIFY_APP_CRASH -> {
                        Logger.logDebug(LOG_TAG, "Received intent to notify app crash")
                        ConsoleCrashUtils.notifyAppCrashFromCrashLogFile(context, LOG_TAG)
                    }
                    CONSOLE_ACTIVITY.ACTION_RELOAD_STYLE -> {
                        Logger.logDebug(LOG_TAG, "Received intent to reload styling")
                        reloadActivityStyling(intent.getBooleanExtra(CONSOLE_ACTIVITY.EXTRA_RECREATE_ACTIVITY, true))
                    }
                    CONSOLE_ACTIVITY.ACTION_REQUEST_PERMISSIONS -> {
                        Logger.logDebug(LOG_TAG, "Received intent to request storage permissions")
                        requestStoragePermission(false)
                    }
                }
            }
        }
    }

    private fun reloadActivityStyling(recreateActivity: Boolean) {
        if (mProperties != null) {
            reloadProperties()

            mExtraKeysView?.let { view ->
                view.setButtonTextAllCaps(mProperties?.shouldExtraKeysTextBeAllCaps() == true)
                view.reload(mConsoleTerminalExtraKeys?.getExtraKeysInfo(), mTerminalToolbarDefaultHeight)
            }
            mExtraKeysView2?.let { view ->
                view.setButtonTextAllCaps(mProperties?.shouldExtraKeysTextBeAllCaps() == true)
                view.reload(mConsoleTerminalExtraKeys2?.getExtraKeysInfo(), mTerminalToolbarDefaultHeight)
            }
            applyAppThemeToTerminalToolbar()

            // Update NightMode.APP_NIGHT_MODE
            ConsoleThemeUtils.setAppNightMode(mProperties?.getNightMode())
        }

        setMargins()
        setTerminalToolbarHeight()

        FileReceiverActivity.updateFileReceiverActivityComponentsState(this)

        mConsoleTerminalSessionActivityClient?.onReloadActivityStyling()
        mConsoleTerminalViewClient?.onReloadActivityStyling()

        if (recreateActivity) {
            Logger.logDebug(LOG_TAG, "Recreating activity")
            this@ConsoleActivity.recreate()
        }
    }

    companion object {
        private const val CONTEXT_MENU_SELECT_URL_ID = 0
        private const val CONTEXT_MENU_SHARE_TRANSCRIPT_ID = 1
        private const val CONTEXT_MENU_SHARE_SELECTED_TEXT = 10
        private const val CONTEXT_MENU_AUTOFILL_USERNAME = 11
        private const val CONTEXT_MENU_AUTOFILL_PASSWORD = 2

        private const val ARG_TERMINAL_TOOLBAR_TEXT_INPUT = "terminal_toolbar_text_input"
        private const val ARG_ACTIVITY_RECREATED = "activity_recreated"

        private const val LOG_TAG = "ConsoleActivity"

        @JvmStatic
        fun updateConsoleActivityStyling(context: Context, recreateActivity: Boolean) {
            val stylingIntent = Intent(CONSOLE_ACTIVITY.ACTION_RELOAD_STYLE)
            stylingIntent.putExtra(CONSOLE_ACTIVITY.EXTRA_RECREATE_ACTIVITY, recreateActivity)
            context.sendBroadcast(stylingIntent)
        }

        @JvmStatic
        fun startConsoleActivity(context: Context) {
            ActivityUtils.startActivity(context, newInstance(context))
        }

        @JvmStatic
        fun newInstance(context: Context): Intent {
            val intent = Intent(context, ConsoleActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
            return intent
        }
    }
}
