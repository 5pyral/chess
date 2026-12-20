package com.seamus.chess.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.seamus.chess.data.AccountStore
import com.seamus.chess.data.AppearancePrefs
import com.seamus.chess.data.GameStore
import com.seamus.chess.data.PrefsStore
import com.seamus.chess.data.SavedGame
import com.seamus.chess.data.StatsStore
import com.seamus.chess.engine.BLACK
import com.seamus.chess.engine.Bots
import com.seamus.chess.engine.Elo
import com.seamus.chess.engine.Coach
import com.seamus.chess.engine.CoachHint
import com.seamus.chess.engine.Coaches
import com.seamus.chess.engine.Game
import com.seamus.chess.engine.GameResult
import com.seamus.chess.engine.GameReview
import com.seamus.chess.engine.LiveReview
import com.seamus.chess.engine.Move
import com.seamus.chess.engine.NamedBot
import com.seamus.chess.engine.QUEEN
import com.seamus.chess.engine.ReviewEngine
import com.seamus.chess.engine.Search
import com.seamus.chess.engine.WHITE
import com.seamus.chess.engine.isOver
import com.seamus.chess.engine.moveFromUci
import com.seamus.chess.engine.pieceSide
import com.seamus.chess.engine.winner
import com.seamus.chess.online.LanSession
import com.seamus.chess.online.OnlineProtocol
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.UUID

enum class Screen { HOME, PLAY, CUSTOMIZE, LOGIN, STATS, SAVED, ONLINE, COACHES }

enum class PlayMode { BOT, LOCAL, ONLINE, COACH }

data class ChessUiState(
    val screen: Screen = Screen.HOME,
    val squares: List<Int> = List(64) { 0 },
    val selected: Int? = null,
    val legalTargets: Set<Int> = emptySet(),
    val lastFrom: Int? = null,
    val lastTo: Int? = null,
    val checkSquare: Int? = null,
    val playerTurn: Boolean = true,
    val thinking: Boolean = false,
    val status: String = "Your move",
    val difficulty: Int = 32,
    val selectedBotId: String? = "club",
    val commentary: String = "Pick a bot or slide the strength, then play.",
    val moves: List<String> = emptyList(),
    val capturedByPlayer: List<Int> = emptyList(),
    val capturedByBot: List<Int> = emptyList(),
    val pendingPromotion: Pair<Int, Int>? = null,
    val result: GameResult = GameResult.ONGOING,
    val review: GameReview? = null,
    val reviewProgress: String? = null,
    val showReview: Boolean = false,
    val boardTheme: String = "classic",
    val pieceStyle: String = "classic",
    val username: String? = null,
    val loginError: String? = null,
    val stats: com.seamus.chess.data.PlayerStats = com.seamus.chess.data.PlayerStats(),
    val savedGames: List<SavedGame> = emptyList(),
    val mode: PlayMode = PlayMode.BOT,
    val onlineStatus: String = "Host a LAN game or join with an IP address.",
    val lanAddress: String = "",
    val flipped: Boolean = false,
    val season: SeasonLook = HolidayUi.current(),
    val selectedCoachId: String = "mira",
    val coachHint: CoachHint? = null,
    val liveReview: LiveReview? = null,
    val coachBusy: Boolean = false,
    val fpsDuels: Boolean = true,
    val guestElo: Int = Elo.START,
    val duel: CaptureDuel? = null,
)

class ChessViewModel(application: Application) : AndroidViewModel(application) {
    private val accounts = AccountStore(application)
    private val statsStore = StatsStore(application)
    private val games = GameStore(application)
    private val prefs = PrefsStore(application)
    private var game = Game(playerSide = WHITE)
    private val search = Search()
    private var botJob: Job? = null
    private var reviewJob: Job? = null
    private var session: LanSession? = null
    private var gameId: String = UUID.randomUUID().toString()
    private var statsRecorded = false
    private var onlineHost = false

