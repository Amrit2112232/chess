package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Obsidian Atelier (Dark)
val ObsidianBg = Color(0xFF111317)
val ObsidianSurface = Color(0xFF191C22)
val ObsidianSurfaceHigh = Color(0xFF232730)
val ObsidianSurfaceHighest = Color(0xFF2D323E)
val IvoryText = Color(0xFFF5F1E8)
val MutedStoneText = Color(0xFFA2A8B4)
val BurnishedGold = Color(0xFFD8AB56)
val BurnishedGoldDark = Color(0xFF3E2E10)
val WarmAmberText = Color(0xFFFCE2AE)
val EmeraldAccent = Color(0xFF4CA973)
val EmeraldDark = Color(0xFF173624)
val CrimsonCheck = Color(0xFFE05353)
val CrimsonCheckDark = Color(0xFF47181B)
val ObsidianOutline = Color(0xFF353B48)

// Warm Parchment (Light)
val ParchmentBg = Color(0xFFF6F3EC)
val ParchmentSurface = Color(0xFFFFFFFF)
val ParchmentSurfaceHigh = Color(0xFFECE6D9)
val ParchmentSurfaceHighest = Color(0xFFE1D9C8)
val CharcoalInk = Color(0xFF1A1D23)
val WarmSlateInk = Color(0xFF5D626E)
val DeepBrass = Color(0xFF9E701E)
val DeepBrassContainer = Color(0xFFF4E4C3)
val DeepBrassText = Color(0xFF332205)
val ForestEmerald = Color(0xFF2E7D52)
val ParchmentOutline = Color(0xFFD5CCB9)

// Board Themes
data class BoardPalette(
    val lightSquare: Color,
    val darkSquare: Color,
    val selectedLight: Color,
    val selectedDark: Color,
    val lastMoveLight: Color,
    val lastMoveDark: Color,
    val legalDot: Color,
    val frameBorder: Color,
)

val EmeraldBoardPalette = BoardPalette(
    lightSquare = Color(0xFFEEEED2),
    darkSquare = Color(0xFF769656),
    selectedLight = Color(0xFFF6F682),
    selectedDark = Color(0xFFBACA44),
    lastMoveLight = Color(0xFFF5F682).copy(alpha = 0.72f),
    lastMoveDark = Color(0xFFBACA2B).copy(alpha = 0.78f),
    legalDot = Color(0xFF1E2819).copy(alpha = 0.28f),
    frameBorder = Color(0xFF344326),
)

val WalnutBoardPalette = BoardPalette(
    lightSquare = Color(0xFFF0D9B5),
    darkSquare = Color(0xFFB58863),
    selectedLight = Color(0xFFF7EC74),
    selectedDark = Color(0xFFD5B942),
    lastMoveLight = Color(0xFFEDD66D).copy(alpha = 0.72f),
    lastMoveDark = Color(0xFFCDA83E).copy(alpha = 0.78f),
    legalDot = Color(0xFF2E1E11).copy(alpha = 0.28f),
    frameBorder = Color(0xFF5A3D28),
)

val SlateBoardPalette = BoardPalette(
    lightSquare = Color(0xFFD9E1EA),
    darkSquare = Color(0xFF5A738E),
    selectedLight = Color(0xFFF2DE79),
    selectedDark = Color(0xFF8AA8C7),
    lastMoveLight = Color(0xFFA9CCE3).copy(alpha = 0.75f),
    lastMoveDark = Color(0xFF4783B5).copy(alpha = 0.75f),
    legalDot = Color(0xFF141E2B).copy(alpha = 0.28f),
    frameBorder = Color(0xFF2B3949),
)

val MarbleBoardPalette = BoardPalette(
    lightSquare = Color(0xFFF4F1EA),
    darkSquare = Color(0xFF7B746D),
    selectedLight = Color(0xFFEFD279),
    selectedDark = Color(0xFFC4A74D),
    lastMoveLight = Color(0xFFE9D89B).copy(alpha = 0.75f),
    lastMoveDark = Color(0xFFA5935A).copy(alpha = 0.75f),
    legalDot = Color(0xFF1D1A18).copy(alpha = 0.26f),
    frameBorder = Color(0xFF413C38),
)
