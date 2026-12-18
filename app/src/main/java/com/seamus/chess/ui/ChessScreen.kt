package com.seamus.chess.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.seamus.chess.engine.BISHOP
import com.seamus.chess.engine.Bots
import com.seamus.chess.engine.KNIGHT
import com.seamus.chess.engine.MoveGrade
import com.seamus.chess.engine.QUEEN
import com.seamus.chess.engine.ROOK
import com.seamus.chess.engine.ReviewEngine
import com.seamus.chess.engine.pieceGlyph
import com.seamus.chess.engine.pieceSide

@Composable
fun ChessApp(viewModel: ChessViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Box(
        Modifier
            .fillMaxSize()
            .background(Ink),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Chess", color = Cream, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Text(
                opponentLine(state),
                color = Cream.copy(alpha = 0.85f),
                fontSize = 14.sp,
            )
            CapturedRow(state.capturedByPlayer, label = "You took")
            ChessBoard(state, viewModel::onSquareTap)
            CapturedRow(state.capturedByBot, label = "Bot took")
            Text(state.status, color = Cream, fontWeight = FontWeight.SemiBold)
            Text(state.commentary, color = Cream.copy(alpha = 0.9f), fontSize = 14.sp)
            StrengthControls(state, viewModel)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = viewModel::newGame) { Text("New game") }
                OutlinedButton(onClick = viewModel::resign, enabled = state.result == com.seamus.chess.engine.GameResult.ONGOING) {
                    Text("Resign")
                }
                if (state.review != null || state.reviewProgress != null) {
                    TextButton(onClick = viewModel::openReview) { Text("Review") }
                }
            }
            MoveList(state.moves)
        }
        if (state.pendingPromotion != null) {
            PromotionDialog(viewModel::promote, viewModel::cancelPromotion)
        }
        if (state.showReview) {
            ReviewSheet(state, viewModel::closeReview, viewModel::newGame)
        }
    }
}

@Composable
private fun opponentLine(state: ChessUiState): String {
    val named = Bots.named.find { it.id == state.selectedBotId }
    val strength = Bots.strengthFor(state.difficulty)
    return if (named != null) {
        "${named.name} · ${named.blurb}"
    } else {
        "Custom strength · ${strength.label} · depth ${strength.depth} · ${strength.timeMs} ms"
    }
}

@Composable
private fun StrengthControls(state: ChessUiState, viewModel: ChessViewModel) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Panel)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Rookie", color = Cream, fontSize = 12.sp)
            Text(Bots.strengthFor(state.difficulty).label, color = Cream, fontWeight = FontWeight.SemiBold)
            Text("Grandmaster", color = Cream, fontSize = 12.sp)
        }
        Slider(
            value = state.difficulty.toFloat(),
            onValueChange = { viewModel.setDifficulty(it.toInt()) },
            valueRange = 0f..100f,
        )
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Bots.named.forEach { bot ->
                FilterChip(
                    selected = state.selectedBotId == bot.id,
                    onClick = { viewModel.selectBot(bot) },
                    label = { Text(bot.name) },
                )
            }
        }
    }
}

