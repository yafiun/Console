package app.console.app.ui.setup

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.widget.Toast
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.content.res.AppCompatResources
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import app.console.R
import app.console.app.ConsoleInstaller
import app.console.app.backup.TerminalBackupEngine
import app.console.app.ui.settings.components.SettingsCardShape
import app.console.app.ui.settings.components.SettingsCardSwitch
import app.console.app.ui.settings.components.SettingsSubsection
import app.console.app.ui.settings.data.SettingsDataStore
import app.console.icons.materialsymbols.MaterialSymbols
import app.console.icons.materialsymbols.automirroredrounded.ArrowBack
import app.console.icons.materialsymbols.automirroredrounded.ArrowForward
import app.console.icons.materialsymbols.automirroredrounded.OpenInNew
import app.console.icons.materialsymbols.rounded.Download
import app.console.icons.materialsymbols.rounded.KeyboardArrowRight
import app.console.icons.materialsymbols.rounded.Palette
import app.console.icons.materialsymbols.rounded.Settings
import app.console.icons.materialsymbols.rounded.Storage
import app.console.icons.materialsymbols.rounded.Terminal
import app.console.icons.materialsymbols.rounded.Tune
import app.console.icons.materialsymbols.roundedfilled.CheckCircle
import app.console.shared.console.ConsoleConstants
import java.io.File
import kotlinx.coroutines.launch

private const val PAGE_COUNT = 5

private val LogFontFamily = FontFamily(Font(R.font.google_sans_code))

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SetupWizardScreen(
    settingsDataStore: SettingsDataStore,
    initialInstalled: Boolean,
    onFinish: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { PAGE_COUNT })
    val settings by settingsDataStore.settingsFlow.collectAsState(initial = null)
    val isLastPage = pagerState.currentPage == PAGE_COUNT - 1
    var installed by remember { mutableStateOf(initialInstalled) }
    var installing by remember { mutableStateOf(false) }

    // When the Ubuntu install finishes on the bootstrap page, move to the completion page.
    LaunchedEffect(installed) {
        if (installed && pagerState.currentPage == 3) {
            pagerState.animateScrollToPage(4)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars)
                .padding(horizontal = 24.dp)
                .padding(top = 8.dp, bottom = 20.dp)
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f),
                beyondViewportPageCount = 1,
                verticalAlignment = Alignment.Top
            ) { page ->
                when (page) {
                    0 -> WelcomePage()
                    1 -> AppearancePage(
                        themeMode = settings?.themeMode ?: "system",
                        dynamicTheme = settings?.dynamicThemeEnabled ?: true,
                        onThemeMode = { mode ->
                            scope.launch { settingsDataStore.updateSetting(SettingsDataStore.Keys.THEME_MODE, mode) }
                        },
                        onDynamicTheme = { enabled ->
                            scope.launch { settingsDataStore.updateSetting(SettingsDataStore.Keys.DYNAMIC_THEME, enabled) }
                        }
                    )
                    2 -> PermissionsPage()
                    3 -> BootstrapPage(
                        installed = installed,
                        installing = installing,
                        onInstallingChange = { installing = it },
                        onInstalled = { installed = true }
                    )
                    else -> CompletePage()
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            val animatedProgress by animateFloatAsState(
                targetValue = (pagerState.currentPage + 1f) / PAGE_COUNT,
                animationSpec = spring(stiffness = Spring.StiffnessLow),
                label = "setupProgress"
            )

            Text(
                text = "Step ${pagerState.currentPage + 1} of $PAGE_COUNT",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))
            LinearWavyProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (pagerState.currentPage > 0) {
                    FilledTonalIconButton(
                        onClick = {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                        },
                        shapes = IconButtonDefaults.shapes(),
                        enabled = !installing,
                        modifier = Modifier.size(56.dp)
                    ) {
                        Icon(MaterialSymbols.AutoMirroredRounded.ArrowBack, contentDescription = "Back")
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                Button(
                    onClick = {
                        if (isLastPage) {
                            onFinish()
                        } else {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        }
                    },
                    shapes = ButtonDefaults.shapes(),
                    enabled = !installing && (pagerState.currentPage != 3 || installed),
                    modifier = Modifier.height(56.dp),
                    contentPadding = PaddingValues(horizontal = 28.dp)
                ) {
                    Text(
                        text = if (isLastPage) "Start Console" else "Continue",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = if (isLastPage) {
                            MaterialSymbols.RoundedFilled.CheckCircle
                        } else {
                            MaterialSymbols.AutoMirroredRounded.ArrowForward
                        },
                        contentDescription = null
                    )
                }
            }
        }
    }
}

