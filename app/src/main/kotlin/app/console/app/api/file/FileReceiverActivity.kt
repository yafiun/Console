package app.console.app.api.file

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Patterns

import androidx.appcompat.app.AppCompatActivity

import app.console.R
import app.console.shared.android.PackageUtils
import app.console.shared.data.DataUtils
import app.console.shared.data.IntentUtils
import app.console.shared.net.uri.UriUtils
import app.console.shared.interact.MessageDialogUtils
import app.console.shared.net.uri.UriScheme
import app.console.shared.console.interact.TextInputDialogUtils
import app.console.shared.console.ConsoleConstants
import app.console.shared.console.ConsoleConstants.CONSOLE_APP
import app.console.shared.console.ConsoleConstants.CONSOLE_APP.CONSOLE_SERVICE
import app.console.app.ConsoleService
import app.console.shared.logger.Logger
import app.console.shared.console.settings.properties.ConsoleAppSharedProperties
import app.console.shared.console.settings.properties.ConsolePropertyConstants

import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileNotFoundException
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.nio.charset.StandardCharsets
import java.util.regex.Pattern

open class FileReceiverActivity : AppCompatActivity() {

    /**
     * If the activity should be finished when the name input dialog is dismissed. This is disabled
     * before showing an error dialog, since the act of showing the error dialog will cause the
     * name input dialog to be implicitly dismissed, and we do not want to finish the activity directly
     * when showing the error dialog.
     */
    var mFinishOnDismissNameDialog = true

