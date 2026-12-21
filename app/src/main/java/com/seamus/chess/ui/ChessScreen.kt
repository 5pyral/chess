package com.seamus.chess.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.Dp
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
import com.seamus.chess.engine.QUEEN
import com.seamus.chess.engine.ROOK
import com.seamus.chess.engine.ReviewEngine
import com.seamus.chess.engine.pieceGlyph
import com.seamus.chess.engine.pieceType
import com.seamus.chess.online.OnlineProtocol

@Composable
fun ChessApp(viewModel: ChessViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ChessTheme(state.season) {
        SeasonBackdrop(state.season) {
            Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                AnimatedContent(
                    targetState = state.screen,
                    transitionSpec = {
                        (fadeIn(tween(220)) + slideInHorizontally(tween(260)) { it / 14 }) togetherWith
                            (fadeOut(tween(160)) + slideOutHorizontally(tween(200)) { -it / 18 })
                    },
                    label = "screen",
                ) { screen ->
                    when (screen) {
                        Screen.HOME -> HomeScreen(state, viewModel)
                        Screen.PLAY -> PlayScreen(state, viewModel)
                        Screen.CUSTOMIZE -> CustomizeScreen(state, viewModel)
                        Screen.LOGIN -> LoginScreen(state, viewModel)
                        Screen.STATS -> StatsScreen(state, viewModel)
                        Screen.SAVED -> SavedScreen(state, viewModel)
                        Screen.ONLINE -> OnlineScreen(state, viewModel)
                        Screen.COACHES -> CoachScreen(state, viewModel)
                    }
                }
                if (state.pendingPromotion != null) PromotionDialog(state, viewModel::promote, viewModel::cancelPromotion)
                if (state.showReview) ReviewSheet(state, viewModel::closeReview, viewModel::newGame)
            }
        }
    }
}

@Composable
private fun HomeScreen(state: ChessUiState, viewModel: ChessViewModel) {
    val elo = if (state.username != null) state.stats.elo else state.guestElo
    val unfinished = state.savedGames.firstOrNull { !it.finished && it.moves.isNotEmpty() }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SeasonBanner(state)
        RaisedCard(state.season, Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                    Text(if (state.username != null) state.username ?: "Player" else "Guest", color = state.season.text, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                    Text(
                        if (state.username != null) "Signed in on this device" else "Guest play · Elo stays on this phone",
                        color = state.season.text.copy(alpha = 0.75f),
                        fontSize = 13.sp,
                    )
                    PressableChip(
                        state.season,
                        if (state.username == null) "Log in" else "Stats",
                        filled = true,
                        onClick = { viewModel.go(if (state.username == null) Screen.LOGIN else Screen.STATS) },
                    )
                }
                EloRing(state.season, elo)
            }
        }
        if (unfinished != null) {
            PrimaryAction(
                state.season,
                "Continue ${unfinished.mode} · ${unfinished.moves.size} moves",
                Modifier.fillMaxWidth(),
            ) { viewModel.resume(unfinished) }
        }
        SectionLabel(state.season, "Play a bot")
        Text("Tap a portrait to start. Slide strength below if you want a custom level.", color = state.season.text.copy(alpha = 0.75f), fontSize = 13.sp)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Bots.named.forEach { bot ->
                PortraitCard(
                    season = state.season,
                    title = bot.name,
                    subtitle = bot.focus,
                    image = Portraits.bot(bot.id),
                    selected = state.selectedBotId == bot.id,
                    width = 132.dp,
                    imageSize = 96.dp,
                ) {
                    viewModel.selectBot(bot)
                    viewModel.startBotGame()
                }
            }
        }
        SectionLabel(state.season, "Play a coach")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Coaches.all.forEach { coach ->
                PortraitCard(
                    season = state.season,
                    title = coach.name,
                    subtitle = coach.focus,
                    image = Portraits.coach(coach.id),
                    selected = state.selectedCoachId == coach.id,
                    width = 118.dp,
                    imageSize = 88.dp,
                ) {
                    viewModel.selectCoach(coach)
                    viewModel.startCoachGame()
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MenuTile(state, "Pass and play", "Same phone", Modifier.weight(1f), viewModel::startLocalGame)
            MenuTile(state, "Online", "LAN or rooms", Modifier.weight(1f)) { viewModel.go(Screen.ONLINE) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MenuTile(state, "Saved games", "Resume anytime", Modifier.weight(1f)) { viewModel.go(Screen.SAVED) }
            MenuTile(state, "Board and pieces", "Themes", Modifier.weight(1f)) { viewModel.go(Screen.CUSTOMIZE) }
        }
        StrengthControls(state, viewModel)
        PrimaryAction(state.season, "Play selected bot", Modifier.fillMaxWidth(), onClick = viewModel::startBotGame)
        GhostAction(state.season, "Open coach list", Modifier.fillMaxWidth()) { viewModel.go(Screen.COACHES) }
    }
}

