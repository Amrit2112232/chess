package com.example.chess.engine

import com.example.ui.theme.BoardPalette
import com.example.ui.theme.EmeraldBoardPalette
import com.example.ui.theme.MarbleBoardPalette
import com.example.ui.theme.SlateBoardPalette
import com.example.ui.theme.WalnutBoardPalette

enum class PieceColor {
    WHITE,
    BLACK;

    fun opposite(): PieceColor = if (this == WHITE) BLACK else WHITE
}

enum class PieceType(val materialValue: Int, val sanLetter: String, val displayName: String) {
    PAWN(1, "", "Pawn"),
    KNIGHT(3, "N", "Knight"),
    BISHOP(3, "B", "Bishop"),
    ROOK(5, "R", "Rook"),
    QUEEN(9, "Q", "Queen"),
    KING(0, "K", "King"),
}

data class ChessPiece(
    val color: PieceColor,
    val type: PieceType,
)

/**
 * 0-indexed square: rank 0 is row '1' (White back rank), rank 7 is row '8' (Black back rank).
 * file 0 is 'a', file 7 is 'h'.
 */
data class Square(val rank: Int, val file: Int) {
    val index: Int get() = rank * 8 + file
    val isValid: Boolean get() = rank in 0..7 && file in 0..7
    val isLightSquare: Boolean get() = (rank + file) % 2 != 0

    fun toAlgebraic(): String {
        val fileChar = ('a' + file)
        val rankChar = ('1' + rank)
        return "$fileChar$rankChar"
    }

    companion object {
        fun fromIndex(index: Int): Square = Square(index / 8, index % 8)

        fun fromAlgebraic(coord: String): Square? {
            if (coord.length != 2) return null
            val file = coord[0] - 'a'
            val rank = coord[1] - '1'
            val sq = Square(rank, file)
            return if (sq.isValid) sq else null
        }
    }
}

data class CastlingRights(
    val whiteKingSide: Boolean = true,
    val whiteQueenSide: Boolean = true,
    val blackKingSide: Boolean = true,
    val blackQueenSide: Boolean = true,
) {
    fun fenKey(): String = buildString {
        if (whiteKingSide) append('K')
        if (whiteQueenSide) append('Q')
        if (blackKingSide) append('k')
        if (blackQueenSide) append('q')
        if (isEmpty()) append('-')
    }
}

data class ChessMove(
    val from: Square,
    val to: Square,
    val promotion: PieceType? = null,
    val isEnPassant: Boolean = false,
    val isCastleKingSide: Boolean = false,
    val isCastleQueenSide: Boolean = false,
)

data class MoveRecord(
    val move: ChessMove,
    val san: String,
    val movedPiece: ChessPiece,
    val capturedPiece: ChessPiece?,
    val resultingPositionKey: String,
)

enum class GameStatus {
    IN_PROGRESS,
    CHECK,
    CHECKMATE,
    STALEMATE,
    DRAW_INSUFFICIENT_MATERIAL,
    DRAW_THREEFOLD_REPETITION,
    DRAW_FIFTY_MOVE,
    TIMEOUT,
    RESIGNED,
    DRAW_AGREED;

    val isTerminal: Boolean
        get() = this != IN_PROGRESS && this != CHECK
}

enum class GameMode(val label: String) {
    VS_AI("vs Engine"),
    PASS_AND_PLAY("Pass & Play"),
}

enum class AiDifficulty(val label: String, val subtitle: String, val searchDepth: Int, val eloLabel: String) {
    NOVICE("Apprentice", "Forgiving tactical play", 1, "~900"),
    CLUB("Club Master", "Balanced positional challenge", 2, "~1450"),
    MASTER("Grandmaster", "Sharp calculation & traps", 3, "~1850"),
}

enum class PlayerSideChoice(val label: String) {
    WHITE("White"),
    RANDOM("Random"),
    BLACK("Black"),
}

enum class TimeControl(val label: String, val initialMillis: Long, val incrementMillis: Long) {
    UNTIMED("Untimed", 0L, 0L),
    BULLET_3_2("3 + 2", 3 * 60_000L, 2_000L),
    BLITZ_5_0("5 + 0", 5 * 60_000L, 0L),
    RAPID_10_0("10 + 0", 10 * 60_000L, 0L),
}

enum class BoardTheme(val label: String, val palette: BoardPalette) {
    EMERALD("Tournament", EmeraldBoardPalette),
    WALNUT("Walnut", WalnutBoardPalette),
    SLATE("Midnight", SlateBoardPalette),
    MARBLE("Marble", MarbleBoardPalette),
}
