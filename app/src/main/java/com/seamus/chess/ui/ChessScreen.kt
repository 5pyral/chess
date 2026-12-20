package com.seamus.chess.ui

import androidx.compose.foundation.Image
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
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
import com.seamus.chess.engine.Coaches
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
    ChessTheme(state.season) {
        Box(Modifier.fillMaxSize().background(state.season.background)) {
            when (state.screen) {
                Screen.HOME -> HomeScreen(state, viewModel)
                Screen.PLAY -> PlayScreen(state, viewModel)
                Screen.CUSTOMIZE -> CustomizeScreen(state, viewModel)
                Screen.LOGIN -> LoginScreen(state, viewModel)
                Screen.STATS -> StatsScreen(state, viewModel)
                Screen.SAVED -> SavedScreen(state, viewModel)
                Screen.ONLINE -> OnlineScreen(state, viewModel)
                Screen.COACHES -> CoachScreen(state, viewModel)
            }
            if (state.pendingPromotion != null) PromotionDialog(state, viewModel::promote, viewModel::cancelPromotion)
            if (state.showReview) ReviewSheet(state, viewModel::closeReview, viewModel::newGame)
            state.duel?.let { DuelScreen(it, state.season, viewModel::finishDuel) }
        }
    }
}

@Composable
private fun HomeScreen(state: ChessUiState, viewModel: ChessViewModel) {
    val elo = if (state.username != null) state.stats.elo else state.guestElo
    val unfinished = state.savedGames.firstOrNull { !it.finished && it.moves.isNotEmpty() }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SeasonBanner(state)
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(state.season.panel).padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(if (state.username != null) state.username ?: "Player" else "Guest", color = state.season.text, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                Text("Elo $elo", color = state.season.accent, fontWeight = FontWeight.SemiBold)
            }
            OutlinedButton(onClick = { viewModel.go(if (state.username == null) Screen.LOGIN else Screen.STATS) }) {
                Text(if (state.username == null) "Log in" else "Stats")
            }
        }
        if (unfinished != null) {
            Button(onClick = { viewModel.resume(unfinished) }, modifier = Modifier.fillMaxWidth()) {
                Text("Continue ${unfinished.mode} · ${unfinished.moves.size} moves")
            }
        }
        Text("Tap a bot to play", color = state.season.text, fontWeight = FontWeight.SemiBold)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Bots.named.forEach { bot ->
                Column(
                    Modifier
                        .width(118.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (state.selectedBotId == bot.id) state.season.accent.copy(alpha = 0.3f) else state.season.panel)
                        .clickable {
                            viewModel.selectBot(bot)
                            viewModel.startBotGame()
                        }
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Image(
                        painter = painterResource(Portraits.bot(bot.id)),
                        contentDescription = bot.name,
                        modifier = Modifier.size(92.dp).clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop,
                    )
                    Text(bot.name, color = state.season.text, fontWeight = FontWeight.SemiBold)
                    Text(bot.blurb, color = state.season.text.copy(alpha = 0.8f), fontSize = 11.sp)
                }
            }
        }
        Text("Tap a coach to play", color = state.season.text, fontWeight = FontWeight.SemiBold)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Coaches.all.forEach { coach ->
                Column(
                    Modifier
                        .width(108.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (state.selectedCoachId == coach.id) state.season.accent.copy(alpha = 0.3f) else state.season.panel)
                        .clickable {
                            viewModel.selectCoach(coach)
                            viewModel.startCoachGame()
                        }
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Image(
                        painter = painterResource(Portraits.coach(coach.id)),
                        contentDescription = coach.name,
                        modifier = Modifier.size(84.dp).clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop,
                    )
                    Text(coach.name, color = state.season.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MenuTile(state, "Pass and play", Modifier.weight(1f), viewModel::startLocalGame)
            MenuTile(state, "Online", Modifier.weight(1f)) { viewModel.go(Screen.ONLINE) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MenuTile(state, "Saved games", Modifier.weight(1f)) { viewModel.go(Screen.SAVED) }
            MenuTile(state, "Board and pieces", Modifier.weight(1f)) { viewModel.go(Screen.CUSTOMIZE) }
        }
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(state.season.panel).clickable { viewModel.setFpsDuels(!state.fpsDuels) }.padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("FPS capture duels", color = state.season.text, fontWeight = FontWeight.SemiBold)
                Text(
                    if (state.fpsDuels) "On. Captures start a first-person fight." else "Off. Captures work like normal chess.",
                    color = state.season.text.copy(alpha = 0.85f),
                    fontSize = 13.sp,
                )
            }
            Text(if (state.fpsDuels) "On" else "Off", color = state.season.accent, fontWeight = FontWeight.Bold)
        }
        StrengthControls(state, viewModel)
        Button(onClick = viewModel::startBotGame, modifier = Modifier.fillMaxWidth()) { Text("Play selected bot") }
        OutlinedButton(onClick = { viewModel.go(Screen.COACHES) }, modifier = Modifier.fillMaxWidth()) { Text("Coach list") }
    }
}

