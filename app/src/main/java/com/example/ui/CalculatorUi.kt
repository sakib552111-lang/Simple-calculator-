package com.example.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Calculation
import com.example.ui.theme.ThemePreset
import com.example.ui.theme.LocalThemeContext
import com.example.util.HistoryExporter
import com.example.viewmodel.CalculatorViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun Context.vibrateAppButton(haptic: androidx.compose.ui.hapticfeedback.HapticFeedback? = null) {
    try {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vibratorManager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        if (vibrator != null && vibrator.hasVibrator()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(50)
            }
        } else {
            haptic?.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
        }
    } catch (e: Exception) {
        haptic?.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainCalculatorScreen(viewModel: CalculatorViewModel) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    // Observe state from ViewModel
    val displayExpr by viewModel.displayExpression.collectAsStateWithLifecycle()
    val displayResult by viewModel.displayResult.collectAsStateWithLifecycle()
    val isRadMode by viewModel.isRadians.collectAsStateWithLifecycle()
    val themeContext = LocalThemeContext.current
    val theme = themeContext.currentTheme
    val historyList by viewModel.historyState.collectAsStateWithLifecycle()

    // Voice related states
    val isListening by viewModel.isVoiceListening.collectAsStateWithLifecycle()
    val transcript by viewModel.voiceTranscript.collectAsStateWithLifecycle()
    val voiceError by viewModel.voiceErrorMessage.collectAsStateWithLifecycle()

    // UI control states
    var showThemeDialog by remember { mutableStateOf(false) }
    var showHistoryPanel by remember { mutableStateOf(false) }
    var isScientificMode by remember { mutableStateOf(false) }

    // Activity launcher for audio recording permission
    val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { isGranted ->
            if (isGranted) {
                context.vibrateAppButton(haptic)
                viewModel.startVoiceListening(context)
            } else {
                Toast.makeText(context, "Microphone permission required for voice calculation", Toast.LENGTH_LONG).show()
            }
        }
    )

    // Trigger haptic and callback
    val triggerClick: (String, () -> Unit) -> Unit = { tag, action ->
        context.vibrateAppButton(haptic)
        action()
    }

    // Initialize saved preferences
    LaunchedEffect(Unit) {
        viewModel.initPrefs(context)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = theme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                // 1. Top Action Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Voice Calc",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = theme.textPrimary,
                            letterSpacing = 0.5.sp
                        ),
                        modifier = Modifier.testTag("app_title")
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Angle Mode Indicator (Rad / Deg)
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    triggerClick("deg_rad") {
                                        viewModel.toggleAngleMode(context)
                                    }
                                }
                                .testTag("angle_mode_toggle"),
                            color = theme.surface,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = if (isRadMode) "RAD" else "DEG",
                                color = theme.primaryAccent,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        // Theme Switcher Button
                        IconButton(
                            onClick = {
                                triggerClick("theme_toggle") {
                                    showThemeDialog = true
                                }
                            },
                            modifier = Modifier
                                .background(theme.surface, CircleShape)
                                .size(36.dp)
                                .testTag("theme_selector_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = "Select Theme",
                                tint = theme.textPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        // History Drawer Toggle
                        IconButton(
                            onClick = {
                                triggerClick("history_toggle") {
                                    showHistoryPanel = true
                                }
                            },
                            modifier = Modifier
                                .background(theme.surface, CircleShape)
                                .size(36.dp)
                                .testTag("history_drawer_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = "View History",
                                tint = theme.textPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // 2. Calculation Screens (Display Area)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = 16.dp),
                    verticalArrangement = Arrangement.Bottom,
                    horizontalAlignment = Alignment.End
                ) {
                    // Spoken Voice feedback indicator if listening was active or failed
                    voiceError?.let { err ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            color = Color(0x33FF5252),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = "Voice Error",
                                    tint = Color(0xFFFF5252),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = err,
                                    color = Color(0xFFFF5252),
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Upper Display: Expression Input
                    Text(
                        text = displayExpr.ifEmpty { " " },
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Normal,
                            fontFamily = FontFamily.Monospace,
                            color = theme.textSecondary,
                            textAlign = TextAlign.End
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                            .testTag("expression_display")
                    )

                    // Lower Display: Result Output
                    Text(
                        text = displayResult,
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = theme.primaryAccent,
                            textAlign = TextAlign.End
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("result_display")
                    )
                }

                // 3. Middle Control Bar: Voice Mic and Keyboard Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Keyboard Mode Indicator/Toggle Button
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                triggerClick("keyboard_mode") {
                                    isScientificMode = !isScientificMode
                                }
                            }
                            .testTag("keyboard_type_toggle"),
                        color = theme.surface,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isScientificMode) Icons.Rounded.Functions else Icons.Rounded.Dialpad,
                                contentDescription = null,
                                tint = theme.primaryAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isScientificMode) "Scientific" else "Standard",
                                color = theme.textPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp
                            )
                        }
                    }

                    // Primary Voice Activation Button
                    FloatingActionButton(
                        onClick = {
                            context.vibrateAppButton(haptic)
                            if (isListening) {
                                viewModel.stopVoiceListening()
                            } else {
                                // Request runtime permission
                                val permissionCheck = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                )
                                if (permissionCheck == PackageManager.PERMISSION_GRANTED) {
                                    viewModel.startVoiceListening(context)
                                } else {
                                    recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        },
                        containerColor = if (isListening) Color(0xFFFF5252) else theme.primaryAccent,
                        contentColor = if (isListening) Color.White else theme.background,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(56.dp)
                            .testTag("voice_mic_button")
                    ) {
                        Icon(
                            imageVector = if (isListening) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                            contentDescription = "Voice Input Control",
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                // 4. Custom Grid Keypad
                AnimatedContent(
                    targetState = isScientificMode,
                    transitionSpec = {
                        fadeIn() togetherWith fadeOut()
                    },
                    label = "keypad_transition"
                ) { scientific ->
                    if (scientific) {
                        ScientificKeypad(theme, viewModel, triggerClick)
                    } else {
                        StandardKeypad(theme, viewModel, triggerClick)
                    }
                }
            }

            // Real-Time Voice Transcription overlay popup
            if (isListening) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x99000000))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            viewModel.stopVoiceListening()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .padding(16.dp)
                            .border(1.5.dp, theme.primaryAccent, RoundedCornerShape(24.dp)),
                        colors = CardDefaults.cardColors(containerColor = theme.surface),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            // Pulsing mic circle
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .background(theme.primaryAccent.copy(alpha = 0.15f), CircleShape)
                                    .border(2.dp, theme.primaryAccent, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = null,
                                    tint = theme.primaryAccent,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            Text(
                                text = "Speak math expression",
                                color = theme.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                            
                            Text(
                                text = "e.g., \"five times ten plus two\"",
                                color = theme.textSecondary,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                            
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            Text(
                                text = transcript.ifEmpty { "Listening..." },
                                color = theme.primaryAccent,
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            
                            Spacer(modifier = Modifier.height(20.dp))
                            
                            Button(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.stopVoiceListening()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0x22FFFFFF)),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Cancel", color = theme.textPrimary)
                            }
                        }
                    }
                }
            }

            // Theme Selection Dialog
            if (showThemeDialog) {
                ThemeSelectionDialog(
                    theme = theme,
                    onDismiss = { showThemeDialog = false },
                    onSelect = { selectedTheme ->
                        triggerClick("select_theme") {
                            themeContext.selectTheme(selectedTheme)
                            showThemeDialog = false
                        }
                    }
                )
            }

            // Slide Up History Panel
            AnimatedVisibility(
                visible = showHistoryPanel,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it })
            ) {
                HistoryPanel(
                    theme = theme,
                    historyList = historyList,
                    onClose = { showHistoryPanel = false },
                    onDelete = { id -> viewModel.deleteCalculation(id) },
                    onClearAll = { viewModel.clearAllHistory() },
                    onExport = { HistoryExporter.exportHistory(context, historyList) },
                    triggerClick = triggerClick
                )
            }
        }
    }
}

