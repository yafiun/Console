package app.console.app.terminal.io

import android.annotation.SuppressLint
import android.view.View
import app.console.app.ConsoleActivity
import app.console.app.terminal.ConsoleTerminalSessionActivityClient
import app.console.app.terminal.ConsoleTerminalViewClient
import app.console.shared.logger.Logger
import app.console.shared.console.extrakeys.ExtraKeysConstants
import app.console.shared.console.extrakeys.ExtraKeysInfo
import app.console.shared.console.settings.properties.ConsolePropertyConstants
import app.console.shared.console.settings.properties.ConsoleSharedProperties
import app.console.shared.console.terminal.io.TerminalExtraKeys
import app.console.view.TerminalView
import org.json.JSONException

class ConsoleTerminalExtraKeys(
    private val mActivity: ConsoleActivity,
    terminalView: TerminalView,
    private val mConsoleTerminalViewClient: ConsoleTerminalViewClient?,
    private val mConsoleTerminalSessionActivityClient: ConsoleTerminalSessionActivityClient?,
    private val mExtraKeysPage: Int = 0
) : TerminalExtraKeys(terminalView) {

    private var mExtraKeysInfo: ExtraKeysInfo? = null

    init {
        setExtraKeys()
    }

    /**
     * Set the terminal extra keys and style.
     */
    private fun setExtraKeys() {
        mExtraKeysInfo = null

        val extraKeysKey = if (mExtraKeysPage == 0) ConsolePropertyConstants.KEY_EXTRA_KEYS else ConsolePropertyConstants.KEY_EXTRA_KEYS2
        val defaultExtraKeys = if (mExtraKeysPage == 0) ConsolePropertyConstants.DEFAULT_IVALUE_EXTRA_KEYS else ConsolePropertyConstants.DEFAULT_IVALUE_EXTRA_KEYS2

        try {
            // The mMap stores the extra key and style string values while loading properties
            // Check {@link #getExtraKeysInternalPropertyValueFromValue(String)} and
            // {@link #getExtraKeysStyleInternalPropertyValueFromValue(String)}
            val extrakeys = mActivity.properties?.getInternalPropertyValue(extraKeysKey, true) as? String
            var extraKeysStyle = mActivity.properties?.getInternalPropertyValue(ConsolePropertyConstants.KEY_EXTRA_KEYS_STYLE, true) as? String

            val extraKeyDisplayMap = ExtraKeysInfo.getCharDisplayMapForStyle(extraKeysStyle)
            if (ExtraKeysConstants.EXTRA_KEY_DISPLAY_MAPS.DEFAULT_CHAR_DISPLAY == extraKeyDisplayMap && 
                ConsolePropertyConstants.DEFAULT_IVALUE_EXTRA_KEYS_STYLE != extraKeysStyle) {
                Logger.logError(ConsoleSharedProperties.LOG_TAG, "The style \"$extraKeysStyle\" for the key \"${ConsolePropertyConstants.KEY_EXTRA_KEYS_STYLE}\" is invalid. Using default style instead.")
                extraKeysStyle = ConsolePropertyConstants.DEFAULT_IVALUE_EXTRA_KEYS_STYLE
            }

            mExtraKeysInfo = ExtraKeysInfo(
                extrakeys ?: defaultExtraKeys,
                extraKeysStyle,
                ExtraKeysConstants.CONTROL_CHARS_ALIASES
            )
        } catch (e: JSONException) {
            Logger.showToast(mActivity, "Could not load and set the \"${ConsolePropertyConstants.KEY_EXTRA_KEYS}\" property from the properties file: $e", true)
            Logger.logStackTraceWithMessage(LOG_TAG, "Could not load and set the \"${ConsolePropertyConstants.KEY_EXTRA_KEYS}\" property from the properties file: ", e)

            try {
                mExtraKeysInfo = ExtraKeysInfo(
                    defaultExtraKeys,
                    ConsolePropertyConstants.DEFAULT_IVALUE_EXTRA_KEYS_STYLE,
                    ExtraKeysConstants.CONTROL_CHARS_ALIASES
                )
            } catch (e2: JSONException) {
                Logger.showToast(mActivity, "Can't create default extra keys", true)
                Logger.logStackTraceWithMessage(LOG_TAG, "Could create default extra keys: ", e)
                mExtraKeysInfo = null
            }
        }
    }

    fun getExtraKeysInfo(): ExtraKeysInfo? {
        return mExtraKeysInfo
    }

    @SuppressLint("RtlHardcoded")
    override fun onTerminalExtraKeyButtonClick(
        view: View,
        key: String,
        ctrlDown: Boolean,
        altDown: Boolean,
        shiftDown: Boolean,
        fnDown: Boolean
    ) {
        when (key) {
            "KEYBOARD", "KB" -> {
                mConsoleTerminalViewClient?.onToggleSoftKeyboardRequest()
            }
            "DRAWER" -> {
                val activity = mConsoleTerminalViewClient?.activity
                if (activity != null) {
                    if (activity.isDrawerOpen()) {
                        activity.closeDrawer()
                    } else {
                        activity.openDrawer()
                    }
                }
            }
            "PASTE" -> {
                mConsoleTerminalSessionActivityClient?.onPasteTextFromClipboard(null)
            }
            "SCROLL" -> {
                val terminalView = mConsoleTerminalViewClient?.activity?.terminalView
                terminalView?.mEmulator?.toggleAutoScrollDisabled()
            }
            else -> {
                super.onTerminalExtraKeyButtonClick(view, key, ctrlDown, altDown, shiftDown, fnDown)
            }
        }
    }

    companion object {
        private const val LOG_TAG = "ConsoleTerminalExtraKeys"
    }
}