    private val appearance = prefs.load()
    private val _state = MutableStateFlow(
        snapshot("Your move").copy(
            boardTheme = appearance.boardTheme,
            pieceStyle = appearance.pieceStyle,
            username = accounts.currentUser(),
            stats = accounts.currentUser()?.let { statsStore.load(it) } ?: com.seamus.chess.data.PlayerStats(),
            season = HolidayUi.current(),
            fpsDuels = appearance.fpsDuels,
            guestElo = appearance.guestElo,
        ),
    )
    val state: StateFlow<ChessUiState> = _state

    fun go(screen: Screen) {
        refreshLists()
        _state.update { it.copy(screen = screen, loginError = null) }
    }

    fun onSquareTap(square: Int) {
        val current = _state.value
        if (!current.playerTurn || current.thinking || current.result.isOver() || current.pendingPromotion != null || current.duel != null) return
        val selected = current.selected
        val piece = game.board.squares[square]
        val mover = if (current.mode == PlayMode.LOCAL) game.board.side else game.playerSide
        if (selected != null) {
            val promotions = game.legalMoves().filter { it.from == selected && it.to == square }
            if (promotions.any { it.promotion != 0 }) {
                _state.update { it.copy(pendingPromotion = selected to square) }
                return
            }
            val move = promotions.firstOrNull()
            if (move != null) {
                playHuman(move)
                return
            }
        }
        if (piece != 0 && pieceSide(piece) == mover && (current.mode != PlayMode.ONLINE || game.board.side == game.playerSide)) {
            val targets = game.legalMoves().filter { it.from == square }.map { it.to }.toSet()
            _state.update { it.copy(selected = square, legalTargets = targets) }
        } else {
            _state.update { it.copy(selected = null, legalTargets = emptySet()) }
        }
    }

    fun promote(piece: Int) {
        val pending = _state.value.pendingPromotion ?: return
        val move = game.legalMoves().firstOrNull {
            it.from == pending.first && it.to == pending.second && it.promotion == piece
        } ?: game.legalMoves().firstOrNull {
            it.from == pending.first && it.to == pending.second && it.promotion == QUEEN
        }
        _state.update { it.copy(pendingPromotion = null) }
        if (move != null) playHuman(move)
    }

    fun cancelPromotion() {
        _state.update { it.copy(pendingPromotion = null, selected = null, legalTargets = emptySet()) }
    }

    fun setDifficulty(level: Int) {
        val named = Bots.namedForLevel(level)
        _state.update {
            it.copy(
                difficulty = level,
                selectedBotId = named?.id,
                commentary = if (named?.gothamStyle == true) {
                    "Gotham is ready. Original attacking commentary opponent, not affiliated with GothamChess."
                } else {
                    "Strength set to ${Bots.strengthFor(level).label}."
                },
            )
        }
    }

    fun selectBot(bot: NamedBot) {
        setDifficulty(bot.level)
        _state.update { it.copy(selectedBotId = bot.id) }
    }

    fun setBoard(id: String) {
        _state.update { it.copy(boardTheme = id) }
        savePrefs()
    }

    fun setPieces(id: String) {
        _state.update { it.copy(pieceStyle = id) }
        savePrefs()
    }

    fun setFpsDuels(enabled: Boolean) {
        _state.update { it.copy(fpsDuels = enabled) }
        savePrefs()
    }

    fun applyNightTechnique() {
        setBoard("night-technique")
        setPieces("night-seals")
    }

    fun startBotGame() {
        startFresh(PlayMode.BOT, WHITE)
        _state.update { it.copy(screen = Screen.PLAY, commentary = "New game. You are White.") }
    }

    fun startLocalGame() {
        startFresh(PlayMode.LOCAL, WHITE)
        _state.update { it.copy(screen = Screen.PLAY, commentary = "Pass and play. White moves first.", flipped = false) }
    }

    fun selectCoach(coach: Coach) {
        _state.update { it.copy(selectedCoachId = coach.id) }
    }

    fun startCoachGame() {
        val coach = Coaches.byId(_state.value.selectedCoachId)
        startFresh(PlayMode.COACH, WHITE)
        _state.update {
            it.copy(
                screen = Screen.PLAY,
                selectedCoachId = coach.id,
                difficulty = coach.level,
                commentary = "${coach.name} will play and review each of your moves.",
            )
        }
    }