@Composable
fun StandardKeypad(
    theme: ThemePreset,
    viewModel: CalculatorViewModel,
    triggerClick: (String, () -> Unit) -> Unit
) {
    val context = LocalContext.current
    
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(380.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val rowModifier = Modifier
            .fillMaxWidth()
            .weight(1f)
        // Row 1: C, DEL, %, /
        Row(modifier = rowModifier, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KeypadButton(text = "C", weight = 1f, containerColor = Color(0x33FF5252), contentColor = Color(0xFFFF5252), modifier = Modifier.testTag("btn_clear")) {
                triggerClick("clear") { viewModel.onClear() }
            }
            KeypadButton(text = "DEL", weight = 1f, containerColor = theme.surface, contentColor = theme.secondaryAccent, modifier = Modifier.testTag("btn_backspace")) {
                triggerClick("backspace") { viewModel.onBackspace() }
            }
            KeypadButton(text = "%", weight = 1f, containerColor = theme.surface, contentColor = theme.secondaryAccent, modifier = Modifier.testTag("btn_mod")) {
                triggerClick("operator_%") { viewModel.onOperatorPress("%") }
            }
            KeypadButton(text = "÷", weight = 1f, containerColor = theme.surface, contentColor = theme.primaryAccent, modifier = Modifier.testTag("btn_div")) {
                triggerClick("operator_÷") { viewModel.onOperatorPress("÷") }
            }
        }
        // Row 2: 7, 8, 9, x
        Row(modifier = rowModifier, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KeypadButton(text = "7", weight = 1f, containerColor = theme.buttonNumeric, contentColor = theme.textPrimary, modifier = Modifier.testTag("btn_7")) {
                triggerClick("digit_7") { viewModel.onDigitPress("7") }
            }
            KeypadButton(text = "8", weight = 1f, containerColor = theme.buttonNumeric, contentColor = theme.textPrimary, modifier = Modifier.testTag("btn_8")) {
                triggerClick("digit_8") { viewModel.onDigitPress("8") }
            }
            KeypadButton(text = "9", weight = 1f, containerColor = theme.buttonNumeric, contentColor = theme.textPrimary, modifier = Modifier.testTag("btn_9")) {
                triggerClick("digit_9") { viewModel.onDigitPress("9") }
            }
            KeypadButton(text = "×", weight = 1f, containerColor = theme.surface, contentColor = theme.primaryAccent, modifier = Modifier.testTag("btn_mul")) {
                triggerClick("operator_×") { viewModel.onOperatorPress("×") }
            }
        }
        // Row 3: 4, 5, 6, -
        Row(modifier = rowModifier, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KeypadButton(text = "4", weight = 1f, containerColor = theme.buttonNumeric, contentColor = theme.textPrimary, modifier = Modifier.testTag("btn_4")) {
                triggerClick("digit_4") { viewModel.onDigitPress("4") }
            }
            KeypadButton(text = "5", weight = 1f, containerColor = theme.buttonNumeric, contentColor = theme.textPrimary, modifier = Modifier.testTag("btn_5")) {
                triggerClick("digit_5") { viewModel.onDigitPress("5") }
            }
            KeypadButton(text = "6", weight = 1f, containerColor = theme.buttonNumeric, contentColor = theme.textPrimary, modifier = Modifier.testTag("btn_6")) {
                triggerClick("digit_6") { viewModel.onDigitPress("6") }
            }
            KeypadButton(text = "-", weight = 1f, containerColor = theme.surface, contentColor = theme.primaryAccent, modifier = Modifier.testTag("btn_sub")) {
                triggerClick("operator_-") { viewModel.onOperatorPress("-") }
            }
        }
        // Row 4: 1, 2, 3, +
        Row(modifier = rowModifier, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KeypadButton(text = "1", weight = 1f, containerColor = theme.buttonNumeric, contentColor = theme.textPrimary, modifier = Modifier.testTag("btn_1")) {
                triggerClick("digit_1") { viewModel.onDigitPress("1") }
            }
            KeypadButton(text = "2", weight = 1f, containerColor = theme.buttonNumeric, contentColor = theme.textPrimary, modifier = Modifier.testTag("btn_2")) {
                triggerClick("digit_2") { viewModel.onDigitPress("2") }
            }
            KeypadButton(text = "3", weight = 1f, containerColor = theme.buttonNumeric, contentColor = theme.textPrimary, modifier = Modifier.testTag("btn_3")) {
                triggerClick("digit_3") { viewModel.onDigitPress("3") }
            }
            KeypadButton(text = "+", weight = 1f, containerColor = theme.surface, contentColor = theme.primaryAccent, modifier = Modifier.testTag("btn_add")) {
                triggerClick("operator_+") { viewModel.onOperatorPress("+") }
            }
        }
        // Row 5: E, 0, ., =
        Row(modifier = rowModifier, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KeypadButton(text = "EE", weight = 1f, containerColor = theme.surface, contentColor = theme.secondaryAccent, modifier = Modifier.testTag("btn_ee")) {
                triggerClick("ee") { viewModel.onScientificExponentPress() }
            }
            KeypadButton(text = "0", weight = 1f, containerColor = theme.buttonNumeric, contentColor = theme.textPrimary, modifier = Modifier.testTag("btn_0")) {
                triggerClick("digit_0") { viewModel.onDigitPress("0") }
            }
            KeypadButton(text = ".", weight = 1f, containerColor = theme.buttonNumeric, contentColor = theme.textPrimary, modifier = Modifier.testTag("btn_dot")) {
                triggerClick("dot") { viewModel.onDecimalPress() }
            }
            KeypadButton(text = "=", weight = 1f, containerColor = theme.primaryAccent, contentColor = theme.background, modifier = Modifier.testTag("btn_equals")) {
                triggerClick("equals") { viewModel.onEvaluate(context) }
            }
        }
    }
}

