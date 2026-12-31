package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Layered Obsidian Dark Surface Hierarchy (deeper architectural depth)
val ObsidianBackground = Color(0xFF070B09)
val ObsidianSurface = Color(0xFF101713)
val ObsidianSurfaceElevated = Color(0xFF141D18)
val ObsidianSurfaceVariant = Color(0xFF18231C)
val ObsidianSurfaceHighest = Color(0xFF202E25)

// Crisp Specular Borders & Hairlines
val ObsidianBorder = Color(0xFF202E25)
val ObsidianBorderTopSheen = Color(0xFF304438)
val ObsidianBorderBottomSheen = Color(0xFF16211B)
val ObsidianBorderSubtle = Color(0xFF16201A)
val ObsidianBorderStrong = Color(0xFF2E4537)

// Emerald / Neon-Green Accents (restrained, high clarity)
val EmeraldPrimary = Color(0xFF22C55E)
val EmeraldBright = Color(0xFF4ADE80)
val EmeraldMuted = Color(0xFF16A34A)
val EmeraldContainer = Color(0xFF0F2B1B)
val OnEmerald = Color(0xFF04140A)

// Heatmap 5-Tier Emerald Intensity Ramp
val HeatmapLevel0 = Color(0xFF151F19) // 0m
val HeatmapLevel1 = Color(0xFF123622) // <60m
val HeatmapLevel2 = Color(0xFF165B34) // 60-119m
val HeatmapLevel3 = Color(0xFF1E9E52) // 120-239m
val HeatmapLevel4 = Color(0xFF4ADE80) // 240m+

// High-Contrast Text Tokens
val TextPrimary = Color(0xFFEEF4F0)
val TextSecondary = Color(0xFF94A89C)
val TextTertiary = Color(0xFF5E7166)

// Semantic Status Colors
val StatusWarning = Color(0xFFFBBF24)
val StatusWarningContainer = Color(0xFF2B220B)
val StatusError = Color(0xFFF87171)
val StatusErrorContainer = Color(0xFF2C1214)
val StatusInfo = Color(0xFF38BDF8)

// Curated Subject Color Tags (high contrast on obsidian)
val SubjectColorPalette = listOf(
    0xFF22C55EL, // Emerald
    0xFF38BDF8L, // Sky
    0xFFA78BFAL, // Violet
    0xFFFBBF24L, // Amber
    0xFFFB7185L, // Rose
    0xFF2DD4BFL, // Teal
    0xFFFB923CL, // Orange
    0xFF818CF8L, // Indigo
)