    fun callCoach() {
        val current = _state.value
        if (current.mode == PlayMode.ONLINE || current.result.isOver() || current.thinking || current.coachBusy || !current.playerTurn) return
        val coach = Coaches.byId(current.selectedCoachId)
        val board = game.board.copy()
        _state.update { it.copy(coachBusy = true, commentary = "${coach.name} is looking at the board…") }
        viewModelScope.launch {
            val hint = withContext(Dispatchers.Default) { Coaches.hint(board, coach, Search()) }
            _state.update {
                it.copy(
                    coachBusy = false,
                    coachHint = hint,
                    commentary = hint?.text ?: "${coach.name} has no legal suggestion.",
                )
            }
        }
    }

    fun clearCoachHint() {
        _state.update { it.copy(coachHint = null) }
    }

    fun newGame() {
        when (_state.value.mode) {
            PlayMode.BOT -> startBotGame()
            PlayMode.LOCAL -> startLocalGame()
            PlayMode.COACH -> startCoachGame()
            PlayMode.ONLINE -> {
                session?.send(OnlineProtocol.sync(emptyList()))
                startFresh(PlayMode.ONLINE, game.playerSide)
            }
        }
    }

    fun resume(saved: SavedGame) {
        botJob?.cancel()
        reviewJob?.cancel()
        search.stopSearch()
        val mode = when (saved.mode) {
            "local" -> PlayMode.LOCAL
            "online" -> PlayMode.ONLINE
            "coach" -> PlayMode.COACH
            else -> PlayMode.BOT
        }
        game = Game(playerSide = saved.playerSide)
        game.load(saved.moves, saved.resignedBy)
        gameId = saved.id
        statsRecorded = saved.finished
        _state.value = snapshot(statusFor(game.result())).copy(
            screen = Screen.PLAY,
            difficulty = saved.difficulty,
            boardTheme = _state.value.boardTheme,
            pieceStyle = _state.value.pieceStyle,
            username = _state.value.username,
            stats = _state.value.stats,
            mode = mode,
            flipped = saved.playerSide == BLACK,
            commentary = "Resumed saved game.",
            season = _state.value.season,
            selectedCoachId = if (mode == PlayMode.COACH) saved.botId ?: _state.value.selectedCoachId else _state.value.selectedCoachId,
            selectedBotId = if (mode == PlayMode.COACH) _state.value.selectedBotId else saved.botId,
            fpsDuels = _state.value.fpsDuels,
            guestElo = _state.value.guestElo,
        )
        if (!game.result().isOver() && (mode == PlayMode.BOT || mode == PlayMode.COACH) && game.board.side != game.playerSide) thinkBot()
    }

    fun resign() {
        if (game.result().isOver()) return
        botJob?.cancel()
        search.stopSearch()
        val who = if (_state.value.mode == PlayMode.LOCAL) game.board.side else game.playerSide
        game.resign(who)
        if (_state.value.mode == PlayMode.ONLINE) session?.send(OnlineProtocol.resign())
        afterGameOver()
    }

    fun openReview() {
        if (game.playerLost() && (_state.value.mode == PlayMode.BOT || _state.value.mode == PlayMode.COACH)) startReview()
    }

    fun closeReview() {
        _state.update { it.copy(showReview = false) }
    }

    fun register(username: String, password: String) {
        accounts.register(username, password).fold(
            onSuccess = { account -> afterLogin(account.username) },
            onFailure = { error -> _state.update { it.copy(loginError = error.message) } },
        )
    }

    fun login(username: String, password: String) {
        accounts.login(username, password).fold(
            onSuccess = { account -> afterLogin(account.username) },
            onFailure = { error -> _state.update { it.copy(loginError = error.message) } },
        )
    }

    fun logout() {
        accounts.logout()
        _state.update { it.copy(username = null, stats = com.seamus.chess.data.PlayerStats(), screen = Screen.HOME) }
    }

