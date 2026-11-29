package com.example.chess.engine

import kotlin.math.abs

data class ChessPosition(
    val board: List<ChessPiece?>,
    val activeColor: PieceColor,
    val castlingRights: CastlingRights,
    val enPassantTarget: Square?,
    val halfMoveClock: Int,
    val fullMoveNumber: Int,
) {
    fun pieceAt(square: Square): ChessPiece? =
        if (square.isValid) board[square.index] else null

    fun pieceAt(rank: Int, file: Int): ChessPiece? =
        if (rank in 0..7 && file in 0..7) board[rank * 8 + file] else null

    fun findKing(color: PieceColor): Square? {
        for (i in 0..63) {
            val p = board[i]
            if (p != null && p.color == color && p.type == PieceType.KING) {
                return Square.fromIndex(i)
            }
        }
        return null
    }

    /**
     * Canonical key for Threefold Repetition (piece placement + active color + castling + valid EP).
     */
    fun repetitionKey(): String = buildString(80) {
        for (rank in 7 downTo 0) {
            var empty = 0
            for (file in 0..7) {
                val p = board[rank * 8 + file]
                if (p == null) {
                    empty++
                } else {
                    if (empty > 0) {
                        append(empty)
                        empty = 0
                    }
                    val c = when (p.type) {
                        PieceType.PAWN -> 'p'
                        PieceType.KNIGHT -> 'n'
                        PieceType.BISHOP -> 'b'
                        PieceType.ROOK -> 'r'
                        PieceType.QUEEN -> 'q'
                        PieceType.KING -> 'k'
                    }
                    append(if (p.color == PieceColor.WHITE) c.uppercaseChar() else c)
                }
            }
            if (empty > 0) append(empty)
            if (rank > 0) append('/')
        }
        append(' ')
        append(if (activeColor == PieceColor.WHITE) 'w' else 'b')
        append(' ')
        append(castlingRights.fenKey())
        append(' ')
        val ep = enPassantTarget
        if (ep != null && hasLegalEnPassantCapture(ep)) {
            append(ep.toAlgebraic())
        } else {
            append('-')
        }
    }

    private fun hasLegalEnPassantCapture(ep: Square): Boolean {
        val pawnRank = if (activeColor == PieceColor.WHITE) ep.rank - 1 else ep.rank + 1
        for (df in intArrayOf(-1, 1)) {
            val sq = Square(pawnRank, ep.file + df)
            if (sq.isValid) {
                val p = pieceAt(sq)
                if (p != null && p.color == activeColor && p.type == PieceType.PAWN) {
                    return true
                }
            }
        }
        return false
    }

    companion object {
        fun initial(): ChessPosition {
            val board = MutableList<ChessPiece?>(64) { null }
            val backRank = listOf(
                PieceType.ROOK,
                PieceType.KNIGHT,
                PieceType.BISHOP,
                PieceType.QUEEN,
                PieceType.KING,
                PieceType.BISHOP,
                PieceType.KNIGHT,
                PieceType.ROOK,
            )
            for (file in 0..7) {
                board[file] = ChessPiece(PieceColor.WHITE, backRank[file])
                board[8 + file] = ChessPiece(PieceColor.WHITE, PieceType.PAWN)
                board[6 * 8 + file] = ChessPiece(PieceColor.BLACK, PieceType.PAWN)
                board[7 * 8 + file] = ChessPiece(PieceColor.BLACK, backRank[file])
            }
            return ChessPosition(
                board = board,
                activeColor = PieceColor.WHITE,
                castlingRights = CastlingRights(),
                enPassantTarget = null,
                halfMoveClock = 0,
                fullMoveNumber = 1,
            )
        }
    }
}

object ChessEngine {

    private val knightOffsets = arrayOf(
        intArrayOf(-2, -1), intArrayOf(-2, 1),
        intArrayOf(-1, -2), intArrayOf(-1, 2),
        intArrayOf(1, -2), intArrayOf(1, 2),
        intArrayOf(2, -1), intArrayOf(2, 1),
    )

    private val bishopDirs = arrayOf(
        intArrayOf(-1, -1), intArrayOf(-1, 1),
        intArrayOf(1, -1), intArrayOf(1, 1),
    )

    private val rookDirs = arrayOf(
        intArrayOf(-1, 0), intArrayOf(1, 0),
        intArrayOf(0, -1), intArrayOf(0, 1),
    )

    private val kingOffsets = arrayOf(
        intArrayOf(-1, -1), intArrayOf(-1, 0), intArrayOf(-1, 1),
        intArrayOf(0, -1), intArrayOf(0, 1),
        intArrayOf(1, -1), intArrayOf(1, 0), intArrayOf(1, 1),
    )

