package com.garnew.app.ui.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

/**
 * Material 3 Expressive organic shape primitives built natively on Compose Path / GenericShape:
 * - Soft Scallop / Cookie (wavy circle)
 * - Squircle (superellipse)
 * - Clover / Soft Burst
 * - Pill (CircleShape)
 */
object ExpressiveShapes {

    val Pill: Shape = CircleShape

    /** Soft Scallop / Cookie shape — signature M3 Expressive organic hero badge. */
    fun softScallop(lobes: Int = 10, depthFraction: Float = 0.058f): Shape = GenericShape { size, _ ->
        val cx = size.width / 2f
        val cy = size.height / 2f
        val maxR = minOf(cx, cy)
        val baseR = maxR * (1f - depthFraction)
        val amp = maxR * depthFraction
        val steps = 180
        for (i in 0..steps) {
            val theta = (2.0 * PI * i) / steps
            val r = baseR + amp * cos(lobes * theta).toFloat()
            val x = cx + r * cos(theta).toFloat()
            val y = cy + r * sin(theta).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }

    /** Superellipse Squircle — softer, richer corners than a standard rounded rect. */
    fun squircle(exponent: Double = 3.8): Shape = GenericShape { size, _ ->
        val cx = size.width / 2f
        val cy = size.height / 2f
        val rx = cx
        val ry = cy
        val steps = 120
        val inv = 2.0 / exponent
        for (i in 0..steps) {
            val t = (2.0 * PI * i) / steps
            val ct = cos(t)
            val st = sin(t)
            val x = cx + (rx * sign(ct) * abs(ct).pow(inv)).toFloat()
            val y = cy + (ry * sign(st) * abs(st).pow(inv)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }

    /** Clover / Soft Burst shape for badges and status accents. */
    fun cloverBurst(petals: Int = 8, depthFraction: Float = 0.085f): Shape =
        softScallop(lobes = petals, depthFraction = depthFraction)
}

/**
 * Organic Scallop / Cookie Hero container with subtle living breathing & slow rotation.
 * Content inside stays upright and crisp while the backdrop gently breathes.
 */
@Composable
fun ExpressiveOrganicHero(
    containerColor: Color,
    size: Dp = 152.dp,
    shape: Shape = ExpressiveShapes.softScallop(lobes = 10, depthFraction = 0.055f),
    animateMotion: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val transition = rememberInfiniteTransition(label = "organic_hero")
    val breathScale by transition.animateFloat(
        initialValue = if (animateMotion) 0.985f else 1f,
        targetValue = if (animateMotion) 1.018f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath_scale"
    )
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = if (animateMotion) 360f else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 48000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "slow_rotation"
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = breathScale
                    scaleY = breathScale
                    rotationZ = rotation
                }
                .clip(shape)
                .background(containerColor)
        )
        content()
    }
}