    fun hostLan() {
        onlineHost = true
        startFresh(PlayMode.ONLINE, WHITE)
        val lan = ensureSession()
        lan.host()
        val address = LanSession.localIpv4()
        _state.update {
            it.copy(
                screen = Screen.PLAY,
                mode = PlayMode.ONLINE,
                flipped = false,
                lanAddress = address,
                onlineStatus = "Hosting on $address:${OnlineProtocol.LAN_PORT}. Waiting for the other player.",
                commentary = "You are White. Share the IP with the other player on the same Wi-Fi.",
                playerTurn = false,
                status = "Waiting for opponent",
            )
        }
        persist()
    }

    fun joinLan(host: String) {
        onlineHost = false
        startFresh(PlayMode.ONLINE, BLACK)
        ensureSession().join(host.trim())
        _state.update {
            it.copy(
                screen = Screen.PLAY,
                mode = PlayMode.ONLINE,
                flipped = true,
                onlineStatus = "Joining $host…",
                commentary = "You are Black.",
                playerTurn = false,
                status = "Connecting",
            )
        }
        persist()
    }

    fun joinRelay(host: String, port: Int, room: String) {
        onlineHost = false
        startFresh(PlayMode.ONLINE, BLACK)
        val name = _state.value.username ?: "guest"
        ensureSession().connectRelay(host.trim(), port, room.trim(), name)
        _state.update {
            it.copy(
                screen = Screen.PLAY,
                mode = PlayMode.ONLINE,
                flipped = true,
                onlineStatus = "Connecting to relay $host:$port room $room. A hosted relay is required.",
                commentary = "Internet rooms need the relay in this repository to be hosted.",
                playerTurn = false,
            )
        }
    }

    private fun afterLogin(username: String) {
        _state.update {
            it.copy(
                username = username,
                stats = statsStore.load(username),
                savedGames = games.list(username),
                loginError = null,
                screen = Screen.STATS,
            )
        }
    }

    private fun startFresh(mode: PlayMode, side: Int) {
        botJob?.cancel()
        reviewJob?.cancel()
        search.stopSearch()
        game = Game(playerSide = side)
        gameId = UUID.randomUUID().toString()
        statsRecorded = false
        _state.value = snapshot(if (mode == PlayMode.LOCAL) "White to move" else "Your move").copy(
            difficulty = _state.value.difficulty,
            selectedBotId = _state.value.selectedBotId,
            boardTheme = _state.value.boardTheme,
            pieceStyle = _state.value.pieceStyle,
            username = _state.value.username,
            stats = _state.value.stats,
            mode = mode,
            flipped = side == BLACK,
            screen = _state.value.screen,
            season = _state.value.season,
            selectedCoachId = _state.value.selectedCoachId,
            coachHint = null,
            liveReview = null,
            fpsDuels = _state.value.fpsDuels,
            guestElo = _state.value.guestElo,
            duel = null,
        )
        persist()
    }

    private fun playHuman(move: Move) {
        if (shouldDuel(move)) {
            beginDuel(move, byPlayer = true)
            return
        }
        commitHuman(move)
    }

    private fun commitHuman(move: Move) {
        val captured = move.captured
        game.play(move)
        val last = game.played.last()
        if (_state.value.mode == PlayMode.ONLINE) session?.send(OnlineProtocol.move(last.move.uci()))
        if (_state.value.mode == PlayMode.BOT &&
            (Bots.namedForLevel(_state.value.difficulty)?.gothamStyle == true || _state.value.selectedBotId == "gotham")
        ) {
            _state.update {
                it.copy(commentary = Bots.commentary(game.board, last.move, -game.playerSide, playerJustMoved = true))
            }
        }
        publish(last.move.from, last.move.to, captured, byPlayer = true)
        persist()
        _state.update { it.copy(coachHint = null) }
        if (game.result().isOver()) {
            afterGameOver()
        } else if (_state.value.mode == PlayMode.COACH) {
            reviewThenReply(last)
        } else if (_state.value.mode == PlayMode.BOT) {
            thinkBot()
        } else {
            _state.update {
                it.copy(
                    playerTurn = _state.value.mode == PlayMode.LOCAL || game.board.side == game.playerSide,
                    status = statusFor(game.result()),
                )
            }
        }
    }