    fun legalMoves(position: ChessPosition): List<ChessMove> {
        val pseudo = generatePseudoLegalMoves(position)
        val result = ArrayList<ChessMove>(pseudo.size)
        val us = position.activeColor
        for (move in pseudo) {
            val next = applyMoveUnchecked(position, move)
            if (!isInCheck(next, us)) {
                result.add(move)
            }
        }
        return result
    }

    fun legalMovesFrom(position: ChessPosition, square: Square): List<ChessMove> {
        val piece = position.pieceAt(square) ?: return emptyList()
        if (piece.color != position.activeColor) return emptyList()
        val pseudo = ArrayList<ChessMove>(28)
        generatePieceMoves(position, square, piece, pseudo)
        val result = ArrayList<ChessMove>(pseudo.size)
        for (move in pseudo) {
            val next = applyMoveUnchecked(position, move)
            if (!isInCheck(next, piece.color)) {
                result.add(move)
            }
        }
        return result
    }

    fun isInCheck(position: ChessPosition, color: PieceColor): Boolean {
        val kingSq = position.findKing(color) ?: return false
        return isSquareAttacked(position, kingSq, color.opposite())
    }

    fun isSquareAttacked(position: ChessPosition, target: Square, byColor: PieceColor): Boolean {
        // 1. Pawns
        val pawnAttackRank = if (byColor == PieceColor.WHITE) target.rank - 1 else target.rank + 1
        if (pawnAttackRank in 0..7) {
            for (df in intArrayOf(-1, 1)) {
                val f = target.file + df
                if (f in 0..7) {
                    val p = position.pieceAt(pawnAttackRank, f)
                    if (p != null && p.color == byColor && p.type == PieceType.PAWN) return true
                }
            }
        }

        // 2. Knights
        for (offset in knightOffsets) {
            val r = target.rank + offset[0]
            val f = target.file + offset[1]
            if (r in 0..7 && f in 0..7) {
                val p = position.pieceAt(r, f)
                if (p != null && p.color == byColor && p.type == PieceType.KNIGHT) return true
            }
        }

        // 3. King
        for (offset in kingOffsets) {
            val r = target.rank + offset[0]
            val f = target.file + offset[1]
            if (r in 0..7 && f in 0..7) {
                val p = position.pieceAt(r, f)
                if (p != null && p.color == byColor && p.type == PieceType.KING) return true
            }
        }

        // 4. Bishops / Queens (diagonals)
        for (dir in bishopDirs) {
            var r = target.rank + dir[0]
            var f = target.file + dir[1]
            while (r in 0..7 && f in 0..7) {
                val p = position.pieceAt(r, f)
                if (p != null) {
                    if (p.color == byColor && (p.type == PieceType.BISHOP || p.type == PieceType.QUEEN)) {
                        return true
                    }
                    break
                }
                r += dir[0]
                f += dir[1]
            }
        }

        // 5. Rooks / Queens (orthogonals)
        for (dir in rookDirs) {
            var r = target.rank + dir[0]
            var f = target.file + dir[1]
            while (r in 0..7 && f in 0..7) {
                val p = position.pieceAt(r, f)
                if (p != null) {
                    if (p.color == byColor && (p.type == PieceType.ROOK || p.type == PieceType.QUEEN)) {
                        return true
                    }
                    break
                }
                r += dir[0]
                f += dir[1]
            }
        }

        return false
    }

    fun applyMove(
        position: ChessPosition,
        move: ChessMove,
        allLegalMoves: List<ChessMove>? = null,
    ): Pair<ChessPosition, MoveRecord> {
        val legal = allLegalMoves ?: legalMoves(position)
        val movedPiece = position.pieceAt(move.from)
            ?: error("No piece at ${move.from.toAlgebraic()}")
        val capturedPiece = if (move.isEnPassant) {
            val capRank = if (movedPiece.color == PieceColor.WHITE) move.to.rank - 1 else move.to.rank + 1
            position.pieceAt(capRank, move.to.file)
        } else {
            position.pieceAt(move.to)
        }

        val nextPos = applyMoveUnchecked(position, move)
        val nextLegal = legalMoves(nextPos)
        val opponentInCheck = isInCheck(nextPos, nextPos.activeColor)
        val isMate = opponentInCheck && nextLegal.isEmpty()

        val san = buildSan(
            position = position,
            move = move,
            movedPiece = movedPiece,
            isCapture = capturedPiece != null,
            allLegalMoves = legal,
            isCheck = opponentInCheck,
            isCheckmate = isMate,
        )

        val record = MoveRecord(
            move = move,
            san = san,
            movedPiece = movedPiece,
            capturedPiece = capturedPiece,
            resultingPositionKey = nextPos.repetitionKey(),
        )
        return nextPos to record
    }

