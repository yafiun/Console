package app.console.app.ui.terminal

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.console.icons.materialsymbols.MaterialSymbols
import app.console.icons.materialsymbols.rounded.Add
import app.console.icons.materialsymbols.rounded.Delete
import app.console.icons.materialsymbols.rounded.Edit
import app.console.icons.materialsymbols.rounded.Settings
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

data class TerminalDrawerSession(
    val id: String,
    val index: Int,
    val name: String?,
    val title: String?,
    val running: Boolean,
    val exitStatus: Int?,
    val isCurrent: Boolean
)

class TerminalDrawerState {
    var sessions by mutableStateOf<List<TerminalDrawerSession>>(emptyList())
    var gesturesEnabled by mutableStateOf(true)
    var targetOpen by mutableStateOf(false)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TerminalSessionsDrawer(
    drawerState: DrawerState,
    state: TerminalDrawerState,
    onContentOffset: (Float) -> Unit,
    onClosed: () -> Unit,
    onNewSession: () -> Unit,
    onNewSessionLongClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onSessionClick: (TerminalDrawerSession) -> Unit,
    onSessionDelete: (TerminalDrawerSession) -> Unit,
    onSessionRename: (TerminalDrawerSession, String) -> Unit
) {
    val density = LocalDensity.current
    val windowWidthPx = LocalWindowInfo.current.containerSize.width
    val drawerWidth = with(density) { (windowWidthPx * 0.77f).toDp() }
    val drawerWidthPx = with(density) { drawerWidth.toPx() }
    val extraOffsetPx = with(density) { 12.dp.toPx() }
    val scope = rememberCoroutineScope()
    var renameTarget by remember { mutableStateOf<TerminalDrawerSession?>(null) }
    var renameText by remember { mutableStateOf("") }

    val closeThen: (() -> Unit) -> Unit = { action ->
        scope.launch {
            drawerState.close()
            action()
        }
    }

    LaunchedEffect(state.targetOpen) {
        if (state.targetOpen) {
            drawerState.open()
        } else if (!drawerState.isClosed) {
            drawerState.close()
        }
    }

    LaunchedEffect(drawerState, drawerWidthPx) {
        snapshotFlow { drawerState.currentOffset }.collect { offset ->
            if (drawerWidthPx <= 0f || offset.isNaN() || offset.isInfinite()) return@collect
            val fraction = (1f + offset / drawerWidthPx).coerceIn(0f, 1f)
            onContentOffset(drawerWidthPx * fraction - extraOffsetPx * fraction)
        }
    }

    LaunchedEffect(drawerState.currentValue, drawerState.targetValue) {
        if (drawerState.currentValue == DrawerValue.Closed && drawerState.targetValue == DrawerValue.Closed) {
            onClosed()
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = drawerState.isOpen && state.gesturesEnabled,
        drawerContent = {
            ModalDrawerSheet(
                drawerState = drawerState,
                modifier = Modifier.width(drawerWidth),
                drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                windowInsets = WindowInsets.navigationBars
            ) {
                DrawerContent(
                    state = state,
                    onNewSession = { closeThen(onNewSession) },
                    onNewSessionLongClick = { closeThen(onNewSessionLongClick) },
                    onSettingsClick = { closeThen(onSettingsClick) },
                    onSessionClick = { session -> closeThen { onSessionClick(session) } },
                    onSessionDelete = onSessionDelete,
                    onSessionRenameRequest = { session ->
                        renameTarget = session
                        renameText = session.name ?: ""
                    }
                )
            }
        },
        content = {
            Box(Modifier.fillMaxSize())
        }
    )

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename session") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    label = { Text("Name") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSessionRename(target, renameText.trim())
                        renameTarget = null
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawerContent(
    state: TerminalDrawerState,
    onNewSession: () -> Unit,
    onNewSessionLongClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onSessionClick: (TerminalDrawerSession) -> Unit,
    onSessionDelete: (TerminalDrawerSession) -> Unit,
    onSessionRenameRequest: (TerminalDrawerSession) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            DrawerIconTile(
                onClick = onSettingsClick,
                icon = MaterialSymbols.Rounded.Settings,
                contentDescription = "Settings",
                size = 48.dp
            )

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Sessions",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                }
            }

            DrawerIconTile(
                onClick = onNewSession,
                onLongClick = onNewSessionLongClick,
                icon = MaterialSymbols.Rounded.Add,
                contentDescription = "New session",
                tint = MaterialTheme.colorScheme.primary,
                size = 48.dp
            )
        }

        WavyDivider(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp)
        )

