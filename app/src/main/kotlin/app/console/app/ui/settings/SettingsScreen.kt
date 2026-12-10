package app.console.app.ui.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import app.console.app.ui.settings.components.SettingsCardItem
import app.console.app.ui.settings.components.SettingsCardSelector
import app.console.app.ui.settings.components.SettingsCardSlider
import app.console.app.ui.settings.components.SettingsCardSwitch
import app.console.app.ui.settings.components.SettingsCursorStyleSelector
import app.console.app.ui.settings.components.SettingsSubsection
import app.console.app.ui.settings.data.ConsoleSettings
import app.console.shared.android.PermissionUtils
import app.console.icons.materialsymbols.MaterialSymbols
import app.console.icons.materialsymbols.automirroredrounded.ArrowBack
import app.console.icons.materialsymbols.rounded.FolderOpen
import app.console.icons.materialsymbols.rounded.VerifiedUser
import app.console.icons.materialsymbols.rounded.ContentCopy
import app.console.icons.materialsymbols.rounded.History
import app.console.icons.materialsymbols.rounded.Numbers
import app.console.icons.materialsymbols.rounded.Palette
import app.console.icons.materialsymbols.rounded.Preview
import app.console.icons.materialsymbols.rounded.SelectAll
import app.console.icons.materialsymbols.rounded.TextFields
import app.console.icons.materialsymbols.rounded.QueryStats
import app.console.icons.materialsymbols.rounded.Security
import app.console.icons.materialsymbols.rounded.Download
import app.console.icons.materialsymbols.rounded.Info
import app.console.icons.materialsymbols.rounded.RestartAlt
import app.console.icons.materialsymbols.rounded.Save
import app.console.icons.materialsymbols.rounded.Tune
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToTerminalHealth: () -> Unit,
    onNavigateToAbout: () -> Unit,
    onNavigateToAdvancedSettings: () -> Unit,
    onNavigateToLookAndFeel: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val context = LocalContext.current
    var storageGranted by remember {
        mutableStateOf(hasManageAllFilesAccess(context))
    }
    var batteryUnrestricted by remember {
        mutableStateOf(PermissionUtils.checkIfBatteryOptimizationsDisabled(context))
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshFontSize()
        storageGranted = hasManageAllFilesAccess(context)
        batteryUnrestricted = PermissionUtils.checkIfBatteryOptimizationsDisabled(context)
    }
    var showResetTerminalDialog by remember { mutableStateOf(false) }
    var userDataBusy by remember { mutableStateOf(false) }
    val uiState by viewModel.uiState.collectAsState()

    val storagePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        storageGranted = hasManageAllFilesAccess(context)
    }

    val manageAllFilesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        storageGranted = hasManageAllFilesAccess(context)
    }

    val backupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/gzip")
    ) { uri ->
        if (uri != null) {
            userDataBusy = true
            viewModel.createTerminalBackup(uri) { message ->
                userDataBusy = false
                Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            }
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            userDataBusy = true
            viewModel.restoreTerminalBackup(uri) { message ->
                userDataBusy = false
                Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            }
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text("Settings") },
                scrollBehavior = scrollBehavior,
                navigationIcon = {
                    FilledIconButton(
                        modifier = Modifier.padding(start = 12.dp, top = 4.dp),
                        onClick = onNavigateBack,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    ) {
                        Icon(MaterialSymbols.AutoMirroredRounded.ArrowBack, "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        when (val state = uiState) {
            is SettingsUiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Loading settings…",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            is SettingsUiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            is SettingsUiState.Ready -> {
                SettingsContent(
                    settings = state.settings,
                    viewModel = viewModel,
                    innerPadding = innerPadding,
                    onNavigateToTerminalHealth = onNavigateToTerminalHealth,
                    onNavigateToAbout = onNavigateToAbout,
                    onNavigateToAdvancedSettings = onNavigateToAdvancedSettings,
                    onNavigateToLookAndFeel = onNavigateToLookAndFeel,
                    onBackupClick = {
                        val timestamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
                        backupLauncher.launch("shell-terminal-backup-$timestamp.tar.gz")
                    },
                    onRestoreClick = {
                        restoreLauncher.launch(arrayOf("application/gzip", "application/octet-stream"))
                    },
                    onResetTerminalClick = { showResetTerminalDialog = true },
                    storageGranted = storageGranted,
                    batteryUnrestricted = batteryUnrestricted,
                    onStoragePermissionClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                                addCategory(Intent.CATEGORY_DEFAULT)
                                data = Uri.parse("package:${context.packageName}")
                            }
                            runCatching { manageAllFilesLauncher.launch(intent) }
                                .onFailure {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                                        )
                                    }
                                }
                        } else if (!storageGranted) {
                            storagePermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.READ_EXTERNAL_STORAGE,
                                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                                )
                            )
                        }
                    },
                    onBatteryUnrestrictedClick = {
                        if (batteryUnrestricted) {
                            context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                        } else {
                            PermissionUtils.requestDisableBatteryOptimizations(context)
                        }
                    }
                )
            }
        }
    }

    if (showResetTerminalDialog) {
        AlertDialog(
            onDismissRequest = { showResetTerminalDialog = false },
            title = { Text("Reset Terminal?") },
            text = {
                Text(
                    "This clears your home files, configuration, and temporary terminal data. " +
                        "The bootstrap and storage access are kept. This cannot be undone."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetTerminalDialog = false
                        userDataBusy = true
                        viewModel.resetTerminalData { message ->
                            userDataBusy = false
                            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                        }
                    }
                ) {
                    Text("Reset", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetTerminalDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (userDataBusy) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Terminal data") },
            text = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(12.dp))
                    Text("Working…")
                }
            },
            confirmButton = {}
        )
    }
}

