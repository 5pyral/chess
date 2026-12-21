package com.seamus.chess.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

val CardShape = RoundedCornerShape(20.dp)
val SoftShape = RoundedCornerShape(14.dp)

@Composable
fun SeasonBackdrop(season: SeasonLook, content: @Composable BoxScope.() -> Unit) {
    val drift = rememberInfiniteTransition(label = "season-drift")
    val phase by drift.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Reverse),
        label = "phase",
    )
    Box(
        Modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(
                    Brush.verticalGradient(
                        listOf(season.background, season.mist.copy(alpha = 0.55f), season.background),
                    ),
                )
                val cell = size.minDimension / 10f
                val shift = phase * cell
                var y = -cell + shift
                while (y < size.height + cell) {
                    var x = -cell + shift * 0.4f
                    var light = ((y / cell).toInt() + (x / cell).toInt()) % 2 == 0
                    while (x < size.width + cell) {
                        if (light) {
                            drawRect(
                                color = season.glow.copy(alpha = 0.045f),
                                topLeft = Offset(x, y),
                                size = Size(cell, cell),
                            )
                        }
                        x += cell
                        light = !light
                    }
                    y += cell
                }
                val orb = size.minDimension * 0.42f
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(season.accent.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(size.width * (0.18f + phase * 0.12f), size.height * 0.12f),
                        radius = orb,
                    ),
                    radius = orb,
                    center = Offset(size.width * (0.18f + phase * 0.12f), size.height * 0.12f),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(season.glow.copy(alpha = 0.16f), Color.Transparent),
                        center = Offset(size.width * (0.86f - phase * 0.08f), size.height * 0.78f),
                        radius = orb * 0.9f,
                    ),
                    radius = orb * 0.9f,
                    center = Offset(size.width * (0.86f - phase * 0.08f), size.height * 0.78f),
                )
            },
        content = content,
    )
}

@Composable
fun RaisedCard(
    season: SeasonLook,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.975f else 1f, tween(120), label = "card-scale")
    val edge = if (selected) season.accent else season.glow.copy(alpha = 0.28f)
    Column(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CardShape)
            .background(
                Brush.verticalGradient(
                    listOf(season.panel.copy(alpha = 0.96f), season.mist.copy(alpha = 0.78f)),
                ),
            )
            .border(if (selected) 2.dp else 1.dp, edge, CardShape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(interactionSource = interaction, indication = null, onClick = onClick)
                } else {
                    Modifier
                },
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

@Composable
fun ScreenHeader(season: SeasonLook, title: String, onHome: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PressableChip(season, "Home", onClick = onHome)
        Text(title, color = season.text, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Spacer(Modifier.width(64.dp))
    }
}

@Composable
fun PressableChip(season: SeasonLook, label: String, filled: Boolean = false, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, tween(110), label = "chip-scale")
    Box(
        Modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(999.dp))
            .background(if (filled) season.accent else season.panel.copy(alpha = 0.9f))
            .border(1.dp, season.glow.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(
            label,
            color = if (filled) Color(0xFF16120C) else season.text,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
        )
    }
}

@Composable
fun PrimaryAction(season: SeasonLook, label: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed && enabled) 0.97f else 1f, tween(110), label = "primary-scale")
    Box(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale; alpha = if (enabled) 1f else 0.45f }
            .clip(SoftShape)
            .background(Brush.horizontalGradient(listOf(season.accent, season.glow)))
            .clickable(enabled = enabled, interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = Color(0xFF16120C), fontWeight = FontWeight.Bold)
    }
}

@Composable
fun GhostAction(season: SeasonLook, label: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed && enabled) 0.97f else 1f, tween(110), label = "ghost-scale")
    Box(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale; alpha = if (enabled) 1f else 0.4f }
            .clip(SoftShape)
            .border(1.dp, season.glow.copy(alpha = 0.45f), SoftShape)
            .background(season.panel.copy(alpha = 0.7f))
            .clickable(enabled = enabled, interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = season.text, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun SectionLabel(season: SeasonLook, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.width(18.dp).height(3.dp).clip(RoundedCornerShape(4.dp)).background(season.accent))
        Text(text, color = season.text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
    }
}

