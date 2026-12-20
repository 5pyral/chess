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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.seamus.chess.data.SavedGame
import com.seamus.chess.engine.BISHOP
import com.seamus.chess.engine.Bots
import com.seamus.chess.engine.GameResult
import com.seamus.chess.engine.KNIGHT
import com.seamus.chess.engine.MoveGrade
import com.seamus.chess.engine.QUEEN
import com.seamus.chess.engine.ROOK
import com.seamus.chess.engine.ReviewEngine
import com.seamus.chess.engine.pieceGlyph
import com.seamus.chess.online.OnlineProtocol

@Composable
fun ChessApp(viewModel: ChessViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Box(Modifier.fillMaxSize().background(Ink)) {
        when (state.screen) {
            Screen.HOME -> HomeScreen(state, viewModel)
            Screen.PLAY -> PlayScreen(state, viewModel)
            Screen.CUSTOMIZE -> CustomizeScreen(state, viewModel)
            Screen.LOGIN -> LoginScreen(state, viewModel)
            Screen.STATS -> StatsScreen(state, viewModel)
            Screen.SAVED -> SavedScreen(state, viewModel)
            Screen.ONLINE -> OnlineScreen(state, viewModel)
        }
        if (state.pendingPromotion != null) PromotionDialog(viewModel::promote, viewModel::cancelPromotion)
        if (state.showReview) ReviewSheet(state, viewModel::closeReview, viewModel::newGame)
    }
}

@Composable
private fun HomeScreen(state: ChessUiState, viewModel: ChessViewModel) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Chess", color = Cream, fontSize = 32.sp, fontWeight = FontWeight.Bold)
        Text(
            if (state.username != null) "Signed in as ${state.username}" else "Playing as guest. Log in to keep personal stats.",
            color = Cream.copy(alpha = 0.85f),
        )
        Button(onClick = viewModel::startBotGame, modifier = Modifier.fillMaxWidth()) { Text("Play the computer") }
        OutlinedButton(onClick = viewModel::startLocalGame, modifier = Modifier.fillMaxWidth()) { Text("Pass and play") }
        OutlinedButton(onClick = { viewModel.go(Screen.ONLINE) }, modifier = Modifier.fillMaxWidth()) { Text("Online play") }
        OutlinedButton(onClick = { viewModel.go(Screen.SAVED) }, modifier = Modifier.fillMaxWidth()) { Text("Saved games") }
        OutlinedButton(onClick = { viewModel.go(Screen.CUSTOMIZE) }, modifier = Modifier.fillMaxWidth()) { Text("Board and pieces") }
        OutlinedButton(
            onClick = { viewModel.go(if (state.username == null) Screen.LOGIN else Screen.STATS) },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(if (state.username == null) "Log in" else "Stats") }
        StrengthControls(state, viewModel)
    }
}

@Composable
private fun PlayScreen(state: ChessUiState, viewModel: ChessViewModel) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = { viewModel.go(Screen.HOME) }) { Text("Home") }
            Text(state.username ?: "Guest", color = Cream)
        }
        Text(opponentLine(state), color = Cream.copy(alpha = 0.85f), fontSize = 14.sp)
        if (state.mode == PlayMode.ONLINE) Text(state.onlineStatus, color = Cream, fontSize = 13.sp)
        CapturedRow(state.capturedByPlayer, "Taken")
        ChessBoard(state, viewModel::onSquareTap)
        Text(state.status, color = Cream, fontWeight = FontWeight.SemiBold)
        Text(state.commentary, color = Cream.copy(alpha = 0.9f), fontSize = 14.sp)
        if (state.mode == PlayMode.BOT) StrengthControls(state, viewModel)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = viewModel::newGame) { Text("New game") }
            OutlinedButton(onClick = viewModel::resign, enabled = state.result == GameResult.ONGOING) { Text("Resign") }
            if (state.review != null || state.reviewProgress != null) {
                TextButton(onClick = viewModel::openReview) { Text("Review") }
            }
        }
        MoveList(state.moves)
    }
}

@Composable
private fun CustomizeScreen(state: ChessUiState, viewModel: ChessViewModel) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        TextButton(onClick = { viewModel.go(Screen.HOME) }) { Text("Home") }
        Text("Board and pieces", color = Cream, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text("Boards", color = Cream, fontWeight = FontWeight.SemiBold)
        ChipRow(Appearance.boards.map { it.id to it.name }, state.boardTheme, viewModel::setBoard)
        Text("Pieces", color = Cream, fontWeight = FontWeight.SemiBold)
        Appearance.pieces.forEach { style ->
            FilterChip(
                selected = state.pieceStyle == style.id,
                onClick = { viewModel.setPieces(style.id) },
                label = { Text("${style.name} · ${style.blurb}") },
            )
        }
        Button(onClick = viewModel::applyNightTechnique) { Text("Use Night Technique theme") }
        Text(
            "Night Technique is original art inspired by a dark sorcery mood. It does not use Jujutsu Kaisen characters, logos, or artwork.",
            color = Cream.copy(alpha = 0.8f),
            fontSize = 13.sp,
        )
        ChessBoard(state.copy(squares = previewSquares(), playerTurn = false), onTap = {})
    }
}