    private fun reviewThenReply(last: com.seamus.chess.engine.PlayedMove) {
        val coach = Coaches.byId(_state.value.selectedCoachId)
        val before = com.seamus.chess.engine.Board.fromFen(last.fenBefore)
        _state.update { it.copy(thinking = true, playerTurn = false, status = "${coach.name} is reviewing…") }
        botJob = viewModelScope.launch {
            val review = withContext(Dispatchers.Default) {
                Coaches.liveReview(before, last.move, coach, Search())
            }
            _state.update { it.copy(liveReview = review, commentary = "${coach.name}: ${review.text}") }
            if (!game.result().isOver()) thinkBot()
        }
    }

    private fun thinkBot() {
        val coachMode = _state.value.mode == PlayMode.COACH
        val coach = Coaches.byId(_state.value.selectedCoachId)
        val level = if (coachMode) coach.level else _state.value.difficulty
        val gotham = (coachMode && coach.id == "gotham") ||
            (!coachMode && (_state.value.selectedBotId == "gotham" || Bots.namedForLevel(level)?.gothamStyle == true))
        _state.update {
            it.copy(
                thinking = true,
                playerTurn = false,
                status = if (coachMode) "Coach thinking…" else "Bot thinking…",
                selected = null,
                legalTargets = emptySet(),
            )
        }
        botJob = viewModelScope.launch {
            val choice = withContext(Dispatchers.Default) {
                Bots.chooseMove(game.board, level, gotham, search)
            }
            val move = choice.first
            if (move == null || game.result().isOver()) {
                afterGameOver()
                return@launch
            }
            if (shouldDuel(move)) {
                _state.update { it.copy(thinking = false) }
                beginDuel(move, byPlayer = false)
                return@launch
            }
            commitBot(move, gotham, coachMode, coach.name)
        }
    }

    private fun commitBot(move: Move, gotham: Boolean, coachMode: Boolean, coachName: String) {
        val captured = move.captured
        game.play(move)
        val last = game.played.last()
        val comment = when {
            gotham -> Bots.commentary(game.board, last.move, -game.playerSide, playerJustMoved = false)
            coachMode -> "$coachName played ${last.san}. Your move."
            else -> "${opponentName()} played ${last.san}."
        }
        publish(last.move.from, last.move.to, captured, byPlayer = false)
        persist()
        _state.update { it.copy(thinking = false, commentary = comment) }
        if (game.result().isOver()) afterGameOver()
    }

    private fun shouldDuel(move: Move): Boolean =
        _state.value.fpsDuels && _state.value.mode != PlayMode.ONLINE && (move.captured != 0 || move.enPassant)

    private fun beginDuel(move: Move, byPlayer: Boolean) {
        val attacker = game.board.squares[move.from]
        val defender = if (move.enPassant) {
            game.board.squares[com.seamus.chess.engine.squareOf(com.seamus.chess.engine.fileOf(move.to), com.seamus.chess.engine.rankOf(move.from))]
        } else {
            move.captured
        }
        val local = _state.value.mode == PlayMode.LOCAL
        val playerPiece = if (local || byPlayer) attacker else defender
        val enemyPiece = if (local || byPlayer) defender else attacker
        val playerAttacks = local || byPlayer
        _state.update {
            it.copy(
                duel = CaptureDuel(move.from, move.to, move.promotion, byPlayer, playerPiece, enemyPiece, playerAttacks),
                selected = null,
                legalTargets = emptySet(),
                pendingPromotion = null,
                commentary = "Capture duel. Win the fight to decide the capture.",
                playerTurn = false,
            )
        }
    }

