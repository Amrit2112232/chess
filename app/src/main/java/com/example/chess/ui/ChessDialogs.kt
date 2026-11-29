package com.example.chess.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.chess.data.UserPreferences
import com.example.chess.engine.AiDifficulty
import com.example.chess.engine.BoardTheme
import com.example.chess.engine.ChessPiece
import com.example.chess.engine.GameMode
import com.example.chess.engine.GameStatus
import com.example.chess.engine.PieceColor
import com.example.chess.engine.PieceType
import com.example.chess.engine.PlayerSideChoice
import com.example.chess.engine.TimeControl

@Composable
fun PromotionPickerDialog(
    color: PieceColor,
    onSelect: (PieceType) -> Unit,
    onDismiss: () -> Unit,
) {
    val options = listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Promote Pawn",
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                options.forEach { type ->
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelect(type) }
                            .testTag("promote_${type.name.lowercase()}"),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        tonalElevation = 3.dp,
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            ChessPieceIcon(
                                piece = ChessPiece(color, type),
                                modifier = Modifier.size(44.dp),
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = type.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
fun GameOverDialog(
    status: GameStatus,
    winner: PieceColor?,
    totalMoves: Int,
    onRematch: () -> Unit,
    onNewSetup: () -> Unit,
    onDismiss: () -> Unit,
) {
    val headline = when {
        winner == PieceColor.WHITE -> "White Wins"
        winner == PieceColor.BLACK -> "Black Wins"
        else -> "Match Drawn"
    }
    val reason = when (status) {
        GameStatus.CHECKMATE -> "Victory by checkmate in $totalMoves moves."
        GameStatus.TIMEOUT -> "Flag fallen — win on time."
        GameStatus.RESIGNED -> "Opponent resigned the match."
        GameStatus.STALEMATE -> "Stalemate — no legal moves remaining."
        GameStatus.DRAW_INSUFFICIENT_MATERIAL -> "Draw due to insufficient mating material."
        GameStatus.DRAW_THREEFOLD_REPETITION -> "Draw by threefold position repetition."
        GameStatus.DRAW_FIFTY_MOVE -> "Draw by the fifty-move rule."
        GameStatus.DRAW_AGREED -> "Draw agreed by both players."
        else -> ""
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (winner != null) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (winner != null) Icons.Rounded.EmojiEvents else Icons.Rounded.Balance,
                    contentDescription = null,
                    tint = if (winner != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(30.dp),
                )
            }
        },
        title = {
            Text(
                text = headline,
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        text = {
            Text(
                text = reason,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(
                onClick = onRematch,
                modifier = Modifier.testTag("rematch_button"),
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Rematch")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onNewSetup,
                modifier = Modifier.testTag("game_over_new_setup_button"),
            ) {
                Text("New Setup")
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewGameSheet(
    currentMode: GameMode,
    currentDifficulty: AiDifficulty,
    currentTimeControl: TimeControl,
    onStartGame: (GameMode, AiDifficulty, PlayerSideChoice, TimeControl) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedMode by remember { mutableStateOf(currentMode) }
    var selectedDifficulty by remember { mutableStateOf(currentDifficulty) }
    var selectedSide by remember { mutableStateOf(PlayerSideChoice.WHITE) }
    var selectedTime by remember { mutableStateOf(currentTimeControl) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Editorial Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(124.dp)
                    .clip(RoundedCornerShape(16.dp)),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_chess_atelier_banner),
                    contentDescription = "Crown Chess wooden board banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f)),
                            ),
                        ),
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp),
                ) {
                    Text(
                        text = "New Match",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color(0xFFF5F1E8),
                    )
                    Text(
                        text = "Choose opponent, side, and time control",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFD5D0C5),
                    )
                }
            }

            // Game Mode
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Mode",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GameMode.entries.forEach { mode ->
                        val active = selectedMode == mode
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedMode = mode }
                                .testTag("mode_${mode.name.lowercase()}"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainer,
                        ) {
                            Row(
                                modifier = Modifier
                                    .border(
                                        width = 1.2.dp,
                                        color = if (active) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                        shape = RoundedCornerShape(12.dp),
                                    )
                                    .padding(vertical = 12.dp, horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = if (mode == GameMode.VS_AI) Icons.Rounded.Memory else Icons.Rounded.People,
                                    contentDescription = null,
                                    tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }

            if (selectedMode == GameMode.VS_AI) {
                // Difficulty
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Engine Strength",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AiDifficulty.entries.forEach { diff ->
                            val active = selectedDifficulty == diff
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { selectedDifficulty = diff }
                                    .testTag("difficulty_${diff.name.lowercase()}"),
                                shape = RoundedCornerShape(12.dp),
                                color = if (active) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainer,
                            ) {
                                Column(
                                    modifier = Modifier
                                        .border(
                                            1.dp,
                                            if (active) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                            RoundedCornerShape(12.dp),
                                        )
                                        .padding(vertical = 10.dp, horizontal = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(
                                        text = diff.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = diff.eloLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                // Side Selection
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Play As",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PlayerSideChoice.entries.forEach { side ->
                            FilterChip(
                                selected = selectedSide == side,
                                onClick = { selectedSide = side },
                                label = { Text(side.label) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("side_${side.name.lowercase()}"),
                            )
                        }
                    }
                }
            }

            // Time Control
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Time Control",
                    style = MaterialTheme.typography.titleSmall,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TimeControl.entries.forEach { tc ->
                        FilterChip(
                            selected = selectedTime == tc,
                            onClick = { selectedTime = tc },
                            label = { Text(tc.label, maxLines = 1) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("time_${tc.name.lowercase()}"),
                        )
                    }
                }
            }

            Button(
                onClick = {
                    onStartGame(selectedMode, selectedDifficulty, selectedSide, selectedTime)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("start_match_button"),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Start Match",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomizeSettingsSheet(
    preferences: UserPreferences,
    onSelectBoardTheme: (BoardTheme) -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onToggleCoordinates: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleAutoFlip: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "Board & Preferences",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            // Visual 2x2 Board Theme Swatches
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Board Surface",
                    style = MaterialTheme.typography.titleSmall,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BoardTheme.entries.forEach { theme ->
                        val selected = preferences.boardTheme == theme
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectBoardTheme(theme) }
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                    shape = RoundedCornerShape(12.dp),
                                )
                                .padding(8.dp)
                                .testTag("theme_${theme.name.lowercase()}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Column(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                            ) {
                                Row(modifier = Modifier.weight(1f)) {
                                    Box(modifier = Modifier.weight(1f).height(22.dp).background(theme.palette.lightSquare))
                                    Box(modifier = Modifier.weight(1f).height(22.dp).background(theme.palette.darkSquare))
                                }
                                Row(modifier = Modifier.weight(1f)) {
                                    Box(modifier = Modifier.weight(1f).height(22.dp).background(theme.palette.darkSquare))
                                    Box(modifier = Modifier.weight(1f).height(22.dp).background(theme.palette.lightSquare))
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = theme.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            SettingToggleRow(
                title = "Obsidian Dark Mode",
                subtitle = "Switch between evening club and warm parchment",
                checked = preferences.darkTheme,
                onCheckedChange = onToggleDarkTheme,
                testTag = "toggle_dark_theme",
            )
            SettingToggleRow(
                title = "Board Coordinates",
                subtitle = "Display rank (1–8) and file (a–h) markers",
                checked = preferences.showCoordinates,
                onCheckedChange = onToggleCoordinates,
                testTag = "toggle_coordinates",
            )
            SettingToggleRow(
                title = "Tactile Haptics",
                subtitle = "Subtle vibration on moves, captures, and checks",
                checked = preferences.hapticsEnabled,
                onCheckedChange = onToggleHaptics,
                testTag = "toggle_haptics",
            )
            SettingToggleRow(
                title = "Auto-Flip in Pass & Play",
                subtitle = "Rotate board toward the active player after each move",
                checked = preferences.autoFlipPassAndPlay,
                onCheckedChange = onToggleAutoFlip,
                testTag = "toggle_auto_flip",
            )
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
        )
    }
}
