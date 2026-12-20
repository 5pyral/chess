package com.seamus.chess.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seamus.chess.engine.DuelSim
import com.seamus.chess.engine.pieceGlyph
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

data class CaptureDuel(
    val from: Int,
    val to: Int,
    val promotion: Int,
    val byPlayer: Boolean,
    val playerPiece: Int,
    val enemyPiece: Int,
    val playerAttacks: Boolean,
)

@Composable
fun DuelScreen(duel: CaptureDuel, season: SeasonLook, onFinished: (Boolean) -> Unit) {
    val sim = remember(duel) { DuelSim(duel.playerPiece, duel.enemyPiece) }
    var strafe by remember { mutableFloatStateOf(0f) }
    var advance by remember { mutableFloatStateOf(0f) }
    var look by remember { mutableFloatStateOf(0f) }
    var fire by remember { mutableStateOf(false) }
    var stick by remember { mutableStateOf(Offset.Zero) }
    var finished by remember { mutableStateOf(false) }
    var hud by remember { mutableStateOf(Triple(sim.player.hp, sim.enemy.hp, sim.timeLeft)) }

    LaunchedEffect(duel) {
        var last = 0L
        while (!sim.over) {
            withFrameNanos { now ->
                val dt = if (last == 0L) 0.016f else ((now - last) / 1_000_000_000f)
                last = now
                sim.tick(dt, strafe, advance, look, fire)
                look = 0f
                hud = Triple(sim.player.hp, sim.enemy.hp, sim.timeLeft)
            }
        }
        finished = true
    }

    Box(Modifier.fillMaxSize().background(Color(0xFF101820))) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRect(Color(0xFF1B3A4A), size = Size(w, h * 0.46f))
            drawRect(Color(0xFF3E5A32), topLeft = Offset(0f, h * 0.46f), size = Size(w, h * 0.54f))
            for (i in 0..8) {
                val z = 1.2f + i * 1.1f
                val y = h * 0.46f + (h * 0.5f) / z
                drawLine(Color(0x553E2A18), Offset(0f, y), Offset(w, y), strokeWidth = 2f)
            }
            val dx = sim.enemy.x - sim.player.x
            val dz = sim.enemy.z - sim.player.z
            val dist = hypot(dx, dz).coerceAtLeast(0.4f)
            var rel = atan2(dx, dz) - sim.player.yaw
            while (rel > Math.PI) rel -= (Math.PI * 2).toFloat()
            while (rel < -Math.PI) rel += (Math.PI * 2).toFloat()
            if (kotlin.math.abs(rel) < 1.2f) {
                val scale = (220f / dist).coerceIn(28f, 220f)
                val cx = w / 2f + rel * w * 0.42f
                val cy = h * 0.52f
                val body = if (sim.enemy.type > 0) Color(0xFFF3E6C4) else Color(0xFF2A2118)
                drawCircle(body, radius = scale * 0.42f, center = Offset(cx, cy))
                val crown = Path().apply {
                    moveTo(cx - scale * 0.28f, cy - scale * 0.2f)
                    lineTo(cx, cy - scale * 0.7f)
                    lineTo(cx + scale * 0.28f, cy - scale * 0.2f)
                    close()
                }
                drawPath(crown, body)
                drawCircle(Color(0xFFC4503A), radius = scale * 0.08f, center = Offset(cx - scale * 0.12f, cy - scale * 0.05f))
                drawCircle(Color(0xFFC4503A), radius = scale * 0.08f, center = Offset(cx + scale * 0.12f, cy - scale * 0.05f))
            }
            if (sim.playerShotFlash > 0f) {
                drawLine(Color(0xFFFFE08A), Offset(w / 2f, h), Offset(w / 2f, h * 0.5f), strokeWidth = 6f)
            }
            if (sim.enemyShotFlash > 0f) {
                drawRect(Color(0x55C4503A))
            }
            drawCircle(Color.White, radius = 10f, center = Offset(w / 2f, h / 2f), style = Stroke(3f))
        }

        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text(
                if (duel.playerAttacks) "Capture duel · win to take the piece" else "Defend · win to keep your piece",
                color = season.text,
                fontWeight = FontWeight.Bold,
            )
            Text(
                "You ${pieceGlyph(duel.playerPiece)} ${hud.first}  vs  ${pieceGlyph(duel.enemyPiece)} ${hud.second}   ${hud.third.toInt()}s",
                color = season.text,
            )
            Text("Left stick moves. Drag the right side to aim. Fire when the foe is in the sight.", color = season.text.copy(alpha = 0.85f), fontSize = 13.sp)
        }

        Box(
            Modifier
                .align(Alignment.BottomStart)
                .padding(20.dp)
                .size(140.dp)
                .background(Color(0x66221C16), CircleShape)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragEnd = {
                            stick = Offset.Zero
                            strafe = 0f
                            advance = 0f
                        },
                        onDragCancel = {
                            stick = Offset.Zero
                            strafe = 0f
                            advance = 0f
                        },
                    ) { change, drag ->
                        change.consume()
                        stick = Offset(
                            (stick.x + drag.x).coerceIn(-48f, 48f),
                            (stick.y + drag.y).coerceIn(-48f, 48f),
                        )
                        strafe = stick.x / 48f
                        advance = -stick.y / 48f
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .offset { IntOffset(stick.x.roundToInt(), stick.y.roundToInt()) }
                    .size(42.dp)
                    .background(season.accent, CircleShape),
            )
        }

        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .fillMaxWidth(0.55f)
                .height(280.dp)
                .pointerInput(Unit) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        look += drag.x * 0.008f
                    }
                },
        )

        Button(
            onClick = { fire = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp).size(92.dp),
            shape = CircleShape,
        ) { Text("Fire") }

        LaunchedEffect(fire) {
            if (fire) {
                kotlinx.coroutines.delay(80)
                fire = false
            }
        }

        if (finished) {
            Column(
                Modifier.align(Alignment.Center).background(season.panel, RoundedCornerShape(16.dp)).padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val attackerWon = if (duel.playerAttacks) sim.playerWon else !sim.playerWon
                Text(if (sim.playerWon) "You won the duel" else "You lost the duel", color = season.text, fontWeight = FontWeight.Bold)
                Text(
                    if (attackerWon) "The capture succeeds." else "The capture fails. Pieces stay put and the turn passes.",
                    color = season.text,
                )
                Button(onClick = { onFinished(attackerWon) }) { Text("Back to the board") }
            }
        }
    }
}
