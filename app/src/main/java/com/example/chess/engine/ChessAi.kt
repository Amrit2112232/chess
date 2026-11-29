package com.example.chess.engine

import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

object ChessAi {

    private const val INF = 1_000_000
    private const val MATE_SCORE = 500_000

    private val pawnPst = intArrayOf(
         0,  0,  0,  0,  0,  0,  0,  0,
         5, 10, 10,-20,-20, 10, 10,  5,
         5, -5,-10,  0,  0,-10, -5,  5,
         0,  0,  0, 22, 22,  0,  0,  0,
         5,  5, 12, 28, 28, 12,  5,  5,
        12, 12, 20, 32, 32, 20, 12, 12,
        50, 50, 50, 50, 50, 50, 50, 50,
         0,  0,  0,  0,  0,  0,  0,  0,
    )

    private val knightPst = intArrayOf(
        -50,-40,-30,-30,-30,-30,-40,-50,
        -40,-20,  0,  5,  5,  0,-20,-40,
        -30,  5, 12, 16, 16, 12,  5,-30,
        -30,  0, 16, 22, 22, 16,  0,-30,
        -30,  5, 16, 22, 22, 16,  5,-30,
        -30,  0, 12, 16, 16, 12,  0,-30,
        -40,-20,  0,  0,  0,  0,-20,-40,
        -50,-40,-30,-30,-30,-30,-40,-50,
    )

    private val bishopPst = intArrayOf(
        -20,-10,-10,-10,-10,-10,-10,-20,
        -10,  5,  0,  0,  0,  0,  5,-10,
        -10, 10, 10, 12, 12, 10, 10,-10,
        -10,  0, 12, 14, 14, 12,  0,-10,
        -10,  5, 10, 14, 14, 10,  5,-10,
        -10, 10, 10, 10, 10, 10, 10,-10,
        -10,  5,  0,  0,  0,  0,  5,-10,
        -20,-10,-10,-10,-10,-10,-10,-20,
    )

    private val rookPst = intArrayOf(
         0,  0,  5, 10, 10,  5,  0,  0,
        -5,  0,  0,  0,  0,  0,  0, -5,
        -5,  0,  0,  0,  0,  0,  0, -5,
        -5,  0,  0,  0,  0,  0,  0, -5,
        -5,  0,  0,  0,  0,  0,  0, -5,
        -5,  0,  0,  0,  0,  0,  0, -5,
         5, 12, 12, 12, 12, 12, 12,  5,
         0,  0,  0,  0,  0,  0,  0,  0,
    )

    private val queenPst = intArrayOf(
        -20,-10,-10, -5, -5,-10,-10,-20,
        -10,  0,  5,  0,  0,  0,  0,-10,
        -10,  5,  5,  5,  5,  5,  0,-10,
          0,  0,  5,  5,  5,  5,  0, -5,
         -5,  0,  5,  5,  5,  5,  0, -5,
        -10,  0,  5,  5,  5,  5,  0,-10,
        -10,  0,  0,  0,  0,  0,  0,-10,
        -20,-10,-10, -5, -5,-10,-10,-20,
    )

    private val kingMidPst = intArrayOf(
         20, 30, 10,  0,  0, 10, 30, 20,
         20, 20,  0,  0,  0,  0, 20, 20,
        -10,-20,-20,-20,-20,-20,-20,-10,
        -20,-30,-30,-40,-40,-30,-30,-20,
        -30,-40,-40,-50,-50,-40,-40,-30,
        -30,-40,-40,-50,-50,-40,-40,-30,
        -30,-40,-40,-50,-50,-40,-40,-30,
        -30,-40,-40,-50,-50,-40,-40,-30,
    )

    fun chooseBestMove(
        position: ChessPosition,
        difficulty: AiDifficulty,
        random: Random = Random.Default,
    ): ChessMove? {
        val legal = ChessEngine.legalMoves(position)
        if (legal.isEmpty()) return null
        if (legal.size == 1) return legal.first()

        val ordered = orderMoves(position, legal)
        val depth = difficulty.searchDepth
        val maximizing = position.activeColor == PieceColor.WHITE

        val scoredMoves = ordered.map { move ->
            val next = ChessEngine.applyMoveUnchecked(position, move)
            val score = alphabeta(
                position = next,
                depth = depth - 1,
                alpha = -INF,
                beta = INF,
                maximizingWhite = !maximizing,
                ply = 1,
            )
            move to score
        }

        val sorted = if (maximizing) {
            scoredMoves.sortedByDescending { it.second }
        } else {
            scoredMoves.sortedBy { it.second }
        }

        return when (difficulty) {
            AiDifficulty.NOVICE -> {
                // Occasionally pick among top 3 non-blunder moves for forgiving play
                val bestScore = sorted.first().second
                val pool = sorted.take(3).filter {
                    if (maximizing) it.second >= bestScore - 150 else it.second <= bestScore + 150
                }
                pool[random.nextInt(pool.size)].first
            }
            AiDifficulty.CLUB -> {
                val bestScore = sorted.first().second
                val ties = sorted.filter {
                    if (maximizing) it.second >= bestScore - 12 else it.second <= bestScore + 12
                }
                ties[random.nextInt(ties.size)].first
            }
            AiDifficulty.MASTER -> {
                val bestScore = sorted.first().second
                val ties = sorted.filter { it.second == bestScore }
                ties[random.nextInt(ties.size)].first
            }
        }
    }