    fun finishDuel(attackerWon: Boolean) {
        val duel = _state.value.duel ?: return
        val move = game.legalMoves().firstOrNull {
            it.from == duel.from && it.to == duel.to && it.promotion == duel.promotion
        }
        if (move == null) {
            _state.update { it.copy(duel = null, playerTurn = true) }
            return
        }
        _state.update { it.copy(duel = null) }
        if (attackerWon) {
            if (duel.byPlayer) commitHuman(move) else {
                val coach = Coaches.byId(_state.value.selectedCoachId)
                val coachMode = _state.value.mode == PlayMode.COACH
                val gotham = (coachMode && coach.id == "gotham") ||
                    (!coachMode && (_state.value.selectedBotId == "gotham" || Bots.namedForLevel(_state.value.difficulty)?.gothamStyle == true))
                commitBot(move, gotham, coachMode, coach.name)
            }
            return
        }
        game.failCapture(move)
        persist()
        publish(move.from, move.to, 0, byPlayer = duel.byPlayer)
        _state.update {
            it.copy(
                commentary = "The capture failed. Pieces stay put and the turn passes.",
                thinking = false,
            )
        }
        if (game.result().isOver()) {
            afterGameOver()
        } else if (duel.byPlayer && (_state.value.mode == PlayMode.BOT || _state.value.mode == PlayMode.COACH)) {
            thinkBot()
        } else {
            _state.update {
                it.copy(
                    playerTurn = _state.value.mode == PlayMode.LOCAL || game.board.side == game.playerSide,
                    status = statusFor(game.result()),
                )
            }
        }
    }

    private fun afterGameOver() {
        val result = game.result()
        _state.update {
            it.copy(
                thinking = false,
                playerTurn = false,
                result = result,
                status = statusFor(result),
                selected = null,
                legalTargets = emptySet(),
            )
        }
        persist(finished = true)
        recordStats()
        if (game.playerLost() && (_state.value.mode == PlayMode.BOT || _state.value.mode == PlayMode.COACH)) startReview()
    }

    private fun startReview() {
        reviewJob?.cancel()
        _state.update { it.copy(showReview = true, review = null, reviewProgress = "Analyzing your moves…") }
        reviewJob = viewModelScope.launch {
            val review = withContext(Dispatchers.Default) {
                ReviewEngine.analyze(
                    game = game,
                    onProgress = { done, total ->
                        _state.update { state -> state.copy(reviewProgress = "Analyzed $done of $total player moves") }
                    },
                    cancelled = { reviewJob?.isCancelled == true },
                )
            }
            _state.update { it.copy(review = review, reviewProgress = null, showReview = true) }
        }
    }

    private fun publish(from: Int, to: Int, captured: Int, byPlayer: Boolean) {
        _state.update { current ->
            val playerCaps = current.capturedByPlayer.toMutableList()
            val botCaps = current.capturedByBot.toMutableList()
            if (captured != 0) {
                if (byPlayer) playerCaps.add(captured) else botCaps.add(captured)
            }
            snapshot(statusFor(game.result())).copy(
                screen = current.screen,
                difficulty = current.difficulty,
                selectedBotId = current.selectedBotId,
                commentary = current.commentary,
                capturedByPlayer = playerCaps,
                capturedByBot = botCaps,
                lastFrom = from,
                lastTo = to,
                thinking = current.thinking,
                boardTheme = current.boardTheme,
                pieceStyle = current.pieceStyle,
                username = current.username,
                stats = current.stats,
                mode = current.mode,
                onlineStatus = current.onlineStatus,
                lanAddress = current.lanAddress,
                flipped = current.flipped,
                season = current.season,
                selectedCoachId = current.selectedCoachId,
                coachHint = current.coachHint,
                liveReview = current.liveReview,
                coachBusy = current.coachBusy,
                fpsDuels = current.fpsDuels,
                guestElo = current.guestElo,
                duel = current.duel,
                playerTurn = when (current.mode) {
                    PlayMode.BOT, PlayMode.ONLINE, PlayMode.COACH -> game.board.side == game.playerSide && !game.result().isOver()
                    PlayMode.LOCAL -> !game.result().isOver()
                },
            )
        }
    }