    fun applyMoveUnchecked(position: ChessPosition, move: ChessMove): ChessPosition {
        val nextBoard = position.board.toMutableList()
        val movedPiece = nextBoard[move.from.index]
            ?: error("Missing piece on ${move.from.toAlgebraic()}")

        val targetBefore = nextBoard[move.to.index]
        nextBoard[move.from.index] = null

        val placedPiece = if (move.promotion != null) {
            ChessPiece(movedPiece.color, move.promotion)
        } else {
            movedPiece
        }
        nextBoard[move.to.index] = placedPiece

        if (move.isEnPassant) {
            val capturedRank = if (movedPiece.color == PieceColor.WHITE) move.to.rank - 1 else move.to.rank + 1
            nextBoard[capturedRank * 8 + move.to.file] = null
        } else if (move.isCastleKingSide) {
            val rank = move.from.rank
            nextBoard[rank * 8 + 7] = null
            nextBoard[rank * 8 + 5] = ChessPiece(movedPiece.color, PieceType.ROOK)
        } else if (move.isCastleQueenSide) {
            val rank = move.from.rank
            nextBoard[rank * 8 + 0] = null
            nextBoard[rank * 8 + 3] = ChessPiece(movedPiece.color, PieceType.ROOK)
        }

        // Update castling rights
        var cr = position.castlingRights
        if (movedPiece.type == PieceType.KING) {
            cr = if (movedPiece.color == PieceColor.WHITE) {
                cr.copy(whiteKingSide = false, whiteQueenSide = false)
            } else {
                cr.copy(blackKingSide = false, blackQueenSide = false)
            }
        }
        cr = revokeCornerRookRights(cr, move.from)
        cr = revokeCornerRookRights(cr, move.to)

        // Update en passant target
        val newEp = if (
            movedPiece.type == PieceType.PAWN &&
            abs(move.to.rank - move.from.rank) == 2
        ) {
            Square((move.from.rank + move.to.rank) / 2, move.from.file)
        } else {
            null
        }

        val isCapture = targetBefore != null || move.isEnPassant
        val newHalfMove = if (movedPiece.type == PieceType.PAWN || isCapture) 0 else position.halfMoveClock + 1
        val newFullMove = if (position.activeColor == PieceColor.BLACK) position.fullMoveNumber + 1 else position.fullMoveNumber

        return ChessPosition(
            board = nextBoard,
            activeColor = position.activeColor.opposite(),
            castlingRights = cr,
            enPassantTarget = newEp,
            halfMoveClock = newHalfMove,
            fullMoveNumber = newFullMove,
        )
    }

    fun evaluateStatus(
        position: ChessPosition,
        repetitionCounts: Map<String, Int>,
    ): GameStatus {
        val legal = legalMoves(position)
        val inCheck = isInCheck(position, position.activeColor)
        if (legal.isEmpty()) {
            return if (inCheck) GameStatus.CHECKMATE else GameStatus.STALEMATE
        }
        if (isInsufficientMaterial(position)) {
            return GameStatus.DRAW_INSUFFICIENT_MATERIAL
        }
        val key = position.repetitionKey()
        if ((repetitionCounts[key] ?: 0) >= 3) {
            return GameStatus.DRAW_THREEFOLD_REPETITION
        }
        if (position.halfMoveClock >= 100) {
            return GameStatus.DRAW_FIFTY_MOVE
        }
        return if (inCheck) GameStatus.CHECK else GameStatus.IN_PROGRESS
    }

    fun isInsufficientMaterial(position: ChessPosition): Boolean {
        val whiteMinors = mutableListOf<Pair<PieceType, Square>>()
        val blackMinors = mutableListOf<Pair<PieceType, Square>>()
        for (i in 0..63) {
            val p = position.board[i] ?: continue
            when (p.type) {
                PieceType.PAWN, PieceType.ROOK, PieceType.QUEEN -> return false
                PieceType.KING -> Unit
                PieceType.KNIGHT, PieceType.BISHOP -> {
                    val sq = Square.fromIndex(i)
                    if (p.color == PieceColor.WHITE) whiteMinors.add(p.type to sq)
                    else blackMinors.add(p.type to sq)
                }
            }
        }
        val total = whiteMinors.size + blackMinors.size
        if (total <= 1) return true // K vs K, K+N vs K, K+B vs K
        if (whiteMinors.size == 1 && blackMinors.size == 1) {
            val w = whiteMinors[0]
            val b = blackMinors[0]
            if (w.first == PieceType.BISHOP && b.first == PieceType.BISHOP) {
                return w.second.isLightSquare == b.second.isLightSquare
            }
        }
        return false
    }