    private fun alphabeta(
        position: ChessPosition,
        depth: Int,
        alpha: Int,
        beta: Int,
        maximizingWhite: Boolean,
        ply: Int,
    ): Int {
        val legal = ChessEngine.legalMoves(position)
        if (legal.isEmpty()) {
            return if (ChessEngine.isInCheck(position, position.activeColor)) {
                if (position.activeColor == PieceColor.WHITE) -MATE_SCORE + ply else MATE_SCORE - ply
            } else {
                0 // Stalemate
            }
        }
        if (position.halfMoveClock >= 100 || ChessEngine.isInsufficientMaterial(position)) {
            return 0
        }
        if (depth <= 0) {
            return quiescence(position, alpha, beta, maximizingWhite, 2)
        }

        val ordered = orderMoves(position, legal)
        var a = alpha
        var b = beta

        if (maximizingWhite) {
            var best = -INF
            for (move in ordered) {
                val next = ChessEngine.applyMoveUnchecked(position, move)
                val eval = alphabeta(next, depth - 1, a, b, false, ply + 1)
                best = max(best, eval)
                a = max(a, eval)
                if (b <= a) break
            }
            return best
        } else {
            var best = INF
            for (move in ordered) {
                val next = ChessEngine.applyMoveUnchecked(position, move)
                val eval = alphabeta(next, depth - 1, a, b, true, ply + 1)
                best = min(best, eval)
                b = min(b, eval)
                if (b <= a) break
            }
            return best
        }
    }

    /**
     * Shallow capture-only quiescence search to prevent horizon-effect blunders.
     */
    private fun quiescence(
        position: ChessPosition,
        alpha: Int,
        beta: Int,
        maximizingWhite: Boolean,
        qDepth: Int,
    ): Int {
        val standPat = evaluatePosition(position)
        if (qDepth <= 0) return standPat

        var a = alpha
        var b = beta
        if (maximizingWhite) {
            if (standPat >= b) return b
            if (a < standPat) a = standPat
        } else {
            if (standPat <= a) return a
            if (b > standPat) b = standPat
        }

        val captures = ChessEngine.legalMoves(position).filter { move ->
            position.pieceAt(move.to) != null || move.isEnPassant || move.promotion != null
        }
        if (captures.isEmpty()) return standPat

        val ordered = orderMoves(position, captures)
        if (maximizingWhite) {
            var best = standPat
            for (move in ordered) {
                val next = ChessEngine.applyMoveUnchecked(position, move)
                val score = quiescence(next, a, b, false, qDepth - 1)
                best = max(best, score)
                a = max(a, best)
                if (a >= b) break
            }
            return best
        } else {
            var best = standPat
            for (move in ordered) {
                val next = ChessEngine.applyMoveUnchecked(position, move)
                val score = quiescence(next, a, b, true, qDepth - 1)
                best = min(best, score)
                b = min(b, best)
                if (a >= b) break
            }
            return best
        }
    }

    private fun orderMoves(position: ChessPosition, moves: List<ChessMove>): List<ChessMove> {
        return moves.sortedByDescending { move ->
            var score = 0
            val attacker = position.pieceAt(move.from)
            val victim = position.pieceAt(move.to)
            if (victim != null) {
                score += 1000 + pieceBaseValue(victim.type) * 10 - pieceBaseValue(attacker?.type ?: PieceType.PAWN)
            } else if (move.isEnPassant) {
                score += 1050
            }
            if (move.promotion != null) {
                score += pieceBaseValue(move.promotion) * 10
            }
            if (move.isCastleKingSide || move.isCastleQueenSide) {
                score += 65
            }
            // Slight central bias
            if (move.to.rank in 3..4 && move.to.file in 3..4) {
                score += 18
            }
            score
        }
    }

    private fun evaluatePosition(position: ChessPosition): Int {
        var score = 0
        for (i in 0..63) {
            val p = position.board[i] ?: continue
            val rank = i / 8
            val file = i % 8
            val pstIndex = if (p.color == PieceColor.WHITE) {
                rank * 8 + file
            } else {
                (7 - rank) * 8 + file
            }

            val base = pieceBaseValue(p.type)
            val positional = when (p.type) {
                PieceType.PAWN -> pawnPst[pstIndex]
                PieceType.KNIGHT -> knightPst[pstIndex]
                PieceType.BISHOP -> bishopPst[pstIndex]
                PieceType.ROOK -> rookPst[pstIndex]
                PieceType.QUEEN -> queenPst[pstIndex]
                PieceType.KING -> kingMidPst[pstIndex]
            }

            val pieceScore = base + positional
            if (p.color == PieceColor.WHITE) score += pieceScore else score -= pieceScore
        }
        return score
    }

    private fun pieceBaseValue(type: PieceType): Int = when (type) {
        PieceType.PAWN -> 100
        PieceType.KNIGHT -> 320
        PieceType.BISHOP -> 335
        PieceType.ROOK -> 500
        PieceType.QUEEN -> 900
        PieceType.KING -> 20000
    }
}
