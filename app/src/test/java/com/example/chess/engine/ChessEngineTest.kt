package com.example.chess.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChessEngineTest {

    private fun playSanSequence(vararg moves: Pair<String, String>): Pair<ChessPosition, List<MoveRecord>> {
        var pos = ChessPosition.initial()
        val history = mutableListOf<MoveRecord>()
        for ((fromStr, toStr) in moves) {
            val from = Square.fromAlgebraic(fromStr)!!
            val to = Square.fromAlgebraic(toStr)!!
            val legal = ChessEngine.legalMovesFrom(pos, from)
            val move = legal.firstOrNull { it.to == to }
                ?: error("Illegal move $fromStr->$toStr in test")
            val (nextPos, rec) = ChessEngine.applyMove(pos, move)
            pos = nextPos
            history.add(rec)
        }
        return pos to history
    }

    @Test
    fun `initial position has 20 legal moves`() {
        val pos = ChessPosition.initial()
        val moves = ChessEngine.legalMoves(pos)
        assertEquals(20, moves.size)
    }

    @Test
    fun `scholars mate results in checkmate with hash SAN`() {
        val (pos, history) = playSanSequence(
            "e2" to "e4",
            "e7" to "e5",
            "f1" to "c4",
            "b8" to "c6",
            "d1" to "h5",
            "g8" to "f6",
            "h5" to "f7",
        )
        assertEquals("Qxf7#", history.last().san)
        val status = ChessEngine.evaluateStatus(pos, mapOf(pos.repetitionKey() to 1))
        assertEquals(GameStatus.CHECKMATE, status)
    }

    @Test
    fun `en passant capture is legal immediately after double pawn push`() {
        val (pos, _) = playSanSequence(
            "e2" to "e4",
            "a7" to "a6",
            "e4" to "e5",
            "d7" to "d5",
        )
        val e5 = Square.fromAlgebraic("e5")!!
        val d6 = Square.fromAlgebraic("d6")!!
        val epMove = ChessEngine.legalMovesFrom(pos, e5).firstOrNull { it.to == d6 }
        assertNotNull(epMove)
        assertTrue(epMove!!.isEnPassant)

        val (afterEp, rec) = ChessEngine.applyMove(pos, epMove)
        assertEquals("exd6", rec.san)
        assertEquals(null, afterEp.pieceAt(Square.fromAlgebraic("d5")!!))
    }

    @Test
    fun `kingside castling is allowed when path clear and not attacked`() {
        val (pos, _) = playSanSequence(
            "e2" to "e4",
            "e7" to "e5",
            "g1" to "f3",
            "b8" to "c6",
            "f1" to "c4",
            "g8" to "f6",
        )
        val e1 = Square.fromAlgebraic("e1")!!
        val g1 = Square.fromAlgebraic("g1")!!
        val castleMove = ChessEngine.legalMovesFrom(pos, e1).firstOrNull { it.to == g1 }
        assertNotNull(castleMove)
        assertTrue(castleMove!!.isCastleKingSide)

        val (afterCastle, rec) = ChessEngine.applyMove(pos, castleMove)
        assertEquals("O-O", rec.san)
        assertEquals(PieceType.ROOK, afterCastle.pieceAt(Square.fromAlgebraic("f1")!!)?.type)
    }

    @Test
    fun `castling is blocked when king would pass through attacked square`() {
        val board = MutableList<ChessPiece?>(64) { null }
        board[Square.fromAlgebraic("e1")!!.index] = ChessPiece(PieceColor.WHITE, PieceType.KING)
        board[Square.fromAlgebraic("h1")!!.index] = ChessPiece(PieceColor.WHITE, PieceType.ROOK)
        board[Square.fromAlgebraic("f8")!!.index] = ChessPiece(PieceColor.BLACK, PieceType.ROOK)
        board[Square.fromAlgebraic("e8")!!.index] = ChessPiece(PieceColor.BLACK, PieceType.KING)

        val pos = ChessPosition(
            board = board,
            activeColor = PieceColor.WHITE,
            castlingRights = CastlingRights(whiteKingSide = true, whiteQueenSide = false, blackKingSide = false, blackQueenSide = false),
            enPassantTarget = null,
            halfMoveClock = 0,
            fullMoveNumber = 1,
        )
        val e1 = Square.fromAlgebraic("e1")!!
        val g1 = Square.fromAlgebraic("g1")!!
        val legal = ChessEngine.legalMovesFrom(pos, e1)
        assertFalse(legal.any { it.to == g1 })
    }

    @Test
    fun `pawn promotion produces 4 promotion choices and formats SAN`() {
        val board = MutableList<ChessPiece?>(64) { null }
        board[Square.fromAlgebraic("h7")!!.index] = ChessPiece(PieceColor.BLACK, PieceType.KING)
        board[Square.fromAlgebraic("e1")!!.index] = ChessPiece(PieceColor.WHITE, PieceType.KING)
        board[Square.fromAlgebraic("c7")!!.index] = ChessPiece(PieceColor.WHITE, PieceType.PAWN)

        val pos = ChessPosition(
            board = board,
            activeColor = PieceColor.WHITE,
            castlingRights = CastlingRights(false, false, false, false),
            enPassantTarget = null,
            halfMoveClock = 0,
            fullMoveNumber = 40,
        )
        val c7 = Square.fromAlgebraic("c7")!!
        val c8 = Square.fromAlgebraic("c8")!!
        val promos = ChessEngine.legalMovesFrom(pos, c7).filter { it.to == c8 }
        assertEquals(4, promos.size)

        val queenPromo = promos.first { it.promotion == PieceType.QUEEN }
        val (afterPromo, rec) = ChessEngine.applyMove(pos, queenPromo)
        assertEquals("c8=Q", rec.san)
        assertEquals(GameStatus.IN_PROGRESS, ChessEngine.evaluateStatus(afterPromo, emptyMap()))
    }

    @Test
    fun `stalemate is detected when king has no legal moves and is not in check`() {
        val board = MutableList<ChessPiece?>(64) { null }
        board[Square.fromAlgebraic("a8")!!.index] = ChessPiece(PieceColor.BLACK, PieceType.KING)
        board[Square.fromAlgebraic("c7")!!.index] = ChessPiece(PieceColor.WHITE, PieceType.QUEEN)
        board[Square.fromAlgebraic("c6")!!.index] = ChessPiece(PieceColor.WHITE, PieceType.KING)

        val pos = ChessPosition(
            board = board,
            activeColor = PieceColor.BLACK,
            castlingRights = CastlingRights(false, false, false, false),
            enPassantTarget = null,
            halfMoveClock = 0,
            fullMoveNumber = 55,
        )
        assertEquals(GameStatus.STALEMATE, ChessEngine.evaluateStatus(pos, emptyMap()))
    }

    @Test
    fun `insufficient material detects same-color bishop draw`() {
        val board = MutableList<ChessPiece?>(64) { null }
        board[Square.fromAlgebraic("e1")!!.index] = ChessPiece(PieceColor.WHITE, PieceType.KING)
        board[Square.fromAlgebraic("c1")!!.index] = ChessPiece(PieceColor.WHITE, PieceType.BISHOP) // dark square
        board[Square.fromAlgebraic("e8")!!.index] = ChessPiece(PieceColor.BLACK, PieceType.KING)
        board[Square.fromAlgebraic("f8")!!.index] = ChessPiece(PieceColor.BLACK, PieceType.BISHOP) // dark square

        val pos = ChessPosition(
            board = board,
            activeColor = PieceColor.WHITE,
            castlingRights = CastlingRights(false, false, false, false),
            enPassantTarget = null,
            halfMoveClock = 0,
            fullMoveNumber = 50,
        )
        assertTrue(ChessEngine.isInsufficientMaterial(pos))
    }

    @Test
    fun `ai finds forced mate in one`() {
        val (pos, _) = playSanSequence(
            "e2" to "e4",
            "e7" to "e5",
            "f1" to "c4",
            "b8" to "c6",
            "d1" to "h5",
            "g8" to "f6",
        )
        val best = ChessAi.chooseBestMove(pos, AiDifficulty.MASTER)
        assertNotNull(best)
        assertEquals(Square.fromAlgebraic("h5"), best!!.from)
        assertEquals(Square.fromAlgebraic("f7"), best.to)
    }
}
