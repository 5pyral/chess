package com.seamus.chess.ui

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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CoachAura(coachId: String, modifier: Modifier = Modifier) {
    val motion = rememberInfiniteTransition(label = "coach-aura")
    val phase by motion.animateFloat(
        0f,
        1f,
        infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "coach-phase",
    )
    val pulse by motion.animateFloat(
        0.55f,
        1f,
        infiniteRepeatable(tween(1400), RepeatMode.Reverse),
        label = "coach-pulse",
    )
    Canvas(modifier) {
        when (coachId) {
            "mira" -> drawDawnRays(phase, pulse)
            "otto" -> drawSparkStorm(phase, pulse)
            "sable" -> drawSilverMist(phase, pulse)
            "nia" -> drawHearthFire(phase, pulse)
            "bram" -> drawKeepDust(phase, pulse)
            "lumen" -> drawPrismBeams(phase, pulse)
            "james" -> drawCrownLight(phase, pulse)
            "gotham" -> drawBlackFlames(phase, pulse)
            else -> drawDawnRays(phase, pulse)
        }
    }
}

private fun DrawScope.drawDawnRays(phase: Float, pulse: Float) {
    drawRect(Color(0x33FFC56A))
    val cx = size.width / 2f
    val cy = size.height * 0.12f
    drawCircle(Color(0x88FFD27A), size.minDimension * (0.22f + pulse * 0.04f), Offset(cx, cy))
    for (i in 0 until 12) {
        val angle = (i / 12f + phase * 0.2f) * Math.PI.toFloat() * 2f
        val len = size.minDimension * (0.55f + pulse * 0.08f)
        drawLine(
            Color(0xAAFFE7A8),
            Offset(cx, cy),
            Offset(cx + cos(angle) * len, cy + sin(angle) * len),
            8f,
        )
    }
}

private fun DrawScope.drawSparkStorm(phase: Float, pulse: Float) {
    drawRect(Color(0x33241A08))
    for (i in 0 until 16) {
        val t = (phase + i * 0.06f) % 1f
        val x = size.width * ((i * 0.17f + t * 0.4f) % 1f)
        val y = size.height * ((i * 0.13f + t) % 1f)
        val spark = Path().apply {
            moveTo(x, y)
            lineTo(x + 10f, y + 18f)
            lineTo(x - 4f, y + 18f)
            lineTo(x + 12f, y + 40f)
        }
        drawPath(spark, Color(0xEEFFE566).copy(alpha = 0.45f + pulse * 0.4f), style = Stroke(3f))
    }
}

private fun DrawScope.drawSilverMist(phase: Float, pulse: Float) {
    drawRect(Color(0x33223248))
    for (i in 0 until 8) {
        val x = size.width * ((i * 0.16f + phase * 0.3f) % 1.15f - 0.08f)
        val y = size.height * (0.12f + (i % 5) * 0.18f + sin((phase + i) * 6f) * 0.03f)
        drawCircle(Color(0x779BB7E8), size.minDimension * (0.18f + pulse * 0.03f), Offset(x, y))
        drawArc(
            Color(0xCCD5DDF0),
            30f + phase * 40f,
            220f,
            false,
            Offset(x - 36f, y - 22f),
            Size(72f, 48f),
            style = Stroke(2.6f),
        )
    }
}

private fun DrawScope.drawHearthFire(phase: Float, pulse: Float) {
    drawRect(Color(0x333A1408))
    for (i in 0 until 11) {
        val x = size.width * (0.05f + i * 0.09f)
        val rise = ((phase + i * 0.09f) % 1f)
        val y = size.height * (0.98f - rise * 0.82f)
        val flame = Path().apply {
            moveTo(x, y + 42f)
            quadraticTo(x - 18f, y + 12f, x, y - 24f * pulse)
            quadraticTo(x + 18f, y + 12f, x, y + 42f)
            close()
        }
        drawPath(flame, Color(0xCCFF5A1A))
        drawPath(flame, Color(0xAAFFD27A), style = Stroke(1.8f))
    }
}

private fun DrawScope.drawKeepDust(phase: Float, pulse: Float) {
    drawRect(Color(0x33182416))
    for (i in 0 until 22) {
        val x = size.width * ((i * 0.11f + phase * 0.15f) % 1f)
        val y = size.height * ((i * 0.17f + phase * 0.45f) % 1f)
        drawCircle(Color(0x998AA07A), 4f + (i % 3) * pulse, Offset(x, y))
    }
    drawCircle(
        Color(0x886FBF72),
        size.minDimension * (0.42f + pulse * 0.03f),
        Offset(size.width / 2f, size.height / 2f),
        style = Stroke(5f),
    )
}

private fun DrawScope.drawPrismBeams(phase: Float, pulse: Float) {
    drawRect(Color(0x33101828))
    val colors = listOf(Color(0xAA3DFFF0), Color(0xAA7AF0E0), Color(0xAAE070C8), Color(0xAA9AD0EA), Color(0xAAF0E070))
    for (i in 0 until 10) {
        val y = size.height * ((i / 10f + phase) % 1f)
        drawLine(
            colors[i % colors.size].copy(alpha = 0.4f + pulse * 0.3f),
            Offset(0f, y),
            Offset(size.width, y + 56f),
            12f,
        )
    }
}

private fun DrawScope.drawCrownLight(phase: Float, pulse: Float) {
    drawRect(Color(0x33281808))
    val cx = size.width / 2f
    val cy = size.height / 2f
    for (i in 0 until 14) {
        val angle = (i / 14f + phase) * Math.PI.toFloat() * 2f
        val inner = size.minDimension * 0.34f
        val outer = size.minDimension * (0.52f + pulse * 0.04f)
        drawLine(
            Color(0xCCE2B84A),
            Offset(cx + cos(angle) * inner, cy + sin(angle) * inner),
            Offset(cx + cos(angle) * outer, cy + sin(angle) * outer),
            7f,
        )
    }
    drawCircle(Color(0x66E2B84A), size.minDimension * 0.46f, Offset(cx, cy), style = Stroke(5f))
    drawCircle(Color(0x44FFF1C2), size.minDimension * (0.18f + pulse * 0.03f), Offset(cx, cy))
}

private fun DrawScope.drawBlackFlames(phase: Float, pulse: Float) {
    drawRect(Color(0x44080606))
    for (i in 0 until 10) {
        val x = size.width * (0.04f + i * 0.1f)
        val rise = ((phase + i * 0.11f) % 1f)
        val y = size.height * (0.99f - rise * 0.84f)
        val flame = Path().apply {
            moveTo(x, y + 48f)
            quadraticTo(x - 20f, y + 10f, x + 3f, y - 28f * pulse)
            quadraticTo(x + 16f, y + 18f, x, y + 48f)
            close()
        }
        drawPath(flame, Color(0xEE0A0807))
        drawPath(flame, Color(0xEEFF8A2A), style = Stroke(2.4f))
    }
}
