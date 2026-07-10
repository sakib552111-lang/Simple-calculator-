package com.example.ui.theme

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/**
 * Interface representing the Theme Management Context, mapping the web-based Theme Context pattern.
 * This manages toggling between different Material 3 color schemes and uses SharedPreferences as
 * the localStorage equivalent for persistent storage of user's theme selection.
 */
interface ThemeManagementContext {
    val currentTheme: ThemePreset
    fun selectTheme(theme: ThemePreset)
    fun toggleTheme()
}

/**
 * CompositionLocal key for providing the [ThemeManagementContext] down the Compose tree.
 */
val LocalThemeContext: ProvidableCompositionLocal<ThemeManagementContext> = compositionLocalOf {
    object : ThemeManagementContext {
        override val currentTheme: ThemePreset = ThemePreset.SLATE
        override fun selectTheme(theme: ThemePreset) {}
        override fun toggleTheme() {}
    }
}

/**
 * Composable wrapper that establishes the Theme Management Context and binds it to Android's
 * SharedPreferences persistence layer (the direct equivalent to Web LocalStorage).
 */
@Composable
fun ThemeManagementProvider(
    context: Context,
    initialTheme: ThemePreset = ThemePreset.SLATE,
    onThemeChanged: (ThemePreset) -> Unit = {},
    content: @Composable () -> Unit
) {
    // Access SharedPreferences (serving as our LocalStorage persistence layer)
    val localStoragePrefs = remember {
        context.getSharedPreferences("local_storage_theme_prefs", Context.MODE_PRIVATE)
    }

    // Load initial theme state from localStorage (SharedPreferences) or fallback to the provided preset
    val savedThemeName = localStoragePrefs.getString("selected_theme", initialTheme.name) ?: initialTheme.name
    val savedTheme = remember {
        try {
            ThemePreset.valueOf(savedThemeName)
        } catch (e: Exception) {
            initialTheme
        }
    }

    var themeState by remember { mutableStateOf(savedTheme) }

    // Implement the ThemeManagementContext interface
    val themeManager = remember {
        object : ThemeManagementContext {
            override val currentTheme: ThemePreset
                get() = themeState

            override fun selectTheme(theme: ThemePreset) {
                themeState = theme
                // Persist choice to localStorage (SharedPreferences)
                localStoragePrefs.edit().putString("selected_theme", theme.name).apply()
                // Sync with any external layers if needed (like the viewmodel/widgets)
                onThemeChanged(theme)
            }

            override fun toggleTheme() {
                val presets = ThemePreset.values()
                val nextIndex = (themeState.ordinal + 1) % presets.size
                selectTheme(presets[nextIndex])
            }
        }
    }

    CompositionLocalProvider(LocalThemeContext provides themeManager) {
        content()
    }
}