@Composable
private fun MenuTile(state: ChessUiState, label: String, hint: String, modifier: Modifier, onClick: () -> Unit) {
    RaisedCard(state.season, modifier.height(84.dp), onClick = onClick) {
        Text(label, color = state.season.text, fontWeight = FontWeight.Bold)
        Text(hint, color = state.season.text.copy(alpha = 0.7f), fontSize = 12.sp)
    }
}

@Composable
private fun SeasonBanner(state: ChessUiState) {
    RaisedCard(state.season, Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HeroMark(state.season)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(state.season.title, color = state.season.text, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Brush.horizontalGradient(listOf(state.season.accent, state.season.glow, Color.Transparent))),
                )
                Text(state.season.greeting, color = state.season.glow, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun PortraitCard(
    season: SeasonLook,
    title: String,
    subtitle: String,
    image: Int,
    selected: Boolean,
    width: Dp,
    imageSize: Dp,
    onClick: () -> Unit,
) {
    RaisedCard(season, Modifier.width(width), selected = selected, onClick = onClick) {
        Image(
            painter = painterResource(image),
            contentDescription = title,
            modifier = Modifier.size(imageSize).clip(RoundedCornerShape(16.dp)).align(Alignment.CenterHorizontally),
            contentScale = ContentScale.Crop,
        )
        Text(title, color = season.text, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        Text(subtitle, color = season.text.copy(alpha = 0.75f), fontSize = 11.sp, maxLines = 2)
    }
}

@Composable
private fun BotPicker(state: ChessUiState, viewModel: ChessViewModel) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Bots.named.forEach { bot ->
            PortraitCard(
                season = state.season,
                title = bot.name,
                subtitle = bot.focus,
                image = Portraits.bot(bot.id),
                selected = state.selectedBotId == bot.id,
                width = 108.dp,
                imageSize = 76.dp,
            ) { viewModel.selectBot(bot) }
        }
    }
}

@Composable
private fun CoachScreen(state: ChessUiState, viewModel: ChessViewModel) {
    val selected = Coaches.byId(state.selectedCoachId)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader(state.season, "Coaches", { viewModel.go(Screen.HOME) })
        RaisedCard(state.season, Modifier.fillMaxWidth(), selected = true) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(Portraits.coach(selected.id)),
                    contentDescription = selected.name,
                    modifier = Modifier.size(108.dp).clip(RoundedCornerShape(18.dp)).border(2.dp, state.season.glow, RoundedCornerShape(18.dp)),
                    contentScale = ContentScale.Crop,
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(selected.name, color = state.season.text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text(selected.focus, color = state.season.accent, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Text(
            "Call a coach for a hint in any game except online play, or play a coach for a live review after each of your moves. Your half keeps your board and piece style. A piece uses the coach's full design only while it stands on the coach's half.",
            color = state.season.text.copy(alpha = 0.8f),
            fontSize = 13.sp,
        )
        val selectedLook = Coaches.lookFor(selected.id)
        Text(
            "${selectedLook.boardName} board · ${selectedLook.pieceName}",
            color = state.season.accent,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
        )
        Coaches.all.forEach { coach ->
            RaisedCard(
                state.season,
                Modifier.fillMaxWidth(),
                selected = state.selectedCoachId == coach.id,
                onClick = { viewModel.selectCoach(coach) },
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(Portraits.coach(coach.id)),
                        contentDescription = coach.name,
                        modifier = Modifier.size(68.dp).clip(RoundedCornerShape(14.dp)),
                        contentScale = ContentScale.Crop,
                    )
                    Column {
                        Text(coach.name, color = state.season.text, fontWeight = FontWeight.SemiBold)
                        Text(coach.focus, color = state.season.text.copy(alpha = 0.8f), fontSize = 13.sp)
                        Text(Coaches.lookFor(coach.id).boardName, color = state.season.accent, fontSize = 12.sp)
                        Text(Coaches.lookFor(coach.id).effectName, color = state.season.text.copy(alpha = 0.75f), fontSize = 12.sp)
                    }
                }
            }
        }
        PrimaryAction(state.season, "Play ${selected.name}", Modifier.fillMaxWidth(), onClick = viewModel::startCoachGame)
    }
}

