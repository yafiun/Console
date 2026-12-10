package app.console.shared.activities

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.Material3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import app.console.shared.R
import app.console.shared.activity.media.AppCompatActivityUtils
import app.console.shared.data.DataUtils
import app.console.shared.errors.Error
import app.console.shared.file.FileUtils
import app.console.shared.file.filesystem.FileType
import app.console.shared.interact.ShareUtils
import app.console.shared.logger.Logger
import app.console.shared.markdown.MarkdownUtils
import app.console.shared.models.ReportInfo
import app.console.shared.theme.NightMode
import io.noties.markwon.recycler.MarkwonAdapter
import io.noties.markwon.recycler.SimpleEntry
import org.commonmark.node.FencedCodeBlock

/**
 * An activity to show reports in markdown format as per CommonMark spec based on config passed as [ReportInfo].
 * Add Following to `AndroidManifest.xml` to use in an app:
 * `<activity android:name="app.console.shared.activities.ReportActivity" android:theme="@style/Theme.AppCompat.ConsoleReportActivity" android:documentLaunchMode="intoExisting" />`
 * and
 * `<receiver android:name="app.console.shared.activities.ReportActivity$ReportActivityBroadcastReceiver"  android:exported="false" />`
 * Receiver **must not** be `exported="true"`!!!
 *
 * Also make an incremental call to [deleteReportInfoFilesOlderThanXDays] in the app to cleanup cached files.
 */
open class ReportActivity : AppCompatActivity() {

    private var mReportInfo: ReportInfo? by mutableStateOf(null)
    private var mReportInfoFilePath: String? = null
    private var mReportActivityMarkdownString: String? = null
    private var mReportMarkdown: String by mutableStateOf("")
    private var mReportCanSave: Boolean by mutableStateOf(false)
    private var mBundle: Bundle? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Logger.logVerbose(LOG_TAG, "onCreate")

        AppCompatActivityUtils.setNightMode(this, NightMode.getAppNightMode().getName(), true)
        enableEdgeToEdge()

        mBundle = intent?.extras ?: savedInstanceState
        updateUI()