@Composable
private fun LoginScreen(state: ChessUiState, viewModel: ChessViewModel) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        TextButton(onClick = { viewModel.go(Screen.HOME) }) { Text("Home") }
        Text("Log in", color = Cream, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text(
            "Accounts stay on this device. There is no remote login server. After you log in, stats and saved games are stored for that username.",
            color = Cream.copy(alpha = 0.85f),
            fontSize = 13.sp,
        )
        OutlinedTextField(username, { username = it }, label = { Text("Username") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(
            password,
            { password = it },
            label = { Text("Password") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
        )
        state.loginError?.let { Text(it, color = Color(0xFFE07060)) }
        Button(onClick = { viewModel.login(username, password) }) { Text("Log in") }
        OutlinedButton(onClick = { viewModel.register(username, password) }) { Text("Create account") }
    }
}

@Composable
private fun StatsScreen(state: ChessUiState, viewModel: ChessViewModel) {
    val stats = state.stats
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = { viewModel.go(Screen.HOME) }) { Text("Home") }
        Text("Stats", color = Cream, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        if (state.username == null) {
            Text("Log in to view saved stats.", color = Cream)
            Button(onClick = { viewModel.go(Screen.LOGIN) }) { Text("Log in") }
        } else {
            Text(state.username ?: "", color = Cream, fontWeight = FontWeight.SemiBold)
            Text("Games ${stats.games}", color = Cream)
            Text("Wins ${stats.wins} · Losses ${stats.losses} · Draws ${stats.draws}", color = Cream)
            Text("Bot wins ${stats.botWins}", color = Cream)
            Text("Online wins ${stats.onlineWins} · Online losses ${stats.onlineLosses}", color = Cream)
            Text("Strongest bot beaten ${stats.bestBotBeaten}", color = Cream)
            OutlinedButton(onClick = viewModel::logout) { Text("Log out") }
        }
    }
}

@Composable
private fun SavedScreen(state: ChessUiState, viewModel: ChessViewModel) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TextButton(onClick = { viewModel.go(Screen.HOME) }) { Text("Home") }
        Text("Saved games", color = Cream, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text("Games save after every move and stay after the app closes.", color = Cream.copy(alpha = 0.85f), fontSize = 13.sp)
        if (state.savedGames.isEmpty()) Text("No saved games yet.", color = Cream)
        state.savedGames.forEach { saved -> SavedRow(saved, viewModel::resume) }
    }
}

@Composable
private fun SavedRow(saved: SavedGame, onResume: (SavedGame) -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Panel).clickable { onResume(saved) }.padding(12.dp),
    ) {
        Text("${saved.mode} · ${saved.moves.size} moves", color = Cream, fontWeight = FontWeight.SemiBold)
        Text(if (saved.finished) saved.resultLabel else "Unfinished · tap to resume", color = Cream.copy(alpha = 0.8f), fontSize = 13.sp)
    }
}

@Composable
private fun OnlineScreen(state: ChessUiState, viewModel: ChessViewModel) {
    var host by remember { mutableStateOf("") }
    var relay by remember { mutableStateOf("") }
    var room by remember { mutableStateOf("") }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        TextButton(onClick = { viewModel.go(Screen.HOME) }) { Text("Home") }
        Text("Online play", color = Cream, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text(
            "LAN play works on the same Wi-Fi with no extra server. One player hosts, the other joins with the host IP on port ${OnlineProtocol.LAN_PORT}.",
            color = Cream.copy(alpha = 0.85f),
            fontSize = 13.sp,
        )
        Button(onClick = viewModel::hostLan, modifier = Modifier.fillMaxWidth()) { Text("Host LAN game") }
        OutlinedTextField(host, { host = it }, label = { Text("Host IP") }, modifier = Modifier.fillMaxWidth())
        OutlinedButton(onClick = { viewModel.joinLan(host) }, modifier = Modifier.fillMaxWidth()) { Text("Join LAN game") }
        Text("Internet rooms", color = Cream, fontWeight = FontWeight.SemiBold)
        Text(
            "Internet rooms need the relay in server/relay.py to be hosted. This build includes the client only. No relay is running for this release.",
            color = Cream.copy(alpha = 0.85f),
            fontSize = 13.sp,
        )
        OutlinedTextField(relay, { relay = it }, label = { Text("Relay host") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(room, { room = it }, label = { Text("Room code") }, modifier = Modifier.fillMaxWidth())
        OutlinedButton(onClick = { viewModel.joinRelay(relay, 47474, room) }, modifier = Modifier.fillMaxWidth()) {
            Text("Join internet room")
        }
    }
}

@Composable
private fun opponentLine(state: ChessUiState): String = when (state.mode) {
    PlayMode.LOCAL -> "Pass and play"
    PlayMode.ONLINE -> "Online opponent"
    PlayMode.BOT -> {
        val named = Bots.named.find { it.id == state.selectedBotId }
        val strength = Bots.strengthFor(state.difficulty)
        if (named != null) "${named.name} · ${named.blurb}"
        else "Custom strength · ${strength.label} · depth ${strength.depth} · ${strength.timeMs} ms"
    }
}

@Composable
private fun StrengthControls(state: ChessUiState, viewModel: ChessViewModel) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Panel).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Rookie", color = Cream, fontSize = 12.sp)
            Text(Bots.strengthFor(state.difficulty).label, color = Cream, fontWeight = FontWeight.SemiBold)
            Text("Grandmaster", color = Cream, fontSize = 12.sp)
        }
        Slider(value = state.difficulty.toFloat(), onValueChange = { viewModel.setDifficulty(it.toInt()) }, valueRange = 0f..100f)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Bots.named.forEach { bot ->
                FilterChip(selected = state.selectedBotId == bot.id, onClick = { viewModel.selectBot(bot) }, label = { Text(bot.name) })
            }
        }
    }
}

