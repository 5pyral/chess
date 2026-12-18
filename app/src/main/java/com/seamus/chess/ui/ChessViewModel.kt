package com.seamus.chess.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.seamus.chess.engine.Bots
import com.seamus.chess.engine.Game
import com.seamus.chess.engine.GameResult
import com.seamus.chess.engine.GameReview
import com.seamus.chess.engine.Move
import com.seamus.chess.engine.NamedBot
import com.seamus.chess.engine.QUEEN
import com.seamus.chess.engine.ReviewEngine
import com.seamus.chess.engine.Search
import com.seamus.chess.engine.WHITE
import com.seamus.chess.engine.isOver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ChessUiState(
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
)

class ChessViewModel : ViewModel() {
    private val game = Game(playerSide = WHITE)
    private val search = Search()
    private var botJob: Job? = null
    private var reviewJob: Job? = null

    private val _state = MutableStateFlow(snapshot("Your move"))
    val state: StateFlow<ChessUiState> = _state

    fun onSquareTap(square: Int) {
        val current = _state.value
        if (!current.playerTurn || current.thinking || current.result.isOver() || current.pendingPromotion != null) return
        val selected = current.selected
        val piece = game.board.squares[square]
        if (selected != null) {
            val promotions = game.legalMoves().filter { it.from == selected && it.to == square }
            if (promotions.any { it.promotion != 0 }) {
                _state.update { it.copy(pendingPromotion = selected to square) }
                return
            }
            val move = promotions.firstOrNull()
            if (move != null) {
                playPlayer(move)
                return
            }
        }
        if (piece != 0 && com.seamus.chess.engine.pieceSide(piece) == game.playerSide) {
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
        if (move != null) playPlayer(move)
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

    fun newGame() {
        botJob?.cancel()
        reviewJob?.cancel()
        search.stopSearch()
        game.reset()
        _state.value = snapshot("Your move").copy(
            difficulty = _state.value.difficulty,
            selectedBotId = _state.value.selectedBotId,
            commentary = "New game. You are White.",
        )
    }

    fun resign() {
        if (game.result().isOver()) return
        botJob?.cancel()
        search.stopSearch()
        game.resign(game.playerSide)
        afterGameOver()
    }

    fun openReview() {
        if (game.playerLost()) startReview()
    }

    fun closeReview() {
        _state.update { it.copy(showReview = false) }
    }

    private fun playPlayer(move: Move) {
        val captured = move.captured
        game.play(move)
        val last = game.played.last()
        if (Bots.namedForLevel(_state.value.difficulty)?.gothamStyle == true || _state.value.selectedBotId == "gotham") {
            _state.update {
                it.copy(commentary = Bots.commentary(game.board, last.move, -game.playerSide, playerJustMoved = true))
            }
        }
        publish(last.move.from, last.move.to, captured, byPlayer = true)
        if (game.result().isOver()) {
            afterGameOver()
        } else {
            thinkBot()
        }
    }

    private fun thinkBot() {
        val level = _state.value.difficulty
        val gotham = _state.value.selectedBotId == "gotham" || Bots.namedForLevel(level)?.gothamStyle == true
        _state.update { it.copy(thinking = true, playerTurn = false, status = "Bot thinking…", selected = null, legalTargets = emptySet()) }
        botJob = viewModelScope.launch {
            val choice = withContext(Dispatchers.Default) {
                Bots.chooseMove(game.board, level, gotham, search)
            }
            val move = choice.first
            if (move == null || game.result().isOver()) {
                afterGameOver()
                return@launch
            }
            val captured = move.captured
            game.play(move)
            val last = game.played.last()
            val comment = if (gotham) {
                Bots.commentary(game.board, last.move, -game.playerSide, playerJustMoved = false)
            } else {
                "${opponentName()} played ${last.san}."
            }
            publish(last.move.from, last.move.to, captured, byPlayer = false)
            _state.update { it.copy(thinking = false, commentary = comment) }
            if (game.result().isOver()) afterGameOver()
        }
    }

    private fun afterGameOver() {
        val result = game.result()
        val status = statusFor(result)
        _state.update {
            it.copy(
                thinking = false,
                playerTurn = false,
                result = result,
                status = status,
                selected = null,
                legalTargets = emptySet(),
            )
        }
        if (game.playerLost()) startReview()
    }

    private fun startReview() {
        reviewJob?.cancel()
        _state.update { it.copy(showReview = true, review = null, reviewProgress = "Analyzing your moves…") }
        reviewJob = viewModelScope.launch {
            val review = withContext(Dispatchers.Default) {
                ReviewEngine.analyze(
                    game = game,
                    onProgress = { done, total ->
                        _state.update { state ->
                            state.copy(reviewProgress = "Analyzed $done of $total player moves")
                        }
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
                difficulty = current.difficulty,
                selectedBotId = current.selectedBotId,
                commentary = current.commentary,
                capturedByPlayer = playerCaps,
                capturedByBot = botCaps,
                lastFrom = from,
                lastTo = to,
                thinking = current.thinking,
                playerTurn = game.board.side == game.playerSide && !game.result().isOver(),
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

    private fun opponentName(): String {
        val named = Bots.named.find { it.id == _state.value.selectedBotId }
        return named?.name ?: Bots.strengthFor(_state.value.difficulty).label
    }

    private fun statusFor(result: GameResult): String = when (result) {
        GameResult.ONGOING -> if (game.board.inCheck()) "Check" else if (game.board.side == game.playerSide) "Your move" else "Bot thinking…"
        GameResult.WHITE_WIN -> if (game.playerSide == WHITE) "You win by checkmate" else "Bot wins by checkmate"
        GameResult.BLACK_WIN -> if (game.playerSide != WHITE) "You win by checkmate" else "Bot wins by checkmate"
        GameResult.STALEMATE -> "Stalemate"
        GameResult.FIFTY_MOVE -> "Draw by fifty-move rule"
        GameResult.THREEFOLD -> "Draw by repetition"
        GameResult.INSUFFICIENT -> "Draw by insufficient material"
    }.let { base ->
        if (game.resignedBy == game.playerSide) "You resigned" else if (game.resignedBy != 0) "Bot resigned" else base
    }
}
