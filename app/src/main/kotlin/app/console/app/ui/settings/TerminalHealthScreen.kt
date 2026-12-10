package app.console.app.ui.settings

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.console.BuildConfig
import app.console.icons.materialsymbols.MaterialSymbols
import app.console.icons.materialsymbols.automirroredrounded.ArrowBack
import app.console.icons.materialsymbols.automirroredrounded.Help
import app.console.icons.materialsymbols.rounded.Error
import app.console.icons.materialsymbols.rounded.KeyboardArrowRight
import app.console.icons.materialsymbols.rounded.Refresh
import app.console.icons.materialsymbols.roundedfilled.CheckCircle
import app.console.shared.console.ConsoleConstants
import app.console.shared.console.shell.ConsoleProcess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.InetAddress
import java.util.concurrent.TimeUnit

private val SuccessColor = Color(0xFF4CAF50)

private enum class HealthCheckStatus {
    PENDING,
    RUNNING,
    SUCCESS,
    FAILED
}

private data class TerminalHealthCheck(
    val id: String,
    val label: String,
    val status: HealthCheckStatus = HealthCheckStatus.PENDING,
    val logs: List<String> = emptyList(),
    val isExpanded: Boolean = false,
    val run: suspend (log: (String) -> Unit) -> Boolean
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TerminalHealthScreen(
    onNavigateBack: () -> Unit
) {
    val checks = remember { mutableStateListOf<TerminalHealthCheck>() }
    var runId by remember { mutableStateOf(0) }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    LaunchedEffect(runId) {
        val freshChecks = buildTerminalHealthChecks()
        checks.clear()
        checks.addAll(freshChecks)

        for (index in checks.indices) {
            checks[index] = checks[index].copy(
                status = HealthCheckStatus.RUNNING,
                logs = emptyList(),
                isExpanded = false
            )
            val logs = mutableListOf<String>()
            val check = checks[index]
            val success = withContext(Dispatchers.IO) {
                try {
                    check.run { log -> logs += log }
                } catch (e: Exception) {
                    logs += "Crash: ${e.message ?: e.javaClass.simpleName}"
                    false
                }
            }
            checks[index] = checks[index].copy(
                status = if (success) HealthCheckStatus.SUCCESS else HealthCheckStatus.FAILED,
                logs = logs.toList(),
                isExpanded = !success
            )
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text("Terminal Health") },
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
                },
                actions = {
                    FilledIconButton(
                        modifier = Modifier.padding(end = 12.dp),
                        onClick = { runId++ },
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    ) {
                        Icon(MaterialSymbols.Rounded.Refresh, "Run checks again")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
        ) {
            item {
                val passed = checks.count { it.status == HealthCheckStatus.SUCCESS }
                val failed = checks.count { it.status == HealthCheckStatus.FAILED }
                val running = checks.count { it.status == HealthCheckStatus.RUNNING || it.status == HealthCheckStatus.PENDING }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = when {
                                running > 0 -> "Running diagnostics…"
                                failed == 0 -> "All checks passed"
                                else -> "$failed issue${if (failed == 1) "" else "s"} found"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                running > 0 -> MaterialTheme.colorScheme.onSurface
                                failed == 0 -> SuccessColor
                                else -> MaterialTheme.colorScheme.error
                            }
                        )
                        Text(
                            text = "$passed passed · $failed failed · $running running",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }

            if (File(ConsoleConstants.CONSOLE_TERMINAL_DEGRADED_MARKER_PATH).exists()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Text(
                            text = "Terminal is running in degraded mode. Some features may not work.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            items(checks, key = { it.id }) { check ->
                TerminalHealthCheckRow(
                    check = check,
                    onToggle = {
                        val index = checks.indexOfFirst { it.id == check.id }
                        if (index >= 0) {
                            checks[index] = checks[index].copy(isExpanded = !checks[index].isExpanded)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun TerminalHealthCheckRow(
    check: TerminalHealthCheck,
    onToggle: () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    val rotation by animateFloatAsState(
        targetValue = if (check.isExpanded) 90f else 0f,
        label = "health_chevron"
    )

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = shape,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clip(shape)
            .clickable(onClick = onToggle)
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                HealthStatusIcon(check.status)
                Text(
                    text = check.label,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp)
                )
                Icon(
                    imageVector = MaterialSymbols.Rounded.KeyboardArrowRight,
                    contentDescription = if (check.isExpanded) "Collapse" else "Expand",
                    modifier = Modifier
                        .size(24.dp)
                        .rotate(rotation),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(
                visible = check.isExpanded,
                enter = expandVertically(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) + fadeIn(
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                ),
                exit = shrinkVertically(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) + fadeOut(
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 50.dp, end = 14.dp, bottom = 12.dp)
                ) {
                    if (check.logs.isEmpty()) {
                        Text(
                            text = "No logs",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        check.logs.forEach { log ->
                            Text(
                                text = "› $log",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    lineHeight = 16.sp
                                ),
                                color = if (
                                    log.contains("error", ignoreCase = true) ||
                                    log.contains("fail", ignoreCase = true) ||
                                    log.contains("crash", ignoreCase = true) ||
                                    log.contains("missing", ignoreCase = true)
                                ) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HealthStatusIcon(status: HealthCheckStatus) {
    Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
        when (status) {
            HealthCheckStatus.PENDING -> Icon(
                imageVector = MaterialSymbols.AutoMirroredRounded.Help,
                contentDescription = "Pending",
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
            )

            HealthCheckStatus.RUNNING -> CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary
            )

            HealthCheckStatus.SUCCESS -> Icon(
                imageVector = MaterialSymbols.RoundedFilled.CheckCircle,
                contentDescription = "Success",
                modifier = Modifier.size(20.dp),
                tint = SuccessColor
            )

            HealthCheckStatus.FAILED -> Icon(
                imageVector = MaterialSymbols.Rounded.Error,
                contentDescription = "Failed",
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.error
            )
        }
    }
}

private fun buildTerminalHealthChecks(): List<TerminalHealthCheck> {
    val prefix = ConsoleConstants.CONSOLE_PREFIX_DIR
    val filesDir = ConsoleConstants.CONSOLE_FILES_DIR
    val homeDir = ConsoleConstants.CONSOLE_HOME_DIR
    val tmpDir = ConsoleConstants.CONSOLE_TMP_PREFIX_DIR

    return listOf(
        TerminalHealthCheck(
            id = "system",
            label = "System Information",
            run = { log ->
                log("App: ${BuildConfig.APPLICATION_ID} ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                log("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
                log("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
                log("Hardware: ${Build.DEVICE} / ${Build.HARDWARE}")
                log("ABIs: ${Build.SUPPORTED_ABIS.joinToString(", ")}")
                log("Kernel: ${System.getProperty("os.version")}")
                log("VM: ${System.getProperty("java.vm.version")}")

                if (ConsoleProcess.isReady()) {
                    try {
                        val (osCode, osRelease) = ConsoleProcess.runCapture(
                            listOf("/bin/bash", "-c", "cat /etc/os-release 2>/dev/null | head -6")
                        )
                        log("Linux os-release exit: $osCode")
                        osRelease.lineSequence().filter { it.isNotBlank() }.forEach { log(it) }

                        val (_, uname) = ConsoleProcess.runCapture(listOf("/bin/bash", "-c", "uname -a"))
                        if (uname.isNotBlank()) log("uname: $uname")

                        val (_, session) = ConsoleProcess.runCapture(
                            listOf("/bin/bash", "-c", "echo HOME=\$HOME; echo PWD=\$(pwd)")
                        )
                        session.lineSequence().filter { it.isNotBlank() }.forEach { log(it) }
                    } catch (e: Exception) {
                        log("Linux info unavailable: ${e.message}")
                    }
                } else {
                    log("Linux not installed yet")
                }
                true
            }
        ),
        TerminalHealthCheck(
            id = "system_shell",
            label = "System Shell",
            run = { log ->
                val sh = File("/system/bin/sh")
                val binSh = File("/bin/sh")
                log("/system/bin/sh exists: ${sh.exists()}")
                log("/system/bin/sh readable: ${sh.canRead()}")
                log("/system/bin/sh executable: ${sh.canExecute()}")
                log("/bin/sh exists: ${binSh.exists()}")

                var exitCode = -1
                try {
                    exitCode = ProcessBuilder("/system/bin/sh", "-c", "true").start().waitFor()
                    log("Exec test exit: $exitCode")
                } catch (e: Exception) {
                    log("Exec error: ${e.message}")
                }

                val ok = exitCode == 0 && sh.exists() && sh.canRead()
                if (!ok) log("Failure: Android system shell is unavailable")
                ok
            }
        ),
        TerminalHealthCheck(
            id = "prefix",
            label = "Shell Prefix",
            run = { log ->
                log("Path: ${prefix.absolutePath}")
                log("Exists: ${prefix.exists()}")
                log("Readable: ${prefix.canRead()}")
                log("Writable: ${prefix.canWrite()}")
                val ok = prefix.exists() && prefix.canRead() && prefix.canWrite()
                if (!ok) log("Failure: Shell prefix is missing or not writable")
                ok
            }
        ),
        TerminalHealthCheck(
            id = "bash",
            label = "Bash Runtime",
            run = { log ->
                val bash = File(prefix, "bin/bash")
                log("Bash path: ${bash.absolutePath}")
                log("Exists: ${bash.exists()}")
                log("Executable: ${bash.canExecute()}")
                if (!bash.exists() || !bash.canExecute()) {
                    log("Failure: Bash is missing or not executable")
                    false
                } else {
                    var exitCode = -1
                    var output = ""
                    var timedOut = false
                    try {
                        val process = ConsoleProcess.start(
                            command = listOf("/bin/bash", "-c", "printf OK"),
                            mergeErrorStream = true
                        )
                        val finished = process.waitFor(5, TimeUnit.SECONDS)
                        if (!finished) {
                            process.destroyForcibly()
                            timedOut = true
                            log("Error: Bash timed out")
                        } else {
                            exitCode = process.exitValue()
                            output = process.inputStream.bufferedReader().use { it.readText() }.trim()
                        }
                    } catch (e: Exception) {
                        log("Error: ${e.message}")
                    }

                    log("Output: ${output.ifEmpty { "<empty>" }}")
                    log("Exit code: $exitCode")
                    !timedOut && exitCode == 0 && output.contains("OK")
                }
            }
        ),
        TerminalHealthCheck(
            id = "proot",
            label = "proot Runtime",
            run = { log ->
                val native = ConsoleConstants.CONSOLE_NATIVE_LIB_DIR
                val proot = File(native, "libproot.so")
                val loader = File(native, "libloader.so")
                val loader32 = File(native, "libloader32.so")
                log("proot: ${proot.exists()} (${proot.absolutePath})")
                log("loader: ${loader.exists()}")
                log("loader32: ${loader32.exists()}")
                val ok = proot.isFile && proot.canRead() && loader.isFile && loader.canRead()
                if (!ok) log("Failure: bundled proot runtime is missing")
                ok
            }
        ),
        TerminalHealthCheck(
            id = "packages",
            label = "Package Manager",
            run = { log ->
                val apt = File(prefix, "usr/bin/apt")
                val aptBin = File(prefix, "bin/apt")
                val dpkg = File(prefix, "usr/bin/dpkg")
                val dpkgBin = File(prefix, "bin/dpkg")
                val sources = File(prefix, "etc/apt/sources.list")
                val sourcesDir = File(prefix, "etc/apt/sources.list.d")
                val sourcesFiles = sourcesDir.listFiles()
                    ?.filter { it.isFile && (it.name.endsWith(".list") || it.name.endsWith(".sources")) }
                    ?: emptyList()

                val hasApt = apt.exists() || aptBin.exists()
                val hasDpkg = dpkg.exists() || dpkgBin.exists()
                val hasSources = (sources.isFile && sources.length() > 0) || sourcesFiles.isNotEmpty()

                log("apt: $hasApt")
                log("dpkg: $hasDpkg")
                log("APT sources: ${if (sourcesFiles.isNotEmpty()) sourcesFiles.joinToString { it.name } else "sources.list=${sources.exists()}"}")

                var versionOk = false
                try {
                    val (code, output) = ConsoleProcess.runCapture(listOf("/usr/bin/dpkg", "--version"))
                    val firstLine = output.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty()
                    log("dpkg --version exit: $code")
                    if (firstLine.isNotEmpty()) log(firstLine)
                    versionOk = code == 0
                } catch (e: Exception) {
                    log("Error running dpkg: ${e.message}")
                }

                val ok = hasApt && hasDpkg && hasSources && versionOk
                if (!ok) log("Failure: package manager or APT sources are incomplete")
                ok
            }
        ),
        TerminalHealthCheck(
            id = "storage",
            label = "Storage & Home",
            run = { log ->
                val totalMb = filesDir.totalSpace / (1024L * 1024L)
                val freeMb = filesDir.freeSpace / (1024L * 1024L)
                log("Files: ${filesDir.absolutePath}")
                log("Total: $totalMb MB")
                log("Free: $freeMb MB")
                log("Home: ${homeDir.absolutePath}")
                log("Home writable: ${homeDir.canWrite()}")
                log("TMP writable: ${tmpDir.canWrite()}")

                var writeOk = false
                try {
                    val probe = File(homeDir, ".health_probe")
                    val parent = probe.parentFile
                    if (parent != null && !parent.exists()) parent.mkdirs()
                    require(parent?.isDirectory == true) { "parent directory is unavailable" }
                    probe.writeText("ok")
                    writeOk = probe.readText() == "ok"
                } catch (e: Exception) {
                    log("Error writing probe file: ${e.message}")
                } finally {
                    File(homeDir, ".health_probe").delete()
                }
                log("Write test: $writeOk")

                if (freeMb < 100) log("Warning: Less than 100 MB free")
                val ok = freeMb > 100 && homeDir.canWrite() && tmpDir.canWrite() && writeOk
                if (!ok) log("Failure: Storage permissions or free space problem")
                ok
            }
        ),
        TerminalHealthCheck(
            id = "network",
            label = "Network & DNS",
            run = { log ->
                var ok = false
                log("Resolving archive.ubuntu.com inside Linux…")
                try {
                    val (code, output) = ConsoleProcess.runCapture(
                        listOf("/bin/bash", "-c", "getent hosts archive.ubuntu.com")
                    )
                    log("getent exit: $code")
                    output.lineSequence().filter { it.isNotBlank() }.take(3).forEach { log(it) }
                    ok = code == 0 && output.isNotBlank()
                } catch (e: Exception) {
                    log("Container DNS error: ${e.message}")
                }

                if (!ok) {
                    log("Falling back to Android resolver…")
                    try {
                        val address = InetAddress.getByName("archive.ubuntu.com")
                        log("Resolved: ${address.hostAddress}")
                        ok = true
                    } catch (e: Exception) {
                        log("Host DNS error: ${e.message}")
                    }
                }

                if (!ok) log("Failure: DNS resolution failed")
                ok
            }
        ),
        TerminalHealthCheck(
            id = "io",
            label = "Terminal I/O & Temp",
            run = { log ->
                val ptmx = File("/dev/ptmx")
                val devNull = File("/dev/null")
                log("/dev/ptmx exists: ${ptmx.exists()}")
                log("/dev/ptmx readable: ${ptmx.canRead()}")
                log("/dev/ptmx writable: ${ptmx.canWrite()}")
                log("/dev/null exists: ${devNull.exists()}")
                log("TMP exists: ${tmpDir.exists()}")
                log("TMP writable: ${tmpDir.canWrite()}")

                var tempOk = false
                try {
                    val temp = File(tmpDir, ".health_tmp")
                    val parent = temp.parentFile
                    if (parent != null && !parent.exists()) parent.mkdirs()
                    require(parent?.isDirectory == true) { "parent directory is unavailable" }
                    temp.writeText("ok")
                    tempOk = temp.readText() == "ok"
                } catch (e: Exception) {
                    log("Error writing temp file: ${e.message}")
                } finally {
                    File(tmpDir, ".health_tmp").delete()
                }
                log("Temp write test: $tempOk")

                val ok = ptmx.exists() && ptmx.canRead() && ptmx.canWrite() &&
                    devNull.exists() && tmpDir.canWrite() && tempOk
                if (!ok) log("Failure: Terminal device or temp directory issue")
                ok
            }
        ),
        TerminalHealthCheck(
            id = "abnormalities",
            label = "Terminal Abnormalities",
            run = { log ->
                if (!ConsoleProcess.isReady()) {
                    log("Linux not installed, skipping")
                    true
                } else {
                    var ok = true
                    try {
                        val (code, output) = ConsoleProcess.runCapture(
                            listOf("/bin/bash", "-c", "touch /tmp/.console_health && rm -f /tmp/.console_health && echo OK")
                        )
                        log("/tmp write test exit: $code")
                        if (output.isNotBlank()) log(output)
                        if (code != 0) ok = false
                    } catch (e: Exception) {
                        log("Error checking /tmp: ${e.message}")
                        ok = false
                    }

                    val degraded = File(ConsoleConstants.CONSOLE_TERMINAL_DEGRADED_MARKER_PATH).exists()
                    log("Degraded mode marker: $degraded")
                    if (degraded) log("Warning: sandbox is running in degraded mode")

                    if (ok) log("No major abnormalities detected")
                    ok
                }
            }
        )
    )
}
