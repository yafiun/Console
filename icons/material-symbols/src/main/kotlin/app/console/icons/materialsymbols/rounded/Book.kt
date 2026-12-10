package app.console.icons.materialsymbols.rounded

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import app.console.icons.materialsymbols.MaterialSymbols

@Suppress("UnusedReceiverParameter")
val MaterialSymbols.Rounded.Book: ImageVector
    get() {
        if (_Book != null) {
            return _Book!!
        }
        _Book = ImageVector.Builder(
            name = "Rounded.Book",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 960f,
            viewportHeight = 960f
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(240f, 880f)
                quadToRelative(-33f, 0f, -56.5f, -23.5f)
                reflectiveQuadTo(160f, 800f)
                verticalLineToRelative(-640f)
                quadToRelative(0f, -33f, 23.5f, -56.5f)
                reflectiveQuadTo(240f, 80f)
                horizontalLineToRelative(480f)
                quadToRelative(33f, 0f, 56.5f, 23.5f)
                reflectiveQuadTo(800f, 160f)
                verticalLineToRelative(640f)
                quadToRelative(0f, 33f, -23.5f, 56.5f)
                reflectiveQuadTo(720f, 880f)
                lineTo(240f, 880f)
                close()
                moveTo(240f, 800f)
                horizontalLineToRelative(480f)
                verticalLineToRelative(-640f)
                horizontalLineToRelative(-80f)
                verticalLineToRelative(245f)
                quadToRelative(0f, 12f, -10f, 17.5f)
                reflectiveQuadToRelative(-20f, -0.5f)
                lineToRelative(-49f, -30f)
                quadToRelative(-10f, -6f, -20.5f, -6f)
                reflectiveQuadToRelative(-20.5f, 6f)
                lineToRelative(-49f, 30f)
                quadToRelative(-10f, 6f, -20.5f, 0.5f)
                reflectiveQuadTo(440f, 405f)
                verticalLineToRelative(-245f)
                lineTo(240f, 160f)
                verticalLineToRelative(640f)
                close()
                moveTo(240f, 800f)
                verticalLineToRelative(-640f)
                verticalLineToRelative(640f)
                close()
                moveTo(440f, 405f)
                quadToRelative(0f, 12f, 10.5f, 17.5f)
                reflectiveQuadToRelative(20.5f, -0.5f)
                lineToRelative(49f, -30f)
                quadToRelative(10f, -6f, 20.5f, -6f)
                reflectiveQuadToRelative(20.5f, 6f)
                lineToRelative(49f, 30f)
                quadToRelative(10f, 6f, 20f, 0.5f)
                reflectiveQuadToRelative(10f, -17.5f)
                quadToRelative(0f, 12f, -10f, 17.5f)
                reflectiveQuadToRelative(-20f, -0.5f)
                lineToRelative(-49f, -30f)
                quadToRelative(-10f, -6f, -20.5f, -6f)
                reflectiveQuadToRelative(-20.5f, 6f)
                lineToRelative(-49f, 30f)
                quadToRelative(-10f, 6f, -20.5f, 0.5f)
                reflectiveQuadTo(440f, 405f)
                close()
            }
        }.build()

        return _Book!!
    }

@Suppress("ObjectPropertyName")
private var _Book: ImageVector? = null
