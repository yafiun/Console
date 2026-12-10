package app.console.app.ui.terminal

import app.console.icons.materialsymbols.rounded.*
import app.console.icons.materialsymbols.roundedfilled.*
import app.console.icons.materialsymbols.automirroredrounded.*
import app.console.icons.materialsymbols.MaterialSymbols
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.console.R

data class TerminalHeaderSession(
    val id: String,
    val title: String,
    val running: Boolean = false
)

class TerminalHeaderState {
    var sessions by mutableStateOf<List<TerminalHeaderSession>>(emptyList())
    var activeId by mutableStateOf<String?>(null)
}

/**
 * OIDE editor-style header: floating 56dp tiles with title and action tiles.
 */
@Composable
fun TerminalEditorHeader(
    onMenuClick: () -> Unit,
    onEnvironmentClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        EditorTopBar(
            title = "Console",
            subtitle = null,
            onMenuClick = onMenuClick,
            trailingTiles = {
                HeaderTile(
                    onClick = onEnvironmentClick,
                    modifier = Modifier.size(56.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_code_xml),
                        contentDescription = "Environment",
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        )
    }
}

@Composable
private fun EditorTopBar(
    title: String,
    subtitle: String?,
    onMenuClick: () -> Unit,
    trailingTiles: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(28.dp)),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HeaderTile(
            onClick = onMenuClick,
            modifier = Modifier.size(56.dp)
        ) {
            TileIcon(MaterialSymbols.Rounded.Menu, "Sessions")
        }

        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .weight(1f)
                .height(56.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (subtitle != null) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        trailingTiles()
    }
}

@Composable
private fun TileIcon(icon: ImageVector, contentDescription: String) {
    Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        modifier = Modifier.size(28.dp)
    )
}

@Composable
private fun HeaderTile(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}
