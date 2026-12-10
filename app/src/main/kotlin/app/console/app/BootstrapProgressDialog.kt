package app.console.app

import android.app.Activity
import android.app.Dialog
import android.graphics.drawable.ColorDrawable
import android.view.Window
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import app.console.R
import app.console.app.ui.compose.theme.ConsoleTheme
import app.console.icons.materialsymbols.MaterialSymbols
import app.console.icons.materialsymbols.rounded.KeyboardArrowRight

/**
 * M3 Expressive bootstrap dialog used for both progress and errors.
 *
 * It shows the wavy progress indicator while installing, and switches to an inline error
 * panel with expressive "Try again" / "Abort" buttons when a failure occurs, so the same
 * visual language is used for the whole bootstrap flow.
 */
private val LogFontFamily = FontFamily(Font(R.font.google_sans_code))

class BootstrapProgressDialog(
    private val activity: Activity
) {
    private val status = mutableStateOf("Preparing installation…")
    private val logs = mutableStateListOf<String>()
    private val progress = mutableStateOf(0f)

    private val errorTitle = mutableStateOf<String?>(null)
    private val errorMessage = mutableStateOf<String?>(null)
    private val retryLabel = mutableStateOf("Try again")
    private val abortLabel = mutableStateOf("Abort")
    private var retryAction: (() -> Unit)? = null
    private var abortAction: (() -> Unit)? = null

    private val dialog = Dialog(activity).apply {
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        setCancelable(false)
        setCanceledOnTouchOutside(false)
        window?.setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
        val composeView = ComposeView(activity).apply {
            (activity as? ComponentActivity)?.let { owner ->
                setViewTreeLifecycleOwner(owner)
                setViewTreeViewModelStoreOwner(owner)
                setViewTreeSavedStateRegistryOwner(owner)
            }
            setContent {
                ConsoleTheme {
                    BootstrapProgressContent(
                        status = status.value,
                        logs = logs,
                        progress = progress.value,
                        errorTitle = errorTitle.value,
                        errorMessage = errorMessage.value,
                        retryLabel = retryLabel.value,
                        abortLabel = abortLabel.value,
                        onRetry = { retryAction?.invoke() },
                        onAbort = { abortAction?.invoke() }
                    )
                }
            }
        }
        setContentView(composeView)
        window?.decorView?.let { decor ->
            (activity as? ComponentActivity)?.let { owner ->
                decor.setViewTreeLifecycleOwner(owner)
                decor.setViewTreeViewModelStoreOwner(owner)
                decor.setViewTreeSavedStateRegistryOwner(owner)
            }
        }
    }

    fun show() {
        dialog.show()
        val width = (activity.resources.displayMetrics.widthPixels * 0.92f).toInt()
        dialog.window?.setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT)
    }

    fun dismiss() {
        dialog.dismiss()
    }

    fun setStatus(text: String) {
        activity.runOnUiThread { status.value = text }
    }

    fun setProgress(value: Float) {
        activity.runOnUiThread { progress.value = value.coerceIn(0f, 1f) }
    }

    fun appendLog(text: String) {
        activity.runOnUiThread {
            logs.add(text)
            if (logs.size > 1000) logs.removeAt(0)
        }
    }

    fun updateDownload(downloadedBytes: Long, totalBytes: Long) {
        val downloadedMb = downloadedBytes / (1024.0 * 1024.0)
        val text = if (totalBytes > 0) {
            val totalMb = totalBytes / (1024.0 * 1024.0)
            "Downloading bootstrap… %.1f / %.1f MB".format(downloadedMb, totalMb)
        } else {
            "Downloading bootstrap… %.1f MB".format(downloadedMb)
        }
        setStatus(text)
    }

    /** Switch the same dialog to its expressive error state. */
    fun showError(
        title: String,
        message: String,
        retryLabel: String,
        abortLabel: String,
        onRetry: () -> Unit,
        onAbort: () -> Unit
    ) {
        retryAction = onRetry
        abortAction = onAbort
        activity.runOnUiThread {
            errorTitle.value = title
            errorMessage.value = message
            this.retryLabel.value = retryLabel
            this.abortLabel.value = abortLabel
            if (!dialog.isShowing) show()
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BootstrapProgressContent(
    status: String,
    logs: List<String>,
    progress: Float,
    errorTitle: String?,
    errorMessage: String?,
    retryLabel: String,
    abortLabel: String,
    onRetry: () -> Unit,
    onAbort: () -> Unit
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "bootstrap_progress"
    )
    val hasError = errorMessage != null

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(28.dp),
        tonalElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Text(
                text = if (hasError) (errorTitle ?: "Setup failed") else "Installing Shell",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = if (hasError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Surface(
                color = Color.Transparent,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (hasError) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 190.dp)
                                    .verticalScroll(rememberScrollState())
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = errorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = LogFontFamily,
                                        fontSize = 11.sp,
                                        lineHeight = 15.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    } else {
                        LinearWavyProgressIndicator(
                            progress = { animatedProgress },
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = status,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${(progress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (logs.isNotEmpty()) {
                        LogConsole(logs = logs)
                    }

                    if (hasError) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onAbort,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(abortLabel)
                            }
                            Button(
                                onClick = onRetry,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(retryLabel)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LogConsole(logs: List<String>) {
    val listState = rememberLazyListState()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    var expanded by remember { mutableStateOf(true) }
    val rotation by animateFloatAsState(if (expanded) 90f else 0f, label = "logChevron")

    LaunchedEffect(logs.size, expanded) {
        if (expanded && logs.isNotEmpty()) listState.animateScrollToItem(logs.lastIndex)
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Log",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = MaterialSymbols.Rounded.KeyboardArrowRight,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    modifier = Modifier
                        .size(20.dp)
                        .rotate(rotation),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (expanded) {
                Column(modifier = Modifier.padding(start = 10.dp, end = 10.dp, bottom = 10.dp)) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        items(logs) { line ->
                            Text(
                                text = "› $line",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = LogFontFamily,
                                    fontSize = 10.sp,
                                    lineHeight = 14.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            clipboard.setText(AnnotatedString(logs.joinToString(System.lineSeparator())))
                            Toast.makeText(context, "Log copied", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Copy log")
                    }
                }
            }
        }
    }
}