@Composable
private fun PlayScreen(state: ChessUiState, viewModel: ChessViewModel) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            PressableChip(state.season, "Home", onClick = { viewModel.go(Screen.HOME) })
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThinkingPulse(state.thinking, state.season.accent)
                Text(state.username ?: "Guest", color = state.season.text, fontWeight = FontWeight.SemiBold)
            }
        }
        RaisedCard(state.season, Modifier.fillMaxWidth()) {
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
                        modifier = Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)).border(1.dp, state.season.glow.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
                        contentScale = ContentScale.Crop,
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(opponentLine(state), color = state.season.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Text(state.status, color = state.season.accent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    if (state.mode == PlayMode.ONLINE) {
                        Text(state.onlineStatus, color = state.season.text.copy(alpha = 0.8f), fontSize = 12.sp)
                    }
                    if (coachLookOn(state)) {
                        val look = Coaches.lookFor(state.selectedCoachId)
                        Text("Your half keeps your board and pieces. Far half: ${look.boardName} and ${look.pieceName}. ${look.effectName}", color = state.season.text.copy(alpha = 0.78f), fontSize = 12.sp)
                    }
                }
            }
        }
        CapturedRow(state, state.capturedByPlayer, "You took")
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            val side = minOf(maxWidth, maxHeight)
            val boardSide = if (coachLookOn(state)) (side - 28.dp).coerceAtLeast(side * 0.82f) else side
            if (coachLookOn(state)) {
                CoachAura(state.selectedCoachId, Modifier.fillMaxSize())
            }
            ChessBoard(state, viewModel::onSquareTap, Modifier.size(boardSide))
        }
        CapturedRow(state, state.capturedByBot, "They took")
        Column(
            Modifier.fillMaxWidth().height(168.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(state.commentary, color = state.season.text.copy(alpha = 0.92f), fontSize = 13.sp)
            state.coachHint?.let { hint ->
                val coach = Coaches.byId(hint.coachId)
                RaisedCard(state.season, Modifier.fillMaxWidth()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(Portraits.coach(hint.coachId)),
                            contentDescription = coach.name,
                            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop,
                        )
                        Column {
                            Text("${coach.name} suggests ${hint.san}", color = state.season.accent, fontWeight = FontWeight.SemiBold)
                            Text(hint.text, color = state.season.text.copy(alpha = 0.9f), fontSize = 13.sp)
                        }
                    }
                }
            }
            state.liveReview?.let { review ->
                RaisedCard(state.season, Modifier.fillMaxWidth()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(Portraits.coach(review.coachId)),
                            contentDescription = "Coach review",
                            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)),
                            contentScale = ContentScale.Crop,
                        )
                        Column {
                            Text("Live review · ${review.grade}", color = state.season.accent, fontWeight = FontWeight.SemiBold)
                            Text(review.text, color = state.season.text.copy(alpha = 0.9f), fontSize = 13.sp)
                        }
                    }
                }
            }
            if (state.mode != PlayMode.ONLINE) {
                CoachChipRow(state, viewModel)
            }
            if (state.mode == PlayMode.BOT) StrengthControls(state, viewModel)
            MoveList(state, state.moves)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PrimaryAction(state.season, "New", Modifier.weight(1f), onClick = viewModel::newGame)
            GhostAction(state.season, "Resign", Modifier.weight(1f), enabled = state.result == GameResult.ONGOING, onClick = viewModel::resign)
            if (state.mode != PlayMode.ONLINE) {
                GhostAction(
                    state.season,
                    if (state.coachBusy) "Coach…" else "Coach",
                    Modifier.weight(1f),
                    enabled = state.result == GameResult.ONGOING && state.playerTurn && !state.thinking && !state.coachBusy,
                    onClick = viewModel::callCoach,
                )
            }
            if (state.review != null || state.reviewProgress != null) {
                GhostAction(state.season, "Review", Modifier.weight(1f), onClick = viewModel::openReview)
            }
        }
    }
}

