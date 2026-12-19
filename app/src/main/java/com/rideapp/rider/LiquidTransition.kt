package com.rideapp.rider

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

private val TWO_PI = (2 * PI).toFloat()

/**
 * Pink-purple glowing liquid ring jo origin se phailkar poori screen cover karti hai.
 * Edge wobble karta hai (liquid feel), cover hone par smooth circle ban jaata hai.
 */
@Composable
fun LiquidOverlay(
    cover: Animatable<Float, AnimationVector1D>,
    fade: Animatable<Float, AnimationVector1D>,
    origin: Offset,
    modifier: Modifier = Modifier
) {
    val phase by rememberInfiniteTransition(label = "liquidPhase").animateFloat(
        initialValue = 0f,
        targetValue = TWO_PI,
        animationSpec = infiniteRepeatable(
            tween(1600, easing = LinearEasing),
            RepeatMode.Restart
        ),
        label = "phase"
    )

    Canvas(modifier.graphicsLayer { alpha = 1f - fade.value }) {
        val c = cover.value
        if (c <= 0f) return@Canvas

        val w = size.width
        val h = size.height
        // Origin se sabse door wale corner tak ki distance
        val dx = max(origin.x, w - origin.x)
        val dy = max(origin.y, h - origin.y)
        val maxR = sqrt(dx * dx + dy * dy) * 1.03f
        val r = maxR * c
        // Wobble beech mein sabse zyada, cover hone par zero
        val amp = 0.07f * sin(c * PI.toFloat())

        val steps = 120
        val path = Path()
        for (i in 0..steps) {
            val t = i / steps.toFloat() * TWO_PI
            val wob = 1f + amp * (sin(3f * t + phase) + 0.5f * sin(5f * t - phase * 1.3f))
            val rr = r * wob
            val x = origin.x + rr * cos(t)
            val y = origin.y + rr * sin(t)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()

        drawPath(
            path,
            Brush.radialGradient(
                colors = listOf(Color(0xFFFF9AD2), Color(0xFFEC3B93), Color(0xFF9B4DFF)),
                center = origin,
                radius = maxR
            )
        )
        // Glow ring
        drawPath(path, Color(0x66FFC2E6), style = Stroke(width = 34.dp.toPx()))
        drawPath(path, Color(0x99FFFFFF), style = Stroke(width = 4.dp.toPx()))
    }
}