@Composable
private fun ChipRow(options: List<Pair<String, String>>, selected: String, onPick: (String) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (id, name) ->
            FilterChip(selected = selected == id, onClick = { onPick(id) }, label = { Text(name) })
        }
    }
}

@Composable
private fun ChessBoard(state: ChessUiState, onTap: (Int) -> Unit) {
    val theme = Appearance.board(state.boardTheme)
    val ranks = if (state.flipped) 0..7 else 7 downTo 0
    val files = if (state.flipped) 7 downTo 0 else 0..7
    Column(
        Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(8.dp)).border(2.dp, theme.border, RoundedCornerShape(8.dp)),
    ) {
        for (rank in ranks) {
            Row(Modifier.weight(1f)) {
                for (file in files) {
                    val square = rank * 8 + file
                    val light = (file + rank) % 2 == 1
                    val bg = when {
                        state.checkSquare == square -> theme.check
                        state.selected == square -> theme.selected
                        state.lastFrom == square || state.lastTo == square -> theme.lastMove
                        light -> theme.light
                        else -> theme.dark
                    }
                    Box(
                        Modifier.weight(1f).fillMaxSize().background(bg).clickable { onTap(square) },
                        contentAlignment = Alignment.Center,
                    ) {
                        val piece = state.squares[square]
                        PieceArt(piece, state.pieceStyle, Modifier.fillMaxSize().padding(2.dp))
                        if (square in state.legalTargets) {
                            Box(
                                Modifier.size(if (piece != 0) 28.dp else 12.dp).border(2.dp, theme.moveDot, CircleShape),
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
        Text("$label ", color = Cream.copy(alpha = 0.7f), fontSize = 12.sp)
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
    Box(Modifier.fillMaxSize().background(Color(0x99000000)).clickable(onClick = onCancel), contentAlignment = Alignment.Center) {
        Column(
            Modifier.clip(RoundedCornerShape(16.dp)).background(Panel).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Promote to", color = Cream, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(QUEEN, ROOK, BISHOP, KNIGHT).forEach { type ->
                    Text(
                        pieceGlyph(type),
                        fontSize = 32.sp,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(Felt).clickable { onPick(type) }.padding(8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ReviewSheet(state: ChessUiState, onClose: () -> Unit, onNewGame: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color(0xCC000000))) {
        Column(
            Modifier.fillMaxSize().padding(12.dp).clip(RoundedCornerShape(16.dp)).background(Panel).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Loss review", color = Cream, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            val review = state.review
            if (review == null) {
                Text(state.reviewProgress ?: "Analyzing…", color = Cream)
            } else {
                Text(review.headline, color = Cream)
                Section("How the game could have been won", review.howYouCouldHaveWon)
                if (review.betterLine.isNotEmpty()) Text("Better line: ${review.betterLine.joinToString(" ")}", color = Cream)
                Section(
                    "What to do better",
                    if (review.doBetter.isEmpty()) "No move lost more than a small fraction of a pawn against the engine's choice."
                    else review.doBetter.joinToString("\n") { move ->
                        "Move ${move.moveNumber}: ${move.san} (${ReviewEngine.pawns(move.evalBeforeCp)} → ${ReviewEngine.pawns(move.evalAfterCp)}). Better: ${move.bestSan}."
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

private fun previewSquares(): List<Int> {
    val board = com.seamus.chess.engine.Board.start()
    return board.squares.toList()
}