@Composable
private fun CustomizeScreen(state: ChessUiState, viewModel: ChessViewModel) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader(state.season, "Board", { viewModel.go(Screen.HOME) })
        SeasonBanner(state)
        SectionLabel(state.season, "Boards")
        ChipRow(Appearance.boards.map { it.id to it.name }, state.boardTheme, viewModel::setBoard)
        SectionLabel(state.season, "Pieces")
        Appearance.pieces.forEach { style ->
            FilterChip(
                selected = state.pieceStyle == style.id,
                onClick = { viewModel.setPieces(style.id) },
                label = { Text("${style.name} · ${style.blurb}") },
            )
        }
        PrimaryAction(state.season, "Use Night Technique", Modifier.fillMaxWidth(), onClick = viewModel::applyNightTechnique)
        Text(
            "Night Technique is original art inspired by a dark sorcery mood. It does not use Jujutsu Kaisen characters, logos, or artwork.",
            color = state.season.text.copy(alpha = 0.8f),
            fontSize = 13.sp,
        )
        ChessBoard(state.copy(squares = previewSquares(), playerTurn = false), onTap = {}, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun LoginScreen(state: ChessUiState, viewModel: ChessViewModel) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader(state.season, "Account", { viewModel.go(Screen.HOME) })
        SeasonBanner(state)
        RaisedCard(state.season, Modifier.fillMaxWidth()) {
            Text("Log in", color = state.season.text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text(
                "Accounts stay on this device. After you log in, stats and saved games belong to that username.",
                color = state.season.text.copy(alpha = 0.8f),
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
            state.loginError?.let { Text(it, color = Color(0xFFE07060), fontWeight = FontWeight.SemiBold) }
            PrimaryAction(state.season, "Log in", Modifier.fillMaxWidth()) { viewModel.login(username, password) }
            GhostAction(state.season, "Create account", Modifier.fillMaxWidth()) { viewModel.register(username, password) }
        }
    }
}

@Composable
private fun StatsScreen(state: ChessUiState, viewModel: ChessViewModel) {
    val stats = state.stats
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader(state.season, "Stats", { viewModel.go(Screen.HOME) })
        if (state.username == null) {
            RaisedCard(state.season, Modifier.fillMaxWidth()) {
                Text("Log in to view saved stats.", color = state.season.text)
                PrimaryAction(state.season, "Log in", Modifier.fillMaxWidth()) { viewModel.go(Screen.LOGIN) }
            }
        } else {
            RaisedCard(state.season, Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(state.username ?: "", color = state.season.text, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                        Text("Record across rated games", color = state.season.text.copy(alpha = 0.75f), fontSize = 13.sp)
                    }
                    EloRing(state.season, stats.elo, 108.dp)
                }
                ResultMeter(state.season, stats.wins, stats.draws, stats.losses)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile(state.season, "Games", "${stats.games}", Modifier.weight(1f))
                StatTile(state.season, "Bot wins", "${stats.botWins}", Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile(state.season, "Online W-L", "${stats.onlineWins}-${stats.onlineLosses}", Modifier.weight(1f))
                StatTile(state.season, "Best bot", "${stats.bestBotBeaten}", Modifier.weight(1f))
            }
            Text(
                "Elo starts at 800. A win, draw, or loss updates it from the opponent rating: 400 + 18 × bot or coach level, or 1200 for online games. Pass and play does not change Elo.",
                color = state.season.text.copy(alpha = 0.8f),
                fontSize = 13.sp,
            )
            GhostAction(state.season, "Log out", Modifier.fillMaxWidth(), onClick = viewModel::logout)
        }
    }
}