    private fun snapshot(status: String): ChessUiState {
        val board = game.board
        val checkSquare = if (board.inCheck()) board.kingSquare(board.side) else null
        return ChessUiState(
            squares = board.squares.toList(),
            lastFrom = game.played.lastOrNull()?.move?.from,
            lastTo = game.played.lastOrNull()?.move?.to,
            checkSquare = checkSquare,
            playerTurn = board.side == game.playerSide && !game.result().isOver(),
            status = status,
            moves = game.played.map { it.san },
            result = game.result(),
        )
    }

    private fun persist(finished: Boolean = game.result().isOver()) {
        val owner = _state.value.username ?: "guest"
        games.save(
            SavedGame(
                id = gameId,
                owner = owner,
                mode = _state.value.mode.name.lowercase(),
                moves = game.uciMoves(),
                difficulty = _state.value.difficulty,
                botId = if (_state.value.mode == PlayMode.COACH) _state.value.selectedCoachId else _state.value.selectedBotId,
                playerSide = game.playerSide,
                resignedBy = game.resignedSide(),
                updatedAt = System.currentTimeMillis(),
                finished = finished,
                resultLabel = statusFor(game.result()),
            ),
        )
    }

    private fun recordStats() {
        if (statsRecorded) return
        statsRecorded = true
        val result = game.result()
        val winner = result.winner()
        val won = winner == game.playerSide
        val lost = winner != 0 && winner != game.playerSide
        val draw = result.isOver() && winner == 0
        val opponentElo = when (_state.value.mode) {
            PlayMode.BOT, PlayMode.COACH -> Elo.botRating(_state.value.difficulty)
            PlayMode.ONLINE -> Elo.ONLINE_OPPONENT
            PlayMode.LOCAL -> null
        }
        val username = _state.value.username
        if (username != null) {
            statsStore.record(
                username = username,
                won = won,
                lost = lost,
                draw = draw,
                vsBot = _state.value.mode == PlayMode.BOT || _state.value.mode == PlayMode.COACH,
                online = _state.value.mode == PlayMode.ONLINE,
                botLevel = _state.value.difficulty,
                opponentElo = opponentElo,
            )
            _state.update { it.copy(stats = statsStore.load(username)) }
        } else if (opponentElo != null) {
            val saved = prefs.load()
            val next = Elo.next(saved.guestElo, opponentElo, Elo.score(won, draw), saved.guestGames)
            prefs.save(saved.copy(guestElo = next, guestGames = saved.guestGames + 1))
            _state.update { it.copy(guestElo = next) }
        }
    }

    private fun savePrefs() {
        val current = prefs.load()
        prefs.save(
            current.copy(
                boardTheme = _state.value.boardTheme,
                pieceStyle = _state.value.pieceStyle,
                fpsDuels = _state.value.fpsDuels,
            ),
        )
    }

    private fun refreshLists() {
        val username = accounts.currentUser()
        _state.update {
            it.copy(
                username = username,
                stats = username?.let { name -> statsStore.load(name) } ?: com.seamus.chess.data.PlayerStats(),
                savedGames = games.list(username ?: "guest"),
                guestElo = prefs.load().guestElo,
                fpsDuels = prefs.load().fpsDuels,
            )
        }
    }

    private fun ensureSession(): LanSession {
        session?.close()
        val lan = LanSession(
            onLine = { line -> viewModelScope.launch { handleOnline(line) } },
            onClosed = { reason ->
                _state.update { it.copy(onlineStatus = reason, status = reason) }
            },
            onConnected = {
                session?.send(OnlineProtocol.hello(_state.value.username ?: "guest"))
                if (onlineHost) session?.send(OnlineProtocol.sync(game.uciMoves()))
                _state.update {
                    it.copy(
                        onlineStatus = "Connected",
                        playerTurn = game.board.side == game.playerSide && !game.result().isOver(),
                        status = statusFor(game.result()),
                    )
                }
            },
        )
        session = lan
        return lan
    }

