package com.example.sharemate.ui.components
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.example.sharemate.R
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

// ─────────────────────────────────────────────────────────────────────────────
// ShareMate Design Tokens
// ─────────────────────────────────────────────────────────────────────────────
private val BgDark        = Color(0xFF0D0D0F)
private val SurfaceDark   = Color(0xFF1C1C1E)
private val SurfaceVar    = Color(0xFF2C2C2E)
private val OrangePri     = Color(0xFFFF9500)
private val OrangeDeep    = Color(0xFFCC7200)
private val OrangeGlow    = Color(0x45FF9500)
private val OrangeSub     = Color(0x1AFF9500)
private val ErrorRed      = Color(0xFFFF453A)
private val ErrorRedSub   = Color(0x22FF453A)
private val FnBg          = Color(0xFF3A3A3C)
private val TextPrimary   = Color(0xFFF5F5F5)
private val TextSub       = Color(0xFF8E8E93)
private val TextGhost     = Color(0xFF48484A)

// ─────────────────────────────────────────────────────────────────────────────
// Domain Model
// ─────────────────────────────────────────────────────────────────────────────
data class CalculationRecord(
    val expression: String,
    val result: String,
    val id: Long = System.nanoTime()
)

// ─────────────────────────────────────────────────────────────────────────────
// Number Formatting Helper
// ─────────────────────────────────────────────────────────────────────────────
private fun formatNumber(value: Double, errorStr: String = "Error"): String {
    if (value.isNaN())       return errorStr
    if (value.isInfinite())  return if (value > 0) "∞" else "-∞"

    return if (value % 1.0 == 0.0) {
        val longVal = value.toLong()
        if (longVal.toString().length > 13) String.format("%.4e", value)
        else longVal.toString()
    } else {
        val formatted = String.format("%.8f", value).trimEnd('0').trimEnd('.')
        if (formatted.length > 13) String.format("%.4e", value) else formatted
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// FloatingCalculator — Main Composable
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun FloatingCalculator(onDismiss: () -> Unit) {
    val calcError = stringResource(R.string.calc_error)

    // ── Calculator State ─────────────────────────────────────────────────────
    var displayText        by remember { mutableStateOf("0") }
    var operator           by remember { mutableStateOf<String?>(null) }
    var firstOperand       by remember { mutableStateOf<Double?>(null) }
    var shouldResetDisplay by remember { mutableStateOf(false) }
    var activeOperator     by remember { mutableStateOf<String?>(null) }
    var isError            by remember { mutableStateOf(false) }
    var expressionHint     by remember { mutableStateOf("") }

    // ── History State ────────────────────────────────────────────────────────
    var showHistory        by remember { mutableStateOf(false) }
    val history            = remember { mutableStateListOf<CalculationRecord>() }
    val historyScrollState = rememberLazyListState()

    // ─────────────────────────────────────────────────────────────────────────
    // Core Arithmetic
    // ─────────────────────────────────────────────────────────────────────────
    fun calculate(a: Double, op: String, b: Double): Double = when (op) {
        "+"  -> a + b
        "−"  -> a - b
        "×"  -> a * b
        "÷"  -> if (b != 0.0) a / b else Double.POSITIVE_INFINITY
        else -> b
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Input Handlers
    // ─────────────────────────────────────────────────────────────────────────
    fun clearErrorIfNeeded() {
        if (isError) {
            displayText = "0"
            firstOperand = null
            operator = null
            activeOperator = null
            shouldResetDisplay = false
            isError = false
            expressionHint = ""
        }
    }

    fun onNumberClick(digit: String) {
        clearErrorIfNeeded()
        if (!shouldResetDisplay && displayText.length >= 12) return
        if (shouldResetDisplay || displayText == "0") {
            displayText = digit
            shouldResetDisplay = false
        } else {
            displayText += digit
        }
    }

    fun onDecimalClick() {
        clearErrorIfNeeded()
        if (shouldResetDisplay) {
            displayText = "0."
            shouldResetDisplay = false
            return
        }
        if ("." !in displayText) {
            displayText += "."
        }
    }

    fun onOperatorClick(op: String) {
        if (isError) return
        val currentVal = displayText.toDoubleOrNull() ?: 0.0

        if (firstOperand == null) {
            firstOperand = currentVal
            expressionHint = "${formatNumber(currentVal, calcError)} $op"
        } else if (operator != null && !shouldResetDisplay) {
            val result = calculate(firstOperand!!, operator!!, currentVal)
            if (result.isInfinite() || result.isNaN()) {
                displayText = formatNumber(result, calcError)
                isError = true
                expressionHint = ""
                history.add(
                    0, CalculationRecord(
                        expression = "${formatNumber(firstOperand!!, calcError)} $operator ${formatNumber(currentVal, calcError)} =",
                        result = formatNumber(result, calcError)
                    )
                )
                return
            }
            firstOperand = result
            displayText = formatNumber(result, calcError)
            expressionHint = "${formatNumber(result, calcError)} $op"
        } else {
            expressionHint = "${formatNumber(firstOperand!!, calcError)} $op"
        }

        operator = op
        activeOperator = op
        shouldResetDisplay = true
    }

    fun onEqualsClick() {
        if (isError) return
        val currentVal = displayText.toDoubleOrNull() ?: 0.0
        if (firstOperand == null || operator == null) return

        val expr = "${formatNumber(firstOperand!!, calcError)} $operator ${formatNumber(currentVal, calcError)}"
        val result = calculate(firstOperand!!, operator!!, currentVal)
        val resultStr = formatNumber(result, calcError)

        history.add(0, CalculationRecord(expression = "$expr =", result = resultStr))

        if (result.isInfinite() || result.isNaN()) {
            isError = true
            displayText = resultStr
            expressionHint = "$expr ="
        } else {
            displayText = resultStr
            expressionHint = "$expr ="
        }

        firstOperand = null
        operator = null
        activeOperator = null
        shouldResetDisplay = true
    }

    fun onAllClear() {
        displayText = "0"
        firstOperand = null
        operator = null
        activeOperator = null
        shouldResetDisplay = false
        isError = false
        expressionHint = ""
    }

    fun onBackspace() {
        if (isError) { onAllClear(); return }
        if (shouldResetDisplay) return
        displayText = if (displayText.length > 1) displayText.dropLast(1) else "0"
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Dialog Shell
    // ─────────────────────────────────────────────────────────────────────────
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.70f))
                .pointerInput(Unit) { detectTapGestures { onDismiss() } },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(316.dp)
                    .wrapContentHeight()
                    .pointerInput(Unit) { detectTapGestures { /* consume */ } }
            ) {
                // Ambient glow ring
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .shadow(
                            elevation = 52.dp,
                            shape = RoundedCornerShape(28.dp),
                            ambientColor = OrangeGlow,
                            spotColor   = OrangeGlow
                        )
                )

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(0.dp)
                    ) {

                        // ── Header Row ───────────────────────────────────
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.calculator_title),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.2.sp,
                                color = TextSub
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SmallIconButton(
                                    onClick = { showHistory = !showHistory },
                                    tint = if (showHistory) OrangePri else TextSub,
                                    bgColor = if (showHistory) OrangeSub else SurfaceVar
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.History,
                                        contentDescription = stringResource(R.string.calc_history_desc),
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                                SmallIconButton(onClick = onDismiss, tint = TextSub) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = stringResource(R.string.close_calc_desc),
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        // ── History Panel ─────────────────────────────────
                        AnimatedVisibility(
                            visible = showHistory,
                            enter = expandVertically(tween(280, easing = EaseOutCubic)) + fadeIn(tween(200)),
                            exit  = shrinkVertically(tween(220, easing = EaseInCubic)) + fadeOut(tween(150))
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(164.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(BgDark)
                                ) {
                                    if (history.isEmpty()) {
                                        Column(
                                            modifier = Modifier.fillMaxSize(),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(stringResource(R.string.no_calculations_yet), fontSize = 12.sp, color = TextGhost)
                                            Text(stringResource(R.string.calc_results_appear_here), fontSize = 10.sp, color = TextGhost.copy(alpha = 0.6f))
                                        }
                                    } else {
                                        LazyColumn(
                                            state = historyScrollState,
                                            modifier = Modifier.fillMaxSize(),
                                            contentPadding = PaddingValues(vertical = 8.dp, horizontal = 14.dp),
                                            verticalArrangement = Arrangement.spacedBy(1.dp)
                                        ) {
                                            items(history, key = { it.id }) { record ->
                                                HistoryRow(
                                                    record = record,
                                                    onTap = {
                                                        displayText = record.result
                                                        firstOperand = null
                                                        operator = null
                                                        activeOperator = null
                                                        shouldResetDisplay = true
                                                        isError = false
                                                        expressionHint = record.expression
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp, end = 4.dp),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    AnimatedVisibility(visible = history.isNotEmpty()) {
                                        TextButton(
                                            onClick = { history.clear() },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                                        ) {
                                            Text(stringResource(R.string.clear_history_btn), fontSize = 11.sp, color = ErrorRed.copy(alpha = 0.80f))
                                        }
                                    }
                                }
                            }
                        }

                        // ── Display ──────────────────────────────────────
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color(0xFF1A1A1C), BgDark)
                                    )
                                )
                                .padding(horizontal = 18.dp, vertical = 14.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.End
                            ) {
                                AnimatedVisibility(
                                    visible = expressionHint.isNotEmpty(),
                                    enter = fadeIn(tween(160)),
                                    exit  = fadeOut(tween(100))
                                ) {
                                    Text(
                                        text = expressionHint,
                                        fontSize = 12.sp,
                                        color = TextSub,
                                        textAlign = TextAlign.End,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.height(2.dp))

                                val displayColor by animateColorAsState(
                                    targetValue = if (isError) ErrorRed else TextPrimary,
                                    animationSpec = tween(220),
                                    label = "display_color"
                                )
                                Text(
                                    text = displayText,
                                    fontSize = when {
                                        displayText.length > 11 -> 20.sp
                                        displayText.length > 8  -> 28.sp
                                        displayText.length > 5  -> 34.sp
                                        else                    -> 42.sp
                                    },
                                    fontWeight = FontWeight.Light,
                                    color = displayColor,
                                    textAlign = TextAlign.End,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        // ── Button Grid ───────────────────────────────────
                        // Button height constant; width fills via weight(1f) in each Row.
                        val btnH = 64.dp
                        val gap  = 7.dp

                        Column(verticalArrangement = Arrangement.spacedBy(gap)) {

                            // ─ Row 1: AC  ×  ÷  ⌫ ──────────────────────
                            // AC label changes to "C" when there is pending state
                            val clearLabel = if (
                                firstOperand != null || operator != null ||
                                displayText != "0" || isError
                            ) "C" else "AC"

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(gap),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                // AC / C — clear key
                                CalcKey(
                                    label = clearLabel,
                                    modifier = Modifier.weight(1f).height(btnH),
                                    bgColor = ErrorRedSub,
                                    labelColor = ErrorRed,
                                    onClick = { onAllClear() }
                                )
                                // × — multiplication (moved here beside AC)
                                CalcKey(
                                    label = "×",
                                    modifier = Modifier.weight(1f).height(btnH),
                                    isOperator = true,
                                    isActive = activeOperator == "×",
                                    onClick = { onOperatorClick("×") }
                                )
                                // ÷ — division (replaced % position)
                                CalcKey(
                                    label = "÷",
                                    modifier = Modifier.weight(1f).height(btnH),
                                    isOperator = true,
                                    isActive = activeOperator == "÷",
                                    onClick = { onOperatorClick("÷") }
                                )
                                // ⌫ — backspace (replaced ÷ position)
                                CalcKey(
                                    label = "⌫",
                                    modifier = Modifier.weight(1f).height(btnH),
                                    isFunction = true,
                                    onClick = { onBackspace() }
                                )
                            }

                            // ─ Row 2: 7  8  9  + ────────────────────────
                            // + (addition) replaces the old × position
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(gap),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                CalcKey("7", Modifier.weight(1f).height(btnH)) { onNumberClick("7") }
                                CalcKey("8", Modifier.weight(1f).height(btnH)) { onNumberClick("8") }
                                CalcKey("9", Modifier.weight(1f).height(btnH)) { onNumberClick("9") }
                                CalcKey(
                                    label = "+",
                                    modifier = Modifier.weight(1f).height(btnH),
                                    isOperator = true,
                                    isActive = activeOperator == "+",
                                    onClick = { onOperatorClick("+") }
                                )
                            }

                            // ─ Row 3: 4  5  6  − ────────────────────────
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(gap),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                CalcKey("4", Modifier.weight(1f).height(btnH)) { onNumberClick("4") }
                                CalcKey("5", Modifier.weight(1f).height(btnH)) { onNumberClick("5") }
                                CalcKey("6", Modifier.weight(1f).height(btnH)) { onNumberClick("6") }
                                CalcKey(
                                    label = "−",
                                    modifier = Modifier.weight(1f).height(btnH),
                                    isOperator = true,
                                    isActive = activeOperator == "−",
                                    onClick = { onOperatorClick("−") }
                                )
                            }

                            // ─ Rows 4–5: [1 2 3 / tall=] + [0wide .] ────
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(gap),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                // Left 3-column section
                                Column(
                                    modifier = Modifier.weight(3f),
                                    verticalArrangement = Arrangement.spacedBy(gap)
                                ) {
                                    // Sub-row: 1  2  3
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(gap),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        CalcKey("1", Modifier.weight(1f).height(btnH)) { onNumberClick("1") }
                                        CalcKey("2", Modifier.weight(1f).height(btnH)) { onNumberClick("2") }
                                        CalcKey("3", Modifier.weight(1f).height(btnH)) { onNumberClick("3") }
                                    }
                                    // Sub-row: 0(wide)  .
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(gap),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        CalcKey(
                                            "0",
                                            Modifier.weight(2f).height(btnH)
                                        ) { onNumberClick("0") }
                                        CalcKey(
                                            ".",
                                            Modifier.weight(1f).height(btnH)
                                        ) { onDecimalClick() }
                                    }
                                }

                                // Tall = button — weight(1f) applied here inside Row's RowScope
                                TallEqualsButton(
                                    modifier = Modifier.weight(1f),
                                    btnH = btnH,
                                    gap = gap,
                                    onClick = { onEqualsClick() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// TallEqualsButton
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun TallEqualsButton(
    modifier: Modifier = Modifier,   // caller passes weight(1f) from inside Row
    btnH: Dp,
    gap: Dp,
    onClick: () -> Unit
) {
    var pressed by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.87f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "eq_scale"
    )

    Box(
        modifier = modifier
            .height(btnH * 2 + gap)
            .scale(scale)
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.verticalGradient(colors = listOf(OrangePri, OrangeDeep))
            )
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        tryAwaitRelease()
                        pressed = false
                    },
                    onTap = { onClick() }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "=",
            fontSize = 30.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF1A0A00)
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// SmallIconButton
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun SmallIconButton(
    onClick: () -> Unit,
    tint: Color = TextSub,
    bgColor: Color = SurfaceVar,
    content: @Composable () -> Unit
) {
    val bgAnim by animateColorAsState(
        targetValue = bgColor,
        animationSpec = tween(200),
        label = "icon_btn_bg"
    )
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bgAnim),
        contentAlignment = Alignment.Center
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.size(28.dp),
            colors = IconButtonDefaults.iconButtonColors(contentColor = tint)
        ) { content() }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// HistoryRow
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun HistoryRow(
    record: CalculationRecord,
    onTap: () -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    val bg by animateColorAsState(
        targetValue = if (pressed) SurfaceVar else Color.Transparent,
        animationSpec = tween(100),
        label = "history_bg"
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = { pressed = true; tryAwaitRelease(); pressed = false },
                    onTap = { onTap() }
                )
            }
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        Column(horizontalAlignment = Alignment.End, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = record.expression,
                fontSize = 11.sp,
                color = TextSub,
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = record.result,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                textAlign = TextAlign.End
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// CalcKey — individual button with spring press animation
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun CalcKey(
    label: String,
    modifier: Modifier = Modifier.size(64.dp),
    isOperator: Boolean = false,
    isFunction: Boolean = false,
    isActive: Boolean = false,
    bgColor: Color? = null,
    labelColor: Color? = null,
    onClick: () -> Unit
) {
    var pressed by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.87f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "key_scale"
    )

    val resolvedBg by animateColorAsState(
        targetValue = bgColor ?: when {
            isActive                 -> OrangePri.copy(alpha = 0.18f)
            isOperator || isFunction -> FnBg
            else                     -> SurfaceVar
        },
        animationSpec = tween(180),
        label = "key_bg"
    )

    val resolvedLabelColor = labelColor ?: when {
        isActive   -> OrangePri
        isOperator -> OrangePri.copy(alpha = 0.80f)
        isFunction -> Color(0xFFBEBEC0)
        else       -> TextPrimary
    }

    Box(
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(18.dp))
            .background(resolvedBg)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = { pressed = true; tryAwaitRelease(); pressed = false },
                    onTap = { onClick() }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = if (label.length > 2) 15.sp else 20.sp,
            fontWeight = when {
                isActive || isOperator -> FontWeight.SemiBold
                else                   -> FontWeight.Medium
            },
            color = resolvedLabelColor
        )
    }
}