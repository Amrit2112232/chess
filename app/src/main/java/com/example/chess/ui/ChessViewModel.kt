package com.example.chess.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.chess.data.ChessPreferencesRepository
import com.example.chess.data.UserPreferences
import com.example.chess.engine.AiDifficulty
import com.example.chess.engine.BoardTheme
import com.example.chess.engine.ChessAi
import com.example.chess.engine.ChessEngine
import com.example.chess.engine.ChessMove
import com.example.chess.engine.ChessPiece
import com.example.chess.engine.ChessPosition
import com.example.chess.engine.GameMode
import com.example.chess.engine.GameStatus
import com.example.chess.engine.MoveRecord
import com.example.chess.engine.PieceColor
import com.example.chess.engine.PieceType
import com.example.chess.engine.PlayerSideChoice
import com.example.chess.engine.Square
import com.example.chess.engine.TimeControl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

enum class HapticCue {
    MOVE,
    CAPTURE,
    CHECK,
    GAME_OVER,
}

data class ChessUiState(
    val position: ChessPosition = ChessPosition.initial(),
    val positionHistory: List<ChessPosition> = listOf(ChessPosition.initial()),
    val moveHistory: List<MoveRecord> = emptyList(),
    val repetitionCounts: Map<String, Int> = mapOf(ChessPosition.initial().repetitionKey() to 1),
    val status: GameStatus = GameStatus.IN_PROGRESS,
    val winner: PieceColor? = null,
    val gameMode: GameMode = GameMode.VS_AI,
    val aiDifficulty: AiDifficulty = AiDifficulty.CLUB,
    val humanSide: PieceColor = PieceColor.WHITE,
    val timeControl: TimeControl = TimeControl.RAPID_10_0,
    val whiteTimeMillis: Long = TimeControl.RAPID_10_0.initialMillis,
    val blackTimeMillis: Long = TimeControl.RAPID_10_0.initialMillis,
    val selectedSquare: Square? = null,
    val legalMovesForSelected: List<ChessMove> = emptyList(),
    val pendingPromotion: Pair<Square, Square>? = null,
    val hintMove: ChessMove? = null,
    val isAiThinking: Boolean = false,
    val isComputingHint: Boolean = false,
    val manualFlip: Boolean = false,
    val preferences: UserPreferences = UserPreferences(),
    val showNewGameSheet: Boolean = false,
    val showSettingsSheet: Boolean = false,
    val showMoveSheet: Boolean = false,
    val showGameOverDialog: Boolean = false,
    val hapticEvent: Pair<Long, HapticCue>? = null,
) {
    val lastMove: ChessMove? get() = moveHistory.lastOrNull()?.move

    val effectiveBoardFlipped: Boolean
        get() {
            val baseFlip = when {
                gameMode == GameMode.VS_AI && humanSide == PieceColor.BLACK -> true
                gameMode == GameMode.PASS_AND_PLAY && preferences.autoFlipPassAndPlay && position.activeColor == PieceColor.BLACK -> true
                else -> false
            }
            return if (manualFlip) !baseFlip else baseFlip
        }

    val capturedByWhite: List<ChessPiece>
        get() = moveHistory
            .mapNotNull { it.capturedPiece }
            .filter { it.color == PieceColor.BLACK }
            .sortedByDescending { it.type.materialValue }

    val capturedByBlack: List<ChessPiece>
        get() = moveHistory
            .mapNotNull { it.capturedPiece }
            .filter { it.color == PieceColor.WHITE }
            .sortedByDescending { it.type.materialValue }

    val materialBalanceWhite: Int
        get() {
            var whiteScore = 0
            var blackScore = 0
            for (piece in position.board) {
                if (piece != null) {
                    if (piece.color == PieceColor.WHITE) whiteScore += piece.type.materialValue
                    else blackScore += piece.type.materialValue
                }
            }
            return whiteScore - blackScore
        }

    val canUndo: Boolean
        get() = when {
            isAiThinking -> false
            gameMode == GameMode.PASS_AND_PLAY -> moveHistory.isNotEmpty()
            status.isTerminal -> moveHistory.isNotEmpty()
            else -> moveHistory.size >= 2 || (humanSide == PieceColor.BLACK && moveHistory.size >= 1)
        }
}

class ChessViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = ChessPreferencesRepository(application)

    private val _uiState = MutableStateFlow(ChessUiState())
    val uiState: StateFlow<ChessUiState> = _uiState.asStateFlow()

    private var aiJob: Job? = null
    private var hintJob: Job? = null
    private var clockJob: Job? = null

    init {
        viewModelScope.launch {
            prefsRepo.preferencesFlow.collect { prefs ->
                _uiState.update { it.copy(preferences = prefs) }
            }
        }
    }

    fun startNewGame(
        mode: GameMode,
        difficulty: AiDifficulty,
        sideChoice: PlayerSideChoice,
        timeControl: TimeControl,
    ) {
        aiJob?.cancel()
        hintJob?.cancel()
        clockJob?.cancel()

        val resolvedSide = when (sideChoice) {
            PlayerSideChoice.WHITE -> PieceColor.WHITE
            PlayerSideChoice.BLACK -> PieceColor.BLACK
            PlayerSideChoice.RANDOM -> if (Random.nextBoolean()) PieceColor.WHITE else PieceColor.BLACK
        }

        val initialPos = ChessPosition.initial()
        _uiState.update { state ->
            state.copy(
                position = initialPos,
                positionHistory = listOf(initialPos),
                moveHistory = emptyList(),
                repetitionCounts = mapOf(initialPos.repetitionKey() to 1),
                status = GameStatus.IN_PROGRESS,
                winner = null,
                gameMode = mode,
                aiDifficulty = difficulty,
                humanSide = resolvedSide,
                timeControl = timeControl,
                whiteTimeMillis = timeControl.initialMillis,
                blackTimeMillis = timeControl.initialMillis,
                selectedSquare = null,
                legalMovesForSelected = emptyList(),
                pendingPromotion = null,
                hintMove = null,
                isAiThinking = false,
                isComputingHint = false,
                manualFlip = false,
                showNewGameSheet = false,
                showGameOverDialog = false,
            )
        }

        if (mode == GameMode.VS_AI && resolvedSide == PieceColor.BLACK) {
            triggerAiTurn()
        }
    }

    fun rematch() {
        val current = _uiState.value
        val sideChoice = if (current.humanSide == PieceColor.WHITE) {
            PlayerSideChoice.BLACK
        } else {
            PlayerSideChoice.WHITE
        }
        startNewGame(
            mode = current.gameMode,
            difficulty = current.aiDifficulty,
            sideChoice = if (current.gameMode == GameMode.VS_AI) sideChoice else PlayerSideChoice.WHITE,
            timeControl = current.timeControl,
        )
    }

    fun onSquareTapped(square: Square) {
        val state = _uiState.value
        if (state.status.isTerminal || state.isAiThinking || state.pendingPromotion != null) return
        if (state.gameMode == GameMode.VS_AI && state.position.activeColor != state.humanSide) return

        val selected = state.selectedSquare
        val pieceAtTarget = state.position.pieceAt(square)

        if (selected != null) {
            if (selected == square) {
                clearSelection()
                return
            }
            val matchingMoves = state.legalMovesForSelected.filter { it.to == square }
            if (matchingMoves.isNotEmpty()) {
                if (matchingMoves.size > 1 && matchingMoves.any { it.promotion != null }) {
                    _uiState.update { it.copy(pendingPromotion = selected to square) }
                } else {
                    executeMove(matchingMoves.first())
                }
                return
            }
        }

        if (pieceAtTarget != null && pieceAtTarget.color == state.position.activeColor) {
            val moves = ChessEngine.legalMovesFrom(state.position, square)
            _uiState.update {
                it.copy(
                    selectedSquare = square,
                    legalMovesForSelected = moves,
                )
            }
        } else {
            clearSelection()
        }
    }

    fun onPieceDropped(from: Square, to: Square) {
        val state = _uiState.value
        if (state.status.isTerminal || state.isAiThinking || state.pendingPromotion != null) return
        if (state.gameMode == GameMode.VS_AI && state.position.activeColor != state.humanSide) return

        val moves = ChessEngine.legalMovesFrom(state.position, from).filter { it.to == to }
        if (moves.isEmpty()) {
            clearSelection()
            return
        }
        if (moves.size > 1 && moves.any { it.promotion != null }) {
            _uiState.update {
                it.copy(
                    selectedSquare = from,
                    legalMovesForSelected = ChessEngine.legalMovesFrom(state.position, from),
                    pendingPromotion = from to to,
                )
            }
        } else {
            executeMove(moves.first())
        }
    }

    fun onPromotionSelected(pieceType: PieceType) {
        val state = _uiState.value
        val (from, to) = state.pendingPromotion ?: return
        val move = ChessEngine.legalMovesFrom(state.position, from)
            .firstOrNull { it.to == to && it.promotion == pieceType } ?: return
        executeMove(move)
    }

    fun dismissPromotion() {
        _uiState.update { it.copy(pendingPromotion = null) }
    }

    private fun executeMove(move: ChessMove) {
        hintJob?.cancel()
        val state = _uiState.value
        val allLegal = ChessEngine.legalMoves(state.position)
        val (nextPos, record) = ChessEngine.applyMove(state.position, move, allLegal)

        val newRepCounts = state.repetitionCounts.toMutableMap()
        newRepCounts[record.resultingPositionKey] = (newRepCounts[record.resultingPositionKey] ?: 0) + 1

        val newStatus = ChessEngine.evaluateStatus(nextPos, newRepCounts)
        val winner = when (newStatus) {
            GameStatus.CHECKMATE -> state.position.activeColor
            else -> null
        }

        // Apply Fischer increment to the player who just moved (after first full move or any move)
        val inc = state.timeControl.incrementMillis
        val newWhiteTime = if (state.timeControl != TimeControl.UNTIMED &&
            state.position.activeColor == PieceColor.WHITE &&
            state.moveHistory.isNotEmpty()
        ) {
            state.whiteTimeMillis + inc
        } else {
            state.whiteTimeMillis
        }
        val newBlackTime = if (state.timeControl != TimeControl.UNTIMED &&
            state.position.activeColor == PieceColor.BLACK
        ) {
            state.blackTimeMillis + inc
        } else {
            state.blackTimeMillis
        }

        val cue = when {
            newStatus.isTerminal -> HapticCue.GAME_OVER
            newStatus == GameStatus.CHECK -> HapticCue.CHECK
            record.capturedPiece != null -> HapticCue.CAPTURE
            else -> HapticCue.MOVE
        }

        _uiState.update {
            it.copy(
                position = nextPos,
                positionHistory = it.positionHistory + nextPos,
                moveHistory = it.moveHistory + record,
                repetitionCounts = newRepCounts,
                status = newStatus,
                winner = winner,
                whiteTimeMillis = newWhiteTime,
                blackTimeMillis = newBlackTime,
                selectedSquare = null,
                legalMovesForSelected = emptyList(),
                pendingPromotion = null,
                hintMove = null,
                isComputingHint = false,
                showGameOverDialog = newStatus.isTerminal,
                hapticEvent = System.nanoTime() to cue,
            )
        }

        if (newStatus.isTerminal) {
            clockJob?.cancel()
        } else {
            ensureClockRunning()
            if (state.gameMode == GameMode.VS_AI && nextPos.activeColor != state.humanSide) {
                triggerAiTurn()
            }
        }
    }

    private fun triggerAiTurn() {
        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            _uiState.update { it.copy(isAiThinking = true) }
            val snapshot = _uiState.value
            val startMs = System.currentTimeMillis()
            val move = withContext(Dispatchers.Default) {
                ChessAi.chooseBestMove(snapshot.position, snapshot.aiDifficulty)
            }
            // Brief natural cadence so pieces don't teleport instantaneously on Depth 1
            val elapsed = System.currentTimeMillis() - startMs
            if (elapsed < 340L) {
                delay(340L - elapsed)
            }
            _uiState.update { it.copy(isAiThinking = false) }
            if (move != null && !_uiState.value.status.isTerminal) {
                executeMove(move)
            }
        }
    }

    private fun ensureClockRunning() {
        val state = _uiState.value
        if (state.timeControl == TimeControl.UNTIMED || state.moveHistory.isEmpty() || state.status.isTerminal) {
            return
        }
        if (clockJob?.isActive == true) return

        clockJob = viewModelScope.launch {
            var lastTick = System.currentTimeMillis()
            while (true) {
                delay(100L)
                val now = System.currentTimeMillis()
                val delta = now - lastTick
                lastTick = now

                val current = _uiState.value
                if (current.status.isTerminal || current.timeControl == TimeControl.UNTIMED) break

                val active = current.position.activeColor
                val updatedWhite = if (active == PieceColor.WHITE) (current.whiteTimeMillis - delta).coerceAtLeast(0L) else current.whiteTimeMillis
                val updatedBlack = if (active == PieceColor.BLACK) (current.blackTimeMillis - delta).coerceAtLeast(0L) else current.blackTimeMillis

                if (updatedWhite == 0L || updatedBlack == 0L) {
                    aiJob?.cancel()
                    val timeoutWinner = if (updatedWhite == 0L) PieceColor.BLACK else PieceColor.WHITE
                    _uiState.update {
                        it.copy(
                            whiteTimeMillis = updatedWhite,
                            blackTimeMillis = updatedBlack,
                            status = GameStatus.TIMEOUT,
                            winner = timeoutWinner,
                            isAiThinking = false,
                            showGameOverDialog = true,
                            hapticEvent = System.nanoTime() to HapticCue.GAME_OVER,
                        )
                    }
                    break
                } else {
                    _uiState.update {
                        it.copy(
                            whiteTimeMillis = updatedWhite,
                            blackTimeMillis = updatedBlack,
                        )
                    }
                }
            }
        }
    }

    fun undoMove() {
        aiJob?.cancel()
        hintJob?.cancel()
        val state = _uiState.value
        if (!state.canUndo) return

        val stepsBack = if (state.gameMode == GameMode.VS_AI) {
            if (state.status.isTerminal && state.position.activeColor != state.humanSide) 1 else 2
        } else {
            1
        }
        val actualSteps = stepsBack.coerceAtMost(state.moveHistory.size)
        if (actualSteps <= 0) return

        val newMoves = state.moveHistory.dropLast(actualSteps)
        val newPositions = state.positionHistory.dropLast(actualSteps)
        val restoredPos = newPositions.last()

        val rebuiltReps = mutableMapOf<String, Int>()
        for (pos in newPositions) {
            val k = pos.repetitionKey()
            rebuiltReps[k] = (rebuiltReps[k] ?: 0) + 1
        }

        val restoredStatus = ChessEngine.evaluateStatus(restoredPos, rebuiltReps)

        _uiState.update {
            it.copy(
                position = restoredPos,
                positionHistory = newPositions,
                moveHistory = newMoves,
                repetitionCounts = rebuiltReps,
                status = restoredStatus,
                winner = null,
                selectedSquare = null,
                legalMovesForSelected = emptyList(),
                pendingPromotion = null,
                hintMove = null,
                isAiThinking = false,
                showGameOverDialog = false,
            )
        }
    }

    fun requestHint() {
        val state = _uiState.value
        if (state.status.isTerminal || state.isAiThinking || state.isComputingHint) return
        if (state.gameMode == GameMode.VS_AI && state.position.activeColor != state.humanSide) return

        hintJob?.cancel()
        hintJob = viewModelScope.launch {
            _uiState.update { it.copy(isComputingHint = true) }
            val best = withContext(Dispatchers.Default) {
                ChessAi.chooseBestMove(state.position, AiDifficulty.MASTER)
            }
            _uiState.update {
                it.copy(
                    hintMove = best,
                    isComputingHint = false,
                )
            }
        }
    }

    fun toggleBoardFlip() {
        _uiState.update { it.copy(manualFlip = !it.manualFlip) }
    }

    fun resignGame() {
        val state = _uiState.value
        if (state.status.isTerminal) return
        aiJob?.cancel()
        clockJob?.cancel()
        val loser = if (state.gameMode == GameMode.VS_AI) state.humanSide else state.position.activeColor
        _uiState.update {
            it.copy(
                status = GameStatus.RESIGNED,
                winner = loser.opposite(),
                isAiThinking = false,
                showGameOverDialog = true,
                hapticEvent = System.nanoTime() to HapticCue.GAME_OVER,
            )
        }
    }

    fun agreeDraw() {
        val state = _uiState.value
        if (state.status.isTerminal) return
        aiJob?.cancel()
        clockJob?.cancel()
        _uiState.update {
            it.copy(
                status = GameStatus.DRAW_AGREED,
                winner = null,
                isAiThinking = false,
                showGameOverDialog = true,
                hapticEvent = System.nanoTime() to HapticCue.GAME_OVER,
            )
        }
    }

    fun setShowNewGameSheet(show: Boolean) {
        _uiState.update { it.copy(showNewGameSheet = show) }
    }

    fun setShowSettingsSheet(show: Boolean) {
        _uiState.update { it.copy(showSettingsSheet = show) }
    }

    fun setShowMoveSheet(show: Boolean) {
        _uiState.update { it.copy(showMoveSheet = show) }
    }

    fun dismissGameOverDialog() {
        _uiState.update { it.copy(showGameOverDialog = false) }
    }

    fun setBoardTheme(theme: BoardTheme) {
        viewModelScope.launch { prefsRepo.setBoardTheme(theme) }
    }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setDarkTheme(enabled) }
    }

    fun setShowCoordinates(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setShowCoordinates(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setHapticsEnabled(enabled) }
    }

    fun setAutoFlipPassAndPlay(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setAutoFlipPassAndPlay(enabled) }
    }

    private fun clearSelection() {
        _uiState.update {
            it.copy(
                selectedSquare = null,
                legalMovesForSelected = emptyList(),
            )
        }
    }
}