    private fun handleOnline(line: String) {
        val json = runCatching { OnlineProtocol.parse(line) }.getOrNull() ?: return
        when (json.optString("t")) {
            "hello", "ready" -> {
                _state.update {
                    it.copy(
                        onlineStatus = "Connected to ${json.optString("name", "opponent")}",
                        playerTurn = game.board.side == game.playerSide,
                        status = statusFor(game.result()),
                    )
                }
                session?.send(OnlineProtocol.hello(_state.value.username ?: "guest"))
            }
            "join" -> Unit
            "move" -> {
                val move = game.board.moveFromUci(json.optString("uci")) ?: return
                if (game.board.side == game.playerSide) return
                val captured = move.captured
                game.play(move)
                val last = game.played.last()
                publish(last.move.from, last.move.to, captured, byPlayer = false)
                persist()
                if (game.result().isOver()) afterGameOver()
            }
            "resign" -> {
                if (!game.result().isOver()) {
                    game.resign(-game.playerSide)
                    afterGameOver()
                }
            }
            "sync" -> {
                val array = json.optJSONArray("moves")
                val moves = if (array == null) emptyList() else (0 until array.length()).map { array.getString(it) }
                game.load(moves)
                _state.update {
                    snapshot(statusFor(game.result())).copy(
                        screen = Screen.PLAY,
                        mode = PlayMode.ONLINE,
                        flipped = game.playerSide == BLACK,
                        boardTheme = it.boardTheme,
                        pieceStyle = it.pieceStyle,
                        username = it.username,
                        stats = it.stats,
                        season = it.season,
                        selectedCoachId = it.selectedCoachId,
                        selectedBotId = it.selectedBotId,
                        difficulty = it.difficulty,
                    )
                }
            }
            else -> {
                if (json.has("room") || json.optString("t") == "paired") {
                    _state.update { it.copy(onlineStatus = "Relay paired the room.") }
                }
            }
        }
        if (onlineHost && json.optString("t") == "hello") {
            session?.send(OnlineProtocol.sync(game.uciMoves()))
        }
    }

    private fun opponentName(): String {
        if (_state.value.mode == PlayMode.COACH) return Coaches.byId(_state.value.selectedCoachId).name
        val named = Bots.named.find { it.id == _state.value.selectedBotId }
        return named?.name ?: Bots.strengthFor(_state.value.difficulty).label
    }

    private fun statusFor(result: GameResult): String = when (result) {
        GameResult.ONGOING -> when {
            game.board.inCheck() -> "Check"
            _state.value.mode == PlayMode.LOCAL -> if (game.board.side == WHITE) "White to move" else "Black to move"
            game.board.side == game.playerSide -> "Your move"
            _state.value.mode == PlayMode.ONLINE -> "Opponent to move"
            _state.value.mode == PlayMode.COACH -> "Coach thinking…"
            else -> "Bot thinking…"
        }
        GameResult.WHITE_WIN -> if (game.playerSide == WHITE) "You win by checkmate" else "Opponent wins by checkmate"
        GameResult.BLACK_WIN -> if (game.playerSide == BLACK) "You win by checkmate" else "Opponent wins by checkmate"
        GameResult.STALEMATE -> "Stalemate"
        GameResult.FIFTY_MOVE -> "Draw by fifty-move rule"
        GameResult.THREEFOLD -> "Draw by repetition"
        GameResult.INSUFFICIENT -> "Draw by insufficient material"
    }.let { base ->
        if (game.result().isOver() && _state.value.mode == PlayMode.LOCAL && result.winner() != 0) {
            if (result.winner() == WHITE) "White wins" else "Black wins"
        } else if ((_state.value.mode == PlayMode.BOT || _state.value.mode == PlayMode.COACH) && result == GameResult.WHITE_WIN) {
            "You win by checkmate"
        } else if ((_state.value.mode == PlayMode.BOT || _state.value.mode == PlayMode.COACH) && result == GameResult.BLACK_WIN) {
            if (_state.value.mode == PlayMode.COACH) "Coach wins by checkmate" else "Bot wins by checkmate"
        } else {
            base
        }
    }

    override fun onCleared() {
        session?.close()
        super.onCleared()
    }
}