@Composable
private fun SavedScreen(state: ChessUiState, viewModel: ChessViewModel) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ScreenHeader(state.season, "Saved games", { viewModel.go(Screen.HOME) })
        Text("Games save after every move and stay after the app closes.", color = state.season.text.copy(alpha = 0.8f), fontSize = 13.sp)
        if (state.savedGames.isEmpty()) {
            RaisedCard(state.season, Modifier.fillMaxWidth()) {
                Text("No saved games yet.", color = state.season.text, fontWeight = FontWeight.SemiBold)
                Text("Start a game and it will appear here.", color = state.season.text.copy(alpha = 0.75f), fontSize = 13.sp)
            }
        }
        state.savedGames.forEach { saved -> SavedRow(state, saved, viewModel::resume) }
    }
}

@Composable
private fun SavedRow(state: ChessUiState, saved: SavedGame, onResume: (SavedGame) -> Unit) {
    RaisedCard(state.season, Modifier.fillMaxWidth(), selected = !saved.finished, onClick = { onResume(saved) }) {
        Text("${saved.mode} · ${saved.moves.size} moves", color = state.season.text, fontWeight = FontWeight.SemiBold)
        Text(
            if (saved.finished) saved.resultLabel else "Unfinished · tap to resume",
            color = if (saved.finished) state.season.text.copy(alpha = 0.75f) else state.season.accent,
            fontSize = 13.sp,
        )
    }
}

@Composable
private fun OnlineScreen(state: ChessUiState, viewModel: ChessViewModel) {
    var host by remember { mutableStateOf("") }
    var relay by remember { mutableStateOf("") }
    var room by remember { mutableStateOf("") }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader(state.season, "Online", { viewModel.go(Screen.HOME) })
        RaisedCard(state.season, Modifier.fillMaxWidth()) {
            SectionLabel(state.season, "Same Wi-Fi")
            Text(
                "LAN play needs no extra server. One player hosts, the other joins with the host IP on port ${OnlineProtocol.LAN_PORT}.",
                color = state.season.text.copy(alpha = 0.82f),
                fontSize = 13.sp,
            )
            if (state.lanAddress.isNotBlank()) {
                Text(state.lanAddress, color = state.season.accent, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            Text(state.onlineStatus, color = state.season.text.copy(alpha = 0.85f), fontSize = 13.sp)
            PrimaryAction(state.season, "Host LAN game", Modifier.fillMaxWidth(), onClick = viewModel::hostLan)
            OutlinedTextField(host, { host = it }, label = { Text("Host IP") }, modifier = Modifier.fillMaxWidth())
            GhostAction(state.season, "Join LAN game", Modifier.fillMaxWidth()) { viewModel.joinLan(host) }
        }
        RaisedCard(state.season, Modifier.fillMaxWidth()) {
            SectionLabel(state.season, "Internet rooms")
            Text(
                "Internet rooms need the relay in server/relay.py to be hosted. This build includes the client only.",
                color = state.season.text.copy(alpha = 0.82f),
                fontSize = 13.sp,
            )
            OutlinedTextField(relay, { relay = it }, label = { Text("Relay host") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(room, { room = it }, label = { Text("Room code") }, modifier = Modifier.fillMaxWidth())
            GhostAction(state.season, "Join internet room", Modifier.fillMaxWidth()) { viewModel.joinRelay(relay, 47474, room) }
        }
    }
}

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
        if (named != null) "${named.name} · ${named.focus}"
        else "Custom strength · ${strength.label} · depth ${strength.depth} · ${strength.timeMs} ms"
    }
}

@Composable
private fun StrengthControls(state: ChessUiState, viewModel: ChessViewModel) {
    RaisedCard(state.season, Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Rookie", color = state.season.text, fontSize = 12.sp)
            Text(Bots.strengthFor(state.difficulty).label, color = state.season.accent, fontWeight = FontWeight.Bold)
            Text("Grandmaster", color = state.season.text, fontSize = 12.sp)
        }
        Slider(
            value = state.difficulty.coerceIn(0, 100).toFloat(),
            onValueChange = { viewModel.setDifficulty(it.toInt()) },
            valueRange = 0f..100f,
        )
        BotPicker(state, viewModel)
    }
}

