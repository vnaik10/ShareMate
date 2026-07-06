package com.example.sharemate.screens.helperscreen
import androidx.compose.ui.platform.LocalContext

import com.example.sharemate.util.FormatUtils

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.*
import com.example.sharemate.R
import com.example.sharemate.data.entity.MemberEntity
import com.example.sharemate.data.model.SplitMode
import com.example.sharemate.ui.theme.*

// ─── Color Palette ────────────────────────────────────────────────────────────
// The main palette is now imported from com.example.sharemate.ui.theme
private val CategorySelected = Color(0xFF2E1E0F)
private val InfoBlue         = Color(0xFF5AC8FA)

// ─── Amount Mode (Total vs Per-Person, for Equal mode only) ──────────────────
enum class AmountMode { TOTAL, PER_PERSON }

// ─── Data Models ─────────────────────────────────────────────────────────────
private data class QuickExpenseCategory(val icon: ImageVector, val label: String)

// ─── Avatar Color Generator ──────────────────────────────────────────────────
private val avatarColors = listOf(
    Color(0xFF8B5CF6), Color(0xFFEC4899), Color(0xFF3B82F6),
    Color(0xFF10B981), Color(0xFFF59E0B), Color(0xFFEF4444),
    Color(0xFF6366F1), Color(0xFF14B8A6), Color(0xFFF97316),
    Color(0xFF84CC16)
)



private fun getAvatarColor(index: Int): Color = avatarColors[index % avatarColors.size]

private fun getInitials(name: String): String =
    name.split(" ").take(2).joinToString("") { it.first().uppercase() }

