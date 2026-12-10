package app.console.app.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import app.console.R
import app.console.app.ui.compose.theme.ThemePalette
import app.console.app.ui.compose.theme.ThemePaletteColors
import app.console.app.ui.compose.theme.ThemePaletteStyle
import app.console.app.ui.compose.theme.themePaletteColorScheme
import app.console.app.ui.compose.theme.themePaletteLabel
import app.console.app.ui.settings.components.SettingsCardSelector
import app.console.app.ui.settings.components.SettingsCardSlider
import app.console.app.ui.settings.components.SettingsCardSwitch
import app.console.app.ui.settings.components.SettingsSubsection
import app.console.icons.materialsymbols.MaterialSymbols
import app.console.icons.materialsymbols.automirroredrounded.ArrowBack
import app.console.icons.materialsymbols.rounded.Check
import app.console.icons.materialsymbols.rounded.ColorLens
import app.console.icons.materialsymbols.rounded.Image
import app.console.icons.materialsymbols.rounded.Palette
import app.console.icons.materialsymbols.rounded.RadioButtonChecked
import app.console.icons.materialsymbols.rounded.Terminal
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LookAndFeelScreen(
    onNavigateBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val uiState by viewModel.uiState.collectAsState()
    val fontSizeDp by viewModel.fontSizeDp.collectAsState()

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text("Look & feel") },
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
            is SettingsUiState.Ready -> {
                val settings = state.settings
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = innerPadding + PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    item {
                        SettingsSubsection("Theme") {
                            SettingsCardSelector(
                                title = "App theme",
                                description = "Light, dark, or follow the system",
                                options = listOf("system", "light", "dark"),
                                selected = settings.themeMode,
                                onSelected = viewModel::updateThemeMode,
                                optionLabel = {
                                    when (it) {
                                        "light" -> "Light"
                                        "dark" -> "Dark"
                                        else -> "System"
                                    }
                                },
                                leadingIcon = {
                                    Icon(
                                        painter = painterResource(R.drawable.light_mode_24px),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            )
                            SettingsCardSwitch(
                                title = "Dynamic colors",
                                subtitle = "Use Android Monet wallpaper colors when available",
                                checked = settings.dynamicThemeEnabled,
                                onCheckedChange = viewModel::updateDynamicTheme,
                                leadingIcon = {
                                    Icon(
                                        MaterialSymbols.Rounded.Image,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            )
                            ThemePalettePicker(
                                selectedId = settings.themePaletteColor,
                                style = parsePaletteStyle(settings.themePaletteStyle),
                                onColor = viewModel::updateThemePaletteColor
                            )
                            SettingsCardSelector(
                                title = "Palette Style",
                                description = "HCT palette generation style",
                                options = ThemePaletteStyle.entries.map { it.name },
                                selected = settings.themePaletteStyle,
                                onSelected = viewModel::updateThemePaletteStyle,
                                optionLabel = { paletteStyleLabel(parsePaletteStyle(it)) },
                                leadingIcon = {
                                    Icon(
                                        MaterialSymbols.Rounded.ColorLens,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            )
                            SettingsCardSwitch(
                                title = "Original terminal black",
                                subtitle = "Use the classic black terminal palette instead of app theme colors",
                                checked = settings.originalTerminalColors,
                                onCheckedChange = viewModel::updateOriginalTerminalColors,
                                leadingIcon = {
                                    Icon(
                                        MaterialSymbols.Rounded.Terminal,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            )
                        }
                    }
                }
            }
            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Loading look & feel…",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemePalettePicker(
    selectedId: String,
    style: ThemePaletteStyle,
    onColor: (String) -> Unit
) {
    val pageCount = (ThemePaletteColors.size + 3) / 4
    val initialPage = (ThemePaletteColors.indexOfFirst { it.id == selectedId }.coerceAtLeast(0) / 4)
    val pager = rememberPagerState(initialPage = initialPage, pageCount = { pageCount })
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    LaunchedEffect(selectedId) {
        val page = ThemePaletteColors.indexOfFirst { it.id == selectedId }.coerceAtLeast(0) / 4
        pager.animateScrollToPage(page)
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                text = "Theme color",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            HorizontalPager(
                state = pager,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(96.dp),
                pageSpacing = 12.dp
            ) { page ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemePaletteColors.drop(page * 4).take(4).forEach { color ->
                        val selected = selectedId == color.id
                        val scheme = remember(color.id, style, isDark) {
                            themePaletteColorScheme(ThemePalette(color.id, style), isDark)
                        }
                        Surface(
                            onClick = { onColor(color.id) },
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = if (selected) {
                                BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                            } else {
                                null
                            },
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(10.dp)
                                        .clip(CircleShape)
                                ) {
                                    drawArc(scheme.primary, 180f, 180f, true)
                                    drawArc(scheme.secondaryContainer, 90f, 90f, true)
                                    drawArc(scheme.tertiary, 0f, 90f, true)
                                }
                                if (selected) {
                                    Surface(
                                        shape = CircleShape,
                                        color = scheme.primaryContainer
                                    ) {
                                        Box(
                                            modifier = Modifier.size(26.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                MaterialSymbols.Rounded.Check,
                                                contentDescription = "Selected",
                                                tint = scheme.onPrimaryContainer,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(pageCount) { index ->
                    Surface(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .size(if (index == pager.currentPage) 10.dp else 8.dp),
                        shape = CircleShape,
                        color = if (index == pager.currentPage) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        }
                    ) {}
                }
            }
            Text(
                text = if (selectedId == "default") {
                    "Tap a color to use a custom palette."
                } else {
                    "Selected: ${themePaletteLabel(selectedId)}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}

private fun parsePaletteStyle(value: String): ThemePaletteStyle =
    runCatching { ThemePaletteStyle.valueOf(value) }
        .getOrDefault(ThemePaletteStyle.TONAL_SPOT)

private fun paletteStyleLabel(style: ThemePaletteStyle): String = when (style) {
    ThemePaletteStyle.VIBRANT -> "Vibrant"
    ThemePaletteStyle.EXPRESSIVE -> "Expressive"
    ThemePaletteStyle.NEUTRAL -> "Neutral"
    else -> "Tonal Spot"
}
