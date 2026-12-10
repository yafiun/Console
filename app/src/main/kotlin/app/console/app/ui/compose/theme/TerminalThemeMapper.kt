package app.console.app.ui.compose.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import com.materialkolor.hct.Hct
import java.util.Properties

/** Derives terminal ANSI colors from the active Material app scheme. */
object TerminalThemeMapper {

    fun toProperties(scheme: ColorScheme): Properties {
        val dark = scheme.background.luminance() < 0.5f
        val normalTone = if (dark) 72.0 else 38.0
        val brightTone = if (dark) 86.0 else 26.0
        val primaryHct = Hct.fromInt(scheme.primary.toArgb())
        val neutralHct = Hct.fromInt(scheme.onBackground.toArgb())

        fun tinted(color: Color, tone: Double): Int {
            val hct = Hct.fromInt(color.toArgb())
            return Hct.from(hct.hue, hct.chroma, tone).toInt()
        }

        fun shifted(hueOffset: Double, tone: Double): Int =
            Hct.from(
                (primaryHct.hue + hueOffset + 360.0) % 360.0,
                48.0,
                tone
            ).toInt()

        fun neutral(tone: Double): Int =
            Hct.from(neutralHct.hue, 4.0, tone).toInt()

        val normal = intArrayOf(
            neutral(if (dark) 18.0 else 12.0),
            tinted(scheme.error, normalTone),
            tinted(scheme.tertiary, normalTone),
            tinted(scheme.secondary, normalTone),
            tinted(scheme.primary, normalTone),
            shifted(60.0, normalTone),
            shifted(-60.0, normalTone),
            neutral(if (dark) 88.0 else 44.0)
        )
        val bright = intArrayOf(
            neutral(if (dark) 40.0 else 28.0),
            tinted(scheme.error, brightTone),
            tinted(scheme.tertiary, brightTone),
            tinted(scheme.secondary, brightTone),
            tinted(scheme.primary, brightTone),
            shifted(60.0, brightTone),
            shifted(-60.0, brightTone),
            neutral(if (dark) 98.0 else 18.0)
        )

        return Properties().apply {
            setProperty("foreground", hex(scheme.onBackground.toArgb()))
            setProperty("background", hex(scheme.background.toArgb()))
            setProperty("cursor", hex(scheme.primary.toArgb()))
            (normal + bright).forEachIndexed { index, color ->
                setProperty("color$index", hex(color))
            }
        }
    }

    private fun hex(color: Int): String = String.format("#%06X", 0xFFFFFF and color)
}
