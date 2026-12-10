package app.console.app.ui.settings.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.ripple
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex

/**
 * OIDE-style expressive slider:
 * - 38dp rounded track with tick marks
 * - rotating Cookie12Sided thumb
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FancySlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    colors: SliderColors = SliderDefaults.colors(),
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    onValueChangeFinished: (() -> Unit)? = null,
    thumbShape: Shape = MaterialShapes.Cookie12Sided.toShape()
) {
    val fraction = ((value - valueRange.start) /
        (valueRange.endInclusive - valueRange.start)).coerceIn(0f, 1f)
    val rotation by animateFloatAsState(
        targetValue = 360f * fraction,
        label = "fancySliderThumbRotation"
    )
    val thumbColor by animateColorAsState(
        targetValue = contentColorFor(
            if (enabled) colors.activeTrackColor else colors.disabledActiveTrackColor
        ),
        label = "fancySliderThumbColor"
    )

    val thumb: @Composable (SliderState) -> Unit = {
        Spacer(
            Modifier
                .zIndex(100f)
                .rotate(rotation)
                .size(26.dp)
                .indication(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = false, radius = 24.dp)
                )
                .shadow(elevation = 1.dp, shape = thumbShape)
                .background(thumbColor, thumbShape)
        )
    }

    val track: @Composable (SliderState) -> Unit = { sliderState ->
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(38.dp)
        ) {
            drawFancyTrack(
                valueFraction = sliderState.coercedValueAsFraction,
                steps = sliderState.steps,
                activeTrackColor = if (enabled) colors.activeTrackColor else colors.disabledActiveTrackColor,
                inactiveTrackColor = if (enabled) colors.inactiveTrackColor else colors.disabledInactiveTrackColor,
                activeTickColor = if (enabled) colors.activeTickColor else colors.disabledActiveTickColor,
                inactiveTickColor = if (enabled) colors.inactiveTickColor else colors.disabledInactiveTickColor,
                trackHeight = 38.dp.toPx(),
                tickSize = 2.dp.toPx(),
                isRtl = layoutDirection == LayoutDirection.Rtl
            )
        }
    }

    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
        Slider(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier,
            enabled = enabled,
            valueRange = valueRange,
            steps = steps,
            onValueChangeFinished = onValueChangeFinished,
            colors = colors,
            interactionSource = interactionSource,
            thumb = thumb,
            track = track
        )
    }
}

private fun DrawScope.drawFancyTrack(
    valueFraction: Float,
    steps: Int,
    activeTrackColor: Color,
    inactiveTrackColor: Color,
    activeTickColor: Color,
    inactiveTickColor: Color,
    trackHeight: Float,
    tickSize: Float,
    isRtl: Boolean
) {
    val left = Offset(0f, center.y)
    val right = Offset(size.width, center.y)
    val start = if (isRtl) right else left
    val end = if (isRtl) left else right

    drawLine(
        color = inactiveTrackColor,
        start = start,
        end = end,
        strokeWidth = trackHeight,
        cap = StrokeCap.Round
    )

    val valuePoint = Offset(
        start.x + (end.x - start.x) * valueFraction,
        center.y
    )
    drawLine(
        color = activeTrackColor,
        start = start,
        end = valuePoint,
        strokeWidth = trackHeight,
        cap = StrokeCap.Round
    )

    if (steps > 0) {
        for (i in 0 until steps + 2) {
            val tickFraction = i.toFloat() / (steps + 1)
            val tickCenter = Offset(
                lerp(start, end, tickFraction).x,
                center.y
            )
            drawCircle(
                color = if (tickFraction <= valueFraction) activeTickColor else inactiveTickColor,
                center = tickCenter,
                radius = tickSize / 2f
            )
        }
    }
}