@Composable
fun ScientificKeypad(
    theme: ThemePreset,
    viewModel: CalculatorViewModel,
    triggerClick: (String, () -> Unit) -> Unit
) {
    val context = LocalContext.current
    
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(380.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val rowModifier = Modifier
            .fillMaxWidth()
            .weight(1f)
        // Row 1: C, DEL, (, )
        Row(modifier = rowModifier, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KeypadButton(text = "C", weight = 1f, containerColor = Color(0x33FF5252), contentColor = Color(0xFFFF5252), modifier = Modifier.testTag("btn_sci_clear")) {
                triggerClick("clear") { viewModel.onClear() }
            }
            KeypadButton(text = "DEL", weight = 1f, containerColor = theme.surface, contentColor = theme.secondaryAccent, modifier = Modifier.testTag("btn_sci_backspace")) {
                triggerClick("backspace") { viewModel.onBackspace() }
            }
            KeypadButton(text = "(", weight = 1f, containerColor = theme.surface, contentColor = theme.secondaryAccent, modifier = Modifier.testTag("btn_parenthesis_open")) {
                triggerClick("paren_open") { viewModel.onParenthesisPress("(") }
            }
            KeypadButton(text = ")", weight = 1f, containerColor = theme.surface, contentColor = theme.secondaryAccent, modifier = Modifier.testTag("btn_parenthesis_close")) {
                triggerClick("paren_close") { viewModel.onParenthesisPress(")") }
            }
        }
        // Row 2: sin, cos, tan, ^
        Row(modifier = rowModifier, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KeypadButton(text = "sin", weight = 1f, containerColor = theme.surface, contentColor = theme.secondaryAccent, modifier = Modifier.testTag("btn_sin")) {
                triggerClick("sin") { viewModel.onFunctionPress("sin") }
            }
            KeypadButton(text = "cos", weight = 1f, containerColor = theme.surface, contentColor = theme.secondaryAccent, modifier = Modifier.testTag("btn_cos")) {
                triggerClick("cos") { viewModel.onFunctionPress("cos") }
            }
            KeypadButton(text = "tan", weight = 1f, containerColor = theme.surface, contentColor = theme.secondaryAccent, modifier = Modifier.testTag("btn_tan")) {
                triggerClick("tan") { viewModel.onFunctionPress("tan") }
            }
            KeypadButton(text = "^", weight = 1f, containerColor = theme.surface, contentColor = theme.primaryAccent, modifier = Modifier.testTag("btn_pow")) {
                triggerClick("operator_^") { viewModel.onOperatorPress("^") }
            }
        }
        // Row 3: log, ln, √, /
        Row(modifier = rowModifier, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KeypadButton(text = "log", weight = 1f, containerColor = theme.surface, contentColor = theme.secondaryAccent, modifier = Modifier.testTag("btn_log")) {
                triggerClick("log") { viewModel.onFunctionPress("log") }
            }
            KeypadButton(text = "ln", weight = 1f, containerColor = theme.surface, contentColor = theme.secondaryAccent, modifier = Modifier.testTag("btn_ln")) {
                triggerClick("ln") { viewModel.onFunctionPress("ln") }
            }
            KeypadButton(text = "√", weight = 1f, containerColor = theme.surface, contentColor = theme.secondaryAccent, modifier = Modifier.testTag("btn_sqrt")) {
                triggerClick("sqrt") { viewModel.onFunctionPress("√") }
            }
            KeypadButton(text = "÷", weight = 1f, containerColor = theme.surface, contentColor = theme.primaryAccent, modifier = Modifier.testTag("btn_sci_div")) {
                triggerClick("operator_÷") { viewModel.onOperatorPress("÷") }
            }
        }
        // Row 4: π, e, E, *
        Row(modifier = rowModifier, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KeypadButton(text = "π", weight = 1f, containerColor = theme.surface, contentColor = theme.secondaryAccent, modifier = Modifier.testTag("btn_pi")) {
                triggerClick("pi") { viewModel.onConstantPress("π") }
            }
            KeypadButton(text = "e", weight = 1f, containerColor = theme.surface, contentColor = theme.secondaryAccent, modifier = Modifier.testTag("btn_e")) {
                triggerClick("e") { viewModel.onConstantPress("e") }
            }
            KeypadButton(text = "EE", weight = 1f, containerColor = theme.surface, contentColor = theme.secondaryAccent, modifier = Modifier.testTag("btn_sci_ee")) {
                triggerClick("ee") { viewModel.onScientificExponentPress() }
            }
            KeypadButton(text = "×", weight = 1f, containerColor = theme.surface, contentColor = theme.primaryAccent, modifier = Modifier.testTag("btn_sci_mul")) {
                triggerClick("operator_×") { viewModel.onOperatorPress("×") }
            }
        }
        // Row 5: - , + , . , =
        Row(modifier = rowModifier, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KeypadButton(
                text = "-",
                weight = 1f,
                containerColor = theme.surface,
                contentColor = theme.primaryAccent,
                modifier = Modifier.testTag("btn_sci_sub")
            ) {
                triggerClick("operator_-") { viewModel.onOperatorPress("-") }
            }
            KeypadButton(
                text = "+",
                weight = 1f,
                containerColor = theme.surface,
                contentColor = theme.primaryAccent,
                modifier = Modifier.testTag("btn_sci_add")
            ) {
                triggerClick("operator_+") { viewModel.onOperatorPress("+") }
            }
            KeypadButton(text = ".", weight = 1f, containerColor = theme.buttonNumeric, contentColor = theme.textPrimary, modifier = Modifier.testTag("btn_sci_dot")) {
                triggerClick("dot") { viewModel.onDecimalPress() }
            }
            KeypadButton(text = "=", weight = 1f, containerColor = theme.primaryAccent, contentColor = theme.background, modifier = Modifier.testTag("btn_sci_equals")) {
                triggerClick("equals") { viewModel.onEvaluate(context) }
            }
        }
    }
}

