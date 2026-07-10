package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Calculation
import com.example.data.CalculationRepository
import com.example.ui.theme.ThemePreset
import com.example.util.ExpressionEvaluator
import com.example.util.SpeechRecognizerManager
import com.example.util.VoiceCommandParser
import com.example.widget.CalculatorWidgetProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CalculatorViewModel(private val repository: CalculationRepository) : ViewModel() {

    // Main Calculator Screen States
    val displayExpression = MutableStateFlow("")
    val displayResult = MutableStateFlow("0")
    val isRadians = MutableStateFlow(true)
    val currentTheme = MutableStateFlow(ThemePreset.SLATE)

    // Voice-activated input States
    val isVoiceListening = MutableStateFlow(false)
    val voiceTranscript = MutableStateFlow("")
    val voiceErrorMessage = MutableStateFlow<String?>(null)

    // Speech recognizer manager instance
    private var speechRecognizerManager: SpeechRecognizerManager? = null

    // Room History Flow
    val historyState: StateFlow<List<Calculation>> = repository.allCalculations
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun initPrefs(context: Context) {
        val prefs = context.getSharedPreferences("calculator_prefs", Context.MODE_PRIVATE)
        val savedThemeName = prefs.getString("selected_theme", ThemePreset.SLATE.name) ?: ThemePreset.SLATE.name
        val savedTheme = try {
            ThemePreset.valueOf(savedThemeName)
        } catch (e: Exception) {
            ThemePreset.SLATE
        }
        currentTheme.value = savedTheme
        
        isRadians.value = prefs.getBoolean("is_radians", true)
        
        val lastExpr = prefs.getString("last_expression", "") ?: ""
        val lastResult = prefs.getString("last_result", "0") ?: "0"
        displayExpression.value = lastExpr
        displayResult.value = lastResult
    }

    fun onDigitPress(digit: String) {
        if (displayExpression.value == "Error" || displayExpression.value == "Infinity") {
            displayExpression.value = digit
            displayResult.value = "0"
            return
        }
        displayExpression.value += digit
    }

    fun onOperatorPress(operator: String) {
        val current = displayExpression.value
        if (current.isEmpty()) {
            if (operator == "-") {
                displayExpression.value = "-"
            }
            return
        }
        
        // Prevent consecutive operators, replace the last one if clicked on another
        val lastChar = current.last().toString()
        val operators = listOf("+", "-", "×", "÷", "^", "%")
        if (lastChar in operators) {
            displayExpression.value = current.dropLast(1) + operator
        } else {
            displayExpression.value += operator
        }
    }

    fun onDecimalPress() {
        val current = displayExpression.value
        if (current.isEmpty() || current == "Error" || current == "Infinity") {
            displayExpression.value = "0."
            return
        }
        
        // Simple decimal validation: find the last segment after any operator/parenthesis and check if it already contains a dot
        val lastSegment = current.split('+', '-', '×', '÷', '^', '%', '(', ')').lastOrNull() ?: ""
        if (!lastSegment.contains('.')) {
            displayExpression.value += "."
        }
    }

    fun onConstantPress(constant: String) {
        displayExpression.value += constant
    }

    fun onFunctionPress(function: String) {
        displayExpression.value += "$function("
    }

    fun onParenthesisPress(parenthesis: String) {
        displayExpression.value += parenthesis
    }

    fun onScientificExponentPress() {
        val current = displayExpression.value
        if (current.isNotEmpty() && current.last().isDigit()) {
            displayExpression.value += "e"
        }
    }

    fun onClear() {
        displayExpression.value = ""
        displayResult.value = "0"
    }

    fun onBackspace() {
        val current = displayExpression.value
        if (current.isNotEmpty()) {
            // Check if we are deleting a function name, e.g. "sin(", "cos(", "tan(", "log(", "sqrt("
            if (current.endsWith("sin(") || current.endsWith("cos(") || current.endsWith("tan(") || current.endsWith("log(") || current.endsWith("ln(")) {
                displayExpression.value = current.dropLast(4)
            } else if (current.endsWith("sqrt(")) {
                displayExpression.value = current.dropLast(5)
            } else {
                displayExpression.value = current.dropLast(1)
            }
        }
    }

    fun onEvaluate(context: Context, isVoice: Boolean = false) {
        val expression = displayExpression.value
        if (expression.trim().isEmpty()) return

        viewModelScope.launch {
            try {
                val evaluator = ExpressionEvaluator(isRadians = isRadians.value)
                val rawResult = evaluator.evaluate(expression)
                val formatted = ExpressionEvaluator.formatResult(rawResult)
                
                displayResult.value = formatted

                // Save to Room history
                repository.insert(
                    Calculation(
                        expression = expression,
                        result = formatted,
                        isVoiceInput = isVoice
                    )
                )

                // Save to Shared Preferences for widget
                val prefs = context.getSharedPreferences("calculator_prefs", Context.MODE_PRIVATE)
                prefs.edit().apply {
                    putString("last_expression", expression)
                    putString("last_result", formatted)
                    apply()
                }

                // Trigger Widget Update
                CalculatorWidgetProvider.triggerUpdate(context)

            } catch (e: Exception) {
                displayResult.value = "Error"
            }
        }
    }

    fun toggleAngleMode(context: Context) {
        val newValue = !isRadians.value
        isRadians.value = newValue
        val prefs = context.getSharedPreferences("calculator_prefs", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("is_radians", newValue).apply()
    }

    fun changeTheme(theme: ThemePreset, context: Context) {
        currentTheme.value = theme
        val prefs = context.getSharedPreferences("calculator_prefs", Context.MODE_PRIVATE)
        prefs.edit().putString("selected_theme", theme.name).apply()
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearAll()
        }
    }

    fun deleteCalculation(id: Int) {
        viewModelScope.launch {
            repository.delete(id)
        }
    }

    // Speech-activation logic
    fun startVoiceListening(context: Context) {
        voiceErrorMessage.value = null
        voiceTranscript.value = "Listening..."
        isVoiceListening.value = true

        speechRecognizerManager = SpeechRecognizerManager(
            context = context,
            onStart = {
                voiceTranscript.value = "Listening..."
            },
            onPartialResults = { partialText ->
                voiceTranscript.value = partialText
            },
            onResults = { spokenText ->
                voiceTranscript.value = spokenText
                val parsedExpression = VoiceCommandParser.parseVoiceInput(spokenText)
                if (parsedExpression.isNotEmpty()) {
                    displayExpression.value = parsedExpression
                    onEvaluate(context, isVoice = true)
                } else {
                    voiceErrorMessage.value = "Could not parse numbers/operations from '$spokenText'"
                }
                isVoiceListening.value = false
            },
            onError = { errorMessage ->
                voiceErrorMessage.value = errorMessage
                isVoiceListening.value = false
            },
            onEnd = {
                isVoiceListening.value = false
            }
        )

        speechRecognizerManager?.startListening()
    }

    fun stopVoiceListening() {
        speechRecognizerManager?.stopListening()
        isVoiceListening.value = false
    }

    override fun onCleared() {
        super.onCleared()
        speechRecognizerManager?.stopListening()
    }
}
