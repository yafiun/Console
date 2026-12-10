package app.console.app.ui.settings

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.console.app.activities.HelpActivity
import app.console.app.ui.settings.components.SettingsCardItem
import app.console.app.ui.settings.components.SettingsCardSelector
import app.console.app.ui.settings.components.SettingsCardSwitch
import app.console.app.ui.settings.components.SettingsSubsection
import app.console.icons.materialsymbols.MaterialSymbols
import app.console.icons.materialsymbols.automirroredrounded.ArrowBack
import app.console.icons.materialsymbols.rounded.Book
import app.console.icons.materialsymbols.rounded.BugReport
import app.console.icons.materialsymbols.rounded.CloudOff
import app.console.icons.materialsymbols.rounded.Error
import app.console.icons.materialsymbols.rounded.Tune
import app.console.icons.materialsymbols.rounded.Keyboard
import app.console.shared.logger.Logger
import app.console.shared.console.settings.preferences.ConsoleAppSharedPreferences

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AdvancedSettingsScreen(
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val preferences = remember(context) { ConsoleAppSharedPreferences.build(context) }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    if (preferences == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Unable to load preferences", color = MaterialTheme.colorScheme.error)
        }
        return
    }

    var logLevel by remember { mutableIntStateOf(preferences.getLogLevel()) }
    var viewKeyLogging by remember { mutableStateOf(preferences.isTerminalViewKeyLoggingEnabled()) }
    var crashReports by remember { mutableStateOf(preferences.areCrashReportNotificationsEnabled(false)) }

    val logLevels = remember { Logger.getLogLevelsArray().map { it.toString().toInt() } }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text("Debug Options") },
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
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = innerPadding + PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            item {
                SettingsSubsection("Logging") {
                    SettingsCardSelector(
                        title = "Log Level",
                        description = "Verbosity of app and terminal logs",
                        options = logLevels,
                        selected = logLevel,
                        onSelected = {
                            logLevel = it
                            preferences.setLogLevel(context, it)
                        },
                        optionLabel = { Logger.getLogLevelLabel(context, it, true) },
                        leadingIcon = {
                            Icon(
                                MaterialSymbols.Rounded.Tune,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    )
                    SettingsCardSwitch(
                        title = "Terminal View Key Logging",
                        subtitle = "Log IME, hardware key and input events",
                        checked = viewKeyLogging,
                        onCheckedChange = {
                            viewKeyLogging = it
                            preferences.setTerminalViewKeyLoggingEnabled(it)
                        },
                        leadingIcon = {
                            Icon(
                                MaterialSymbols.Rounded.Keyboard,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    )
                    SettingsCardSwitch(
                        title = "Crash Report Notifications",
                        subtitle = "Show notifications for app crashes",
                        checked = crashReports,
                        onCheckedChange = {
                            crashReports = it
                            preferences.setCrashReportNotificationsEnabled(it)
                        },
                        leadingIcon = {
                            Icon(
                                MaterialSymbols.Rounded.Error,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    )
                }
            }

            item {
                SettingsSubsection("Support") {
                    SettingsCardItem(
                        title = "Help",
                        subtitle = "Open the Shell user guide",
                        leadingIcon = {
                            Icon(
                                MaterialSymbols.Rounded.Book,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        },
                        onClick = {
                            context.startActivity(Intent(context, HelpActivity::class.java))
                        }
                    )
                    SettingsCardItem(
                        title = "Report Issue",
                        subtitle = "Generate a diagnostic report and support links",
                        leadingIcon = {
                            Icon(
                                MaterialSymbols.Rounded.BugReport,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                        },
                        onClick = { reportIssueFromSettings(context) }
                    )
                }
            }
        }
    }
}
