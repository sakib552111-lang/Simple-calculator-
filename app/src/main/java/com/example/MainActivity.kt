package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppDatabase
import com.example.data.CalculationRepository
import com.example.ui.MainCalculatorScreen
import com.example.ui.theme.ThemePreset
import com.example.ui.theme.Typography
import com.example.viewmodel.CalculatorViewModel
import com.example.viewmodel.CalculatorViewModelFactory

import com.example.ui.theme.ThemeManagementProvider
import com.example.ui.theme.LocalThemeContext

class MainActivity : ComponentActivity() {

    private val database by lazy { AppDatabase.getDatabase(this) }
    private val repository by lazy { CalculationRepository(database.calculationDao()) }
    
    private val viewModel: CalculatorViewModel by viewModels {
        CalculatorViewModelFactory(repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val savedTheme by viewModel.currentTheme.collectAsStateWithLifecycle()
            
            ThemeManagementProvider(
                context = this,
                initialTheme = savedTheme,
                onThemeChanged = { newTheme ->
                    viewModel.changeTheme(newTheme, this)
                }
            ) {
                val themeContext = LocalThemeContext.current
                CalculatorAppTheme(themePreset = themeContext.currentTheme) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = themeContext.currentTheme.background
                    ) {
                        MainCalculatorScreen(viewModel = viewModel)
                    }
                }
            }
        }
    }
}

@Composable
fun CalculatorAppTheme(
    themePreset: ThemePreset,
    content: @Composable () -> Unit
) {
    val colorScheme = darkColorScheme(
        primary = themePreset.primaryAccent,
        background = themePreset.background,
        surface = themePreset.surface,
        onPrimary = themePreset.background,
        onBackground = themePreset.textPrimary,
        onSurface = themePreset.textPrimary
    )
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
