package com.seamus.chess.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.seamus.chess.engine.BISHOP
import com.seamus.chess.engine.KING
import com.seamus.chess.engine.KNIGHT
import com.seamus.chess.engine.PAWN
import com.seamus.chess.engine.QUEEN
import com.seamus.chess.engine.ROOK
import com.seamus.chess.engine.pieceGlyph
import com.seamus.chess.engine.pieceSide
import com.seamus.chess.engine.pieceType

@Composable
fun PieceArt(piece: Int, styleId: String, modifier: Modifier = Modifier) {
    if (piece == 0 || styleId == "invisible") return
    val white = pieceSide(piece) == 1
    when (styleId) {
        "letters" -> Text(
            letter(piece),
            color = if (white) Color(0xFFFFF8EA) else Color(0xFF1A120C),
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            modifier = modifier,
        )
        "classic" -> Text(
            pieceGlyph(piece),
            color = if (white) Color(0xFFFFF8EA) else Color(0xFF1A120C),
            fontSize = 28.sp,
            modifier = modifier,
        )
        "neon" -> Text(
            pieceGlyph(piece),
            color = if (white) Color(0xFF7CFFF0) else Color(0xFFFF6AD5),
            fontSize = 28.sp,
            modifier = modifier,
        )
        "night-seals" -> NightSeal(piece, modifier)
        else -> SculptedPiece(piece, modifier)
    }
}

@Composable
private fun SculptedPiece(piece: Int, modifier: Modifier) {
    val white = pieceSide(piece) == 1
    val fill = if (white) Color(0xFFF4E7C8) else Color(0xFF2A2118)
    val shade = if (white) Color(0xFFC2A36A) else Color(0xFF120E0A)
    val line = if (white) Color(0xFF6A5430) else Color(0xFFE8D7B0)
    Canvas(modifier.fillMaxSize()) {
        val w = size.minDimension
        val cx = size.width / 2f
        val baseY = size.height * 0.78f
        drawOval(shade.copy(alpha = 0.45f), Offset(cx - w * 0.28f, baseY), Size(w * 0.56f, w * 0.14f))
        drawOval(fill, Offset(cx - w * 0.26f, baseY - w * 0.08f), Size(w * 0.52f, w * 0.16f))
        when (pieceType(piece)) {
            PAWN -> {
                drawCircle(fill, w * 0.13f, Offset(cx, size.height * 0.38f))
                drawRect(fill, Offset(cx - w * 0.08f, size.height * 0.46f), Size(w * 0.16f, w * 0.22f))
            }
            ROOK -> {
                drawRect(fill, Offset(cx - w * 0.16f, size.height * 0.34f), Size(w * 0.32f, w * 0.34f))
                drawRect(fill, Offset(cx - w * 0.20f, size.height * 0.26f), Size(w * 0.10f, w * 0.12f))
                drawRect(fill, Offset(cx - w * 0.05f, size.height * 0.26f), Size(w * 0.10f, w * 0.12f))
                drawRect(fill, Offset(cx + w * 0.10f, size.height * 0.26f), Size(w * 0.10f, w * 0.12f))
            }
            KNIGHT -> {
                val path = Path().apply {
                    moveTo(cx - w * 0.16f, baseY - w * 0.08f)
                    lineTo(cx - w * 0.10f, size.height * 0.42f)
                    lineTo(cx + w * 0.02f, size.height * 0.28f)
                    lineTo(cx + w * 0.18f, size.height * 0.40f)
                    lineTo(cx + w * 0.08f, size.height * 0.50f)
                    lineTo(cx + w * 0.14f, baseY - w * 0.08f)
                    close()
                }
                drawPath(path, fill)
            }
            BISHOP -> {
                drawCircle(fill, w * 0.08f, Offset(cx, size.height * 0.28f))
                val path = Path().apply {
                    moveTo(cx, size.height * 0.34f)
                    lineTo(cx + w * 0.16f, baseY - w * 0.08f)
                    lineTo(cx - w * 0.16f, baseY - w * 0.08f)
                    close()
                }
                drawPath(path, fill)
            }
            QUEEN -> {
                drawCircle(fill, w * 0.07f, Offset(cx - w * 0.12f, size.height * 0.30f))
                drawCircle(fill, w * 0.07f, Offset(cx, size.height * 0.24f))
                drawCircle(fill, w * 0.07f, Offset(cx + w * 0.12f, size.height * 0.30f))
                drawRect(fill, Offset(cx - w * 0.14f, size.height * 0.36f), Size(w * 0.28f, w * 0.30f))
            }
            KING -> {
                drawRect(fill, Offset(cx - w * 0.03f, size.height * 0.20f), Size(w * 0.06f, w * 0.16f))
                drawRect(fill, Offset(cx - w * 0.10f, size.height * 0.26f), Size(w * 0.20f, w * 0.06f))
                drawRect(fill, Offset(cx - w * 0.14f, size.height * 0.38f), Size(w * 0.28f, w * 0.28f))
            }
        }
        drawOval(Color.Transparent, Offset(cx - w * 0.26f, baseY - w * 0.08f), Size(w * 0.52f, w * 0.16f), style = Stroke(2f))
        drawLine(line, Offset(cx - w * 0.18f, baseY), Offset(cx + w * 0.18f, baseY), 2f)
    }
}

@Composable
private fun NightSeal(piece: Int, modifier: Modifier) {
    val white = pieceSide(piece) == 1
    val ink = if (white) Color(0xFFE8F7FF) else Color(0xFF1A0824)
    val glow = if (white) Color(0xFF3DDCFF) else Color(0xFFB06CFF)
    val mark = when (pieceType(piece)) {
        PAWN -> "呪"
        KNIGHT -> "影"
        BISHOP -> "封"
        ROOK -> "門"
        QUEEN -> "域"
        else -> "核"
    }
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension * 0.34f
            val c = Offset(size.width / 2f, size.height / 2f)
            drawCircle(glow.copy(alpha = 0.28f), r * 1.15f, c)
            drawCircle(ink, r, c)
            drawCircle(glow, r, c, style = Stroke(3f))
            drawCircle(glow.copy(alpha = 0.7f), r * 0.62f, c, style = Stroke(2f))
        }
        Text(mark, color = glow, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

private fun letter(piece: Int): String {
    val body = when (pieceType(piece)) {
        PAWN -> "P"
        KNIGHT -> "N"
        BISHOP -> "B"
        ROOK -> "R"
        QUEEN -> "Q"
        else -> "K"
    }
    return if (pieceSide(piece) == 1) body else body.lowercase()
}