        setContent {
            ReportTheme {
                val reportInfo = mReportInfo
                if (reportInfo != null) {
                    ReportScreen(
                        reportInfo = reportInfo,
                        markdown = mReportMarkdown,
                        canSave = mReportCanSave,
                        onBack = { finishAndRemoveTask() },
                        onShare = ::shareReport,
                        onCopy = ::copyReport,
                        onSave = ::saveReport
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        Logger.logVerbose(LOG_TAG, "onNewIntent")

        setIntent(intent)

        deleteReportInfoFile(this, mReportInfoFilePath)
        mBundle = intent.extras
        updateUI()
    }

    private fun updateUI() {
        val bundle = mBundle
        if (bundle == null) {
            finish()
            return
        }

        mReportInfo = null
        mReportInfoFilePath = null

        if (bundle.containsKey(EXTRA_REPORT_INFO_OBJECT_FILE_PATH)) {
            mReportInfoFilePath = bundle.getString(EXTRA_REPORT_INFO_OBJECT_FILE_PATH)
            Logger.logVerbose(LOG_TAG, ReportInfo::class.java.simpleName + " serialized object will be read from file at path \"" + mReportInfoFilePath + "\"")
            val filePath = mReportInfoFilePath
            if (filePath != null) {
                try {
                    val result = FileUtils.readSerializableObjectFromFile(ReportInfo::class.java.simpleName, filePath, ReportInfo::class.java, false)
                    if (result.error != null) {
                        Logger.logErrorExtended(LOG_TAG, result.error.toString())
                        Logger.showToast(this, Error.getMinimalErrorString(result.error), true)
                        finish()
                        return
                    } else {
                        if (result.serializableObject != null)
                            mReportInfo = result.serializableObject as ReportInfo
                    }
                } catch (e: Exception) {
                    Logger.logErrorAndShowToast(this, LOG_TAG, e.message ?: "Unknown error")
                    Logger.logStackTraceWithMessage(LOG_TAG, "Failure while getting " + ReportInfo::class.java.simpleName + " serialized object from file at path \"" + filePath + "\"", e)
                }
            }
        } else {
            @Suppress("DEPRECATION")
            mReportInfo = bundle.getSerializable(EXTRA_REPORT_INFO_OBJECT) as? ReportInfo
        }

        if (mReportInfo == null) {
            finish()
            return
        }

        generateReportActivityMarkdownString()
        mReportMarkdown = mReportActivityMarkdownString ?: ""
        mReportCanSave = mReportInfo?.reportSaveFilePath != null
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        val bundle = mBundle ?: return
        if (bundle.containsKey(EXTRA_REPORT_INFO_OBJECT_FILE_PATH)) {
            outState.putString(EXTRA_REPORT_INFO_OBJECT_FILE_PATH, mReportInfoFilePath)
        } else {
            outState.putSerializable(EXTRA_REPORT_INFO_OBJECT, mReportInfo)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        Logger.logVerbose(LOG_TAG, "onDestroy")

        deleteReportInfoFile(this, mReportInfoFilePath)
    }

    private fun shareReport() {
        val reportInfo = mReportInfo ?: return
        ShareUtils.shareText(this, getString(R.string.title_report_text), ReportInfo.getReportInfoMarkdownString(reportInfo))
    }

    private fun copyReport() {
        val reportInfo = mReportInfo ?: return
        ShareUtils.copyTextToClipboard(this, ReportInfo.getReportInfoMarkdownString(reportInfo), null)
    }

    private fun saveReport() {
        val reportInfo = mReportInfo ?: return
        ShareUtils.saveTextToFile(this, reportInfo.reportSaveFileLabel,
            reportInfo.reportSaveFilePath, ReportInfo.getReportInfoMarkdownString(reportInfo),
            true, REQUEST_GRANT_STORAGE_PERMISSION_FOR_SAVE_FILE)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            Logger.logInfo(LOG_TAG, "Storage permission granted by user on request.")
            if (requestCode == REQUEST_GRANT_STORAGE_PERMISSION_FOR_SAVE_FILE) {
                ShareUtils.saveTextToFile(this, mReportInfo?.reportSaveFileLabel,
                    mReportInfo?.reportSaveFilePath, ReportInfo.getReportInfoMarkdownString(mReportInfo),
                    true, -1)
            }
        } else {
            Logger.logInfo(LOG_TAG, "Storage permission denied by user on request.")
        }
    }

    @OptIn(Material3ExpressiveApi::class)
    @Composable
    private fun ReportTheme(content: @Composable () -> Unit) {
        val darkTheme = isSystemInDarkTheme()
        val context = LocalContext.current
        val colorScheme = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }
            darkTheme -> darkColorScheme()
            else -> lightColorScheme()
        }

        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
            content = content
        )
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun ReportScreen(
        reportInfo: ReportInfo,
        markdown: String,
        canSave: Boolean,
        onBack: () -> Unit,
        onShare: () -> Unit,
        onCopy: () -> Unit,
        onSave: () -> Unit
    ) {
        val isCrash = reportInfo.userAction?.contains("crash", ignoreCase = true) == true ||
            reportInfo.reportTitle?.contains("crash", ignoreCase = true) == true

        val title = if (isCrash) "Crash Log" else "Report Issue"
        val subtitle = if (isCrash) {
            "Crash details, device information and diagnostics"
        } else {
            "Review, copy, share or save this diagnostic report"
        }
        val accentContainer = if (isCrash) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.primaryContainer
        }
        val onAccent = if (isCrash) {
            MaterialTheme.colorScheme.onErrorContainer
        } else {
            MaterialTheme.colorScheme.onPrimaryContainer
        }
        val heroIcon = if (isCrash) Icons.Rounded.Error else Icons.Rounded.BugReport
        val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

        BackHandler(onBack = onBack)

        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                LargeTopAppBar(
                    title = { Text(title) },
                    scrollBehavior = scrollBehavior,
                    navigationIcon = {
                        FilledIconButton(
                            modifier = Modifier.padding(start = 12.dp, top = 4.dp),
                            onClick = onBack,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            )
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back")
                        }
                    }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Surface(
                    color = accentContainer,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(20.dp)
                    ) {
                        Surface(
                            color = onAccent.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = heroIcon,
                                    contentDescription = null,
                                    tint = onAccent,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = onAccent
                            )
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = onAccent.copy(alpha = 0.8f)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReportActionButton(
                        label = "Share",
                        icon = Icons.Rounded.Share,
                        onClick = onShare,
                        modifier = Modifier.weight(1f)
                    )
                    ReportActionButton(
                        label = "Copy",
                        icon = Icons.Rounded.ContentCopy,
                        onClick = onCopy,
                        modifier = Modifier.weight(1f)
                    )
                    ReportActionButton(
                        label = "Save",
                        icon = Icons.Rounded.Save,
                        onClick = onSave,
                        enabled = canSave,
                        modifier = Modifier.weight(1f)
                    )
                }

                ReportBody(
                    label = if (isCrash) "Crash details" else "Report contents",
                    markdown = markdown,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 16.dp, vertical = 0.dp)
                        .padding(bottom = 16.dp)
                )
            }
        }
    }

    @Composable
    private fun ReportActionButton(
        label: String,
        icon: androidx.compose.ui.graphics.vector.ImageVector,
        onClick: () -> Unit,
        modifier: Modifier = Modifier,
        enabled: Boolean = true
    ) {
        FilledTonalButton(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier.height(48.dp),
            contentPadding = PaddingValues(horizontal = 10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(text = label, style = MaterialTheme.typography.labelLarge)
        }
    }

    @Composable
    private fun ReportBody(
        label: String,
        markdown: String,
        modifier: Modifier = Modifier
    ) {
        val context = LocalContext.current
        val recyclerView = remember {
            RecyclerView(context).apply {
                layoutManager = LinearLayoutManager(context)
                overScrollMode = View.OVER_SCROLL_NEVER
                clipToPadding = false
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
            }
        }

        LaunchedEffect(markdown) {
            val markwon = MarkdownUtils.getRecyclerMarkwonBuilder(context)
            val adapter = MarkwonAdapter.builderTextViewIsRoot(R.layout.markdown_adapter_node_default)
                .include(FencedCodeBlock::class.java, SimpleEntry.create(R.layout.markdown_adapter_node_code_block, R.id.code_text_view))
                .build()
            recyclerView.adapter = adapter
            adapter.setMarkdown(markwon, markdown)
            adapter.notifyDataSetChanged()
        }

        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(12.dp),
            modifier = modifier
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 4.dp)
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    AndroidView(
                        factory = { recyclerView },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                }
            }
        }
    }

    /**
     * Generate the markdown [String] to be shown in [ReportActivity].
     */
    private fun generateReportActivityMarkdownString() {
        // We need to reduce chances of OutOfMemoryError happening so reduce new allocations and
        // do not keep output of getReportInfoMarkdownString in memory
        val reportString = StringBuilder()

        mReportInfo?.reportStringPrefix?.let { reportString.append(it) }

        var reportMarkdownString: String? = ReportInfo.getReportInfoMarkdownString(mReportInfo)
        val reportMarkdownStringSize = reportMarkdownString?.toByteArray()?.size ?: 0
        var truncated = false
        if (reportMarkdownStringSize > ACTIVITY_TEXT_SIZE_LIMIT_IN_BYTES) {
            Logger.logVerbose(LOG_TAG, mReportInfo?.reportTitle + " report string size " + reportMarkdownStringSize + " is greater than " + ACTIVITY_TEXT_SIZE_LIMIT_IN_BYTES + " and will be truncated")
            reportString.append(DataUtils.getTruncatedCommandOutput(reportMarkdownString, ACTIVITY_TEXT_SIZE_LIMIT_IN_BYTES, true, false, true))
            truncated = true
        } else {
            reportString.append(reportMarkdownString ?: "")
        }

        // Free reference
        reportMarkdownString = null

        mReportInfo?.reportStringSuffix?.let { reportString.append(it) }

        val reportStringSize = reportString.length
        if (reportStringSize > ACTIVITY_TEXT_SIZE_LIMIT_IN_BYTES) {
            // This may break markdown formatting
            Logger.logVerbose(LOG_TAG, mReportInfo?.reportTitle + " report string total size " + reportStringSize + " is greater than " + ACTIVITY_TEXT_SIZE_LIMIT_IN_BYTES + " and will be truncated")
            mReportActivityMarkdownString = this.getString(R.string.msg_report_truncated) +
                DataUtils.getTruncatedCommandOutput(reportString.toString(), ACTIVITY_TEXT_SIZE_LIMIT_IN_BYTES, true, false, false)
        } else if (truncated) {
            mReportActivityMarkdownString = this.getString(R.string.msg_report_truncated) + reportString.toString()
        } else {
            mReportActivityMarkdownString = reportString.toString()
        }
    }

    /**
     * An intent result containing content and delete intents for [ReportActivity].
     */
    class NewInstanceResult(
        /** An intent that can be used to start the [ReportActivity]. */
        @JvmField var contentIntent: Intent?,
        /** An intent that can should be added as the [android.app.Notification.deleteIntent]
         * by a call to [android.app.PendingIntent.getBroadcast]
         * so that [ReportActivityBroadcastReceiver] can do cleanup of [EXTRA_REPORT_INFO_OBJECT_FILE_PATH]. */
        @JvmField var deleteIntent: Intent?
    )

    /**
     * The [BroadcastReceiver] for [ReportActivity] that currently does cleanup when
     * [android.app.Notification.deleteIntent] is called. It must be registered in `AndroidManifest.xml`.
     */
    class ReportActivityBroadcastReceiver : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (context == null || intent == null) return

            val action = intent.action
            Logger.logVerbose(BROADCAST_LOG_TAG, "onReceive: \"$action\" action")

            if (ACTION_DELETE_REPORT_INFO_OBJECT_FILE == action) {
                val bundle = intent.extras ?: return
                if (bundle.containsKey(EXTRA_REPORT_INFO_OBJECT_FILE_PATH)) {
                    deleteReportInfoFile(context, bundle.getString(EXTRA_REPORT_INFO_OBJECT_FILE_PATH))
                }
            }
        }

        companion object {
            private const val BROADCAST_LOG_TAG = "ReportActivityBroadcastReceiver"
        }
    }

    companion object {
        private val CLASS_NAME = ReportActivity::class.java.canonicalName
        private val ACTION_DELETE_REPORT_INFO_OBJECT_FILE = "$CLASS_NAME.ACTION_DELETE_REPORT_INFO_OBJECT_FILE"

        private val EXTRA_REPORT_INFO_OBJECT = "$CLASS_NAME.EXTRA_REPORT_INFO_OBJECT"
        private val EXTRA_REPORT_INFO_OBJECT_FILE_PATH = "$CLASS_NAME.EXTRA_REPORT_INFO_OBJECT_FILE_PATH"

        private const val CACHE_DIR_BASENAME = "report_activity"
        private const val CACHE_FILE_BASENAME_PREFIX = "report_info_"

        const val REQUEST_GRANT_STORAGE_PERMISSION_FOR_SAVE_FILE = 1000

        const val ACTIVITY_TEXT_SIZE_LIMIT_IN_BYTES = 1000 * 1024 // 1MB

        private const val LOG_TAG = "ReportActivity"

        /**
         * Start the [ReportActivity].
         *
         * @param context The [Context] for operations.
         * @param reportInfo The [ReportInfo] containing info that needs to be displayed.
         */
        @JvmStatic
        fun startReportActivity(context: Context, reportInfo: ReportInfo) {
            val result = newInstance(context, reportInfo)
            if (result.contentIntent == null) return
            context.startActivity(result.contentIntent)
        }

        /**
         * Get content and delete intents for the [ReportActivity] that can be used to start it
         * and do cleanup.
         *
         * If [ReportInfo] size is too large, then a TransactionTooLargeException will be thrown
         * so its object may be saved to a file in the [Context.getCacheDir]. Then when activity
         * starts, its read back and the file is deleted in [onDestroy].
         * Note that files may still be left if [onDestroy] is not called or doesn't finish.
         * A separate cleanup routine is implemented from that case by
         * [deleteReportInfoFilesOlderThanXDays] which should be called
         * incrementally or at app startup.
         *
         * @param context The [Context] for operations.
         * @param reportInfo The [ReportInfo] containing info that needs to be displayed.
         * @return Returns [NewInstanceResult].
         */
        @JvmStatic
        fun newInstance(context: Context, reportInfo: ReportInfo): NewInstanceResult {
            val size = DataUtils.getSerializedSize(reportInfo)
            if (size > DataUtils.TRANSACTION_SIZE_LIMIT_IN_BYTES) {
                val reportInfoDirectoryPath = getReportInfoDirectoryPath(context)
                val reportInfoFilePath = "$reportInfoDirectoryPath/$CACHE_FILE_BASENAME_PREFIX${reportInfo.reportTimestamp}"
                Logger.logVerbose(LOG_TAG, reportInfo.reportTitle + " " + ReportInfo::class.java.simpleName + " serialized object size " + size + " is greater than " + DataUtils.TRANSACTION_SIZE_LIMIT_IN_BYTES + " and it will be written to file at path \"" + reportInfoFilePath + "\"")
                val error = FileUtils.writeSerializableObjectToFile(ReportInfo::class.java.simpleName, reportInfoFilePath, reportInfo)
                if (error != null) {
                    Logger.logErrorExtended(LOG_TAG, error.toString())
                    Logger.showToast(context, Error.getMinimalErrorString(error), true)
                    return NewInstanceResult(null, null)
                }

                return NewInstanceResult(createContentIntent(context, null, reportInfoFilePath),
                    createDeleteIntent(context, reportInfoFilePath))
            } else {
                return NewInstanceResult(createContentIntent(context, reportInfo, null),
                    null)
            }
        }

        private fun createContentIntent(context: Context, reportInfo: ReportInfo?, reportInfoFilePath: String?): Intent {
            val intent = Intent(context, ReportActivity::class.java)
            val bundle = Bundle()

            if (reportInfoFilePath != null) {
                bundle.putString(EXTRA_REPORT_INFO_OBJECT_FILE_PATH, reportInfoFilePath)
            } else {
                bundle.putSerializable(EXTRA_REPORT_INFO_OBJECT, reportInfo)
            }

            intent.putExtras(bundle)

            // Note that ReportActivity should have `documentLaunchMode="intoExisting"` set in `AndroidManifest.xml`
            // which has equivalent behaviour to FLAG_ACTIVITY_NEW_DOCUMENT.
            // FLAG_ACTIVITY_SINGLE_TOP must also be passed for onNewIntent to be called.
            intent.flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NEW_DOCUMENT
            return intent
        }

        private fun createDeleteIntent(context: Context, reportInfoFilePath: String?): Intent? {
            if (reportInfoFilePath == null) return null

            val intent = Intent(context, ReportActivityBroadcastReceiver::class.java)
            intent.action = ACTION_DELETE_REPORT_INFO_OBJECT_FILE

            val bundle = Bundle()
            bundle.putString(EXTRA_REPORT_INFO_OBJECT_FILE_PATH, reportInfoFilePath)
            intent.putExtras(bundle)

            return intent
        }

        private fun getReportInfoDirectoryPath(context: Context): String {
            // Canonicalize to solve /data/data and /data/user/0 issues when comparing with reportInfoFilePath
            return FileUtils.getCanonicalPath(context.cacheDir.absolutePath, null) + "/" + CACHE_DIR_BASENAME
        }

        private fun deleteReportInfoFile(context: Context?, reportInfoFilePath: String?) {
            if (context == null || reportInfoFilePath == null) return

            // Extra protection for mainly if someone set `exported="true"` for ReportActivityBroadcastReceiver
            val reportInfoDirectoryPath = getReportInfoDirectoryPath(context)
            val canonicalPath = FileUtils.getCanonicalPath(reportInfoFilePath, null)
            if (canonicalPath != reportInfoDirectoryPath && canonicalPath.startsWith("$reportInfoDirectoryPath/")) {
                Logger.logVerbose(LOG_TAG, "Deleting " + ReportInfo::class.java.simpleName + " serialized object file at path \"" + canonicalPath + "\"")
                val error = FileUtils.deleteRegularFile(ReportInfo::class.java.simpleName, canonicalPath, true)
                if (error != null) {
                    Logger.logErrorExtended(LOG_TAG, error.toString())
                }
            } else {
                Logger.logError(LOG_TAG, "Not deleting " + ReportInfo::class.java.simpleName + " serialized object file at path \"" + canonicalPath + "\" since its not under \"" + reportInfoDirectoryPath + "\"")
            }
        }

        /**
         * Delete [ReportInfo] serialized object files from cache older than x days. If a notification
         * has still not been opened after x days that's using a PendingIntent to ReportActivity, then
         * opening the notification will throw a file not found error, so choose days value appropriately
         * or check if a notification is still active if tracking notification ids.
         * The [Context] object passed must be of the same package with which [newInstance]
         * was called since a call to [Context.getCacheDir] is made.
         *
         * @param context The [Context] for operations.
         * @param days The x amount of days before which files should be deleted. This must be `>=0`.
         * @param isSynchronous If set to `true`, then the command will be executed in the
         *                      caller thread and results returned synchronously.
         *                      If set to `false`, then a new thread is started run the commands
         *                      asynchronously in the background and control is returned to the caller thread.
         * @return Returns the `error` if deleting was not successful, otherwise `null`.
         */
        @JvmStatic
        fun deleteReportInfoFilesOlderThanXDays(context: Context, days: Int, isSynchronous: Boolean): Error? {
            return if (isSynchronous) {
                deleteReportInfoFilesOlderThanXDaysInner(context, days)
            } else {
                Thread {
                    val error = deleteReportInfoFilesOlderThanXDaysInner(context, days)
                    if (error != null) {
                        Logger.logErrorExtended(LOG_TAG, error.toString())
                    }
                }.start()
                null
            }
        }

        private fun deleteReportInfoFilesOlderThanXDaysInner(context: Context, days: Int): Error? {
            // Only regular files are deleted and subdirectories are not checked
            val reportInfoDirectoryPath = getReportInfoDirectoryPath(context)
            Logger.logVerbose(LOG_TAG, "Deleting " + ReportInfo::class.java.simpleName + " serialized object files under directory path \"" + reportInfoDirectoryPath + "\" older than " + days + " days")
            return FileUtils.deleteFilesOlderThanXDays(ReportInfo::class.java.simpleName, reportInfoDirectoryPath, null, days, true, FileType.REGULAR.getValue())
        }
    }
}