@Composable
private fun MenuTile(state: ChessUiState, label: String, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .height(72.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(state.season.panel)
            .clickable(onClick = onClick)
            .padding(12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = state.season.text, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SeasonBanner(state: ChessUiState) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(state.season.panel).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(state.season.title, color = state.season.text, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(8.dp)).background(state.season.accent))
        Text(state.season.greeting, color = state.season.accent, fontSize = 14.sp)
    }
}

@Composable
private fun BotPicker(state: ChessUiState, viewModel: ChessViewModel) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Bots.named.forEach { bot ->
            Column(
                Modifier
                    .width(108.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (state.selectedBotId == bot.id) state.season.accent.copy(alpha = 0.28f) else state.season.panel)
                    .clickable { viewModel.selectBot(bot) }
                    .padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Image(
                    painter = painterResource(Portraits.bot(bot.id)),
                    contentDescription = bot.name,
                    modifier = Modifier.size(84.dp).clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop,
                )
                Text(bot.name, color = state.season.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun CoachScreen(state: ChessUiState, viewModel: ChessViewModel) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        TextButton(onClick = { viewModel.go(Screen.HOME) }) { Text("Home") }
        SeasonBanner(state)
        Text("Choose a coach", color = state.season.text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text(
            "Coaches are original characters, including Gotham as the original fictional rook. Call a coach for a hint in any game except online play, or play a coach and get a live review after each of your moves. Gotham is also still available as a computer bot.",
            color = state.season.text.copy(alpha = 0.85f),
            fontSize = 13.sp,
        )
        Coaches.all.forEach { coach ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (state.selectedCoachId == coach.id) state.season.accent.copy(alpha = 0.25f) else state.season.panel)
                    .clickable { viewModel.selectCoach(coach) }
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painter = painterResource(Portraits.coach(coach.id)),
                    contentDescription = coach.name,
                    modifier = Modifier.size(72.dp).clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop,
                )
                Column {
                    Text(coach.name, color = state.season.text, fontWeight = FontWeight.SemiBold)
                    Text("${coach.focus} · ${coach.blurb}", color = state.season.text.copy(alpha = 0.85f), fontSize = 13.sp)
                }
            }
        }
        Button(onClick = viewModel::startCoachGame, modifier = Modifier.fillMaxWidth()) {
            Text("Play ${Coaches.byId(state.selectedCoachId).name}")
        }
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
            Text(state.username ?: "Guest", color = state.season.text)
        }
        SeasonBanner(state)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val portrait = when (state.mode) {
                PlayMode.COACH -> Portraits.coach(state.selectedCoachId)
                PlayMode.BOT -> Portraits.bot(state.selectedBotId)
                else -> null
            }
            if (portrait != null) {
                Image(
                    painter = painterResource(portrait),
                    contentDescription = opponentLine(state),
                    modifier = Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop,
                )
            }
            Text(opponentLine(state), color = state.season.text.copy(alpha = 0.9f), fontSize = 14.sp)
        }
        if (state.mode == PlayMode.ONLINE) Text(state.onlineStatus, color = state.season.text, fontSize = 13.sp)
        CapturedRow(state, state.capturedByPlayer, "Taken")
        ChessBoard(state, viewModel::onSquareTap)
        Text(state.status, color = state.season.text, fontWeight = FontWeight.SemiBold)
        Text(state.commentary, color = state.season.text.copy(alpha = 0.9f), fontSize = 14.sp)
        state.coachHint?.let {
            Text("Coach suggests ${it.san}", color = state.season.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
        state.liveReview?.let { review ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(state.season.panel).padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painter = painterResource(Portraits.coach(review.coachId)),
                    contentDescription = "Coach review",
                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)),
                    contentScale = ContentScale.Crop,
                )
                Column {
                    Text("Live review · ${review.grade}", color = state.season.accent, fontWeight = FontWeight.SemiBold)
                    Text(review.text, color = state.season.text.copy(alpha = 0.9f), fontSize = 13.sp)
                }
            }
        }
        if (state.mode != PlayMode.ONLINE) {
            Text("Call this coach", color = state.season.text, fontWeight = FontWeight.SemiBold)
            CoachChipRow(state, viewModel)
        }
        if (state.mode == PlayMode.BOT) StrengthControls(state, viewModel)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = viewModel::newGame) { Text("New game") }
            OutlinedButton(onClick = viewModel::resign, enabled = state.result == GameResult.ONGOING) { Text("Resign") }
            if (state.mode != PlayMode.ONLINE) {
                OutlinedButton(
                    onClick = viewModel::callCoach,
                    enabled = state.result == GameResult.ONGOING && state.playerTurn && !state.thinking && !state.coachBusy,
                ) { Text(if (state.coachBusy) "Coach…" else "Call coach") }
            }
            if (state.review != null || state.reviewProgress != null) {
                TextButton(onClick = viewModel::openReview) { Text("Review") }
            }
        }
        MoveList(state, state.moves)
    }
}

