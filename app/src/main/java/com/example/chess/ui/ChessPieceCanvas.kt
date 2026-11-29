package com.example.chess.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.chess.engine.ChessPiece
import com.example.chess.engine.PieceColor
import com.example.chess.engine.PieceType

@Composable
fun ChessPieceIcon(
    piece: ChessPiece,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        drawStauntonPiece(piece = piece)
    }
}

fun DrawScope.drawStauntonPiece(
    piece: ChessPiece,
    alpha: Float = 1f,
) {
    val scaleX = size.width / 100f
    val scaleY = size.height / 100f
    val isWhite = piece.color == PieceColor.WHITE

    val fillBrush = if (isWhite) {
        Brush.linearGradient(
            colors = listOf(Color(0xFFFFFCF5), Color(0xFFE7DEC9)),
            start = Offset(15f, 10f),
            end = Offset(85f, 92f),
        )
    } else {
        Brush.linearGradient(
            colors = listOf(Color(0xFF3A3E47), Color(0xFF17191E)),
            start = Offset(15f, 10f),
            end = Offset(85f, 92f),
        )
    }

    val strokeColor = if (isWhite) Color(0xFF26231F) else Color(0xFF0A0B0E)
    val detailColor = if (isWhite) Color(0xFF534C43) else Color(0xFFD0C8B8)
    val shadowColor = Color.Black.copy(alpha = 0.24f * alpha)

    withTransform({
        scale(scaleX, scaleY, pivot = Offset.Zero)
    }) {
        // Subtle floor shadow under base
        drawOval(
            color = shadowColor,
            topLeft = Offset(18f, 85f),
            size = Size(64f, 9f),
        )

        val stroke = Stroke(width = 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val thinStroke = Stroke(width = 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)

        when (piece.type) {
            PieceType.PAWN -> drawPawn(fillBrush, strokeColor, detailColor, stroke, thinStroke, alpha)
            PieceType.ROOK -> drawRook(fillBrush, strokeColor, detailColor, stroke, thinStroke, alpha)
            PieceType.KNIGHT -> drawKnight(fillBrush, strokeColor, detailColor, stroke, thinStroke, alpha)
            PieceType.BISHOP -> drawBishop(fillBrush, strokeColor, detailColor, stroke, thinStroke, alpha)
            PieceType.QUEEN -> drawQueen(fillBrush, strokeColor, detailColor, stroke, thinStroke, alpha)
            PieceType.KING -> drawKing(fillBrush, strokeColor, detailColor, stroke, thinStroke, alpha)
        }
    }
}

private fun DrawScope.drawPawn(
    fill: Brush,
    outline: Color,
    detail: Color,
    stroke: Stroke,
    thin: Stroke,
    alpha: Float,
) {
    val body = Path().apply {
        moveTo(26f, 86f)
        lineTo(74f, 86f)
        lineTo(74f, 79f)
        cubicTo(68f, 75f, 62f, 69f, 59f, 52f)
        lineTo(65f, 48f)
        lineTo(35f, 48f)
        lineTo(41f, 52f)
        cubicTo(38f, 69f, 32f, 75f, 26f, 79f)
        close()
    }
    drawPath(body, fill, alpha = alpha)
    drawPath(body, outline, alpha = alpha, style = stroke)

    // Collar & head
    drawCircle(
        brush = fill,
        radius = 14f,
        center = Offset(50f, 32f),
        alpha = alpha,
    )
    drawCircle(
        color = outline,
        radius = 14f,
        center = Offset(50f, 32f),
        alpha = alpha,
        style = stroke,
    )
    drawLine(detail, Offset(32f, 78f), Offset(68f, 78f), strokeWidth = 2f, alpha = alpha)
}

private fun DrawScope.drawRook(
    fill: Brush,
    outline: Color,
    detail: Color,
    stroke: Stroke,
    thin: Stroke,
    alpha: Float,
) {
    val path = Path().apply {
        // Base
        moveTo(22f, 86f)
        lineTo(78f, 86f)
        lineTo(78f, 78f)
        lineTo(71f, 73f)
        // Tower shaft
        lineTo(67f, 40f)
        lineTo(74f, 34f)
        // Battlements
        lineTo(74f, 18f)
        lineTo(63f, 18f)
        lineTo(63f, 26f)
        lineTo(55f, 26f)
        lineTo(55f, 18f)
        lineTo(45f, 18f)
        lineTo(45f, 26f)
        lineTo(37f, 26f)
        lineTo(37f, 18f)
        lineTo(26f, 18f)
        lineTo(26f, 34f)
        lineTo(33f, 40f)
        lineTo(29f, 73f)
        lineTo(22f, 78f)
        close()
    }
    drawPath(path, fill, alpha = alpha)
    drawPath(path, outline, alpha = alpha, style = stroke)

    drawLine(detail, Offset(33f, 40f), Offset(67f, 40f), strokeWidth = 2.2f, alpha = alpha)
    drawLine(detail, Offset(29f, 73f), Offset(71f, 73f), strokeWidth = 2.2f, alpha = alpha)
}

private fun DrawScope.drawKnight(
    fill: Brush,
    outline: Color,
    detail: Color,
    stroke: Stroke,
    thin: Stroke,
    alpha: Float,
) {
    val path = Path().apply {
        moveTo(22f, 86f)
        lineTo(78f, 86f)
        lineTo(78f, 78f)
        lineTo(71f, 73f)
        // Curved back of mane
        cubicTo(74f, 50f, 70f, 25f, 52f, 18f)
        // Ear
        lineTo(46f, 13f)
        lineTo(41f, 21f)
        // Forehead & snout
        cubicTo(30f, 25f, 22f, 37f, 21f, 47f)
        cubicTo(22f, 52f, 27f, 54f, 33f, 52f)
        lineTo(43f, 47f)
        // Jaw & chest
        cubicTo(45f, 55f, 36f, 64f, 29f, 73f)
        lineTo(22f, 78f)
        close()
    }
    drawPath(path, fill, alpha = alpha)
    drawPath(path, outline, alpha = alpha, style = stroke)

    // Eye & mane ridge
    drawCircle(detail, radius = 2.6f, center = Offset(36f, 33f), alpha = alpha)
    drawLine(detail, Offset(29f, 73f), Offset(71f, 73f), strokeWidth = 2.2f, alpha = alpha)
    val mane = Path().apply {
        moveTo(54f, 24f)
        cubicTo(65f, 34f, 66f, 54f, 62f, 68f)
    }
    drawPath(mane, detail, alpha = alpha, style = thin)
}

private fun DrawScope.drawBishop(
    fill: Brush,
    outline: Color,
    detail: Color,
    stroke: Stroke,
    thin: Stroke,
    alpha: Float,
) {
    val path = Path().apply {
        moveTo(22f, 86f)
        lineTo(78f, 86f)
        lineTo(78f, 79f)
        cubicTo(69f, 74f, 64f, 68f, 61f, 55f)
        cubicTo(68f, 44f, 65f, 29f, 50f, 20f)
        cubicTo(35f, 29f, 32f, 44f, 39f, 55f)
        cubicTo(36f, 68f, 31f, 74f, 22f, 79f)
        close()
    }
    drawPath(path, fill, alpha = alpha)
    drawPath(path, outline, alpha = alpha, style = stroke)

    // Finial ball on top
    drawCircle(fill, radius = 5f, center = Offset(50f, 15f), alpha = alpha)
    drawCircle(outline, radius = 5f, center = Offset(50f, 15f), alpha = alpha, style = stroke)

    // Miter diagonal slit & collar
    drawLine(detail, Offset(44f, 34f), Offset(57f, 46f), strokeWidth = 2.6f, cap = StrokeCap.Round, alpha = alpha)
    drawLine(detail, Offset(38f, 56f), Offset(62f, 56f), strokeWidth = 2.2f, alpha = alpha)
    drawLine(detail, Offset(29f, 75f), Offset(71f, 75f), strokeWidth = 2f, alpha = alpha)
}

private fun DrawScope.drawQueen(
    fill: Brush,
    outline: Color,
    detail: Color,
    stroke: Stroke,
    thin: Stroke,
    alpha: Float,
) {
    val crown = Path().apply {
        moveTo(22f, 86f)
        lineTo(78f, 86f)
        lineTo(78f, 78f)
        lineTo(71f, 72f)
        lineTo(81f, 32f)
        lineTo(63f, 47f)
        lineTo(59f, 24f)
        lineTo(50f, 44f)
        lineTo(41f, 24f)
        lineTo(37f, 47f)
        lineTo(19f, 32f)
        lineTo(29f, 72f)
        lineTo(22f, 78f)
        close()
    }
    drawPath(crown, fill, alpha = alpha)
    drawPath(crown, outline, alpha = alpha, style = stroke)

    // Crown jewels
    val tips = listOf(
        Offset(18f, 29f),
        Offset(40f, 21f),
        Offset(50f, 17f),
        Offset(60f, 21f),
        Offset(82f, 29f),
    )
    // Center spire
    drawLine(outline, Offset(50f, 44f), Offset(50f, 21f), strokeWidth = 3f, alpha = alpha)
    tips.forEach { pt ->
        drawCircle(fill, radius = 3.8f, center = pt, alpha = alpha)
        drawCircle(outline, radius = 3.8f, center = pt, alpha = alpha, style = thin)
    }

    drawLine(detail, Offset(29f, 72f), Offset(71f, 72f), strokeWidth = 2.2f, alpha = alpha)
    drawLine(detail, Offset(32f, 64f), Offset(68f, 64f), strokeWidth = 2f, alpha = alpha)
}

private fun DrawScope.drawKing(
    fill: Brush,
    outline: Color,
    detail: Color,
    stroke: Stroke,
    thin: Stroke,
    alpha: Float,
) {
    // Top cross
    drawLine(outline, Offset(50f, 10f), Offset(50f, 28f), strokeWidth = 4.2f, cap = StrokeCap.Round, alpha = alpha)
    drawLine(outline, Offset(42f, 17f), Offset(58f, 17f), strokeWidth = 4.2f, cap = StrokeCap.Round, alpha = alpha)
    drawLine(detail, Offset(50f, 11f), Offset(50f, 26f), strokeWidth = 1.6f, cap = StrokeCap.Round, alpha = alpha)
    drawLine(detail, Offset(43f, 17f), Offset(57f, 17f), strokeWidth = 1.6f, cap = StrokeCap.Round, alpha = alpha)

    val path = Path().apply {
        moveTo(22f, 86f)
        lineTo(78f, 86f)
        lineTo(78f, 78f)
        lineTo(71f, 72f)
        cubicTo(78f, 56f, 82f, 38f, 69f, 31f)
        cubicTo(61f, 27f, 54f, 31f, 50f, 36f)
        cubicTo(46f, 31f, 39f, 27f, 31f, 31f)
        cubicTo(18f, 38f, 22f, 56f, 29f, 72f)
        lineTo(22f, 78f)
        close()
    }
    drawPath(path, fill, alpha = alpha)
    drawPath(path, outline, alpha = alpha, style = stroke)

    // Inner crown arch & base bands
    drawLine(detail, Offset(50f, 36f), Offset(50f, 63f), strokeWidth = 2.2f, alpha = alpha)
    drawRoundRect(
        color = detail,
        topLeft = Offset(30f, 65f),
        size = Size(40f, 6f),
        cornerRadius = CornerRadius(3f, 3f),
        style = thin,
        alpha = alpha,
    )
    drawLine(detail, Offset(28f, 76f), Offset(72f, 76f), strokeWidth = 2f, alpha = alpha)
}