@Composable
fun EloRing(season: SeasonLook, elo: Int, size: Dp = 92.dp) {
    val progress = ((elo - 400).coerceIn(0, 1800)) / 1800f
    val animated by animateFloatAsState(progress, tween(700), label = "elo")
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
            drawArc(
                color = season.mist,
                startAngle = 140f,
                sweepAngle = 260f,
                useCenter = false,
                style = stroke,
            )
            drawArc(
                brush = Brush.sweepGradient(listOf(season.accent, season.glow, season.accent)),
                startAngle = 140f,
                sweepAngle = 260f * animated,
                useCenter = false,
                style = stroke,
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$elo", color = season.text, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Text("Elo", color = season.glow, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun ThinkingPulse(active: Boolean, color: Color, modifier: Modifier = Modifier) {
    val pulse = rememberInfiniteTransition(label = "think")
    val alpha by pulse.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "think-alpha",
    )
    Box(
        modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(color.copy(alpha = if (active) alpha else 0.25f)),
    )
}

@Composable
fun ResultMeter(season: SeasonLook, wins: Int, draws: Int, losses: Int) {
    val total = (wins + draws + losses).coerceAtLeast(1)
    Row(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(8.dp))) {
        if (wins > 0) Box(Modifier.weight(wins.toFloat()).fillMaxSize().background(season.accent))
        if (draws > 0) Box(Modifier.weight(draws.toFloat()).fillMaxSize().background(season.glow))
        if (losses > 0) Box(Modifier.weight(losses.toFloat()).fillMaxSize().background(Color(0xFFB85A4A)))
        if (wins + draws + losses == 0) Box(Modifier.weight(1f).fillMaxSize().background(season.mist))
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("W $wins", color = season.text, fontSize = 12.sp)
        Text("D $draws", color = season.text, fontSize = 12.sp)
        Text("L $losses", color = season.text, fontSize = 12.sp)
    }
}

@Composable
fun StatTile(season: SeasonLook, label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(SoftShape)
            .background(season.panel.copy(alpha = 0.9f))
            .border(1.dp, season.glow.copy(alpha = 0.22f), SoftShape)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(label, color = season.text.copy(alpha = 0.72f), fontSize = 12.sp)
        Text(value, color = season.text, fontWeight = FontWeight.Bold, fontSize = 18.sp)
    }
}

@Composable
fun HeroMark(season: SeasonLook) {
    val spin = rememberInfiniteTransition(label = "mark")
    val angle by spin.animateFloat(
        0f,
        360f,
        infiniteRepeatable(tween(18000, easing = LinearEasing)),
        label = "mark-angle",
    )
    Canvas(Modifier.size(54.dp)) {
        drawCircle(season.glow.copy(alpha = 0.18f))
        drawCircle(season.accent.copy(alpha = 0.35f), radius = size.minDimension * 0.38f, style = Stroke(3.dp.toPx()))
        val r = size.minDimension * 0.28f
        val rad = Math.toRadians(angle.toDouble())
        drawCircle(
            season.accent,
            radius = 5.dp.toPx(),
            center = Offset(
                center.x + (r * cos(rad)).toFloat(),
                center.y + (r * sin(rad)).toFloat(),
            ),
        )
        drawRect(
            season.text,
            topLeft = Offset(center.x - 6.dp.toPx(), center.y - 10.dp.toPx()),
            size = Size(12.dp.toPx(), 16.dp.toPx()),
        )
        drawRect(
            season.glow,
            topLeft = Offset(center.x - 10.dp.toPx(), center.y + 6.dp.toPx()),
            size = Size(20.dp.toPx(), 5.dp.toPx()),
        )
    }
}
