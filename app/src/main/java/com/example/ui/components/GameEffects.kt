package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

data class ParticleData(
    val angle: Double,
    val color: Color,
    val distance: Float = 120f
)

@Composable
fun ParticleBurstEffect(
    trigger: Long,
    modifier: Modifier = Modifier
) {
    if (trigger <= 0L) return

    val progress = remember(trigger) { Animatable(0f) }
    val particles = remember(trigger) {
        val colors = listOf(Color(0xFF7C3AED), Color(0xFF0D9488), Color(0xFFF59E0B))
        List(8) { index ->
            val angle = (index * (360 / 8) + Random.nextInt(-15, 15)) * (Math.PI / 180)
            ParticleData(
                angle = angle,
                color = colors[index % colors.size],
                distance = Random.nextFloat() * 40f + 100f
            )
        }
    }

    LaunchedEffect(trigger) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 600)
        )
    }

    if (progress.value < 1f) {
        Canvas(modifier = modifier.fillMaxSize()) {
            val center = Offset(size.width / 2, size.height / 2)
            val currentProgress = progress.value
            val alpha = 1f - currentProgress

            particles.forEach { p ->
                val currentDist = p.distance * currentProgress
                val x = center.x + (cos(p.angle) * currentDist).toFloat()
                val y = center.y + (sin(p.angle) * currentDist).toFloat()

                drawCircle(
                    color = p.color.copy(alpha = alpha.coerceIn(0f, 1f)),
                    radius = 8f * (1f - currentProgress * 0.3f),
                    center = Offset(x, y)
                )
            }
        }
    }
}

@Composable
fun FloatingScoreText(
    scoreText: String,
    isPositive: Boolean = true,
    trigger: Long,
    modifier: Modifier = Modifier
) {
    if (trigger <= 0L) return

    val animProgress = remember(trigger) { Animatable(0f) }

    LaunchedEffect(trigger) {
        animProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 800)
        )
    }

    if (animProgress.value < 1f) {
        val offsetY = (-40 * animProgress.value).dp
        val alpha = (1f - animProgress.value).coerceIn(0f, 1f)
        val color = if (isPositive) Color(0xFF10B981) else Color(0xFFEF4444)

        Box(
            modifier = modifier
                .offset { IntOffset(0, offsetY.roundToPx()) }
                .alpha(alpha),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = scoreText,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = color
            )
        }
    }
}