    private fun revokeCornerRookRights(cr: CastlingRights, square: Square): CastlingRights {
        return when {
            square.rank == 0 && square.file == 0 -> cr.copy(whiteQueenSide = false)
            square.rank == 0 && square.file == 7 -> cr.copy(whiteKingSide = false)
            square.rank == 7 && square.file == 0 -> cr.copy(blackQueenSide = false)
            square.rank == 7 && square.file == 7 -> cr.copy(blackKingSide = false)
            else -> cr
        }
    }

    private fun generatePseudoLegalMoves(position: ChessPosition): List<ChessMove> {
        val moves = ArrayList<ChessMove>(48)
        for (i in 0..63) {
            val p = position.board[i] ?: continue
            if (p.color == position.activeColor) {
                generatePieceMoves(position, Square.fromIndex(i), p, moves)
            }
        }
        return moves
    }

    private fun generatePieceMoves(
        position: ChessPosition,
        from: Square,
        piece: ChessPiece,
        out: MutableList<ChessMove>,
    ) {
        when (piece.type) {
            PieceType.PAWN -> generatePawnMoves(position, from, piece.color, out)
            PieceType.KNIGHT -> generateSteppingMoves(position, from, piece.color, knightOffsets, out)
            PieceType.BISHOP -> generateSlidingMoves(position, from, piece.color, bishopDirs, out)
            PieceType.ROOK -> generateSlidingMoves(position, from, piece.color, rookDirs, out)
            PieceType.QUEEN -> {
                generateSlidingMoves(position, from, piece.color, bishopDirs, out)
                generateSlidingMoves(position, from, piece.color, rookDirs, out)
            }
            PieceType.KING -> generateKingMoves(position, from, piece.color, out)
        }
    }

    private fun generatePawnMoves(
        position: ChessPosition,
        from: Square,
        color: PieceColor,
        out: MutableList<ChessMove>,
    ) {
        val dir = if (color == PieceColor.WHITE) 1 else -1
        val startRank = if (color == PieceColor.WHITE) 1 else 6
        val promoRank = if (color == PieceColor.WHITE) 7 else 0
        val oneRank = from.rank + dir

        if (oneRank in 0..7) {
            val oneStep = Square(oneRank, from.file)
            if (position.pieceAt(oneStep) == null) {
                if (oneRank == promoRank) {
                    addPromotionMoves(from, oneStep, out)
                } else {
                    out.add(ChessMove(from, oneStep))
                    if (from.rank == startRank) {
                        val twoStep = Square(from.rank + 2 * dir, from.file)
                        if (position.pieceAt(twoStep) == null) {
                            out.add(ChessMove(from, twoStep))
                        }
                    }
                }
            }

            // Captures & En Passant
            for (df in intArrayOf(-1, 1)) {
                val capFile = from.file + df
                if (capFile !in 0..7) continue
                val target = Square(oneRank, capFile)
                val targetPiece = position.pieceAt(target)
                if (targetPiece != null && targetPiece.color != color) {
                    if (oneRank == promoRank) {
                        addPromotionMoves(from, target, out)
                    } else {
                        out.add(ChessMove(from, target))
                    }
                } else if (position.enPassantTarget == target) {
                    out.add(ChessMove(from, target, isEnPassant = true))
                }
            }
        }
    }

    private fun addPromotionMoves(from: Square, to: Square, out: MutableList<ChessMove>) {
        out.add(ChessMove(from, to, promotion = PieceType.QUEEN))
        out.add(ChessMove(from, to, promotion = PieceType.ROOK))
        out.add(ChessMove(from, to, promotion = PieceType.BISHOP))
        out.add(ChessMove(from, to, promotion = PieceType.KNIGHT))
    }

    private fun generateSteppingMoves(
        position: ChessPosition,
        from: Square,
        color: PieceColor,
        offsets: Array<IntArray>,
        out: MutableList<ChessMove>,
    ) {
        for (offset in offsets) {
            val r = from.rank + offset[0]
            val f = from.file + offset[1]
            if (r in 0..7 && f in 0..7) {
                val dest = Square(r, f)
                val occupant = position.pieceAt(dest)
                if (occupant == null || occupant.color != color) {
                    out.add(ChessMove(from, dest))
                }
            }
        }
    }