        if (state.sessions.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "No sessions",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 8.dp, bottom = 8.dp)
            ) {
                items(state.sessions, key = { it.id }) { session ->
                    SessionRow(
                        session = session,
                        onClick = { onSessionClick(session) },
                        onLongClick = { onSessionRenameRequest(session) },
                        onDelete = { onSessionDelete(session) },
                        onEdit = { onSessionRenameRequest(session) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DeleteSessionTile(onDelete: () -> Unit) {
    var armed by remember { mutableStateOf(false) }

    SessionActionTile(
        onClick = {
            onDelete()
            armed = !armed
        },
        icon = MaterialSymbols.Rounded.Delete,
        contentDescription = if (armed) "Delete session" else "Exit or delete session",
        containerColor = if (armed) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        tint = if (armed) {
            MaterialTheme.colorScheme.onErrorContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }
    )
}

@Composable
private fun SessionActionTile(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    val shape = RoundedCornerShape(10.dp)
    Surface(
        onClick = onClick,
        color = containerColor,
        shape = shape,
        modifier = Modifier.size(40.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(20.dp),
                tint = tint
            )
        }
    }
}

@Composable
internal fun WavyDivider(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.outlineVariant,
    thickness: Dp = 2.dp,
    amplitude: Dp = 2.dp,
    wavelength: Dp = 16.dp
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(amplitude * 2f + thickness)
    ) {
        val centerY = size.height / 2f
        val amp = amplitude.toPx()
        val waveLength = wavelength.toPx()
        val path = Path()
        path.moveTo(0f, centerY)
        var x = 0f
        val step = 1f
        while (x <= size.width) {
            val y = centerY + sin((x / waveLength) * 2f * PI).toFloat() * amp
            path.lineTo(x, y)
            x += step
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(
                width = thickness.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawerIconTile(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String,
    size: Dp = 56.dp,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onLongClick: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(10.dp)
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = shape,
        modifier = Modifier
            .size(size)
            .clip(shape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(24.dp),
                tint = tint
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SessionRow(
    session: TerminalDrawerSession,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onDelete: () -> Unit,
    onEdit: () -> Unit
) {
    val shape = RoundedCornerShape(10.dp)
    val containerColor = if (session.isCurrent) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val contentColor = if (session.isCurrent) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val titleColor = when {
        !session.running && session.exitStatus != null && session.exitStatus != 0 ->
            MaterialTheme.colorScheme.error
        else -> contentColor
    }

    val name = session.name
    val title = session.title
    val primaryText = buildAnnotatedString {
        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = contentColor)) {
            append("[${session.index}]")
        }
        if (!name.isNullOrBlank()) {
            append(" ")
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(name) }
        } else if (!title.isNullOrBlank()) {
            append(" ")
            withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(title) }
        }
    }
    val secondaryTitle = if (!name.isNullOrBlank() && !title.isNullOrBlank()) title else null

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Surface(
            color = containerColor,
            shape = shape,
            modifier = Modifier
                .weight(1f)
                .clip(shape)
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
        ) {
            Column(
                modifier = Modifier.padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 10.dp)
            ) {
                Text(
                    text = primaryText,
                    style = MaterialTheme.typography.labelLarge,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (secondaryTitle != null) {
                    Text(
                        text = secondaryTitle,
                        style = MaterialTheme.typography.bodySmall,
                        fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        SessionActionTile(
            onClick = onEdit,
            icon = MaterialSymbols.Rounded.Edit,
            contentDescription = "Rename session"
        )
        DeleteSessionTile(onDelete = onDelete)
    }
}