// ─── Main Screen ─────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickExpenseScreen(
    groupName: String,
    members: List<MemberEntity>,
    currencySymbol: String = "₹",
    defaultSplitMode: SplitMode = SplitMode.EQUAL,
    onDismiss: () -> Unit = {},
    onAddExpense: (description: String, amount: Double, category: String, paidById: Long, memberShares: Map<Long, Double>) -> Unit = { _, _, _, _, _ -> }
) {
    val defaultCategory = stringResource(R.string.cat_food)
    var amountText       by remember { mutableStateOf("") }
    var description      by remember { mutableStateOf("") }
    var activeSplitMode  by remember { mutableStateOf(defaultSplitMode) }
    var amountMode       by remember { mutableStateOf(AmountMode.TOTAL) }
    var selectedCategory by remember { mutableStateOf(defaultCategory) }
    var selectedPayerId  by remember { mutableStateOf(members.firstOrNull()?.id ?: 0L) }
    var splitMemberIds   by remember { mutableStateOf(members.drop(1).map { it.id }.toSet()) }

    // Per-member input state for Percentage / Exact modes
    var memberPercentages by remember { mutableStateOf<Map<Long, String>>(emptyMap()) }
    var memberAmounts     by remember { mutableStateOf<Map<Long, String>>(emptyMap()) }

    // Track whether user has manually typed a description
    var userEditedDescription by remember { mutableStateOf(false) }

    val amountFocusRequester = remember { FocusRequester() }

    val categories = listOf(
        QuickExpenseCategory(Icons.Outlined.Restaurant,    stringResource(R.string.cat_food)),
        QuickExpenseCategory(Icons.Outlined.DirectionsBus, stringResource(R.string.cat_transport)),
        QuickExpenseCategory(Icons.Outlined.Hotel,         stringResource(R.string.cat_stay)),
        QuickExpenseCategory(Icons.Outlined.LocalBar,      stringResource(R.string.cat_drinks)),
        QuickExpenseCategory(Icons.Outlined.TheaterComedy, stringResource(R.string.cat_fun)),
    )

    // Exclude payer from split candidates
    val splitCandidates = remember(members, selectedPayerId) {
        members.filter { it.id != selectedPayerId }
    }

    // Update splitMemberIds when payer changes (remove payer from split)
    LaunchedEffect(selectedPayerId) {
        splitMemberIds = splitMemberIds - selectedPayerId
        // If all removed, auto-select all other candidates
        if (splitMemberIds.isEmpty()) {
            splitMemberIds = members.filter { it.id != selectedPayerId }.map { it.id }.toSet()
        }
    }

    // Set description to category label on first load
    LaunchedEffect(Unit) {
        if (description.isEmpty()) {
            description = selectedCategory
        }
    }

    val baseAmount by remember { derivedStateOf { amountText.toDoubleOrNull() ?: 0.0 } }
    val splitCount by remember { derivedStateOf { splitMemberIds.size } }
    val perPersonAmount by remember {
        derivedStateOf {
            if (splitCount > 0) {
                if (activeSplitMode == SplitMode.EQUAL && amountMode == AmountMode.PER_PERSON) baseAmount
                else baseAmount / splitCount
            } else 0.0
        }
    }
    val totalAmount by remember {
        derivedStateOf {
            if (activeSplitMode == SplitMode.EQUAL && amountMode == AmountMode.PER_PERSON) baseAmount * splitCount
            else baseAmount
        }
    }

    // Per-member share map derived from active split mode
    val memberShareMap by remember {
        derivedStateOf {
            when (activeSplitMode) {
                SplitMode.EQUAL -> splitMemberIds.associateWith { perPersonAmount }
                SplitMode.PERCENTAGE -> splitMemberIds.associateWith { id ->
                    val pct = memberPercentages[id]?.toDoubleOrNull() ?: 0.0
                    baseAmount * pct / 100.0
                }
                SplitMode.EXACT -> splitMemberIds.associateWith { id ->
                    memberAmounts[id]?.toDoubleOrNull() ?: 0.0
                }
            }
        }
    }
    val totalAssigned by remember { derivedStateOf { memberShareMap.values.sum() } }
    val splitValid by remember {
        derivedStateOf {
            when (activeSplitMode) {
                SplitMode.EQUAL -> splitCount > 0
                SplitMode.PERCENTAGE -> {
                    val totalPct = splitMemberIds.sumOf { memberPercentages[it]?.toDoubleOrNull() ?: 0.0 }
                    kotlin.math.abs(totalPct - 100.0) < 0.01
                }
                SplitMode.EXACT -> kotlin.math.abs(totalAssigned - baseAmount) < 0.01
            }
        }
    }

    // Auto-fill per-member inputs when entering Percentage / Exact mode
    LaunchedEffect(activeSplitMode, splitMemberIds.size) {
        when (activeSplitMode) {
            SplitMode.PERCENTAGE -> {
                if (splitMemberIds.isNotEmpty()) {
                    val equalPct = "%.1f".format(100.0 / splitMemberIds.size)
                    memberPercentages = splitMemberIds.associateWith { id ->
                        memberPercentages[id] ?: equalPct
                    }
                }
            }
            SplitMode.EXACT -> {
                if (splitMemberIds.isNotEmpty() && baseAmount > 0) {
                    val equalAmt = "%.2f".format(baseAmount / splitMemberIds.size)
                    memberAmounts = splitMemberIds.associateWith { id ->
                        memberAmounts[id] ?: equalAmt
                    }
                }
            }
            else -> {}
        }
    }

    // Get payer name
    val currentUserId = remember { com.google.firebase.auth.FirebaseAuth.getInstance().uid }
    val payerName by remember(members, selectedPayerId) {
        derivedStateOf {
            val member = members.find { it.id == selectedPayerId }
            val baseName = member?.name?.removeSuffix(" (You)") ?: "Someone"
            if (member?.userId == currentUserId) "$baseName (You)" else baseName
        }
    }

    val canSubmit by remember { derivedStateOf { baseAmount > 0 && splitMemberIds.isNotEmpty() && splitValid } }

    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true
    )

    var isDismissing by remember { mutableStateOf(false) }
    val dismissOffset by animateFloatAsState(
        targetValue = if (isDismissing) 1f else 0f,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "sheetDismiss",
        finishedListener = { if (isDismissing) onDismiss() }
    )
    val animateAndDismiss: () -> Unit = { isDismissing = true }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        dragHandle = null,
        modifier = Modifier.padding(top = 40.dp),
        scrimColor = Color.Black.copy(alpha = 0.32f * (1f - dismissOffset)),
        contentWindowInsets = { BottomSheetDefaults.windowInsets },
        sheetGesturesEnabled = false
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .graphicsLayer { translationY = dismissOffset * size.height }
                .background(BackgroundDark, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
        ) {

            var dragOffset by remember { mutableFloatStateOf(0f) }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp)
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (dragOffset > 80f) animateAndDismiss()
                                dragOffset = 0f
                            },
                            onDragCancel = { dragOffset = 0f },
                            onVerticalDrag = { _, dragAmount ->
                                if (dragAmount > 0) dragOffset += dragAmount
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .background(TextMuted, RoundedCornerShape(2.dp))
                )
            }

            // Header Title Area
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(SurfaceElevated, RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ReceiptLong,
                        contentDescription = "Receipt",
                        tint = GoldAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.new_expense_title),
                        color = TextPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.3).sp
                    )
                    Text(
                        text = groupName.uppercase(),
                        color = TextMuted,
                        fontSize = 11.sp,
                        letterSpacing = 1.4.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

            }

            // ── Scrollable content area ─────────────────────────────────────
            val scrollState = rememberScrollState()

            // Bridge between the sheet's drag-to-dismiss and the inner scroll.
            // Ensures the sheet only starts dismissing when inner content is already
            // scrolled to the very top.
            val overscrollAtTop = remember { mutableFloatStateOf(0f) }

            val sheetScrollConnection = remember {
                object : NestedScrollConnection {
                    override fun onPreScroll(
                        available: Offset,
                        source: NestedScrollSource
                    ): Offset {
                        val delta = available.y
                        return when {
                            // Dragging DOWN while already scrolled to the top
                            delta > 0 && scrollState.value == 0 -> {
                                overscrollAtTop.floatValue += delta
                                if (overscrollAtTop.floatValue > 120f) {
                                    overscrollAtTop.floatValue = 0f
                                    animateAndDismiss()
                                }
                                Offset(0f, delta) // consume so the list doesn't bounce
                            }
                            // Scrolling UP resets the dismiss accumulator
                            delta < 0 -> {
                                overscrollAtTop.floatValue = 0f
                                Offset.Zero
                            }
                            else -> Offset.Zero
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .nestedScroll(sheetScrollConnection)
                    .verticalScroll(scrollState)
            ) {
                // ── Minimal Split Mode Chips ─────────────────────────────────
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.split_label),
                        color = TextMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.5.sp
                    )
                    SplitMode.entries.forEach { mode ->
                        val isActive = activeSplitMode == mode
                        Box(
                            modifier = Modifier
                                .height(30.dp)
                                .background(
                                    if (isActive) GoldAccent.copy(alpha = 0.15f) else SurfaceElevated,
                                    RoundedCornerShape(8.dp)
                                )
                                .then(
                                    if (isActive) Modifier.border(1.dp, GoldMuted, RoundedCornerShape(8.dp))
                                    else Modifier.border(1.dp, Color.Transparent, RoundedCornerShape(8.dp))
                                )
                                .clickable { activeSplitMode = mode }
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when (mode) {
                                    SplitMode.EQUAL -> stringResource(R.string.split_mode_equal)
                                    SplitMode.PERCENTAGE -> stringResource(R.string.split_mode_pct)
                                    SplitMode.EXACT -> stringResource(R.string.split_mode_exact)
                                },
                                color = if (isActive) GoldLight else TextMuted,
                                fontSize = 12.sp,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // ── Total / Per Person toggle (EQUAL mode only) ──────────────
                AnimatedVisibility(
                    visible = activeSplitMode == SplitMode.EQUAL,
                    enter = fadeIn(tween(200)) + expandVertically(tween(200)),
                    exit = fadeOut(tween(150)) + shrinkVertically(tween(150))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .height(38.dp)
                            .background(SurfaceElevated, RoundedCornerShape(10.dp))
                            .padding(3.dp)
                    ) {
                        Row(Modifier.fillMaxSize()) {
                            listOf(stringResource(R.string.amount_mode_total) to AmountMode.TOTAL, stringResource(R.string.amount_mode_per_person) to AmountMode.PER_PERSON).forEach { (label, mode) ->
                                val isSelected = amountMode == mode
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .background(
                                            if (isSelected) SurfaceHighlight else Color.Transparent,
                                            RoundedCornerShape(8.dp)
                                        )
                                        .clickable { amountMode = mode },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        color = if (isSelected) TextPrimary else TextMuted,
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // ── Amount Input ─────────────────────────────────────────────
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Currency + Amount input row
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                    ) {
                        Text(
                            text = currencySymbol,
                            color = GoldAccent,
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(end = 4.dp)
                        )

                        BasicTextField(
                            value = amountText,
                            onValueChange = { newValue ->
                                val filtered = newValue.filter { it.isDigit() || it == '.' }
                                if (filtered.count { it == '.' } <= 1 && filtered.length <= 10) {
                                    amountText = filtered
                                }
                            },
                            textStyle = TextStyle(
                                color = GoldAccent,
                                fontSize = 48.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-2).sp
                            ),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            cursorBrush = SolidColor(GoldLight),
                            modifier = Modifier
                                .width(IntrinsicSize.Min)
                                .focusRequester(amountFocusRequester),
                            decorationBox = { innerTextField ->
                                Box {
                                    if (amountText.isEmpty()) {
                                        Text(
                                            text = "0.00",
                                            color = TextMuted,
                                            fontSize = 48.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = (-2).sp
                                        )
                                    }
                                    innerTextField()
                                }
                            }
                        )
                    }

                    // Gold underline
                    Box(
                        modifier = Modifier
                            .width(52.dp)
                            .height(2.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color.Transparent, GoldAccent, Color.Transparent)
                                )
                            )
                    )

                    // ── Smart Split Breakdown Message ─────────────────────────
                    val showBreakdown by remember { derivedStateOf { baseAmount > 0 && splitCount > 0 } }
                    var isSmartInfoExpanded by remember { mutableStateOf(false) }
                    
                    AnimatedVisibility(
                        visible = showBreakdown,
                        enter = fadeIn(animationSpec = tween(200)) + expandVertically(animationSpec = tween(200)),
                        exit = fadeOut(animationSpec = tween(150)) + shrinkVertically(animationSpec = tween(150))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Smart info card
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SurfaceElevated,
                                border = BorderStroke(1.dp, GoldMuted.copy(alpha = 0.3f)),
                                modifier = Modifier
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) { isSmartInfoExpanded = !isSmartInfoExpanded }
                                    .animateContentSize()
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        // Info icon
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .background(
                                                    GoldAccent.copy(alpha = 0.12f),
                                                    CircleShape
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Info,
                                                contentDescription = null,
                                                tint = GoldLight,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }

                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(R.string.paid_by_split_among, payerName, splitCount),
                                                color = TextSecondary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                            when (activeSplitMode) {
                                                SplitMode.EQUAL -> {
                                                    if (amountMode == AmountMode.TOTAL) {
                                                        Text(
                                                            text = stringResource(R.string.equal_split_per_person_calc, "$currencySymbol${FormatUtils.formatAmount(LocalContext.current, baseAmount)}", splitCount, "$currencySymbol${FormatUtils.formatAmount(LocalContext.current, perPersonAmount)}"),
                                                            color = GoldLight,
                                                            fontSize = 13.sp,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                    } else {
                                                        Text(
                                                            text = stringResource(R.string.equal_split_total_calc, "$currencySymbol${FormatUtils.formatAmount(LocalContext.current, baseAmount)}", splitCount, "$currencySymbol${FormatUtils.formatAmount(LocalContext.current, totalAmount)}"),
                                                            color = GoldLight,
                                                            fontSize = 13.sp,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                    }
                                                }
                                                SplitMode.PERCENTAGE -> {
                                                    val totalPct = splitMemberIds.sumOf { memberPercentages[it]?.toDoubleOrNull() ?: 0.0 }
                                                    Text(
                                                        text = stringResource(R.string.pct_assigned_msg, "%.1f".format(totalPct), "$currencySymbol${FormatUtils.formatAmount(LocalContext.current, baseAmount)}"),
                                                        color = if (kotlin.math.abs(totalPct - 100.0) < 0.01) Color(0xFF34C759) else if (totalPct > 100) Color(0xFFFF6B6B) else GoldAccent,
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                                SplitMode.EXACT -> Text(
                                                    text = stringResource(R.string.exact_assigned_msg, "$currencySymbol${FormatUtils.formatAmount(LocalContext.current, totalAssigned)}", "$currencySymbol${FormatUtils.formatAmount(LocalContext.current, baseAmount)}"),
                                                    color = if (kotlin.math.abs(totalAssigned - baseAmount) < 0.01) Color(0xFF34C759) else if (totalAssigned > baseAmount) Color(0xFFFF6B6B) else GoldAccent,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                        
                                        // Expand Icon
                                        Icon(
                                            imageVector = if (isSmartInfoExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = "Expand",
                                            tint = TextSecondary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    
                                    if (isSmartInfoExpanded) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(1.dp)
                                                .background(DividerColor)
                                        )
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                        ) {
                                            val selectedMembers = members.filter { it.id in splitMemberIds }
                                            val payerFirstName = payerName.removeSuffix(" (You)").split(" ").first()
                                            val displayTotal = baseAmount
                                            val amountString = "$currencySymbol${FormatUtils.formatAmount(LocalContext.current, displayTotal)}"

                                            val annotatedText = buildAnnotatedString {
                                                withStyle(SpanStyle(color = TextPrimary, fontWeight = FontWeight.SemiBold)) {
                                                    append(payerFirstName)
                                                }
                                                withStyle(SpanStyle(color = TextSecondary)) {
                                                    append(stringResource(R.string.paid_verb))
                                                }
                                                if (selectedMembers.size == 1) {
                                                    withStyle(SpanStyle(color = TextPrimary, fontWeight = FontWeight.Medium)) {
                                                        append(selectedMembers[0].name.removeSuffix(" (You)").split(" ").first())
                                                    }
                                                } else if (selectedMembers.size == 2) {
                                                    withStyle(SpanStyle(color = TextPrimary, fontWeight = FontWeight.Medium)) {
                                                        append(selectedMembers[0].name.removeSuffix(" (You)").split(" ").first())
                                                        append(stringResource(R.string.and_ampersand))
                                                        append(selectedMembers[1].name.removeSuffix(" (You)").split(" ").first())
                                                    }
                                                } else if (selectedMembers.size > 2) {
                                                    withStyle(SpanStyle(color = TextPrimary, fontWeight = FontWeight.Medium)) {
                                                        append(selectedMembers[0].name.removeSuffix(" (You)").split(" ").first())
                                                        append(", ")
                                                        append(selectedMembers[1].name.removeSuffix(" (You)").split(" ").first())
                                                        append(" ")
                                                    }
                                                    withStyle(SpanStyle(color = InfoBlue, fontWeight = FontWeight.Bold)) {
                                                        append(stringResource(R.string.plus_more_count, selectedMembers.size - 2))
                                                    }
                                                }
                                                withStyle(SpanStyle(color = TextSecondary)) {
                                                    append(" ")
                                                    append(amountString)
                                                }
                                            }

                                            Text(
                                                text = annotatedText,
                                                fontSize = 13.sp,
                                                lineHeight = 18.sp
                                            )
                                            
                                            Spacer(modifier = Modifier.height(10.dp))

                                            // Show list of who owes what
                                            selectedMembers.forEach { member ->
                                                val memberShare = memberShareMap[member.id] ?: perPersonAmount
                                                val formattedIndAmount = "$currencySymbol${FormatUtils.formatAmount(LocalContext.current, memberShare)}"
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        val index = members.indexOf(member)
                                                        Box(
                                                            modifier = Modifier
                                                                .size(22.dp)
                                                                .background(getAvatarColor(index).copy(alpha = 0.15f), CircleShape),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Text(
                                                                text = getInitials(member.name),
                                                                color = getAvatarColor(index),
                                                                fontSize = 9.sp,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        }
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Text(
                                                            text = member.name.removeSuffix(" (You)"),
                                                            color = TextPrimary,
                                                            fontSize = 13.sp
                                                        )
                                                    }
                                                    Text(
                                                        text = stringResource(R.string.owes_amount, formattedIndAmount),
                                                        color = GoldMuted,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // ── Description ──────────────────────────────────────────────
                SectionLabel(stringResource(R.string.description_section))
                Spacer(modifier = Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .background(SurfaceElevated, RoundedCornerShape(12.dp))
                        .border(
                            1.dp,
                            if (description.isNotEmpty()) GoldMuted.copy(alpha = 0.3f) else Color.Transparent,
                            RoundedCornerShape(12.dp)
                        )
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    BasicTextField(

                        value = description,
                        onValueChange = {
                            description = it
                            userEditedDescription = true
                        },
                        textStyle = TextStyle(color = TextPrimary, fontSize = 14.sp),
                        cursorBrush = SolidColor(GoldAccent),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        decorationBox = { inner ->
                            if (description.isEmpty()) {
                                Text(stringResource(R.string.expense_description_hint), color = TextMuted, fontSize = 14.sp)
                            }
                            inner()
                        }
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                // ── Category ─────────────────────────────────────────────────
                SectionLabel(stringResource(R.string.category_section))
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        val isSelected = selectedCategory == cat.label
                        Row(
                            modifier = Modifier
                                .height(40.dp)
                                .background(
                                    if (isSelected) CategorySelected else SurfaceElevated,
                                    RoundedCornerShape(10.dp)
                                )
                                .then(
                                    if (isSelected)
                                        Modifier.border(1.dp, GoldMuted, RoundedCornerShape(10.dp))
                                    else Modifier
                                )
                                .clickable {
                                    selectedCategory = cat.label
                                    // Auto-fill description when category is tapped
                                    // (unless the user has manually typed something)
                                    if (!userEditedDescription || description.isEmpty() ||
                                        categories.any { it.label == description }
                                    ) {
                                        description = cat.label
                                        userEditedDescription = false
                                    }
                                }
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Icon(
                                imageVector = cat.icon,
                                contentDescription = cat.label,
                                tint = if (isSelected) GoldLight else TextSecondary,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = cat.label,
                                color = if (isSelected) GoldLight else TextSecondary,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                // ── Paid By ──────────────────────────────────────────────────
                SectionLabel(stringResource(R.string.paid_by_section))
                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    members.forEachIndexed { index, member ->
                        val color = getAvatarColor(index)
                        val isSelected = selectedPayerId == member.id
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { selectedPayerId = member.id }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .background(color.copy(alpha = 0.18f), CircleShape)
                                    .then(
                                        if (isSelected)
                                            Modifier.border(2.dp, GoldAccent, CircleShape)
                                        else
                                            Modifier.border(2.dp, Color.Transparent, CircleShape)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = getInitials(member.name),
                                    color = color,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(5.dp))
                            val displayName = member.name.removeSuffix(" (You)")
                            Text(
                                text = if (member.userId == currentUserId) "$displayName (You)" else displayName,
                                color = if (isSelected) GoldLight else TextSecondary,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                            )
                            // "Paying" badge
                            if (isSelected) {
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = stringResource(R.string.paying_badge),
                                    color = GoldAccent,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .padding(horizontal = 20.dp)
                        .background(DividerColor)
                )

                Spacer(modifier = Modifier.height(20.dp))

                // ── Split Among (payer excluded) ─────────────────────────────
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.split_among_section),
                            color = TextMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.2.sp
                        )
                        // Show count badge
                        if (splitMemberIds.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .background(GoldAccent.copy(alpha = 0.15f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "${splitMemberIds.size}",
                                    color = GoldLight,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Text(
                        text = if (splitMemberIds.size == splitCandidates.size) stringResource(R.string.deselect_all_btn) else stringResource(R.string.select_all_btn),
                        color = GoldAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.8.sp,
                        modifier = Modifier.clickable {
                            splitMemberIds = if (splitMemberIds.size == splitCandidates.size) {
                                emptySet()
                            } else {
                                splitCandidates.map { it.id }.toSet()
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (splitCandidates.isEmpty()) {
                    Text(
                        text = stringResource(R.string.no_other_members_to_split),
                        color = TextMuted,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                    )
                } else {
                    val currentUserId = com.google.firebase.auth.FirebaseAuth.getInstance().uid
                    splitCandidates.forEach { member ->
                        val isSelected = splitMemberIds.contains(member.id)
                        val index = members.indexOf(member)
                        val color = getAvatarColor(index)
                        val displayName = member.name.removeSuffix(" (You)")
                        SplitMemberRow(
                            name = if (member.userId == currentUserId) "$displayName (You)" else displayName,
                            initials = getInitials(displayName),
                            avatarColor = color,
                            isSelected = isSelected,
                            shareAmount = if (isSelected && baseAmount > 0 && splitCount > 0) {
                                val share = memberShareMap[member.id] ?: 0.0
                                "$currencySymbol${FormatUtils.formatAmount(LocalContext.current, share)}"
                            } else null,
                            editableValue = if (isSelected) when (activeSplitMode) {
                                SplitMode.PERCENTAGE -> memberPercentages[member.id] ?: ""
                                SplitMode.EXACT -> memberAmounts[member.id] ?: ""
                                SplitMode.EQUAL -> null
                            } else null,
                            editableSuffix = when (activeSplitMode) {
                                SplitMode.PERCENTAGE -> "%"
                                else -> ""
                            },
                            onEditableValueChange = if (isSelected && activeSplitMode != SplitMode.EQUAL) {
                                { newValue: String ->
                                    when (activeSplitMode) {
                                        SplitMode.PERCENTAGE -> memberPercentages = memberPercentages + (member.id to newValue)
                                        SplitMode.EXACT -> memberAmounts = memberAmounts + (member.id to newValue)
                                        else -> {}
                                    }
                                }
                            } else null,
                            onToggle = {
                                splitMemberIds = if (isSelected) {
                                    splitMemberIds - member.id
                                } else {
                                    splitMemberIds + member.id
                                }
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // ── Validation Status ──
                val validationColor = when {
                    splitCount == 0 -> TextMuted
                    splitValid -> Color(0xFF34C759)       // Green ✔
                    else -> {
                        val progress = when (activeSplitMode) {
                            SplitMode.PERCENTAGE -> splitMemberIds.sumOf { memberPercentages[it]?.toDoubleOrNull() ?: 0.0 } / 100.0
                            SplitMode.EXACT -> if (baseAmount > 0) totalAssigned / baseAmount else 0.0
                            else -> 1.0
                        }
                        if (progress > 1.0) Color(0xFFFF6B6B) // Red ❌
                        else GoldAccent                        // Amber ⚠
                    }
                }
                val validationIcon = when {
                    splitCount == 0 -> "⊘"
                    splitValid -> "✔"
                    else -> {
                        val progress = when (activeSplitMode) {
                            SplitMode.PERCENTAGE -> splitMemberIds.sumOf { memberPercentages[it]?.toDoubleOrNull() ?: 0.0 } / 100.0
                            SplitMode.EXACT -> if (baseAmount > 0) totalAssigned / baseAmount else 0.0
                            else -> 1.0
                        }
                        if (progress > 1.0) "✘" else "⚠"
                    }
                }

                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = validationIcon,
                        color = validationColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = when (activeSplitMode) {
                            SplitMode.EQUAL -> if (amountMode == AmountMode.TOTAL) stringResource(R.string.equally_split_msg) else stringResource(R.string.per_person_total_msg, "$currencySymbol${FormatUtils.formatAmount(LocalContext.current, totalAmount)}")
                            SplitMode.PERCENTAGE -> {
                                val totalPct = splitMemberIds.sumOf { memberPercentages[it]?.toDoubleOrNull() ?: 0.0 }
                                if (splitValid) stringResource(R.string.balanced_msg) else stringResource(R.string.pct_of_100_msg, "%.1f".format(totalPct))
                            }
                            SplitMode.EXACT -> {
                                if (splitValid) stringResource(R.string.balanced_msg)
                                else stringResource(R.string.assigned_of_base, "$currencySymbol${FormatUtils.formatAmount(LocalContext.current, totalAssigned)}", "$currencySymbol${FormatUtils.formatAmount(LocalContext.current, baseAmount)}")
                            }
                        },
                        color = validationColor,
                        fontSize = 12.sp
                    )
                }

                // Validation progress bar for Percentage / Exact modes
                if (activeSplitMode != SplitMode.EQUAL && splitCount > 0 && baseAmount > 0) {
                    val progress = when (activeSplitMode) {
                        SplitMode.PERCENTAGE -> {
                            val totalPct = splitMemberIds.sumOf { memberPercentages[it]?.toDoubleOrNull() ?: 0.0 }
                            (totalPct / 100.0).coerceIn(0.0, 1.5)
                        }
                        SplitMode.EXACT -> (totalAssigned / baseAmount).coerceIn(0.0, 1.5)
                        else -> 1.0
                    }
                    val barColor = when {
                        kotlin.math.abs(progress - 1.0) < 0.005 -> Color(0xFF34C759)
                        progress > 1.0 -> Color(0xFFFF6B6B)
                        else -> GoldAccent
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp)
                            .height(3.dp)
                            .background(SurfaceElevated, RoundedCornerShape(2.dp))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress.toFloat().coerceAtMost(1f))
                                .fillMaxHeight()
                                .background(barColor, RoundedCornerShape(2.dp))
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // ── Smart Preview 🔥 ────────────────────────────────────────
                val showPreview by remember { derivedStateOf { baseAmount > 0 && splitCount > 0 && splitValid } }
                AnimatedVisibility(
                    visible = showPreview,
                    enter = fadeIn(tween(250)) + expandVertically(tween(250)),
                    exit = fadeOut(tween(150)) + shrinkVertically(tween(150))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .background(SurfaceElevated.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                            .border(1.dp, GoldMuted.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.preview_section),
                            color = TextMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        splitMemberIds.forEach { memberId ->
                            val member = members.find { it.id == memberId }
                            val share = memberShareMap[memberId] ?: 0.0
                            if (member != null && share > 0) {
                                val displayName = member.name.removeSuffix(" (You)").split(" ").first()
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.name_owes, displayName),
                                        color = TextSecondary,
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        text = "$currencySymbol${FormatUtils.formatAmount(LocalContext.current, share)}",
                                        color = GoldLight,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom spacer to ensure content doesn't hide behind the button
                Spacer(modifier = Modifier.height(100.dp))
            }

            // ── Sticky Add Expense CTA ────────────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BackgroundDark)
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                // Validation message
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Show a helpful hint if button is disabled
                    if (!canSubmit) {
                        Text(
                            text = when {
                                baseAmount <= 0 && splitMemberIds.isEmpty() ->
                                    stringResource(R.string.err_enter_amount_and_members)
                                baseAmount <= 0 ->
                                    stringResource(R.string.err_enter_amount)
                                splitMemberIds.isEmpty() ->
                                    stringResource(R.string.err_select_member)
                                else -> ""
                            },
                            color = TextMuted,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(bottom = 10.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .background(
                                if (canSubmit)
                                    Brush.horizontalGradient(
                                        listOf(GoldMuted, GoldAccent, GoldLight)
                                    )
                                else
                                    Brush.horizontalGradient(
                                        listOf(
                                            SurfaceElevated,
                                            SurfaceHighlight,
                                            SurfaceElevated
                                        )
                                    ),
                                RoundedCornerShape(16.dp)
                            )
                            .then(
                                if (canSubmit) Modifier.clickable {
                                    onAddExpense(
                                        description.ifBlank { selectedCategory },
                                        totalAmount,
                                        selectedCategory,
                                        selectedPayerId,
                                        memberShareMap
                                    )
                                } else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (canSubmit) Icons.Rounded.Check else Icons.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = if (canSubmit) Color(0xFF1A0E04) else TextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = if (canSubmit) {
                                    stringResource(R.string.add_expense_with_amount_btn, "$currencySymbol${FormatUtils.formatAmount(LocalContext.current, totalAmount)}")
                                } else {
                                    stringResource(R.string.add_expense_btn)
                                },
                                color = if (canSubmit) Color(0xFF1A0E04) else TextMuted,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.2.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

// ─── Split Member Row ─────────────────────────────────────────────────────────
@Composable
fun SplitMemberRow(
    name: String,
    initials: String,
    avatarColor: Color,
    isSelected: Boolean,
    shareAmount: String? = null,
    editableValue: String? = null,
    editableSuffix: String = "",
    onEditableValueChange: ((String) -> Unit)? = null,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() }
            .padding(horizontal = 20.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .background(avatarColor.copy(alpha = 0.15f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initials,
                color = avatarColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                color = TextPrimary,
                fontSize = 15.sp
            )
            // Show per-person share amount if selected and amount is entered
            if (isSelected && shareAmount != null) {
                Text(
                    text = "owes $shareAmount",
                    color = GoldAccent.copy(alpha = 0.7f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Inline edit field for Percentage / Exact modes
        if (isSelected && editableValue != null && onEditableValueChange != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(end = 8.dp)
            ) {
                BasicTextField(
                    value = editableValue,
                    onValueChange = { v ->
                        val filtered = v.filter { it.isDigit() || it == '.' }
                        if (filtered.count { it == '.' } <= 1 && filtered.length <= 8) {
                            onEditableValueChange(filtered)
                        }
                    },
                    textStyle = TextStyle(
                        color = GoldAccent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    cursorBrush = SolidColor(GoldLight),
                    modifier = Modifier.width(58.dp),
                    decorationBox = { inner ->
                        Box(
                            modifier = Modifier
                                .background(SurfaceElevated, RoundedCornerShape(8.dp))
                                .border(1.dp, GoldMuted.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            contentAlignment = Alignment.CenterEnd
                        ) { inner() }
                    }
                )
                if (editableSuffix.isNotEmpty()) {
                    Text(
                        text = editableSuffix,
                        color = TextMuted,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(start = 3.dp)
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .size(26.dp)
                .background(
                    if (isSelected) GoldAccent else SurfaceElevated,
                    RoundedCornerShape(8.dp)
                )
                .then(
                    if (!isSelected)
                        Modifier.border(1.dp, DividerColor, RoundedCornerShape(8.dp))
                    else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Selected",
                    tint = BackgroundDark,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

// ─── Section Label ────────────────────────────────────────────────────────────
@Composable
fun SectionLabel(text: String) {
    Text(
        text = text,
        color = TextMuted,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.2.sp,
        modifier = Modifier.padding(horizontal = 20.dp)
    )
}