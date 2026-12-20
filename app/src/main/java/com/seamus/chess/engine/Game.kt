package com.seamus.chess.engine

data class PlayedMove(
    val move: Move,
    val san: String,
    val fenBefore: String,
    val side: Int,
)

class Game(
    val playerSide: Int = WHITE,
) {
    var board: Board = Board.start()
        private set
    val played = mutableListOf<PlayedMove>()
    val positionKeys = mutableListOf(board.positionKey())
    var resignedBy: Int = 0
        private set

    fun resignedSide(): Int = resignedBy

    fun legalMoves(): List<Move> = if (result().isOver()) emptyList() else board.generateLegalMoves()

    fun result(): GameResult {
        if (resignedBy != 0) {
            return if (resignedBy == WHITE) GameResult.BLACK_WIN else GameResult.WHITE_WIN
        }
        return board.result(positionKeys)
    }

    fun play(move: Move): PlayedMove {
        val legal = board.generateLegalMoves().first {
            it.from == move.from && it.to == move.to && it.promotion == move.promotion
        }
        val record = PlayedMove(legal, Notation.san(board, legal), board.fen(), board.side)
        board.apply(legal)
        played.add(record)
        positionKeys.add(board.positionKey())
        return record
    }

    fun resign(who: Int) {
        resignedBy = who
    }

    fun reset() {
        board = Board.start()
        played.clear()
        positionKeys.clear()
        positionKeys.add(board.positionKey())
        resignedBy = 0
    }

    fun failCapture(move: Move): PlayedMove {
        val record = PlayedMove(move, "fails ${Notation.san(board, move)}", board.fen(), board.side)
        board.side = -board.side
        played.add(record)
        positionKeys.add(board.positionKey())
        return record
    }

    fun load(uciMoves: List<String>, resignedBy: Int = 0) {
        reset()
        for (uci in uciMoves) {
            if (uci.startsWith("fail:")) {
                val attempt = board.moveFromUci(uci.removePrefix("fail:")) ?: break
                failCapture(attempt)
            } else {
                val move = board.moveFromUci(uci) ?: break
                play(move)
            }
        }
        if (resignedBy != 0) resign(resignedBy)
    }

    fun uciMoves(): List<String> = played.map {
        if (it.san.startsWith("fails ")) "fail:${it.move.uci()}" else it.move.uci()
    }

    fun playerLost(): Boolean {
        val winner = result().winner()
        return winner != 0 && winner != playerSide
    }

    fun playerWon(): Boolean = result().winner() == playerSide
}
