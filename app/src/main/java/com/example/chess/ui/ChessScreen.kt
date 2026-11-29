package com.example.chess.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chess.engine.GameMode
import com.example.chess.engine.GameStatus
import com.example.chess.engine.PieceColor
import com.example.chess.engine.TimeControl

@Composable
fun ChessScreen(
    state: ChessUiState,
    viewModel: ChessViewModel,
) {
    val haptic = LocalHapticFeedback.current
    var showResignConfirm by remember { mutableStateOf(false) }
    var showDrawConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(state.hapticEvent) {
        val event = state.hapticEvent ?: return@LaunchedEffect
        if (state.preferences.hapticsEnabled) {
            val type = when (event.second) {
                HapticCue.MOVE -> HapticFeedbackType.TextHandleMove
                HapticCue.CAPTURE, HapticCue.CHECK, HapticCue.GAME_OVER -> HapticFeedbackType.LongPress
            }
            haptic.performHapticFeedback(type)
        }
    }

    val flipped = state.effectiveBoardFlipped
    val topSide = if (flipped) PieceColor.WHITE else PieceColor.BLACK
    val bottomSide = topSide.opposite()

    val statusSummary = remember(state.status, state.position.activeColor, state.winner, state.isAiThinking) {
        when {
            state.status == GameStatus.CHECKMATE ->
                "Checkmate — ${if (state.winner == PieceColor.WHITE) "White" else "Black"} wins"
            state.status == GameStatus.STALEMATE -> "Draw by stalemate"
            state.status == GameStatus.DRAW_INSUFFICIENT_MATERIAL -> "Draw — insufficient material"
            state.status == GameStatus.DRAW_THREEFOLD_REPETITION -> "Draw — threefold repetition"
            state.status == GameStatus.DRAW_FIFTY_MOVE -> "Draw — 50-move rule"
            state.status == GameStatus.TIMEOUT ->
                "Time out — ${if (state.winner == PieceColor.WHITE) "White" else "Black"} wins"
            state.status == GameStatus.RESIGNED ->
                "${if (state.winner == PieceColor.WHITE) "White" else "Black"} wins by resignation"
            state.status == GameStatus.DRAW_AGREED -> "Draw agreed"
            state.isAiThinking -> "${state.aiDifficulty.label} is thinking..."
            state.status == GameStatus.CHECK ->
                "Check! ${if (state.position.activeColor == PieceColor.WHITE) "White" else "Black"} to respond"
            else ->
                "${if (state.position.activeColor == PieceColor.WHITE) "White" else "Black"} to move"
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.65f),
                        MaterialTheme.colorScheme.background,
                    ),
                ),
            ),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            val isWideLayout = maxWidth >= 680.dp && maxWidth > maxHeight * 1.05f

            if (isWideLayout) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Left: Maximized Square Chessboard
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center,
                    ) {
                        ChessBoardView(
                            position = state.position,
                            status = state.status,
                            boardTheme = state.preferences.boardTheme,
                            flipped = flipped,
                            showCoordinates = state.preferences.showCoordinates,
                            selectedSquare = state.selectedSquare,
                            legalMovesForSelected = state.legalMovesForSelected,
                            lastMove = state.lastMove,
                            hintMove = state.hintMove,
                            interactionEnabled = !state.status.isTerminal && !state.isAiThinking,
                            onSquareTapped = viewModel::onSquareTapped,
                            onPieceDropped = viewModel::onPieceDropped,
                        )
                    }

                    // Right: Match Console
                    Column(
                        modifier = Modifier
                            .widthIn(min = 290.dp, max = 380.dp)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        TopClubHeader(
                            state = state,
                            statusSummary = statusSummary,
                            onNewGameClick = { viewModel.setShowNewGameSheet(true) },
                            onSettingsClick = { viewModel.setShowSettingsSheet(true) },
                        )

                        PlayerHudSection(
                            side = topSide,
                            state = state,
                            testTag = "top_player_hud",
                        )

                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                        ) {
                            MoveHistoryPanel(
                                moves = state.moveHistory,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 8.dp),
                            )
                        }

                        PlayerHudSection(
                            side = bottomSide,
                            state = state,
                            testTag = "bottom_player_hud",
                        )

                        ActionControlDock(
                            state = state,
                            onUndo = viewModel::undoMove,
                            onHint = viewModel::requestHint,
                            onFlip = viewModel::toggleBoardFlip,
                            onResignOrRematch = {
                                if (state.status.isTerminal) viewModel.rematch()
                                else showResignConfirm = true
                            },
                            onOfferDraw = { showDrawConfirm = true },
                        )
                    }
                }
            } else {
                // Compact Portrait Layout
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 560.dp)
                        .align(Alignment.Center),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TopClubHeader(
                        state = state,
                        statusSummary = statusSummary,
                        onNewGameClick = { viewModel.setShowNewGameSheet(true) },
                        onSettingsClick = { viewModel.setShowSettingsSheet(true) },
                    )

                    PlayerHudSection(
                        side = topSide,
                        state = state,
                        testTag = "top_player_hud",
                    )

                    MoveHistoryStrip(
                        moves = state.moveHistory,
                        statusText = statusSummary,
                        onOpenFullSheet = { viewModel.setShowMoveSheet(true) },
                    )

                    // Constrained centered square board
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        ChessBoardView(
                            position = state.position,
                            status = state.status,
                            boardTheme = state.preferences.boardTheme,
                            flipped = flipped,
                            showCoordinates = state.preferences.showCoordinates,
                            selectedSquare = state.selectedSquare,
                            legalMovesForSelected = state.legalMovesForSelected,
                            lastMove = state.lastMove,
                            hintMove = state.hintMove,
                            interactionEnabled = !state.status.isTerminal && !state.isAiThinking,
                            onSquareTapped = viewModel::onSquareTapped,
                            onPieceDropped = viewModel::onPieceDropped,
                        )
                    }

                    PlayerHudSection(
                        side = bottomSide,
                        state = state,
                        testTag = "bottom_player_hud",
                    )

                    ActionControlDock(
                        state = state,
                        onUndo = viewModel::undoMove,
                        onHint = viewModel::requestHint,
                        onFlip = viewModel::toggleBoardFlip,
                        onResignOrRematch = {
                            if (state.status.isTerminal) viewModel.rematch()
                            else showResignConfirm = true
                        },
                        onOfferDraw = { showDrawConfirm = true },
                    )
                }
            }
        }
    }

    // Dialogs & Sheets
    val pendingPromo = state.pendingPromotion
    if (pendingPromo != null) {
        PromotionPickerDialog(
            color = state.position.activeColor,
            onSelect = viewModel::onPromotionSelected,
            onDismiss = viewModel::dismissPromotion,
        )
    }

    if (state.showGameOverDialog && state.status.isTerminal) {
        GameOverDialog(
            status = state.status,
            winner = state.winner,
            totalMoves = (state.moveHistory.size + 1) / 2,
            onRematch = viewModel::rematch,
            onNewSetup = {
                viewModel.dismissGameOverDialog()
                viewModel.setShowNewGameSheet(true)
            },
            onDismiss = viewModel::dismissGameOverDialog,
        )
    }

    if (state.showNewGameSheet) {
        NewGameSheet(
            currentMode = state.gameMode,
            currentDifficulty = state.aiDifficulty,
            currentTimeControl = state.timeControl,
            onStartGame = viewModel::startNewGame,
            onDismiss = { viewModel.setShowNewGameSheet(false) },
        )
    }

    if (state.showSettingsSheet) {
        CustomizeSettingsSheet(
            preferences = state.preferences,
            onSelectBoardTheme = viewModel::setBoardTheme,
            onToggleDarkTheme = viewModel::setDarkTheme,
            onToggleCoordinates = viewModel::setShowCoordinates,
            onToggleHaptics = viewModel::setHapticsEnabled,
            onToggleAutoFlip = viewModel::setAutoFlipPassAndPlay,
            onDismiss = { viewModel.setShowSettingsSheet(false) },
        )
    }

    if (state.showMoveSheet) {
        MoveScoreSheetModal(
            moves = state.moveHistory,
            onDismiss = { viewModel.setShowMoveSheet(false) },
        )
    }

    if (showResignConfirm) {
        AlertDialog(
            onDismissRequest = { showResignConfirm = false },
            title = { Text("Resign Match?") },
            text = { Text("Your opponent will be awarded the win.") },
            confirmButton = {
                Button(
                    onClick = {
                        showResignConfirm = false
                        viewModel.resignGame()
                    },
                    modifier = Modifier.testTag("confirm_resign_button"),
                ) {
                    Text("Resign")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResignConfirm = false }) {
                    Text("Keep Playing")
                }
            },
        )
    }

    if (showDrawConfirm) {
        AlertDialog(
            onDismissRequest = { showDrawConfirm = false },
            title = { Text("Agree to Draw?") },
            text = { Text("End the current Pass & Play match as a mutual draw.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDrawConfirm = false
                        viewModel.agreeDraw()
                    },
                ) {
                    Text("Agree Draw")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDrawConfirm = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun TopClubHeader(
    state: ChessUiState,
    statusSummary: String,
    onNewGameClick: () -> Unit,
    onSettingsClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Crown Chess",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (state.status == GameStatus.CHECK) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                ) {
                    val badgeText = when {
                        state.status == GameStatus.CHECK -> "CHECK"
                        state.gameMode == GameMode.VS_AI -> "${state.aiDifficulty.label} • ${state.timeControl.label}"
                        else -> "Pass & Play • ${state.timeControl.label}"
                    }
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (state.status == GameStatus.CHECK) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
            Text(
                text = statusSummary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        FilledTonalButton(
            onClick = onNewGameClick,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("new_game_button"),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("New", style = MaterialTheme.typography.labelLarge)
        }

        Spacer(modifier = Modifier.width(4.dp))

        IconButton(
            onClick = onSettingsClick,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("settings_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = "Board settings",
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun PlayerHudSection(
    side: PieceColor,
    state: ChessUiState,
    testTag: String,
) {
    val isBot = state.gameMode == GameMode.VS_AI && side != state.humanSide
    val name = when {
        state.gameMode == GameMode.PASS_AND_PLAY ->
            if (side == PieceColor.WHITE) "Player 1" else "Player 2"
        isBot -> state.aiDifficulty.label
        else -> "You"
    }
    val subtitle = when {
        state.gameMode == GameMode.PASS_AND_PLAY -> if (side == PieceColor.WHITE) "White" else "Black"
        isBot -> state.aiDifficulty.eloLabel
        else -> if (side == PieceColor.WHITE) "White" else "Black"
    }

    val captured = if (side == PieceColor.WHITE) state.capturedByWhite else state.capturedByBlack
    val balance = if (side == PieceColor.WHITE) state.materialBalanceWhite else -state.materialBalanceWhite
    val remaining = if (side == PieceColor.WHITE) state.whiteTimeMillis else state.blackTimeMillis

    PlayerHudBar(
        name = name,
        subtitle = subtitle,
        sideColor = side,
        isActiveTurn = !state.status.isTerminal && state.position.activeColor == side,
        isBot = isBot,
        isThinking = isBot && state.isAiThinking,
        capturedPieces = captured,
        materialAdvantage = balance.coerceAtLeast(0),
        timeControl = state.timeControl,
        remainingMillis = remaining,
        testTag = testTag,
    )
}

@Composable
private fun ActionControlDock(
    state: ChessUiState,
    onUndo: () -> Unit,
    onHint: () -> Unit,
    onFlip: () -> Unit,
    onResignOrRematch: () -> Unit,
    onOfferDraw: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DockActionItem(
                icon = Icons.AutoMirrored.Rounded.Undo,
                label = "Undo",
                enabled = state.canUndo,
                onClick = onUndo,
                testTag = "undo_button",
                modifier = Modifier.weight(1f),
            )
            DockActionItem(
                icon = Icons.Rounded.Lightbulb,
                label = if (state.isComputingHint) "..." else "Hint",
                enabled = !state.status.isTerminal && !state.isAiThinking && !state.isComputingHint &&
                    (state.gameMode == GameMode.PASS_AND_PLAY || state.position.activeColor == state.humanSide),
                onClick = onHint,
                testTag = "hint_button",
                modifier = Modifier.weight(1f),
            )
            DockActionItem(
                icon = Icons.Rounded.SwapVert,
                label = "Flip",
                enabled = true,
                onClick = onFlip,
                testTag = "flip_button",
                modifier = Modifier.weight(1f),
            )
            if (state.gameMode == GameMode.PASS_AND_PLAY && !state.status.isTerminal) {
                DockActionItem(
                    icon = Icons.Rounded.Balance,
                    label = "Draw",
                    enabled = state.moveHistory.isNotEmpty(),
                    onClick = onOfferDraw,
                    testTag = "draw_button",
                    modifier = Modifier.weight(1f),
                )
            }
            DockActionItem(
                icon = if (state.status.isTerminal) Icons.Rounded.Refresh else Icons.Rounded.Flag,
                label = if (state.status.isTerminal) "Rematch" else "Resign",
                enabled = state.status.isTerminal || state.moveHistory.isNotEmpty(),
                onClick = onResignOrRematch,
                testTag = "resign_rematch_button",
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun DockActionItem(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}
