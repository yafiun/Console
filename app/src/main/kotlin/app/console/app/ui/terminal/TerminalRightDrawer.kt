package app.console.app.ui.terminal

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.console.app.terminal.InstalledTool
import app.console.app.terminal.TerminalEnvironmentRepository
import app.console.app.terminal.TerminalRepository
import app.console.icons.materialsymbols.MaterialSymbols
import app.console.icons.materialsymbols.rounded.Close
import app.console.icons.materialsymbols.rounded.FolderOpen
import app.console.icons.materialsymbols.rounded.Search
import app.console.icons.materialsymbols.rounded.Terminal
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TerminalRightDrawer(
    visible: Boolean,
    onDismiss: () -> Unit,
    onClosed: () -> Unit,
    onContentOffset: (Float) -> Unit
) {
    val density = LocalDensity.current
    val windowWidthPx = LocalWindowInfo.current.containerSize.width
    val drawerWidth = with(density) { (windowWidthPx * 0.77f).toDp() }
    val drawerWidthPx = with(density) { drawerWidth.toPx() }
    val extraOffsetPx = with(density) { 12.dp.toPx() }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var hasOpened by remember { mutableStateOf(false) }

    BackHandler(enabled = visible, onBack = onDismiss)

    LaunchedEffect(drawerState, drawerWidthPx) {
        snapshotFlow { drawerState.currentOffset }.collect { offset ->
            if (drawerWidthPx <= 0f || offset.isNaN() || offset.isInfinite()) return@collect
            val fraction = (1f + offset / drawerWidthPx).coerceIn(0f, 1f)
            onContentOffset(-(drawerWidthPx * fraction - extraOffsetPx * fraction))
        }
    }

    LaunchedEffect(visible) {
        if (visible) {
            drawerState.open()
            hasOpened = true
        } else {
            if (drawerState.currentValue != DrawerValue.Closed || drawerState.targetValue != DrawerValue.Closed) {
                drawerState.close()
            }
            onClosed()
        }
    }

    LaunchedEffect(drawerState.currentValue, drawerState.targetValue, visible) {
        if (visible && hasOpened &&
            drawerState.currentValue == DrawerValue.Closed &&
            drawerState.targetValue == DrawerValue.Closed
        ) {
            hasOpened = false
            onDismiss()
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = drawerState.isOpen,
            drawerContent = {
                ModalDrawerSheet(
                    drawerState = drawerState,
                    modifier = Modifier.width(drawerWidth),
                    drawerShape = RoundedCornerShape(
                        topStart = 0.dp,
                        bottomStart = 0.dp,
                        topEnd = 16.dp,
                        bottomEnd = 16.dp
                    ),
                    drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    windowInsets = WindowInsets.navigationBars
                ) {
                    EnvironmentDrawerContent(
                        onClose = { scope.launch { drawerState.close() } }
                    )
                }
            },
            content = { Box(modifier = Modifier.fillMaxSize()) }
        )
    }
}



@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EnvironmentDrawerContent(onClose: () -> Unit) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var refreshKey by remember { mutableIntStateOf(0) }
    var repositories by remember { mutableStateOf<List<TerminalRepository>>(emptyList()) }
    var tools by remember { mutableStateOf<List<InstalledTool>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var searchVisible by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    val searchFocusRequester = remember { FocusRequester() }
    val pullToRefreshState = rememberPullToRefreshState()

    val filteredRepositories = remember(repositories, query) {
        if (query.isBlank()) repositories
        else repositories.filter {
            repositoryDisplayName(it).contains(query, ignoreCase = true) ||
                it.uri.contains(query, ignoreCase = true) ||
                it.suite.contains(query, ignoreCase = true) ||
                it.components.contains(query, ignoreCase = true)
        }
    }
    val filteredTools = remember(tools, query) {
        if (query.isBlank()) tools
        else tools.filter {
            it.name.contains(query, ignoreCase = true) ||
                it.version.contains(query, ignoreCase = true)
        }
    }

    LaunchedEffect(searchVisible) {
        if (searchVisible) searchFocusRequester.requestFocus() else query = ""
    }

    LaunchedEffect(selectedTab, refreshKey) {
        loading = true
        if (selectedTab == 0) {
            repositories = TerminalEnvironmentRepository.loadRepositories()
        } else {
            tools = TerminalEnvironmentRepository.loadInstalledTools()
        }
        loading = false
    }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = { searchVisible = !searchVisible },
                color = if (searchVisible) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.size(46.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (searchVisible) {
                            MaterialSymbols.Rounded.Close
                        } else {
                            MaterialSymbols.Rounded.Search
                        },
                        contentDescription = if (searchVisible) "Close search" else "Search",
                        tint = if (searchVisible) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
            DrawerPillTabs(
                selectedTab = selectedTab,
                onSelect = { selectedTab = it },
                modifier = Modifier.weight(1f)
            )
        }

        AnimatedVisibility(
            visible = searchVisible,
            enter = expandVertically(
                animationSpec = spring(dampingRatio = 0.8f, stiffness = 300f)
            ) + fadeIn(),
            exit = shrinkVertically(
                animationSpec = spring(dampingRatio = 0.9f, stiffness = 320f)
            ) + fadeOut()
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = MaterialSymbols.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Start
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(searchFocusRequester),
                            decorationBox = { innerTextField ->
                                if (query.isEmpty()) {
                                    Text(
                                        text = if (selectedTab == 0) "Search repositories" else "Search tools",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                innerTextField()
                            }
                        )
                    }
                }
            }
        }

        WavyDivider(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp)
        )

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            when (selectedTab) {
                0 -> ReposTab(
                    repositories = filteredRepositories,
                    loading = loading,
                    pullToRefreshState = pullToRefreshState,
                    onRefresh = { refreshKey++ },
                    emptyText = if (query.isBlank()) "No active repositories found" else "No matching repositories"
                )
                1 -> ToolsTab(
                    tools = filteredTools,
                    totalCount = tools.size,
                    loading = loading,
                    pullToRefreshState = pullToRefreshState,
                    onRefresh = { refreshKey++ },
                    emptyText = if (query.isBlank()) "No installed tools found" else "No matches"
                )
            }
        }
    }
}

