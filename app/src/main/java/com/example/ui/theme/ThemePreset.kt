package com.example.ui.theme

import androidx.compose.ui.graphics.Color

enum class ThemePreset(
    val displayName: String,
    val background: Color,
    val surface: Color,
    val primaryAccent: Color,      // Operators (+, -, *, /, etc.)
    val secondaryAccent: Color,    // Functions (sin, cos, clear, history, backspace)
    val buttonNumeric: Color,      // Numeric keypad (0-9, dot, equals)
    val textPrimary: Color,        // Primary text
    val textSecondary: Color       // Secondary text / subtitles
) {
    SLATE(
        displayName = "Classic Slate",
        background = Color(0xFF121214),
        surface = Color(0xFF1C1C1E),
        primaryAccent = Color(0xFFF29C38),
        secondaryAccent = Color(0xFF9E9E9E),
        buttonNumeric = Color(0xFF2E2E32),
        textPrimary = Color(0xFFFFFFFF),
        textSecondary = Color(0xFF8E8E93)
    ),
    MIDNIGHT(
        displayName = "Midnight Blue",
        background = Color(0xFF080D1A),
        surface = Color(0xFF131A30),
        primaryAccent = Color(0xFF00D2FF),
        secondaryAccent = Color(0xFF7A5CFF),
        buttonNumeric = Color(0xFF1E2640),
        textPrimary = Color(0xFFE3E8F0),
        textSecondary = Color(0xFF94A3B8)
    ),
    EMERALD(
        displayName = "Forest Emerald",
        background = Color(0xFF08120E),
        surface = Color(0xFF10241B),
        primaryAccent = Color(0xFF00E676),
        secondaryAccent = Color(0xFF00B0FF),
        buttonNumeric = Color(0xFF173628),
        textPrimary = Color(0xFFE8F5E9),
        textSecondary = Color(0xFF81C784)
    ),
    SUNSET(
        displayName = "Sunset Violet",
        background = Color(0xFF100817),
        surface = Color(0xFF1E102B),
        primaryAccent = Color(0xFFE040FB),
        secondaryAccent = Color(0xFFFF5252),
        buttonNumeric = Color(0xFF2C1A3F),
        textPrimary = Color(0xFFF5E6FF),
        textSecondary = Color(0xFFBA68C8)
    ),
    CYBERPUNK(
        displayName = "Cyberpunk",
        background = Color(0xFF000000),
        surface = Color(0xFF121212),
        primaryAccent = Color(0xFFFCEE09),
        secondaryAccent = Color(0xFF00F0FF),
        buttonNumeric = Color(0xFF222222),
        textPrimary = Color(0xFFFFFFFF),
        textSecondary = Color(0xFFE20074)
    )
}