@Composable
private fun CoachChipRow(state: ChessUiState, viewModel: ChessViewModel) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Coaches.all.forEach { coach ->
            RaisedCard(
                state.season,
                Modifier.width(86.dp),
                selected = state.selectedCoachId == coach.id,
                onClick = { viewModel.selectCoach(coach) },
            ) {
                Image(
                    painter = painterResource(Portraits.coach(coach.id)),
                    contentDescription = coach.name,
                    modifier = Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)).align(Alignment.CenterHorizontally),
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

private fun coachLookOn(state: ChessUiState): Boolean =
    state.screen == Screen.PLAY && state.coachLookActive && state.mode != PlayMode.ONLINE

private fun shownBoard(state: ChessUiState, rank: Int): BoardTheme {
    val playerTheme = Appearance.board(state.boardTheme)
    if (!coachLookOn(state)) return playerTheme
    val playerHalf = if (state.flipped) rank >= 4 else rank < 4
    return if (playerHalf) playerTheme else Appearance.board(Coaches.lookFor(state.selectedCoachId).boardId)
}

private fun shownPieces(state: ChessUiState, rank: Int): String {
    if (!coachLookOn(state)) return state.pieceStyle
    val playerHalf = if (state.flipped) rank >= 4 else rank < 4
    return if (playerHalf) state.pieceStyle else Coaches.lookFor(state.selectedCoachId).pieceId
}

@Composable
private fun ChessBoard(state: ChessUiState, onTap: (Int) -> Unit, modifier: Modifier = Modifier) {
    val frame = Appearance.board(state.boardTheme)
    val ranks = if (state.flipped) 0..7 else 7 downTo 0
    val files = if (state.flipped) 7 downTo 0 else 0..7
    val checkPulse = rememberInfiniteTransition(label = "check")
    val checkGlow by checkPulse.animateFloat(
        0.55f,
        1f,
        infiniteRepeatable(tween(650), RepeatMode.Reverse),
        label = "check-glow",
    )
    Column(
        modifier
            .aspectRatio(1f)
            .shadow(12.dp, RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
            .border(2.dp, frame.border, RoundedCornerShape(12.dp)),
    ) {
        for (rank in ranks) {
            Row(Modifier.weight(1f)) {
                for (file in files) {
                    val square = rank * 8 + file
                    val light = (file + rank) % 2 == 1
                    val theme = shownBoard(state, rank)
                    val hint = state.coachHint?.from == square || state.coachHint?.to == square
                    val bg = when {
                        state.checkSquare == square -> theme.check.copy(alpha = checkGlow)
                        state.selected == square -> theme.selected
                        hint -> state.season.accent
                        state.lastFrom == square || state.lastTo == square -> theme.lastMove
                        light -> theme.light
                        else -> theme.dark
                    }
                    val selectedScale by animateFloatAsState(if (state.selected == square) 1.06f else 1f, tween(140), label = "sq")
                    Box(
                        Modifier.weight(1f).fillMaxHeight().background(bg).clickable { onTap(square) },
                        contentAlignment = Alignment.Center,
                    ) {
                        val piece = state.squares[square]
                        BoardWash(theme, light, Modifier.fillMaxSize())
                        PieceArt(
                            piece,
                            shownPieces(state, rank),
                            Modifier.fillMaxSize().padding(2.dp).graphicsLayer { scaleX = selectedScale; scaleY = selectedScale },
                        )
                        if (square in state.legalTargets) {
                            val capture = piece != 0
                            Box(
                                Modifier
                                    .size(if (capture) 30.dp else 11.dp)
                                    .border(if (capture) 2.5.dp else 0.dp, theme.moveDot, CircleShape)
                                    .background(if (capture) Color.Transparent else theme.moveDot, CircleShape),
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
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(state.season.panel.copy(alpha = 0.55f)).padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Text("$label  ", color = state.season.text.copy(alpha = 0.7f), fontSize = 12.sp)
        if (pieces.isEmpty()) {
            Text("—", fontSize = 16.sp, color = state.season.text.copy(alpha = 0.6f))
        } else {
            Text(
                pieces.sortedByDescending { pieceType(it) }.joinToString("") { pieceGlyph(it) },
                fontSize = 18.sp,
                color = state.season.text,
            )
        }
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
    Box(Modifier.fillMaxSize().background(Color(0xB0000000)).clickable(onClick = onCancel), contentAlignment = Alignment.Center) {
        RaisedCard(state.season, Modifier.padding(24.dp).clickable { }) {
            Text("Promote to", color = state.season.text, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(QUEEN, ROOK, BISHOP, KNIGHT).forEach { type ->
                    Box(
                        Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(state.season.mist)
                            .border(1.dp, state.season.glow.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            .clickable { onPick(type) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(pieceGlyph(type), fontSize = 30.sp, color = state.season.text)
                    }
                }
            }
        }
    }
}

@Composable
private fun ReviewSheet(state: ChessUiState, onClose: () -> Unit, onNewGame: () -> Unit) {
    val analyzing = state.review == null
    val pulse = rememberInfiniteTransition(label = "review")
    val glow by pulse.animateFloat(0.4f, 1f, infiniteRepeatable(tween(800), RepeatMode.Reverse), label = "review-glow")
    Box(Modifier.fillMaxSize().background(Color(0xD0000000))) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(12.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.verticalGradient(listOf(state.season.panel, state.season.mist)))
                .border(1.dp, state.season.glow.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Loss review", color = state.season.text, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            val review = state.review
            if (review == null) {
                Text(state.reviewProgress ?: "Analyzing…", color = state.season.accent.copy(alpha = if (analyzing) glow else 1f), fontWeight = FontWeight.SemiBold)
            } else {
                Text(review.headline, color = state.season.text, fontSize = 16.sp)
                ReviewBlock(state, "How the game could have been won", review.howYouCouldHaveWon)
                if (review.betterLine.isNotEmpty()) {
                    ReviewBlock(state, "Better line", review.betterLine.joinToString(" "))
                }
                ReviewBlock(
                    state,
                    "Every move",
                    if (review.moves.isEmpty()) "No moves to review."
                    else review.moves.joinToString("\n") { move ->
                        val who = if (move.byPlayer) "You" else "Opponent"
                        val mark = if (move.byPlayer) "${move.moveNumber}." else "${move.moveNumber}..."
                        "$mark $who ${move.san} · ${ReviewEngine.gradeLabel(move.grade)}. Better: ${move.bestSan}."
                    },
                )
                ReviewBlock(
                    state,
                    "What to do better",
                    if (review.doBetter.isEmpty()) "No move lost more than a small fraction of a pawn against the engine's choice."
                    else review.doBetter.joinToString("\n") { move ->
                        val who = if (move.byPlayer) "You" else "Opponent"
                        "Move ${move.moveNumber}: $who ${move.san} (${ReviewEngine.pawns(move.evalBeforeCp)} → ${ReviewEngine.pawns(move.evalAfterCp)}). Better: ${move.bestSan}."
                    },
                )
                ReviewBlock(
                    state,
                    "What was played well",
                    if (review.playedWell.isEmpty()) "No near-best moves outside the perfect list."
                    else review.playedWell.joinToString(", ") { move ->
                        val who = if (move.byPlayer) "You" else "Opponent"
                        "${move.moveNumber}. $who ${move.san}"
                    },
                )
                ReviewBlock(
                    state,
                    "What was played perfectly",
                    if (review.playedPerfectly.isEmpty()) "No move matched the engine's first choice."
                    else review.playedPerfectly.joinToString(", ") { move ->
                        val who = if (move.byPlayer) "You" else "Opponent"
                        "${move.moveNumber}. $who ${move.san}"
                    },
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PrimaryAction(state.season, "New game", Modifier.weight(1f), onClick = onNewGame)
                GhostAction(state.season, "Close", Modifier.weight(1f), onClick = onClose)
            }
        }
    }
}

@Composable
private fun ReviewBlock(state: ChessUiState, title: String, body: String) {
    Column(
        Modifier.fillMaxWidth().clip(SoftShape).background(state.season.background.copy(alpha = 0.35f)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(title, color = state.season.accent, fontWeight = FontWeight.SemiBold)
        Text(body, color = state.season.text.copy(alpha = 0.92f), fontSize = 14.sp)
    }
}

private fun previewSquares(): List<Int> {
    val board = com.seamus.chess.engine.Board.start()
    return board.squares.toList()
}
