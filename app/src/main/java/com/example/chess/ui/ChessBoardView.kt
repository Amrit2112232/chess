package com.example.chess.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chess.engine.BoardTheme
import com.example.chess.engine.ChessMove
import com.example.chess.engine.ChessPosition
import com.example.chess.engine.GameStatus
import com.example.chess.engine.PieceColor
import com.example.chess.engine.PieceType
import com.example.chess.engine.Square
import com.example.ui.theme.CrimsonCheck
import com.example.ui.theme.JetBrainsMonoFamily
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun ChessBoardView(
    position: ChessPosition,
    status: GameStatus,
    boardTheme: BoardTheme,
    flipped: Boolean,
    showCoordinates: Boolean,
    selectedSquare: Square?,
    legalMovesForSelected: List<ChessMove>,
    lastMove: ChessMove?,
    hintMove: ChessMove?,
    interactionEnabled: Boolean,
    onSquareTapped: (Square) -> Unit,
    onPieceDropped: (Square, Square) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = boardTheme.palette
    val checkedKingSquare = remember(position, status) {
        if (status == GameStatus.CHECK || status == GameStatus.CHECKMATE) {
            position.findKing(position.activeColor)
        } else {
            null
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "check_pulse")
    val checkPulse by pulseTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(750),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "check_alpha",
    )

    val legalTargets = remember(legalMovesForSelected) {
        legalMovesForSelected.map { it.to }.toSet()
    }

    var draggingFrom by remember { mutableStateOf<Square?>(null) }
    var dragPointerOffset by remember { mutableStateOf(Offset.Zero) }

    val currentPos by rememberUpdatedState(position)
    val currentFlipped by rememberUpdatedState(flipped)
    val currentEnabled by rememberUpdatedState(interactionEnabled)
    val currentOnTap by rememberUpdatedState(onSquareTapped)
    val currentOnDrop by rememberUpdatedState(onPieceDropped)
    val touchSlop = LocalViewConfiguration.current.touchSlop

    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(1f)
            .shadow(16.dp, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .background(palette.frameBorder)
            .border(3.dp, palette.frameBorder, RoundedCornerShape(14.dp))
            .padding(3.dp)
            .clip(RoundedCornerShape(10.dp)),
    ) {
        val boardPx = with(LocalDensity.current) { maxWidth.toPx() }
        val cellSizeDp = maxWidth / 8f
        val cellSizePx = boardPx / 8f

        fun offsetToSquare(offset: Offset): Square? {
            val col = (offset.x / cellSizePx).toInt()
            val row = (offset.y / cellSizePx).toInt()
            if (col !in 0..7 || row !in 0..7) return null
            val rank = if (currentFlipped) row else 7 - row
            val file = if (currentFlipped) 7 - col else col
            return Square(rank, file)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("chess_board")
                .pointerInput(boardPx) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val startSq = offsetToSquare(down.position) ?: return@awaitEachGesture
                        val startPiece = currentPos.pieceAt(startSq)
                        val canDragPiece = currentEnabled &&
                            startPiece != null &&
                            startPiece.color == currentPos.activeColor

                        var isDragging = false
                        var lastPos = down.position

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            lastPos = change.position

                            if (change.changedToUp()) {
                                if (isDragging) {
                                    val dropSq = offsetToSquare(lastPos)
                                    draggingFrom = null
                                    if (dropSq != null && dropSq != startSq) {
                                        currentOnDrop(startSq, dropSq)
                                    }
                                } else {
                                    currentOnTap(startSq)
                                }
                                break
                            }

                            val dist = hypot(
                                (lastPos.x - down.position.x).toDouble(),
                                (lastPos.y - down.position.y).toDouble(),
                            ).toFloat()

                            if (canDragPiece && !isDragging && dist > touchSlop) {
                                isDragging = true
                                draggingFrom = startSq
                                dragPointerOffset = lastPos
                                currentOnTap(startSq)
                            } else if (isDragging) {
                                dragPointerOffset = lastPos
                            }
                            change.consume()
                        }
                        draggingFrom = null
                    }
                },
        ) {
            // Board squares, highlights, legal move indicators, and hint arrow
            Canvas(modifier = Modifier.fillMaxSize()) {
                val sqSize = size.width / 8f

                for (row in 0..7) {
                    for (col in 0..7) {
                        val rank = if (flipped) row else 7 - row
                        val file = if (flipped) 7 - col else col
                        val sq = Square(rank, file)
                        val isLight = sq.isLightSquare
                        val topLeft = Offset(col * sqSize, row * sqSize)

                        // Base square color
                        val baseColor = if (isLight) palette.lightSquare else palette.darkSquare
                        drawRect(color = baseColor, topLeft = topLeft, size = Size(sqSize, sqSize))

                        // Last move highlight
                        if (lastMove != null && (lastMove.from == sq || lastMove.to == sq)) {
                            val lmColor = if (isLight) palette.lastMoveLight else palette.lastMoveDark
                            drawRect(color = lmColor, topLeft = topLeft, size = Size(sqSize, sqSize))
                        }

                        // Selected highlight
                        if (selectedSquare == sq) {
                            val selColor = if (isLight) palette.selectedLight else palette.selectedDark
                            drawRect(color = selColor, topLeft = topLeft, size = Size(sqSize, sqSize))
                        }

                        // Hint highlight
                        if (hintMove != null && (hintMove.from == sq || hintMove.to == sq)) {
                            drawRect(
                                color = Color(0xFF4CA973).copy(alpha = 0.42f),
                                topLeft = topLeft,
                                size = Size(sqSize, sqSize),
                            )
                        }

                        // Check crimson radial glow
                        if (checkedKingSquare == sq) {
                            val center = Offset(topLeft.x + sqSize / 2f, topLeft.y + sqSize / 2f)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        CrimsonCheck.copy(alpha = checkPulse),
                                        CrimsonCheck.copy(alpha = 0.15f),
                                        Color.Transparent,
                                    ),
                                    center = center,
                                    radius = sqSize * 0.62f,
                                ),
                                radius = sqSize * 0.62f,
                                center = center,
                            )
                        }
                    }
                }

                // Draw legal target markers on top of square highlights
                for (target in legalTargets) {
                    val row = if (flipped) target.rank else 7 - target.rank
                    val col = if (flipped) 7 - target.file else target.file
                    val center = Offset(col * sqSize + sqSize / 2f, row * sqSize + sqSize / 2f)
                    val occupant = position.pieceAt(target)
                    val isEnPassantTarget = legalMovesForSelected.any { it.to == target && it.isEnPassant }

                    if (occupant != null || isEnPassantTarget) {
                        drawCircle(
                            color = palette.legalDot,
                            radius = sqSize * 0.43f,
                            center = center,
                            style = Stroke(width = sqSize * 0.085f),
                        )
                    } else {
                        drawCircle(
                            color = palette.legalDot,
                            radius = sqSize * 0.155f,
                            center = center,
                        )
                    }
                }

                // Draw hint arrow
                if (hintMove != null) {
                    val fromRow = if (flipped) hintMove.from.rank else 7 - hintMove.from.rank
                    val fromCol = if (flipped) 7 - hintMove.from.file else hintMove.from.file
                    val toRow = if (flipped) hintMove.to.rank else 7 - hintMove.to.rank
                    val toCol = if (flipped) 7 - hintMove.to.file else hintMove.to.file

                    val start = Offset(fromCol * sqSize + sqSize / 2f, fromRow * sqSize + sqSize / 2f)
                    val end = Offset(toCol * sqSize + sqSize / 2f, toRow * sqSize + sqSize / 2f)
                    val arrowColor = Color(0xFF2D9B63).copy(alpha = 0.85f)

                    val angle = atan2((end.y - start.y).toDouble(), (end.x - start.x).toDouble())
                    val headLen = sqSize * 0.30f
                    val shortenedEnd = Offset(
                        end.x - (cos(angle) * headLen * 0.45f).toFloat(),
                        end.y - (sin(angle) * headLen * 0.45f).toFloat(),
                    )
                    drawLine(
                        color = arrowColor,
                        start = start,
                        end = shortenedEnd,
                        strokeWidth = sqSize * 0.14f,
                        cap = StrokeCap.Round,
                    )
                    val arrowPath = Path().apply {
                        moveTo(end.x, end.y)
                        lineTo(
                            end.x - (headLen * cos(angle - Math.PI / 6)).toFloat(),
                            end.y - (headLen * sin(angle - Math.PI / 6)).toFloat(),
                        )
                        lineTo(
                            end.x - (headLen * cos(angle + Math.PI / 6)).toFloat(),
                            end.y - (headLen * sin(angle + Math.PI / 6)).toFloat(),
                        )
                        close()
                    }
                    drawPath(arrowPath, color = arrowColor)
                }
            }

            // 8x8 Grid for Pieces, Coordinates, Accessibility & TestTags
            Column(modifier = Modifier.fillMaxSize()) {
                for (row in 0..7) {
                    Row(modifier = Modifier.weight(1f)) {
                        for (col in 0..7) {
                            val rank = if (flipped) row else 7 - row
                            val file = if (flipped) 7 - col else col
                            val sq = Square(rank, file)
                            val piece = position.pieceAt(sq)
                            val coordLabelColor = if (sq.isLightSquare) palette.darkSquare else palette.lightSquare
                            val pieceDescription = piece?.let {
                                "${it.color.name.lowercase()} ${it.type.displayName.lowercase()} on ${sq.toAlgebraic()}"
                            } ?: "Empty square ${sq.toAlgebraic()}"

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .testTag("square_${sq.toAlgebraic()}")
                                    .semantics {
                                        contentDescription = pieceDescription
                                        onClick {
                                            onSquareTapped(sq)
                                            true
                                        }
                                    },
                            ) {
                                if (showCoordinates && col == 0) {
                                    Text(
                                        text = ('1' + rank).toString(),
                                        color = coordLabelColor,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(start = 2.dp, top = 1.dp),
                                    )
                                }
                                if (showCoordinates && row == 7) {
                                    Text(
                                        text = ('a' + file).toString(),
                                        color = coordLabelColor,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(end = 2.dp, bottom = 1.dp),
                                    )
                                }

                                if (piece != null && draggingFrom != sq) {
                                    ChessPieceIcon(
                                        piece = piece,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(3.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Floating dragged piece
            val activeDragSq = draggingFrom
            val draggedPiece = activeDragSq?.let { position.pieceAt(it) }
            if (draggedPiece != null) {
                val floatSizeDp = cellSizeDp * 1.24f
                val floatSizePx = cellSizePx * 1.24f
                ChessPieceIcon(
                    piece = draggedPiece,
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (dragPointerOffset.x - floatSizePx / 2f).roundToInt(),
                                y = (dragPointerOffset.y - floatSizePx * 0.72f).roundToInt(),
                            )
                        }
                        .size(floatSizeDp),
                )
            }
        }
    }
}