@Composable
private fun ChessBoard(state: ChessUiState, onTap: (Int) -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(8.dp))
            .border(2.dp, Cream.copy(alpha = 0.3f), RoundedCornerShape(8.dp)),
    ) {
        for (rank in 7 downTo 0) {
            Row(Modifier.weight(1f)) {
                for (file in 0..7) {
                    val square = rank * 8 + file
                    val light = (file + rank) % 2 == 1
                    val selected = state.selected == square
                    val last = state.lastFrom == square || state.lastTo == square
                    val check = state.checkSquare == square
                    val target = square in state.legalTargets
                    val bg = when {
                        check -> CheckSquare
                        selected -> SelectSquare
                        last -> LastMoveSquare
                        light -> LightSquare
                        else -> DarkSquare
                    }
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .background(bg)
                            .clickable { onTap(square) },
                        contentAlignment = Alignment.Center,
                    ) {
                        val piece = state.squares[square]
                        if (piece != 0) {
                            Text(
                                pieceGlyph(piece),
                                fontSize = 28.sp,
                                color = if (pieceSide(piece) == 1) Color(0xFFFFF8EA) else Color(0xFF1A120C),
                            )
                        }
                        if (target) {
                            Box(
                                Modifier
                                    .size(if (piece != 0) 28.dp else 12.dp)
                                    .border(2.dp, MoveDot, CircleShape)
                                    .align(Alignment.Center),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CapturedRow(pieces: List<Int>, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, color = Cream.copy(alpha = 0.7f), fontSize = 12.sp, modifier = Modifier.width(72.dp))
        Text(pieces.joinToString("") { pieceGlyph(it) }.ifBlank { "—" }, fontSize = 18.sp, color = Cream)
    }
}

@Composable
private fun MoveList(moves: List<String>) {
    if (moves.isEmpty()) return
    val text = buildString {
        moves.chunked(2).forEachIndexed { index, pair ->
            append("${index + 1}. ${pair[0]}")
            if (pair.size > 1) append(" ${pair[1]}")
            append("  ")
        }
    }
    Text(text, color = Cream.copy(alpha = 0.9f), fontSize = 13.sp)
}

@Composable
private fun PromotionDialog(onPick: (Int) -> Unit, onCancel: () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0x99000000))
            .clickable(onClick = onCancel),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(Panel)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Promote to", color = Cream, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(QUEEN, ROOK, BISHOP, KNIGHT).forEach { type ->
                    Text(
                        pieceGlyph(type),
                        fontSize = 32.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Felt)
                            .clickable { onPick(type) }
                            .padding(8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ReviewSheet(state: ChessUiState, onClose: () -> Unit, onNewGame: () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xCC000000)),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(12.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Panel)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Loss review", color = Cream, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            val review = state.review
            if (review == null) {
                Text(state.reviewProgress ?: "Analyzing…", color = Cream)
            } else {
                Text(review.headline, color = Cream)
                Section("How the game could have been won", review.howYouCouldHaveWon)
                if (review.betterLine.isNotEmpty()) {
                    Text("Better line: ${review.betterLine.joinToString(" ")}", color = Cream)
                }
                Section(
                    "What to do better",
                    if (review.doBetter.isEmpty()) {
                        "No move lost more than a small fraction of a pawn against the engine's choice."
                    } else {
                        review.doBetter.joinToString("\n") { move ->
                            "Move ${move.moveNumber}: ${move.san} (${ReviewEngine.pawns(move.evalBeforeCp)} → ${ReviewEngine.pawns(move.evalAfterCp)}). Better: ${move.bestSan}."
                        }
                    },
                )
                Section(
                    "What was played well",
                    if (review.playedWell.isEmpty()) "No near-best moves outside the perfect list."
                    else review.playedWell.joinToString(", ") { "${it.moveNumber}. ${it.san}" },
                )
                Section(
                    "What was played perfectly",
                    if (review.playedPerfectly.isEmpty()) "No move matched the engine's first choice."
                    else review.playedPerfectly.joinToString(", ") { "${it.moveNumber}. ${it.san}" },
                )
                Text("Move grades", color = Cream, fontWeight = FontWeight.SemiBold)
                review.moves.forEach { move ->
                    Text(
                        "${move.moveNumber}. ${move.san}  ${gradeLabel(move.grade)}  loss ${move.lossCp} cp",
                        color = gradeColor(move.grade),
                        fontSize = 13.sp,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onNewGame) { Text("New game") }
                OutlinedButton(onClick = onClose) { Text("Close") }
            }
        }
    }
}

@Composable
private fun Section(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, color = Cream, fontWeight = FontWeight.SemiBold)
        Text(body, color = Cream.copy(alpha = 0.92f), fontSize = 14.sp)
    }
}

private fun gradeLabel(grade: MoveGrade) = when (grade) {
    MoveGrade.PERFECT -> "perfect"
    MoveGrade.GOOD -> "well"
    MoveGrade.INACCURACY -> "inaccuracy"
    MoveGrade.MISTAKE -> "mistake"
    MoveGrade.BLUNDER -> "blunder"
}

private fun gradeColor(grade: MoveGrade) = when (grade) {
    MoveGrade.PERFECT -> Color(0xFF8FBF7A)
    MoveGrade.GOOD -> Color(0xFFD8C15A)
    MoveGrade.INACCURACY -> Color(0xFFE0B15A)
    MoveGrade.MISTAKE -> Color(0xFFE08A4A)
    MoveGrade.BLUNDER -> Color(0xFFE07060)
}