@Composable
private fun CustomizeScreen(state: ChessUiState, viewModel: ChessViewModel) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        TextButton(onClick = { viewModel.go(Screen.HOME) }) { Text("Home") }
        SeasonBanner(state)
        Text("Board and pieces", color = state.season.text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text("Boards", color = state.season.text, fontWeight = FontWeight.SemiBold)
        ChipRow(Appearance.boards.map { it.id to it.name }, state.boardTheme, viewModel::setBoard)
        Text("Pieces", color = state.season.text, fontWeight = FontWeight.SemiBold)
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
            color = state.season.text.copy(alpha = 0.8f),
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
        SeasonBanner(state)
        Text("Log in", color = state.season.text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text(
            "Accounts stay on this device. There is no remote login server. After you log in, stats and saved games are stored for that username.",
            color = state.season.text.copy(alpha = 0.85f),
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
        SeasonBanner(state)
        Text("Stats", color = state.season.text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        if (state.username == null) {
            Text("Log in to view saved stats.", color = state.season.text)
            Button(onClick = { viewModel.go(Screen.LOGIN) }) { Text("Log in") }
        } else {
            Text(state.username ?: "", color = state.season.text, fontWeight = FontWeight.SemiBold)
            Text("Games ${stats.games}", color = state.season.text)
            Text("Wins ${stats.wins} · Losses ${stats.losses} · Draws ${stats.draws}", color = state.season.text)
            Text("Bot wins ${stats.botWins}", color = state.season.text)
            Text("Online wins ${stats.onlineWins} · Online losses ${stats.onlineLosses}", color = state.season.text)
            Text("Strongest bot beaten ${stats.bestBotBeaten}", color = state.season.text)
            Text("Elo ${stats.elo}", color = state.season.accent, fontWeight = FontWeight.SemiBold)
            Text(
                "Elo starts at 800. A win, draw, or loss updates it from the opponent rating: 400 + 18 × bot or coach level, or 1200 for online games. Pass and play does not change Elo.",
                color = state.season.text.copy(alpha = 0.85f),
                fontSize = 13.sp,
            )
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
        SeasonBanner(state)
        Text("Saved games", color = state.season.text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text("Games save after every move and stay after the app closes.", color = state.season.text.copy(alpha = 0.85f), fontSize = 13.sp)
        if (state.savedGames.isEmpty()) Text("No saved games yet.", color = state.season.text)
        state.savedGames.forEach { saved -> SavedRow(state, saved, viewModel::resume) }
    }
}

@Composable
private fun SavedRow(state: ChessUiState, saved: SavedGame, onResume: (SavedGame) -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(state.season.panel).clickable { onResume(saved) }.padding(12.dp),
    ) {
        Text("${saved.mode} · ${saved.moves.size} moves", color = state.season.text, fontWeight = FontWeight.SemiBold)
        Text(if (saved.finished) saved.resultLabel else "Unfinished · tap to resume", color = state.season.text.copy(alpha = 0.8f), fontSize = 13.sp)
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
        SeasonBanner(state)
        Text("Online play", color = state.season.text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text(
            "LAN play works on the same Wi-Fi with no extra server. One player hosts, the other joins with the host IP on port ${OnlineProtocol.LAN_PORT}.",
            color = state.season.text.copy(alpha = 0.85f),
            fontSize = 13.sp,
        )
        Button(onClick = viewModel::hostLan, modifier = Modifier.fillMaxWidth()) { Text("Host LAN game") }
        OutlinedTextField(host, { host = it }, label = { Text("Host IP") }, modifier = Modifier.fillMaxWidth())
        OutlinedButton(onClick = { viewModel.joinLan(host) }, modifier = Modifier.fillMaxWidth()) { Text("Join LAN game") }
        Text("Internet rooms", color = state.season.text, fontWeight = FontWeight.SemiBold)
        Text(
            "Internet rooms need the relay in server/relay.py to be hosted. This build includes the client only. No relay is running for this release.",
            color = state.season.text.copy(alpha = 0.85f),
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
    PlayMode.COACH -> {
        val coach = Coaches.byId(state.selectedCoachId)
        "${coach.name} · ${coach.focus} coach"
    }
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
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(state.season.panel).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Rookie", color = state.season.text, fontSize = 12.sp)
            Text(Bots.strengthFor(state.difficulty).label, color = state.season.text, fontWeight = FontWeight.SemiBold)
            Text("Grandmaster", color = state.season.text, fontSize = 12.sp)
        }
        Slider(value = state.difficulty.toFloat(), onValueChange = { viewModel.setDifficulty(it.toInt()) }, valueRange = 0f..100f)
        BotPicker(state, viewModel)
    }
}

@Composable
private fun CoachChipRow(state: ChessUiState, viewModel: ChessViewModel) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Coaches.all.forEach { coach ->
            Column(
                Modifier
                    .width(92.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (state.selectedCoachId == coach.id) state.season.accent.copy(alpha = 0.28f) else state.season.panel)
                    .clickable { viewModel.selectCoach(coach) }
                    .padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Image(
                    painter = painterResource(Portraits.coach(coach.id)),
                    contentDescription = coach.name,
                    modifier = Modifier.size(64.dp).clip(RoundedCornerShape(10.dp)),
                    contentScale = ContentScale.Crop,
                )
                Text(coach.name, color = state.season.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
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
                    val hint = state.coachHint?.from == square || state.coachHint?.to == square
                    val bg = when {
                        state.checkSquare == square -> theme.check
                        state.selected == square -> theme.selected
                        hint -> state.season.accent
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
private fun CapturedRow(state: ChessUiState, pieces: List<Int>, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text("$label ", color = state.season.text.copy(alpha = 0.7f), fontSize = 12.sp)
        Text(pieces.joinToString("") { pieceGlyph(it) }.ifBlank { "—" }, fontSize = 18.sp, color = state.season.text)
    }
}

@Composable
private fun MoveList(state: ChessUiState, moves: List<String>) {
    if (moves.isEmpty()) return
    val text = buildString {
        moves.chunked(2).forEachIndexed { index, pair ->
            append("${index + 1}. ${pair[0]}")
            if (pair.size > 1) append(" ${pair[1]}")
            append("  ")
        }
    }
    Text(text, color = state.season.text.copy(alpha = 0.9f), fontSize = 13.sp)
}

@Composable
private fun PromotionDialog(state: ChessUiState, onPick: (Int) -> Unit, onCancel: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color(0x99000000)).clickable(onClick = onCancel), contentAlignment = Alignment.Center) {
        Column(
            Modifier.clip(RoundedCornerShape(16.dp)).background(state.season.panel).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Promote to", color = state.season.text, fontWeight = FontWeight.Bold)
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
            Modifier.fillMaxSize().padding(12.dp).clip(RoundedCornerShape(16.dp)).background(state.season.panel).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Loss review", color = state.season.text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            val review = state.review
            if (review == null) {
                Text(state.reviewProgress ?: "Analyzing…", color = state.season.text)
            } else {
                Text(review.headline, color = state.season.text)
                Section(state, "How the game could have been won", review.howYouCouldHaveWon)
                if (review.betterLine.isNotEmpty()) Text("Better line: ${review.betterLine.joinToString(" ")}", color = state.season.text)
                Section(
                    state,
                    "What to do better",
                    if (review.doBetter.isEmpty()) "No move lost more than a small fraction of a pawn against the engine's choice."
                    else review.doBetter.joinToString("\n") { move ->
                        "Move ${move.moveNumber}: ${move.san} (${ReviewEngine.pawns(move.evalBeforeCp)} → ${ReviewEngine.pawns(move.evalAfterCp)}). Better: ${move.bestSan}."
                    },
                )
                Section(
                    state,
                    "What was played well",
                    if (review.playedWell.isEmpty()) "No near-best moves outside the perfect list."
                    else review.playedWell.joinToString(", ") { "${it.moveNumber}. ${it.san}" },
                )
                Section(
                    state,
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
private fun Section(state: ChessUiState, title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, color = state.season.text, fontWeight = FontWeight.SemiBold)
        Text(body, color = state.season.text.copy(alpha = 0.92f), fontSize = 14.sp)
    }
}

private fun previewSquares(): List<Int> {
    val board = com.seamus.chess.engine.Board.start()
    return board.squares.toList()
}
