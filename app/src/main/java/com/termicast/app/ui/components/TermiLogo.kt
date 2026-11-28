package com.termicast.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.termicast.app.ui.theme.TermiBlue
import com.termicast.app.ui.theme.TermiCyan
import com.termicast.app.ui.theme.TermiGreen
import com.termicast.app.ui.theme.TermiPink
import com.termicast.app.ui.theme.TermiPurple
import kotlin.math.cos
import kotlin.math.sin

data class LogoPalette(
    val primary: Color,
    val secondary: Color
)

fun logoPalette(variant: String): LogoPalette {
    return when (variant.lowercase()) {
        "purple" -> LogoPalette(TermiPurple, TermiPink)
        "cyan" -> LogoPalette(TermiCyan, TermiGreen)
        "green" -> LogoPalette(TermiGreen, TermiCyan)
        else -> LogoPalette(TermiCyan, TermiBlue)
    }
}

@Composable
fun TermiLogo(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    variant: String = "blue",
    animated: Boolean = true
) {
    val palette = logoPalette(variant)
    val transition = rememberInfiniteTransition(label = "termi-logo")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(6200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "termi-logo-phase"
    )
    val angle = if (animated) phase else 38f
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = (w * 0.055f).coerceAtLeast(1.2f)
        val hex = Path().apply {
            moveTo(w * 0.5f, h * 0.03f)
            lineTo(w * 0.95f, h * 0.27f)
            lineTo(w * 0.95f, h * 0.73f)
            lineTo(w * 0.5f, h * 0.97f)
            lineTo(w * 0.05f, h * 0.73f)
            lineTo(w * 0.05f, h * 0.27f)
            close()
        }
        drawPath(hex, palette.primary.copy(alpha = 0.08f))
        drawPath(hex, palette.primary.copy(alpha = 0.14f), style = Stroke(width = stroke * 5f))
        drawPath(hex, palette.primary.copy(alpha = 0.30f), style = Stroke(width = stroke * 2.4f))
        drawPath(
            hex,
            brush = Brush.linearGradient(
                listOf(palette.primary, palette.secondary, palette.primary),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            ),
            style = Stroke(width = stroke)
        )

        val left = w * 0.31f
        val right = w * 0.69f
        val top = h * 0.32f
        val bottom = h * 0.68f
        drawLine(
            color = palette.primary.copy(alpha = 0.95f),
            start = Offset(left, top),
            end = Offset(right, top),
            strokeWidth = stroke * 1.45f
        )
        drawLine(
            color = palette.primary,
            start = Offset(w * 0.5f, top),
            end = Offset(w * 0.5f, bottom),
            strokeWidth = stroke * 1.45f
        )
        drawLine(
            color = palette.secondary.copy(alpha = 0.75f),
            start = Offset(w * 0.5f, bottom),
            end = Offset(w * 0.63f, h * 0.57f),
            strokeWidth = stroke * 0.8f
        )
        drawLine(
            color = palette.secondary.copy(alpha = 0.75f),
            start = Offset(w * 0.5f, bottom),
            end = Offset(w * 0.37f, h * 0.57f),
            strokeWidth = stroke * 0.8f
        )

        val play = Path().apply {
            moveTo(w * 0.58f, h * 0.42f)
            lineTo(w * 0.73f, h * 0.50f)
            lineTo(w * 0.58f, h * 0.58f)
            close()
        }
        drawPath(play, palette.secondary.copy(alpha = 0.95f))

        val radians = Math.toRadians(angle.toDouble())
        val orbitX = w * 0.5f + cos(radians).toFloat() * w * 0.44f
        val orbitY = h * 0.5f + sin(radians).toFloat() * h * 0.44f
        drawCircle(palette.primary.copy(alpha = 0.14f), radius = w * 0.055f, center = Offset(orbitX, orbitY))
        drawCircle(palette.secondary, radius = w * 0.023f, center = Offset(orbitX, orbitY))

        listOf(
            Offset(w * 0.05f, h * 0.27f),
            Offset(w * 0.95f, h * 0.73f),
            Offset(w * 0.5f, h * 0.97f)
        ).forEach { point ->
            drawCircle(palette.secondary.copy(alpha = 0.55f), radius = w * 0.018f, center = point)
        }
    }
}
