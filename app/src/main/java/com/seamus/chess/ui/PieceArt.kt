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
        in Appearance.coachPieceIds -> CoachPiece(piece, styleId, modifier)
        else -> SculptedPiece(piece, modifier)
    }
}

@Composable
fun BoardWash(theme: BoardTheme, light: Boolean, modifier: Modifier = Modifier) {
    if (theme.pattern == "plain") return
    Canvas(modifier) {
        val ink = if (light) theme.dark.copy(alpha = 0.16f) else theme.light.copy(alpha = 0.18f)
        val accent = theme.selected.copy(alpha = if (light) 0.22f else 0.28f)
        when (theme.pattern) {
            "sunrise" -> {
                drawArc(accent, 200f, 140f, false, Offset(size.width * 0.1f, size.height * 0.45f), Size(size.width * 0.8f, size.height * 0.7f), style = Stroke(2.2f))
                drawLine(ink, Offset(0f, size.height * 0.72f), Offset(size.width, size.height * 0.72f), 1.4f)
            }
            "slash" -> {
                drawLine(accent, Offset(0f, size.height), Offset(size.width, 0f), 1.8f)
                drawLine(ink, Offset(size.width * 0.2f, size.height), Offset(size.width, size.height * 0.2f), 1.2f)
            }
            "rings" -> {
                drawCircle(ink, size.minDimension * 0.28f, Offset(size.width / 2f, size.height / 2f), style = Stroke(1.4f))
                drawCircle(accent, size.minDimension * 0.14f, Offset(size.width / 2f, size.height / 2f), style = Stroke(1.2f))
            }
            "current" -> {
                val path = Path().apply {
                    moveTo(0f, size.height * 0.7f)
                    quadraticTo(size.width * 0.35f, size.height * 0.35f, size.width, size.height * 0.62f)
                }
                drawPath(path, accent, style = Stroke(2f))
            }
            "stone" -> {
                drawLine(ink, Offset(0f, size.height * 0.5f), Offset(size.width, size.height * 0.5f), 1.3f)
                drawLine(ink, Offset(size.width * 0.5f, 0f), Offset(size.width * 0.5f, size.height), 1.3f)
            }
            "facet" -> {
                val path = Path().apply {
                    moveTo(size.width / 2f, size.height * 0.12f)
                    lineTo(size.width * 0.86f, size.height / 2f)
                    lineTo(size.width / 2f, size.height * 0.88f)
                    lineTo(size.width * 0.14f, size.height / 2f)
                    close()
                }
                drawPath(path, accent, style = Stroke(1.5f))
            }
            "ink" -> {
                drawLine(accent, Offset(size.width * 0.18f, size.height * 0.18f), Offset(size.width * 0.82f, size.height * 0.18f), 1.4f)
                drawLine(ink, Offset(size.width * 0.18f, size.height * 0.82f), Offset(size.width * 0.82f, size.height * 0.82f), 1.4f)
            }
            "lantern" -> {
                drawRoundRect(accent, Offset(size.width * 0.32f, size.height * 0.22f), Size(size.width * 0.36f, size.height * 0.5f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f), style = Stroke(1.5f))
                drawLine(ink, Offset(size.width * 0.5f, size.height * 0.18f), Offset(size.width * 0.5f, size.height * 0.78f), 1.2f)
            }
        }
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

@Composable
private fun CoachPiece(piece: Int, styleId: String, modifier: Modifier) {
    val white = pieceSide(piece) == 1
    val palette = coachPalette(styleId)
    val fill = if (white) palette.lightFill else palette.darkFill
    val shade = if (white) palette.lightShade else palette.darkShade
    val line = if (white) palette.lightLine else palette.darkLine
    Canvas(modifier.fillMaxSize()) {
        val w = size.minDimension
        val cx = size.width / 2f
        val baseY = size.height * 0.80f
        drawOval(shade.copy(alpha = 0.4f), Offset(cx - w * 0.28f, baseY), Size(w * 0.56f, w * 0.12f))
        drawOval(fill, Offset(cx - w * 0.24f, baseY - w * 0.07f), Size(w * 0.48f, w * 0.14f))
        drawOval(line, Offset(cx - w * 0.24f, baseY - w * 0.07f), Size(w * 0.48f, w * 0.14f), style = Stroke(2.4f))
        when (pieceType(piece)) {
            PAWN -> {
                drawCircle(fill, w * 0.13f, Offset(cx, size.height * 0.36f))
                drawCircle(line, w * 0.13f, Offset(cx, size.height * 0.36f), style = Stroke(2.2f))
                drawRoundRect(fill, Offset(cx - w * 0.08f, size.height * 0.46f), Size(w * 0.16f, w * 0.24f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f, 8f))
                drawRoundRect(line, Offset(cx - w * 0.08f, size.height * 0.46f), Size(w * 0.16f, w * 0.24f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f, 8f), style = Stroke(2.2f))
            }
            ROOK -> {
                drawRoundRect(fill, Offset(cx - w * 0.16f, size.height * 0.36f), Size(w * 0.32f, w * 0.32f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f, 4f))
                drawRect(fill, Offset(cx - w * 0.20f, size.height * 0.26f), Size(w * 0.10f, w * 0.12f))
                drawRect(fill, Offset(cx - w * 0.05f, size.height * 0.26f), Size(w * 0.10f, w * 0.12f))
                drawRect(fill, Offset(cx + w * 0.10f, size.height * 0.26f), Size(w * 0.10f, w * 0.12f))
                drawRoundRect(line, Offset(cx - w * 0.16f, size.height * 0.36f), Size(w * 0.32f, w * 0.32f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f, 4f), style = Stroke(2.2f))
            }
            KNIGHT -> {
                val path = Path().apply {
                    moveTo(cx - w * 0.16f, baseY - w * 0.08f)
                    lineTo(cx - w * 0.12f, size.height * 0.44f)
                    lineTo(cx + w * 0.02f, size.height * 0.26f)
                    lineTo(cx + w * 0.18f, size.height * 0.40f)
                    lineTo(cx + w * 0.06f, size.height * 0.50f)
                    lineTo(cx + w * 0.14f, baseY - w * 0.08f)
                    close()
                }
                drawPath(path, fill)
                drawPath(path, line, style = Stroke(2.2f))
                drawCircle(line, w * 0.025f, Offset(cx + w * 0.04f, size.height * 0.40f))
            }
            BISHOP -> {
                drawCircle(fill, w * 0.07f, Offset(cx, size.height * 0.26f))
                drawCircle(line, w * 0.07f, Offset(cx, size.height * 0.26f), style = Stroke(2f))
                val path = Path().apply {
                    moveTo(cx, size.height * 0.34f)
                    lineTo(cx + w * 0.16f, baseY - w * 0.08f)
                    lineTo(cx - w * 0.16f, baseY - w * 0.08f)
                    close()
                }
                drawPath(path, fill)
                drawPath(path, line, style = Stroke(2.2f))
            }
            QUEEN -> {
                drawCircle(fill, w * 0.055f, Offset(cx - w * 0.12f, size.height * 0.30f))
                drawCircle(fill, w * 0.06f, Offset(cx, size.height * 0.22f))
                drawCircle(fill, w * 0.055f, Offset(cx + w * 0.12f, size.height * 0.30f))
                drawRoundRect(fill, Offset(cx - w * 0.14f, size.height * 0.36f), Size(w * 0.28f, w * 0.30f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f))
                drawRoundRect(line, Offset(cx - w * 0.14f, size.height * 0.36f), Size(w * 0.28f, w * 0.30f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f), style = Stroke(2.2f))
            }
            else -> {
                drawRect(fill, Offset(cx - w * 0.03f, size.height * 0.18f), Size(w * 0.06f, w * 0.14f))
                drawRect(fill, Offset(cx - w * 0.10f, size.height * 0.24f), Size(w * 0.20f, w * 0.055f))
                drawRoundRect(fill, Offset(cx - w * 0.14f, size.height * 0.36f), Size(w * 0.28f, w * 0.28f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(5f, 5f))
                drawRoundRect(line, Offset(cx - w * 0.14f, size.height * 0.36f), Size(w * 0.28f, w * 0.28f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(5f, 5f), style = Stroke(2.2f))
            }
        }
        drawCoachMark(styleId, palette.accent, cx, size.height * 0.58f, w)
        drawCircle(Color.White.copy(alpha = if (white) 0.45f else 0.18f), w * 0.035f, Offset(cx - w * 0.05f, size.height * 0.32f))
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCoachMark(
    styleId: String,
    accent: Color,
    cx: Float,
    cy: Float,
    w: Float,
) {
    when (styleId) {
        "mira-dawn" -> drawArc(accent, 200f, 140f, false, Offset(cx - w * 0.10f, cy - w * 0.06f), Size(w * 0.20f, w * 0.14f), style = Stroke(2f))
        "otto-spark" -> {
            drawLine(accent, Offset(cx, cy - w * 0.08f), Offset(cx, cy + w * 0.08f), 2f)
            drawLine(accent, Offset(cx - w * 0.08f, cy), Offset(cx + w * 0.08f, cy), 2f)
        }
        "sable-crescent" -> drawArc(accent, 40f, 250f, false, Offset(cx - w * 0.08f, cy - w * 0.08f), Size(w * 0.16f, w * 0.16f), style = Stroke(2f))
        "nia-rush" -> {
            val path = Path().apply {
                moveTo(cx - w * 0.07f, cy + w * 0.05f)
                lineTo(cx, cy - w * 0.07f)
                lineTo(cx + w * 0.07f, cy + w * 0.05f)
            }
            drawPath(path, accent, style = Stroke(2f))
        }
        "bram-shield" -> {
            val path = Path().apply {
                moveTo(cx, cy - w * 0.08f)
                lineTo(cx + w * 0.08f, cy - w * 0.03f)
                lineTo(cx + w * 0.05f, cy + w * 0.07f)
                lineTo(cx, cy + w * 0.10f)
                lineTo(cx - w * 0.05f, cy + w * 0.07f)
                lineTo(cx - w * 0.08f, cy - w * 0.03f)
                close()
            }
            drawPath(path, accent, style = Stroke(2f))
        }
        "lumen-facet" -> {
            val path = Path().apply {
                moveTo(cx, cy - w * 0.08f)
                lineTo(cx + w * 0.07f, cy)
                lineTo(cx, cy + w * 0.08f)
                lineTo(cx - w * 0.07f, cy)
                close()
            }
            drawPath(path, accent, style = Stroke(2f))
        }
        "james-crown" -> {
            drawLine(accent, Offset(cx - w * 0.08f, cy + w * 0.04f), Offset(cx - w * 0.08f, cy - w * 0.02f), 2f)
            drawLine(accent, Offset(cx, cy + w * 0.04f), Offset(cx, cy - w * 0.07f), 2f)
            drawLine(accent, Offset(cx + w * 0.08f, cy + w * 0.04f), Offset(cx + w * 0.08f, cy - w * 0.02f), 2f)
            drawLine(accent, Offset(cx - w * 0.09f, cy + w * 0.04f), Offset(cx + w * 0.09f, cy + w * 0.04f), 2f)
        }
        else -> {
            drawRoundRect(accent, Offset(cx - w * 0.06f, cy - w * 0.07f), Size(w * 0.12f, w * 0.14f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f, 3f), style = Stroke(2f))
            drawLine(accent, Offset(cx, cy - w * 0.07f), Offset(cx, cy + w * 0.07f), 1.6f)
        }
    }
}

private data class CoachPalette(
    val lightFill: Color,
    val darkFill: Color,
    val lightShade: Color,
    val darkShade: Color,
    val lightLine: Color,
    val darkLine: Color,
    val accent: Color,
)

private fun coachPalette(styleId: String): CoachPalette = when (styleId) {
    "mira-dawn" -> CoachPalette(Color(0xFFFFF6DE), Color(0xFF2F4A34), Color(0xFFE2C27A), Color(0xFF1C2E20), Color(0xFF6A5430), Color(0xFFF4E2B0), Color(0xFFE0A020))
    "otto-spark" -> CoachPalette(Color(0xFFFFF1DC), Color(0xFF2A2118), Color(0xFFE0A070), Color(0xFF140E0A), Color(0xFF6A3A20), Color(0xFFFFD2A8), Color(0xFFFF7A3D))
    "sable-crescent" -> CoachPalette(Color(0xFFF4F7FD), Color(0xFF1C2438), Color(0xFFB7C4DC), Color(0xFF101624), Color(0xFF4A5878), Color(0xFFD5DDF0), Color(0xFF9BB7E8))
    "nia-rush" -> CoachPalette(Color(0xFFFFF0EC), Color(0xFF4A1820), Color(0xFFE0A098), Color(0xFF2A0C12), Color(0xFF8A3038), Color(0xFFFFD0C8), Color(0xFFFF5A68))
    "bram-shield" -> CoachPalette(Color(0xFFF7F4EA), Color(0xFF2C3830), Color(0xFFC8C2AE), Color(0xFF182018), Color(0xFF4E5C4A), Color(0xFFE4E0D2), Color(0xFF7D9A78))
    "lumen-facet" -> CoachPalette(Color(0xFFF2FFFD), Color(0xFF24304A), Color(0xFFA8D8D4), Color(0xFF141C2C), Color(0xFF2E6A68), Color(0xFFC8F4EE), Color(0xFF3ED0C4))
    "james-crown" -> CoachPalette(Color(0xFFFFF6D8), Color(0xFF1A140C), Color(0xFFE2C070), Color(0xFF0C0A06), Color(0xFF6A5420), Color(0xFFF0D48A), Color(0xFFE2B84A))
    else -> CoachPalette(Color(0xFFFFF4E6), Color(0xFF1C1410), Color(0xFFD2A878), Color(0xFF100C08), Color(0xFF6A4030), Color(0xFFF0D2B0), Color(0xFFE08A48))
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