    override fun onResume() {
        super.onResume()

        val intent = intent
        val action = intent.action
        val type = intent.type
        val scheme = intent.scheme

        Logger.logVerbose(LOG_TAG, "Intent Received:\n" + IntentUtils.getIntentString(intent))

        val sharedTitle = IntentUtils.getStringExtraIfSet(intent, Intent.EXTRA_TITLE, null)

        if (Intent.ACTION_SEND == action && type != null) {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
            @Suppress("DEPRECATION")
            val sharedUri = intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)

            if (sharedUri != null) {
                handleContentUri(sharedUri, sharedTitle)
            } else if (sharedText != null) {
                if (isSharedTextAnUrl(sharedText)) {
                    handleUrlAndFinish(sharedText)
                } else {
                    var subject = IntentUtils.getStringExtraIfSet(intent, Intent.EXTRA_SUBJECT, null)
                    if (subject == null) subject = sharedTitle
                    if (subject != null) subject += ".txt"
                    promptNameAndSave(ByteArrayInputStream(sharedText.toByteArray(StandardCharsets.UTF_8)), subject)
                }
            } else {
                showErrorDialogAndQuit("Send action without content - nothing to save.")
            }
        } else {
            val dataUri = intent.data

            if (dataUri == null) {
                showErrorDialogAndQuit("Data uri not passed.")
                return
            }

            if (UriScheme.SCHEME_CONTENT == scheme) {
                handleContentUri(dataUri, sharedTitle)
            } else if (UriScheme.SCHEME_FILE == scheme) {
                Logger.logVerbose(LOG_TAG, "uri: \"$dataUri\", path: \"${dataUri.path}\", fragment: \"${dataUri.fragment}\"")

                // Get full path including fragment (anything after last "#")
                val path = UriUtils.getUriFilePathWithFragment(dataUri)
                if (DataUtils.isNullOrEmpty(path)) {
                    showErrorDialogAndQuit("File path from data uri is null, empty or invalid.")
                    return
                }

                val file = File(path)
                try {
                    val inputStream = FileInputStream(file)
                    promptNameAndSave(inputStream, file.name)
                } catch (e: FileNotFoundException) {
                    showErrorDialogAndQuit("Cannot open file: ${e.message}.")
                }
            } else {
                showErrorDialogAndQuit("Unable to receive any file or URL.")
            }
        }
    }

    fun showErrorDialogAndQuit(message: String) {
        mFinishOnDismissNameDialog = false
        MessageDialogUtils.showMessage(this,
            API_TAG, message,
            null, { _, _ -> finish() },
            null, null,
            { finish() })
    }

    fun handleContentUri(uri: Uri, subjectFromIntent: String?) {
        try {
            Logger.logVerbose(LOG_TAG, "uri: \"$uri\", path: \"${uri.path}\", fragment: \"${uri.fragment}\"")

            var attachmentFileName: String? = null

            val projection = arrayOf(OpenableColumns.DISPLAY_NAME)
            contentResolver.query(uri, projection, null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val fileNameColumnId = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (fileNameColumnId >= 0) attachmentFileName = c.getString(fileNameColumnId)
                }
            }

            if (attachmentFileName == null) attachmentFileName = subjectFromIntent
            if (attachmentFileName == null) attachmentFileName = UriUtils.getUriFileBasename(uri, true)

            val inputStream = contentResolver.openInputStream(uri)
            promptNameAndSave(inputStream, attachmentFileName)
        } catch (e: Exception) {
            showErrorDialogAndQuit("Unable to handle shared content:\n\n${e.message}")
            Logger.logStackTraceWithMessage(LOG_TAG, "handleContentUri(uri=$uri) failed", e)
        }
    }

    fun promptNameAndSave(inputStream: InputStream?, attachmentFileName: String?) {
        TextInputDialogUtils.textInput(this, R.string.title_file_received, attachmentFileName,
            R.string.action_file_received_edit, { text ->
                val outFile = saveStreamWithName(inputStream, text) ?: return@textInput

                val editorProgramFile = File(EDITOR_PROGRAM)
                if (!editorProgramFile.isFile) {
                    showErrorDialogAndQuit("The following file does not exist:\n\$HOME/bin/console-file-editor\n\n" +
                        "Create this file as a script or a symlink - it will be called with the received file as only argument.")
                    return@textInput
                }

                // Do this for the user if necessary:
                editorProgramFile.setExecutable(true)

                val scriptUri = UriUtils.getFileUri(EDITOR_PROGRAM)

                val executeIntent = Intent(CONSOLE_SERVICE.ACTION_SERVICE_EXECUTE, scriptUri)
                executeIntent.setClass(this@FileReceiverActivity, ConsoleService::class.java)
                executeIntent.putExtra(CONSOLE_SERVICE.EXTRA_ARGUMENTS, arrayOf(outFile.absolutePath))
                startService(executeIntent)
                finish()
            },
            R.string.action_file_received_open_directory, { text ->
                if (saveStreamWithName(inputStream, text) == null) return@textInput

                val executeIntent = Intent(CONSOLE_SERVICE.ACTION_SERVICE_EXECUTE)
                executeIntent.putExtra(CONSOLE_SERVICE.EXTRA_WORKDIR, CONSOLE_RECEIVEDIR)
                executeIntent.setClass(this@FileReceiverActivity, ConsoleService::class.java)
                startService(executeIntent)
                finish()
            },
            android.R.string.cancel, { finish() }, { dialog ->
                if (mFinishOnDismissNameDialog) finish()
            })
    }

    fun saveStreamWithName(inputStream: InputStream?, attachmentFileName: String?): File? {
        val receiveDir = File(CONSOLE_RECEIVEDIR)

        if (DataUtils.isNullOrEmpty(attachmentFileName)) {
            showErrorDialogAndQuit("File name cannot be null or empty")
            return null
        }

        if (!receiveDir.isDirectory && !receiveDir.mkdirs()) {
            showErrorDialogAndQuit("Cannot create directory: ${receiveDir.absolutePath}")
            return null
        }

        try {
            val outFile = File(receiveDir, attachmentFileName!!)
            FileOutputStream(outFile).use { f ->
                val buffer = ByteArray(4096)
                var readBytes: Int
                while (inputStream?.read(buffer).also { readBytes = it ?: -1 } != null && readBytes > 0) {
                    f.write(buffer, 0, readBytes)
                }
            }
            return outFile
        } catch (e: IOException) {
            showErrorDialogAndQuit("Error saving file:\n\n$e")
            Logger.logStackTraceWithMessage(LOG_TAG, "Error saving file", e)
            return null
        }
    }

    fun handleUrlAndFinish(url: String) {
        val urlOpenerProgramFile = File(URL_OPENER_PROGRAM)
        if (!urlOpenerProgramFile.isFile) {
            showErrorDialogAndQuit("The following file does not exist:\n\$HOME/bin/console-url-opener\n\n" +
                "Create this file as a script or a symlink - it will be called with the shared URL as the first argument.")
            return
        }

        // Do this for the user if necessary:
        urlOpenerProgramFile.setExecutable(true)

        val urlOpenerProgramUri = UriUtils.getFileUri(URL_OPENER_PROGRAM)

        val executeIntent = Intent(CONSOLE_SERVICE.ACTION_SERVICE_EXECUTE, urlOpenerProgramUri)
        executeIntent.setClass(this@FileReceiverActivity, ConsoleService::class.java)
        executeIntent.putExtra(CONSOLE_SERVICE.EXTRA_ARGUMENTS, arrayOf(url))
        startService(executeIntent)
        finish()
    }

    companion object {
        val CONSOLE_RECEIVEDIR = ConsoleConstants.CONSOLE_FILES_DIR_PATH + "/home/downloads"
        val EDITOR_PROGRAM = ConsoleConstants.CONSOLE_HOME_DIR_PATH + "/bin/console-file-editor"
        val URL_OPENER_PROGRAM = ConsoleConstants.CONSOLE_HOME_DIR_PATH + "/bin/console-url-opener"

        private val API_TAG = ConsoleConstants.CONSOLE_APP_NAME + "FileReceiver"

        private const val LOG_TAG = "FileReceiverActivity"

        @JvmStatic
        fun isSharedTextAnUrl(sharedText: String?): Boolean {
            if (sharedText.isNullOrEmpty()) return false

            return Patterns.WEB_URL.matcher(sharedText).matches()
                || Pattern.matches("magnet:\\?xt=urn:btih:.*?", sharedText)
        }

        /**
         * Update [CONSOLE_APP.FILE_SHARE_RECEIVER_ACTIVITY_CLASS_NAME] component state depending on
         * [ConsolePropertyConstants.KEY_DISABLE_FILE_SHARE_RECEIVER] value and
         * [CONSOLE_APP.FILE_VIEW_RECEIVER_ACTIVITY_CLASS_NAME] component state depending on
         * [ConsolePropertyConstants.KEY_DISABLE_FILE_VIEW_RECEIVER] value.
         */
        @JvmStatic
        fun updateFileReceiverActivityComponentsState(context: Context) {
            Thread {
                val properties = ConsoleAppSharedProperties.getProperties() ?: return@Thread

                var errmsg: String?
                var state: Boolean

                state = !properties.isFileShareReceiverDisabled()
                Logger.logVerbose(LOG_TAG, "Setting ${CONSOLE_APP.FILE_SHARE_RECEIVER_ACTIVITY_CLASS_NAME} component state to $state")
                errmsg = PackageUtils.setComponentState(context, ConsoleConstants.CONSOLE_PACKAGE_NAME,
                    CONSOLE_APP.FILE_SHARE_RECEIVER_ACTIVITY_CLASS_NAME,
                    state, null, false, false)
                if (errmsg != null)
                    Logger.logError(LOG_TAG, errmsg)

                state = !properties.isFileViewReceiverDisabled()
                Logger.logVerbose(LOG_TAG, "Setting ${CONSOLE_APP.FILE_VIEW_RECEIVER_ACTIVITY_CLASS_NAME} component state to $state")
                errmsg = PackageUtils.setComponentState(context, ConsoleConstants.CONSOLE_PACKAGE_NAME,
                    CONSOLE_APP.FILE_VIEW_RECEIVER_ACTIVITY_CLASS_NAME,
                    state, null, false, false)
                if (errmsg != null)
                    Logger.logError(LOG_TAG, errmsg)
            }.start()
        }
    }
}