@Composable
private fun ReposTab(
    repositories: List<TerminalRepository>,
    loading: Boolean,
    pullToRefreshState: PullToRefreshState,
    onRefresh: () -> Unit,
    emptyText: String
) {
    if (loading && repositories.isEmpty()) {
        LoadingState()
        return
    }
    PullToRefreshBox(
        state = pullToRefreshState,
        isRefreshing = loading,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
        indicator = {
            PullToRefreshDefaults.LoadingIndicator(
                state = pullToRefreshState,
                isRefreshing = loading,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    ) {
        if (repositories.isEmpty()) {
            EmptyState(emptyText)
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                item {
                    CountPill(
                        text = "${repositories.size} active source${if (repositories.size == 1) "" else "s"}"
                    )
                }
                items(repositories) { repository ->
                    CompactDrawerCard(
                        title = repositoryDisplayName(repository),
                        subtitle = listOf(
                            repository.type,
                            repository.suite,
                            repository.components,
                            repository.sourceFile
                        ).filter { it.isNotBlank() }.joinToString(" · ")
                    )
                }
            }
        }
    }
}

@Composable
private fun ToolsTab(
    tools: List<InstalledTool>,
    totalCount: Int,
    loading: Boolean,
    pullToRefreshState: PullToRefreshState,
    onRefresh: () -> Unit,
    emptyText: String
) {
    if (loading && tools.isEmpty()) {
        LoadingState()
        return
    }
    PullToRefreshBox(
        state = pullToRefreshState,
        isRefreshing = loading,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
        indicator = {
            PullToRefreshDefaults.LoadingIndicator(
                state = pullToRefreshState,
                isRefreshing = loading,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    ) {
        if (tools.isEmpty()) {
            EmptyState(emptyText)
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                item {
                    CountPill(
                        text = "${tools.size} installed tool${if (tools.size == 1) "" else "s"}"
                    )
                }
                items(tools, key = { it.name }) { tool ->
                    CompactDrawerCard(
                        title = tool.name,
                        subtitle = tool.version
                    )
                }
            }
        }
    }
}

@Composable
private fun DrawerPillTabs(
    selectedTab: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.height(46.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
        ) {
            val gap = 4.dp
            val tabWidth: Dp = (maxWidth - gap) / 2
            val progress by animateFloatAsState(
                targetValue = if (selectedTab == 0) 0f else 1f,
                animationSpec = spring(
                    dampingRatio = 1f,
                    stiffness = 320f
                ),
                label = "drawer_tab_indicator"
            )
            val density = LocalDensity.current
            val translation = -with(density) { (tabWidth + gap).toPx() } * progress

            Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .width(tabWidth)
                    .fillMaxHeight()
                    .graphicsLayer { translationX = translation }
            ) {}

            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(gap)
            ) {
                DrawerPillTab("Repositories", selectedTab == 0, { onSelect(0) }, Modifier.weight(1f))
                DrawerPillTab("Tools", selectedTab == 1, { onSelect(1) }, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun DrawerPillTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        label = "drawer_tab_text"
    )
    Surface(
        color = Color.Transparent,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .fillMaxHeight()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp),
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                color = contentColor
            )
        }
    }
}

@Composable
private fun CountPill(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = CircleShape
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
            )
        }
    }
}

@Composable
private fun CompactDrawerCard(title: String, subtitle: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LoadingState() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
private fun EmptyState(text: String) {
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item {
            Box(
                modifier = Modifier
                    .fillParentMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}


private fun repositoryDisplayName(repository: TerminalRepository): String {
    val uriName = repository.uri.trimEnd('/')
        .substringAfterLast('/')
        .takeIf { it.isNotBlank() && it != "repo" }
    val raw = uriName ?: repository.sourceFile.substringBeforeLast('.')
    return raw
        .replace('-', ' ')
        .replace('_', ' ')
        .split(' ')
        .filter { it.isNotBlank() }
        .joinToString(" ") { part ->
            part.replaceFirstChar { it.uppercase() }
        }
}
