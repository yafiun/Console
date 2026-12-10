package app.console.icons.materialsymbols.roundedfilled

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import app.console.icons.materialsymbols.MaterialSymbols

@Suppress("UnusedReceiverParameter")
val MaterialSymbols.RoundedFilled.Extension: ImageVector
    get() {
        if (_Extension != null) {
            return _Extension!!
        }
        _Extension = ImageVector.Builder(
            name = "RoundedFilled.Extension",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 960f,
            viewportHeight = 960f
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(200f, 840f)
                quadToRelative(-34f, 0f, -57f, -23f)
                reflectiveQuadToRelative(-23f, -57f)
                verticalLineToRelative(-125f)
                quadToRelative(0f, -11f, 8f, -19.5f)
                reflectiveQuadToRelative(19f, -10.5f)
                quadToRelative(39f, -8f, 66f, -36.5f)
                reflectiveQuadToRelative(27f, -68.5f)
                quadToRelative(0f, -39f, -27f, -67f)
                reflectiveQuadToRelative(-66f, -37f)
                quadToRelative(-11f, -3f, -19f, -11.5f)
                reflectiveQuadToRelative(-8f, -19.5f)
                verticalLineToRelative(-125f)
                quadToRelative(0f, -33f, 23.5f, -56.5f)
                reflectiveQuadTo(200f, 160f)
                horizontalLineToRelative(122f)
                quadToRelative(7f, -51f, 46f, -85.5f)
                reflectiveQuadToRelative(92f, -34.5f)
                quadToRelative(52f, 0f, 91f, 34.5f)
                reflectiveQuadToRelative(47f, 85.5f)
                horizontalLineToRelative(122f)
                quadToRelative(33f, 0f, 56.5f, 23.5f)
                reflectiveQuadTo(800f, 240f)
                verticalLineToRelative(134f)
                quadToRelative(36f, 18f, 58f, 52f)
                reflectiveQuadToRelative(22f, 74f)
                quadToRelative(0f, 41f, -22f, 75f)
                reflectiveQuadToRelative(-58f, 51f)
                verticalLineToRelative(134f)
                quadToRelative(0f, 34f, -23.5f, 57f)
                reflectiveQuadTo(720f, 840f)
                lineTo(200f, 840f)
                close()
            }
        }.build()

        return _Extension!!
    }

@Suppress("ObjectPropertyName")
private var _Extension: ImageVector? = null