    private fun generateSlidingMoves(
        position: ChessPosition,
        from: Square,
        color: PieceColor,
        dirs: Array<IntArray>,
        out: MutableList<ChessMove>,
    ) {
        for (dir in dirs) {
            var r = from.rank + dir[0]
            var f = from.file + dir[1]
            while (r in 0..7 && f in 0..7) {
                val dest = Square(r, f)
                val occupant = position.pieceAt(dest)
                if (occupant == null) {
                    out.add(ChessMove(from, dest))
                } else {
                    if (occupant.color != color) {
                        out.add(ChessMove(from, dest))
                    }
                    break
                }
                r += dir[0]
                f += dir[1]
            }
        }
    }

    private fun generateKingMoves(
        position: ChessPosition,
        from: Square,
        color: PieceColor,
        out: MutableList<ChessMove>,
    ) {
        generateSteppingMoves(position, from, color, kingOffsets, out)

        val homeRank = if (color == PieceColor.WHITE) 0 else 7
        if (from.rank != homeRank || from.file != 4) return

        val enemy = color.opposite()
        if (isSquareAttacked(position, from, enemy)) return

        val canKingSide = if (color == PieceColor.WHITE) {
            position.castlingRights.whiteKingSide
        } else {
            position.castlingRights.blackKingSide
        }
        if (canKingSide) {
            val fSq = Square(homeRank, 5)
            val gSq = Square(homeRank, 6)
            val hSq = Square(homeRank, 7)
            val rook = position.pieceAt(hSq)
            if (rook != null && rook.color == color && rook.type == PieceType.ROOK &&
                position.pieceAt(fSq) == null &&
                position.pieceAt(gSq) == null &&
                !isSquareAttacked(position, fSq, enemy) &&
                !isSquareAttacked(position, gSq, enemy)
            ) {
                out.add(ChessMove(from, gSq, isCastleKingSide = true))
            }
        }

        val canQueenSide = if (color == PieceColor.WHITE) {
            position.castlingRights.whiteQueenSide
        } else {
            position.castlingRights.blackQueenSide
        }
        if (canQueenSide) {
            val dSq = Square(homeRank, 3)
            val cSq = Square(homeRank, 2)
            val bSq = Square(homeRank, 1)
            val aSq = Square(homeRank, 0)
            val rook = position.pieceAt(aSq)
            if (rook != null && rook.color == color && rook.type == PieceType.ROOK &&
                position.pieceAt(dSq) == null &&
                position.pieceAt(cSq) == null &&
                position.pieceAt(bSq) == null &&
                !isSquareAttacked(position, dSq, enemy) &&
                !isSquareAttacked(position, cSq, enemy)
            ) {
                out.add(ChessMove(from, cSq, isCastleQueenSide = true))
            }
        }
    }

    private fun buildSan(
        position: ChessPosition,
        move: ChessMove,
        movedPiece: ChessPiece,
        isCapture: Boolean,
        allLegalMoves: List<ChessMove>,
        isCheck: Boolean,
        isCheckmate: Boolean,
    ): String {
        val suffix = when {
            isCheckmate -> "#"
            isCheck -> "+"
            else -> ""
        }
        if (move.isCastleKingSide) return "O-O$suffix"
        if (move.isCastleQueenSide) return "O-O-O$suffix"

        return buildString {
            if (movedPiece.type == PieceType.PAWN) {
                if (isCapture) {
                    append('a' + move.from.file)
                    append('x')
                }
                append(move.to.toAlgebraic())
                if (move.promotion != null) {
                    append('=')
                    append(move.promotion.sanLetter)
                }
            } else {
                append(movedPiece.type.sanLetter)
                // Disambiguation
                val ambiguous = allLegalMoves.filter { other ->
                    other.from != move.from &&
                        other.to == move.to &&
                        position.pieceAt(other.from)?.type == movedPiece.type
                }
                if (ambiguous.isNotEmpty()) {
                    val sameFile = ambiguous.any { it.from.file == move.from.file }
                    val sameRank = ambiguous.any { it.from.rank == move.from.rank }
                    if (!sameFile) {
                        append('a' + move.from.file)
                    } else if (!sameRank) {
                        append('1' + move.from.rank)
                    } else {
                        append(move.from.toAlgebraic())
                    }
                }
                if (isCapture) append('x')
                append(move.to.toAlgebraic())
            }
            append(suffix)
        }
    }
}