@Composable
private fun SettingsContent(
    settings: ConsoleSettings,
    viewModel: SettingsViewModel,
    innerPadding: PaddingValues,
    onNavigateToTerminalHealth: () -> Unit,
    onNavigateToAbout: () -> Unit,
    onNavigateToAdvancedSettings: () -> Unit,
    onNavigateToLookAndFeel: () -> Unit,
    onBackupClick: () -> Unit,
    onRestoreClick: () -> Unit,
    onResetTerminalClick: () -> Unit,
    storageGranted: Boolean,
    batteryUnrestricted: Boolean,
    onStoragePermissionClick: () -> Unit,
    onBatteryUnrestrictedClick: () -> Unit
) {
    val context = LocalContext.current
    val keepScreenOn by viewModel.keepScreenOn.collectAsState()
    val fontSizeDp by viewModel.fontSizeDp.collectAsState()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = innerPadding + PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        item {
            SettingsSubsection("Terminal") {
                SettingsCardItem(
                    title = "Terminal Health",
                    subtitle = "Diagnose shell, packages, storage and network",
                    leadingIcon = {
                        Icon(
                            MaterialSymbols.Rounded.QueryStats,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                    },
                    onClick = onNavigateToTerminalHealth
                )
                SettingsCardSlider(
                    title = "Scrollback Buffer",
                    value = settings.scrollbackRows.toFloat(),
                    valueRange = 1000f..50000f,
                    steps = 48,
                    onValueChange = { viewModel.updateScrollbackRows((it / 1000f).toInt() * 1000) },
                    valueText = { "${it.toInt()} rows" },
                    leadingIcon = {
                        Icon(
                            MaterialSymbols.Rounded.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                )
                SettingsCardSwitch(
                    title = "Clipboard Keybindings",
                    subtitle = "Use Ctrl+Shift+C/V for copy and paste",
                    checked = settings.clipboardKeybindings,
                    onCheckedChange = viewModel::updateClipboardKeybindings,
                    leadingIcon = {
                        Icon(
                            MaterialSymbols.Rounded.ContentCopy,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                )
                SettingsCardSwitch(
                    title = "Keep Screen On",
                    subtitle = "Prevent the display from sleeping while the terminal is open",
                    checked = keepScreenOn,
                    onCheckedChange = viewModel::updateKeepScreenOn,
                    leadingIcon = {
                        Icon(
                            MaterialSymbols.Rounded.Preview,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                )
            }
        }

        item {
            SettingsSubsection("Appearance") {
                SettingsCardItem(
                    title = "Look & feel",
                    subtitle = "Theme, colors and terminal palette",
                    leadingIcon = {
                        Icon(
                            MaterialSymbols.Rounded.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    onClick = onNavigateToLookAndFeel
                )
                SettingsCardSlider(
                    title = "Font Size",
                    value = fontSizeDp.toFloat(),
                    valueRange = 5f..25f,
                    steps = 19,
                    onValueChange = { viewModel.updateFontSize(it.toInt()) },
                    valueText = { "${it.toInt()}dp" },
                    leadingIcon = {
                        Icon(
                            MaterialSymbols.Rounded.Numbers,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                )
                SettingsCardSelector(
                    title = "Terminal Font",
                    description = "Monospace font used by the terminal",
                    options = listOf("google_sans_code", "jetbrains_mono", "fira_code", "source_code_pro"),
                    selected = settings.fontFamily,
                    onSelected = viewModel::updateFontFamily,
                    optionLabel = {
                        when (it) {
                            "jetbrains_mono" -> "JetBrains Mono"
                            "fira_code" -> "Fira Code"
                            "source_code_pro" -> "Source Code Pro"
                            else -> "Google Sans Code"
                        }
                    },
                    leadingIcon = {
                        Icon(
                            MaterialSymbols.Rounded.TextFields,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                )
                SettingsCursorStyleSelector(
                    selected = settings.cursorStyle,
                    onSelected = viewModel::updateCursorStyle,
                    leadingIcon = {
                        Icon(
                            MaterialSymbols.Rounded.SelectAll,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                )
            }
        }

        item {
            SettingsSubsection("Permissions") {
                val allFilesAccessSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
                SettingsCardItem(
                    title = if (allFilesAccessSupported) "All Files Access" else "Storage Permissions",
                    subtitle = when {
                        allFilesAccessSupported && storageGranted -> "Granted · manage all files in shared storage"
                        allFilesAccessSupported -> "Not granted · tap to allow access to manage all files"
                        storageGranted -> "Granted · access files in shared storage"
                        else -> "Not granted · tap to grant access"
                    },
                    leadingIcon = {
                        Icon(
                            MaterialSymbols.Rounded.FolderOpen,
                            contentDescription = null,
                            tint = if (storageGranted) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.error
                            }
                        )
                    },
                    onClick = onStoragePermissionClick
                )
                SettingsCardItem(
                    title = "Battery Unrestricted",
                    subtitle = if (batteryUnrestricted) "Unrestricted · background work allowed" else "Optimized · tap to remove restrictions",
                    leadingIcon = {
                        Icon(
                            MaterialSymbols.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = if (batteryUnrestricted) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.error
                            }
                        )
                    },
                    onClick = onBatteryUnrestrictedClick
                )
            }
        }

        item {
            SettingsSubsection("User Data") {
                SettingsCardItem(
                    title = "Backup Terminal",
                    subtitle = "Create a backup archive of your Linux environment",
                    leadingIcon = {
                        Icon(
                            MaterialSymbols.Rounded.Save,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    onClick = onBackupClick
                )
                SettingsCardItem(
                    title = "Restore Terminal",
                    subtitle = "Restore your Linux environment from a backup archive",
                    leadingIcon = {
                        Icon(
                            MaterialSymbols.Rounded.Download,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    },
                    onClick = onRestoreClick
                )
                SettingsCardItem(
                    title = "Reset Terminal",
                    subtitle = "Clear home data and temp files while keeping the bootstrap",
                    leadingIcon = {
                        Icon(
                            MaterialSymbols.Rounded.RestartAlt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                    },
                    onClick = onResetTerminalClick
                )
            }
        }

        item {
            SettingsSubsection("About") {
                SettingsCardItem(
                    title = "Debug Options",
                    subtitle = "Logging, diagnostics and support",
                    leadingIcon = {
                        Icon(
                            MaterialSymbols.Rounded.Tune,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    },
                    onClick = onNavigateToAdvancedSettings
                )
                SettingsCardItem(
                    title = "About",
                    subtitle = "App, device and important links",
                    leadingIcon = {
                        Icon(
                            MaterialSymbols.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    onClick = onNavigateToAbout
                )
            }
        }
    }
}

private fun hasManageAllFilesAccess(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Environment.isExternalStorageManager()
    } else {
        PermissionUtils.checkStoragePermission(context, true)
    }
}