@Composable
fun RowScope.KeypadButton(
    text: String,
    weight: Float,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .weight(weight)
            .fillMaxHeight()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        color = containerColor,
        shape = RoundedCornerShape(18.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                color = contentColor,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun ThemeSelectionDialog(
    theme: ThemePreset,
    onDismiss: () -> Unit,
    onSelect: (ThemePreset) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Choose Theme",
                color = theme.textPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        containerColor = theme.surface,
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                ThemePreset.values().forEach { preset ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelect(preset) }
                            .border(
                                width = if (preset == theme) 2.dp else 0.dp,
                                color = if (preset == theme) theme.primaryAccent else Color.Transparent,
                                shape = RoundedCornerShape(12.dp)
                            ),
                        color = preset.background,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = preset.displayName,
                                color = preset.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(modifier = Modifier.size(16.dp).background(preset.primaryAccent, CircleShape))
                                Box(modifier = Modifier.size(16.dp).background(preset.secondaryAccent, CircleShape))
                                Box(modifier = Modifier.size(16.dp).background(preset.buttonNumeric, CircleShape))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                context.vibrateAppButton(haptic)
                onDismiss()
            }) {
                Text("Cancel", color = theme.textSecondary)
            }
        }
    )
}

@Composable
fun HistoryPanel(
    theme: ThemePreset,
    historyList: List<Calculation>,
    onClose: () -> Unit,
    onDelete: (Int) -> Unit,
    onClearAll: () -> Unit,
    onExport: () -> Unit,
    triggerClick: (String, () -> Unit) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x90000000)),
        color = theme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { triggerClick("history_back", onClose) },
                        modifier = Modifier.testTag("history_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowBack,
                            contentDescription = "Go Back",
                            tint = theme.textPrimary
                        )
                    }
                    Text(
                        text = "History",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = theme.textPrimary
                        )
                    )
                }

                Row {
                    if (historyList.isNotEmpty()) {
                        // Export Button
                        IconButton(
                            onClick = {
                                triggerClick("history_export") {
                                    onExport()
                                }
                            },
                            modifier = Modifier.testTag("history_export_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "Export History",
                                tint = theme.primaryAccent
                            )
                        }

                        // Clear All Button
                        IconButton(
                            onClick = {
                                triggerClick("history_clear_all") {
                                    onClearAll()
                                }
                            },
                            modifier = Modifier.testTag("history_clear_all_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = "Clear All History",
                                tint = Color(0xFFFF5252)
                            )
                        }
                    }
                }
            }

            // Calculation List
            if (historyList.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.HistoryToggleOff,
                            contentDescription = null,
                            tint = theme.textSecondary,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No history items yet",
                            color = theme.textSecondary,
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag("history_list"),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    items(historyList, key = { it.id }) { calc ->
                        val dateString = remember(calc.timestamp) {
                            val sdf = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault())
                            sdf.format(Date(calc.timestamp))
                        }
                        
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("history_item_${calc.id}"),
                            colors = CardDefaults.cardColors(containerColor = theme.surface),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = dateString,
                                            color = theme.textSecondary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (calc.isVoiceInput) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Surface(
                                                color = theme.primaryAccent.copy(alpha = 0.15f),
                                                shape = CircleShape
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Mic,
                                                        contentDescription = null,
                                                        tint = theme.primaryAccent,
                                                        modifier = Modifier.size(10.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(2.dp))
                                                    Text(
                                                        text = "VOICE",
                                                        color = theme.primaryAccent,
                                                        fontSize = 8.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    IconButton(
                                        onClick = {
                                            context.vibrateAppButton(haptic)
                                            onDelete(calc.id)
                                        },
                                        modifier = Modifier
                                            .size(24.dp)
                                            .testTag("delete_item_button_${calc.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Delete Item",
                                            tint = theme.textSecondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                Text(
                                    text = calc.expression,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontFamily = FontFamily.Monospace,
                                        color = theme.textPrimary
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                Text(
                                    text = "= ${calc.result}",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        color = theme.primaryAccent
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