// ---------------- Pages ----------------

@Composable
private fun WelcomePage() {
    WizardPageScaffold(
        iconRes = R.mipmap.ic_launcher,
        title = "Welcome to Console",
        body = "A full Ubuntu Linux terminal on Android, with a Material 3 Expressive interface. No root required."
    ) {
        SettingsSubsection(title = "What you get") {
            ItemCard {
                FeatureRow(
                    icon = MaterialSymbols.Rounded.Terminal,
                    title = "Real Ubuntu 26.04 LTS",
                    subtitle = "apt, dpkg, bash, git and the standard Ubuntu archive"
                )
            }
            ItemCard {
                FeatureRow(
                    icon = MaterialSymbols.Rounded.Download,
                    title = "First-run bootstrap",
                    subtitle = "Downloads the root filesystem once, then works offline"
                )
            }
            ItemCard {
                FeatureRow(
                    icon = MaterialSymbols.Rounded.Palette,
                    title = "Expressive by design",
                    subtitle = "Dynamic color, expressive shapes and motion"
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AppearancePage(
    themeMode: String,
    dynamicTheme: Boolean,
    onThemeMode: (String) -> Unit,
    onDynamicTheme: (Boolean) -> Unit
) {
    WizardPageScaffold(
        icon = MaterialSymbols.Rounded.Palette,
        title = "Make it yours",
        body = "Choose a theme and preview it live. You can change this any time in Settings.",
        wrapInCard = false
    ) {
        SettingsSubsection(title = "Theme") {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(SettingsCardShape)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Theme mode",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Choose System, Light or Dark",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    ThemeModeChoiceGroup(selected = themeMode, onSelect = onThemeMode)
                }
            }

            SettingsCardSwitch(
                title = "Dynamic color",
                subtitle = "Use colors derived from your wallpaper",
                checked = dynamicTheme,
                onCheckedChange = onDynamicTheme
            )
        }
    }
}


@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ThemeModeChoiceGroup(selected: String, onSelect: (String) -> Unit) {
    val options = listOf("system" to "System", "light" to "Light", "dark" to "Dark")
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
    ) {
        options.forEachIndexed { index, (value, label) ->
            val shapes = when (index) {
                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
            }
            ToggleButton(
                checked = selected == value,
                onCheckedChange = { onSelect(value) },
                modifier = Modifier.weight(1f),
                shapes = shapes,
                colors = ToggleButtonDefaults.toggleButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    checkedContainerColor = MaterialTheme.colorScheme.primary,
                    checkedContentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(
                    text = label,
                    fontWeight = if (selected == value) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }
}


@Composable
private fun PermissionsPage() {
    val context = LocalContext.current
    var storageGranted by remember { mutableStateOf(storageGranted(context)) }
    var notificationsGranted by remember { mutableStateOf(notificationsGranted(context)) }
    var batteryIgnored by remember { mutableStateOf(batteryOptimizationsIgnored(context)) }
    val lifecycleOwner = LocalLifecycleOwner.current

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsGranted = granted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                storageGranted = storageGranted(context)
                notificationsGranted = notificationsGranted(context)
                batteryIgnored = batteryOptimizationsIgnored(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    WizardPageScaffold(
        icon = MaterialSymbols.Rounded.Storage,
        title = "Permissions",
        body = "Grant the access Console needs for shared storage, notifications and reliable background installs."
    ) {
        SettingsSubsection(title = "Access") {
            ItemCard {
                PermissionRow(
                    icon = MaterialSymbols.Rounded.Storage,
                    title = "Storage access",
                    subtitle = if (storageGranted) {
                        "/storage and /sdcard are available inside Ubuntu"
                    } else {
                        "Read and write files in shared storage"
                    },
                    granted = storageGranted,
                    actionLabel = "Grant",
                    onAction = { requestStorage(context) }
                )
            }
            ItemCard {
                PermissionRow(
                    icon = MaterialSymbols.Rounded.Settings,
                    title = "Notifications",
                    subtitle = if (notificationsGranted) {
                        "Session and bootstrap status can be shown"
                    } else {
                        "Show terminal and install notifications"
                    },
                    granted = notificationsGranted,
                    actionLabel = "Allow",
                    onAction = {
                        val needsRuntimePermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) != PackageManager.PERMISSION_GRANTED
                        if (needsRuntimePermission) {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            requestNotifications(context)
                        }
                    }
                )
            }
            ItemCard {
                PermissionRow(
                    icon = MaterialSymbols.Rounded.Tune,
                    title = "Battery optimization",
                    subtitle = if (batteryIgnored) {
                        "Console can run without being killed in the background"
                    } else {
                        "Exclude Console from battery optimization"
                    },
                    granted = batteryIgnored,
                    actionLabel = "Allow",
                    onAction = { requestBatteryOptimizationIgnore(context) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BootstrapPage(
    installed: Boolean,
    installing: Boolean,
    onInstallingChange: (Boolean) -> Unit,
    onInstalled: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val degraded = remember {
        File(ConsoleConstants.CONSOLE_TERMINAL_DEGRADED_MARKER_PATH).exists()
    }

    var progress by remember { mutableFloatStateOf(0f) }
    var statusText by remember { mutableStateOf("Preparing…") }
    var errorText by remember { mutableStateOf<String?>(null) }
    val logs = remember { mutableStateListOf<String>() }

    fun post(block: () -> Unit) {
        if (activity != null) activity.runOnUiThread(block) else block()
    }

    fun makeListener(): ConsoleInstaller.BootstrapListener = object : ConsoleInstaller.BootstrapListener {
        override fun onStatus(text: String) {
            post { statusText = text }
        }

        override fun onLog(text: String) {
            post {
                logs.add(text)
                if (logs.size > 1000) logs.removeAt(0)
            }
        }

        override fun onProgress(value: Float) {
            post { progress = value.coerceIn(0f, 1f) }
        }

        override fun onDownload(downloadedBytes: Long, totalBytes: Long) {
            val downloadedMb = downloadedBytes / (1024.0 * 1024.0)
            val totalMb = totalBytes / (1024.0 * 1024.0)
            post {
                statusText = if (totalBytes > 0) {
                    "Downloading… %.1f / %.1f MB".format(downloadedMb, totalMb)
                } else {
                    "Downloading… %.1f MB".format(downloadedMb)
                }
            }
        }
    }

    fun begin() {
        onInstallingChange(true)
        errorText = null
        progress = 0f
        logs.clear()
    }

    fun completeInstall() {
        post {
            onInstallingChange(false)
            progress = 1f
            onInstalled()
        }
    }

    fun failInstall(message: String) {
        post {
            onInstallingChange(false)
            errorText = message
        }
    }

    fun startInstall() {
        if (installing) return
        begin()
        statusText = "Preparing…"
        ConsoleInstaller.installBootstrap(
            context = context,
            listener = makeListener(),
            onComplete = { completeInstall() },
            onError = { message -> failInstall(message) }
        )
    }

    fun startPackageInstall() {
        if (installing) return
        begin()
        statusText = "Installing additional packages…"
        ConsoleInstaller.installPackages(
            context = context,
            listener = makeListener(),
            onComplete = { completeInstall() },
            onError = { message -> failInstall(message) }
        )
    }

    fun retryAfterError() {
        errorText = null
        if (ConsoleInstaller.isBootstrapInstalled(context) && !ConsoleInstaller.isPackagesInstalled(context)) {
            startPackageInstall()
        } else {
            startInstall()
        }
    }

    fun startRestore(uri: Uri) {
        if (installing) return
        begin()
        statusText = "Restoring Linux environment…"
        logs.add("Restoring from backup…")

        Thread {
            val cacheFile = File(context.cacheDir, "shell-terminal-restore.tar.gz")
            try {
                if (cacheFile.exists()) cacheFile.delete()
                context.contentResolver.openInputStream(uri)?.use { input ->
                    cacheFile.outputStream().use { output -> input.copyTo(output) }
                } ?: throw java.io.IOException("Could not open the backup file")

                post { logs.add("Validating backup…") }
                val validation = TerminalBackupEngine.validate(context, cacheFile)
                if (!validation.success) throw java.io.IOException(validation.message)

                post {
                    statusText = "Restoring Linux environment…"
                    logs.add("Extracting backup…")
                }
                val result = TerminalBackupEngine.restore(context, cacheFile)
                if (!result.success) throw java.io.IOException(result.message)

                post {
                    logs.add(result.message)
                    onInstallingChange(false)
                    progress = 1f
                    onInstalled()
                }
            } catch (e: Exception) {
                post {
                    onInstallingChange(false)
                    errorText = "${e.javaClass.simpleName}: ${e.message}"
                }
            } finally {
                runCatching { cacheFile.delete() }
            }
        }.start()
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) startRestore(uri)
    }

    WizardPageScaffold(
        icon = MaterialSymbols.Rounded.Download,
        title = "Linux setup",
        body = if (installed) {
            "The Linux root filesystem is installed. Continue to finish setup."
        } else {
            "Console downloads the Linux root filesystem and sets it up with proot. Keep the device online during setup."
        }
    ) {
        SettingsSubsection(title = "Linux") {
            ItemCard {
                InfoLine("Linux root filesystem")
                InfoLine("apt / dpkg package manager")
                InfoLine("Bundled proot runtime, no root required")

                if (degraded) {
                    Text(
                        text = "A previous install ran in degraded mode. Re-installing is recommended.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                when {
                    installing -> {
                        LinearWavyProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = statusText,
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
                        InlineLogs(logs)
                    }

                    installed -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = MaterialSymbols.RoundedFilled.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Linux is installed and ready", style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    errorText != null -> {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorText.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                        InlineLogs(logs)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    errorText = null
                                    if (ConsoleInstaller.isBootstrapInstalled(context)) {
                                        // Rootfs is ready; let the user continue without the optional packages.
                                        onInstalled()
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Skip")
                            }
                            Button(
                                onClick = { retryAfterError() },
                                shapes = ButtonDefaults.shapes(),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Try again")
                            }
                        }
                    }

                    else -> {
                        Text(
                            text = "The download happens only once.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = { startInstall() },
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(MaterialSymbols.Rounded.Download, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Download & install Linux")
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Or restore a previously backed-up Linux environment.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = {
                                restoreLauncher.launch(arrayOf("application/gzip", "application/octet-stream"))
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Restore from backup")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InlineLogs(logs: List<String>) {
    if (logs.isEmpty()) return
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val listState = rememberLazyListState()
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
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = LogFontFamily),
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

@Composable
private fun CompletePage() {
    WizardPageScaffold(
        icon = MaterialSymbols.RoundedFilled.CheckCircle,
        title = "Setup complete",
        body = "Console is ready. Tap Start Console to open your Linux terminal."
    ) {
    }
}

// ---------------- Building blocks ----------------

@Composable
private fun WizardPageScaffold(
    icon: ImageVector? = null,
    iconRes: Int? = null,
    title: String,
    body: String,
    wrapInCard: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .size(112.dp)
                .clip(RoundedCornerShape(32.dp))
                .background(
                    if (iconRes != null) Color.Transparent
                    else MaterialTheme.colorScheme.primaryContainer
                ),
            contentAlignment = Alignment.Center
        ) {
            if (iconRes != null) {
                val context = LocalContext.current
                val appIconPainter = remember(iconRes) {
                    AppCompatResources.getDrawable(context, iconRes)
                        ?.toBitmap(width = 256, height = 256)
                        ?.asImageBitmap()
                        ?.let { BitmapPainter(it) }
                }
                if (appIconPainter != null) {
                    Image(
                        painter = appIconPainter,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(32.dp))
                    )
                }
            } else if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(52.dp)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }

        if (wrapInCard) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    content = content
                )
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                content = content
            )
        }
    }
}

@Composable
private fun ItemCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .clip(SettingsCardShape)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

@Composable
private fun FeatureRow(icon: ImageVector, title: String, subtitle: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = if (granted) MaterialSymbols.RoundedFilled.CheckCircle else icon,
            contentDescription = null,
            tint = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (granted) {
            Text(
                text = "Granted",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        } else {
            TextButton(onClick = onAction) {
                Icon(MaterialSymbols.AutoMirroredRounded.OpenInNew, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(actionLabel)
            }
        }
    }
}

@Composable
private fun InfoLine(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = MaterialSymbols.RoundedFilled.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(text = text, style = MaterialTheme.typography.bodyMedium)
    }
}

// ---------------- Permission helpers ----------------

private fun storageGranted(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Environment.isExternalStorageManager()
    } else {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_EXTERNAL_STORAGE
        ) == PackageManager.PERMISSION_GRANTED
    }
}

private fun requestStorage(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        runCatching {
            context.startActivity(
                Intent(
                    Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    Uri.parse("package:${context.packageName}")
                )
            )
        }
    } else {
        (context as? Activity)?.let {
            ActivityCompat.requestPermissions(
                it,
                arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE),
                1001
            )
        }
    }
}

private fun notificationsGranted(context: Context): Boolean {
    val enabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        enabled && ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        enabled
    }
}

private fun requestNotifications(context: Context) {
    // Fallback when the runtime permission is already granted but notifications are disabled
    // in system settings, or on devices below Android 13.
    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        }
    } else {
        Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.packageName}")
        )
    }
    runCatching { context.startActivity(intent) }
}

private fun batteryOptimizationsIgnored(context: Context): Boolean {
    val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        ?: return true
    return powerManager.isIgnoringBatteryOptimizations(context.packageName)
}

private fun requestBatteryOptimizationIgnore(context: Context) {
    runCatching {
        context.startActivity(
            Intent(
                Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                Uri.parse("package:${context.packageName}")
            )
        )
    }
}
