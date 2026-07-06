package com.example.sharemate.screens.member

import com.example.sharemate.util.FormatUtils

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import com.example.sharemate.ui.components.FloatingCalculator
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.sharemate.data.entity.ExpenseEntity
import com.example.sharemate.data.entity.MemberEntity
import com.example.sharemate.data.entity.SpaceEntity
import com.example.sharemate.data.viewmodel.ExpenseViewModel
import com.example.sharemate.util.SpaceManager.currentSpace
import com.example.sharemate.R
import com.example.sharemate.data.model.SplitMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import com.example.sharemate.screens.helperscreen.AmountMode
import com.example.sharemate.ui.components.LocalToastController
import com.example.sharemate.ui.components.ToastType
import com.example.sharemate.util.PreferencesManager
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.abs


data class ExpenseCategory(
    val emoji: String,
    val name: String,
    val color: Color
)

val expenseCategories = listOf(
    ExpenseCategory("🍔", "Food", Color(0xFFFF6B6B)),
    ExpenseCategory("🚗", "Transport", Color(0xFF4ECDC4)),
    ExpenseCategory("🎬", "Entertainment", Color(0xFFFFBE0B)),
    ExpenseCategory("🛒", "Groceries", Color(0xFF95E1D3)),
    ExpenseCategory("☕", "Coffee", Color(0xFFC7956D)),
    ExpenseCategory("🎮", "Gaming", Color(0xFF9D84B7)),
    ExpenseCategory("💊", "Medical", Color(0xFFFF8787)),
    ExpenseCategory("📚", "Education", Color(0xFF74B9FF)),
    ExpenseCategory("🏠", "Rent", Color(0xFFFD79A8)),
    ExpenseCategory("✏️", "Other", Color(0xFFB2BEB5)),
    ExpenseCategory("🛍️", "Shopping", Color(0xFFFF9FF3)),
    ExpenseCategory("✈️", "Travel", Color(0xFF54A0FF))
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemberDetailScreen(
    viewModel: ExpenseViewModel,
    spaceId: Long,
    memberId: Long,
    memberName: String,
    onBackClick: () -> Unit
) {
    val membersRaw by viewModel.getMembersForSpace(spaceId)
        .collectAsStateWithLifecycle(initialValue = null)
    val members = membersRaw ?: emptyList()
    val allExpensesRaw by viewModel.getExpensesForSpace(spaceId)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val allExpenses = allExpensesRaw ?: emptyList()

    val otherMembers = remember(members, memberId) {
        members.filter { it.id != memberId }
    }

    val memberExpenses = remember(allExpenses, memberId) {
        allExpenses.filter { it.paidById == memberId }
            .sortedByDescending { it.createdAt }
    }

    val expensesByFriend = remember(memberExpenses, otherMembers) {
        otherMembers.associateWith { friend ->
            memberExpenses.filter { it.paidForId == friend.id }
        }
    }

    // Get the current member to check if it's the logged-in user
    val currentMember = remember(members, memberId) {
        members.find { it.id == memberId }
    }
    val currentUserId = remember { com.google.firebase.auth.FirebaseAuth.getInstance().uid }
    val isCurrentUser = currentMember?.userId == currentUserId
    val cleanMemberName = memberName.removeSuffix(" (You)")

    val totalAmount = remember(memberExpenses) {
        memberExpenses.sumOf { it.amount }
    }

    val toastController = LocalToastController.current
    fun showSnackbar(msg: String) {
        toastController.show(msg, ToastType.SUCCESS)
    }

    Scaffold(
        snackbarHost = {},
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            cleanMemberName,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                        if (isCurrentUser) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = "You",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                )
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.surfaceContainerLowest),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                TotalSummaryCard(
                    memberName = cleanMemberName,
                    totalAmount = totalAmount,
                    expenseCount = memberExpenses.size,
                    currentSpace = currentSpace
                )
            }
            item {
                EnhancedPayForAllSection(
                    viewModel = viewModel,
                    paidById = memberId,
                    paidByName = cleanMemberName,
                    otherMembers = otherMembers,
                    spaceId = spaceId,
                    onSnackbar = { showSnackbar(it) }
                )
            }
            item {
                Text(
                    text = "Individual Expenses",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                )
            }
            otherMembers.forEach { friend ->
                item {
                    EnhancedFriendExpenseSection(
                        viewModel = viewModel,
                        friendId = friend.id,
                        friendName = friend.name,
                        paidById = memberId,
                        paidByName = cleanMemberName,
                        expenses = expensesByFriend[friend] ?: emptyList(),
                        currentSpace = currentSpace,
                        spaceId = spaceId,
                        onSnackbar = { showSnackbar(it) }
                    )
                }
            }
            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
fun TotalSummaryCard(
    memberName: String,
    totalAmount: Double,
    expenseCount: Int,
    currentSpace: SpaceEntity?
) {
    val cardBg = Color(0xFF161514)
    val cardSurface = Color(0xFF1E1D1B)
    val goldMain = Color(0xFFD4873A)
    val goldSoft = Color(0xFFE8A84C)
    val textWarm = Color(0xFFF2EDE8)
    val textFaded = Color(0xFF9E9690)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(cardBg, cardSurface)
                ),
                RoundedCornerShape(22.dp)
            )
            .border(
                1.dp,
                Brush.verticalGradient(
                    listOf(Color(0xFF2A2825), Color(0xFF1A1918))
                ),
                RoundedCornerShape(22.dp)
            )
            .padding(24.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                // Label
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Total Spent",
                        fontSize = 13.sp,
                        color = textFaded,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.5.sp
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Amount
                Text(
                    text = "${currentSpace?.currencySymbol}${FormatUtils.formatAmount(LocalContext.current, totalAmount)}",
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    color = textWarm,
                    letterSpacing = (-1).sp
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Expense count chip
                Row(
                    modifier = Modifier
                        .background(goldMain.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Receipt,
                        contentDescription = null,
                        tint = goldSoft,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "$expenseCount ${if (expenseCount == 1) "expense" else "expenses"}",
                        fontSize = 12.sp,
                        color = goldSoft,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Decorative icon
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(goldMain.copy(alpha = 0.1f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.AccountBalanceWallet,
                    contentDescription = null,
                    tint = goldMain,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
fun EnhancedPayForAllSection(
    viewModel: ExpenseViewModel,
    paidById: Long,
    paidByName: String,
    otherMembers: List<MemberEntity>,
    spaceId: Long,
    onSnackbar: (String) -> Unit = {}
) {
    var showBottomSheet by remember { mutableStateOf(false) }
    var showCalculator by remember { mutableStateOf(false) }

    val cardBg = Color(0xFF161514)
    val cardSurface = Color(0xFF1E1D1B)
    val goldMain = Color(0xFFD4873A)
    val goldSoft = Color(0xFFE8A84C)
    val goldDark = Color(0xFF8B5A1F)
    val textWarm = Color(0xFFF2EDE8)
    val textFaded = Color(0xFF9E9690)
    val textMutedDark = Color(0xFF5C5753)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(cardBg, cardSurface)
                ),
                RoundedCornerShape(22.dp)
            )
            .border(
                1.dp,
                Brush.verticalGradient(
                    listOf(Color(0xFF2A2825), Color(0xFF1A1918))
                ),
                RoundedCornerShape(22.dp)
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            // ── Header Row ──────────────────────────────────────────────
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // Groups icon
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(goldMain.copy(alpha = 0.12f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Groups,
                        contentDescription = null,
                        tint = goldSoft,
                        modifier = Modifier.size(26.dp)
                    )
                }

                // Title + subtitle
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Split Bill",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = textWarm,
                        letterSpacing = (-0.3).sp
                    )
                    Text(
                        text = "Divide equally among friends",
                        fontSize = 13.sp,
                        color = textFaded
                    )
                }

                // ── Calculator button ──
                IconButton(
                    onClick = { showCalculator = true },
                    modifier = Modifier
                        .size(40.dp)
                        .background(Color(0xFF222120), RoundedCornerShape(12.dp))
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.calculator),
                        contentDescription = "Open Calculator",
                        tint = Color.Unspecified,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // ── Divider ──
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .height(1.dp)
                    .background(Color(0xFF2A2825))
            )

            Spacer(modifier = Modifier.height(8.dp))

            // ── Action Button ────────────────────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(goldDark, goldMain, goldSoft)
                        ),
                        RoundedCornerShape(14.dp)
                    )
                    .clickable { showBottomSheet = true },
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = Color(0xFF1A0E04),
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "ADD GROUP EXPENSE",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF1A0E04),
                        letterSpacing = 1.sp
                    )
                }
            }
        }
    }

    // ── Bottom Sheet ─────────────────────────────────────────────────────────
    if (showBottomSheet) {
        ProfessionalSplitBillBottomSheet(
            memberName = paidByName,
            otherMembers = otherMembers,
            onDismiss = { showBottomSheet = false },
            onConfirm = { description, memberShareMap ->
                memberShareMap.forEach { (friend, shareAmount) ->
                    viewModel.addExpense(
                        description = description,
                        amount = shareAmount,
                        paidById = paidById,
                        paidForId = friend.id,
                        spaceId = spaceId
                    )
                }
                showBottomSheet = false
                onSnackbar("Expense added among ${memberShareMap.size} members")
            }
        )
    }

    // ── Floating Calculator ───────────────────────────────────────────────────
    if (showCalculator) {
        FloatingCalculator(onDismiss = { showCalculator = false })
    }
}
// ─── Split Bill Color Palette (matches QuickExpense) ─────────────────────────
private val SplitBgDark         = Color(0xFF0F0E0D)
private val SplitSurfaceElevated = Color(0xFF222120)
private val SplitSurfaceHighlight = Color(0xFF2A2927)
private val SplitGoldAccent     = Color(0xFFD4873A)
private val SplitGoldLight      = Color(0xFFE8A84C)
private val SplitGoldMuted      = Color(0xFF8B5A1F)
private val SplitTextPrimary    = Color(0xFFF2EDE8)
private val SplitTextSecondary  = Color(0xFF9E9690)
private val SplitTextMuted      = Color(0xFF5C5753)
private val SplitDividerColor   = Color(0xFF2A2825)
private val SplitCategorySelected = Color(0xFF2E1E0F)
private val SplitInfoBlue       = Color(0xFF5AC8FA)

private val splitAvatarColors = listOf(
    Color(0xFF8B5CF6), Color(0xFFEC4899), Color(0xFF3B82F6),
    Color(0xFF10B981), Color(0xFFF59E0B), Color(0xFFEF4444),
    Color(0xFF6366F1), Color(0xFF14B8A6), Color(0xFFF97316),
    Color(0xFF84CC16)
)

private fun getSplitAvatarColor(index: Int): Color = splitAvatarColors[index % splitAvatarColors.size]

private fun getSplitInitials(name: String): String =
    name.split(" ").take(2).joinToString("") { it.first().uppercase() }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfessionalSplitBillBottomSheet(
    memberName: String,
    otherMembers: List<MemberEntity>,
    onDismiss: () -> Unit,
    onConfirm: (String, Map<MemberEntity, Double>) -> Unit  // description, memberShares
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    // State variables
    var amountInput by rememberSaveable { mutableStateOf("") }
    var activeSplitMode by remember {
        val saved = try { SplitMode.valueOf(PreferencesManager.getSplitMode(context)) } catch (_: Exception) { SplitMode.EQUAL }
        mutableStateOf(saved)
    }
    var amountMode by remember { mutableStateOf(AmountMode.TOTAL) }
    var selectedCategory by remember { mutableStateOf<ExpenseCategory?>(null) }
    var description by rememberSaveable { mutableStateOf("") }
    var userEditedDescription by remember { mutableStateOf(false) }
    var selectedFriends by remember {
        mutableStateOf(otherMembers.map { it.id }.toSet())
    }
    var showMoreCategories by remember { mutableStateOf(false) }
    var showCalculator by remember { mutableStateOf(false) }
    var isSmartInfoExpanded by remember { mutableStateOf(false) }

    // Per-member input state for Percentage / Exact modes
    var memberPercentages by remember { mutableStateOf<Map<Long, String>>(emptyMap()) }
    var memberAmounts     by remember { mutableStateOf<Map<Long, String>>(emptyMap()) }

    LaunchedEffect(selectedCategory) {
        if (selectedCategory != null) {
            if (!userEditedDescription || description.isEmpty() ||
                expenseCategories.any { it.name == description }) {
                description = selectedCategory!!.name
                userEditedDescription = false
            }
        }
    }

    // Derived state
    val baseAmount by remember { derivedStateOf { amountInput.toDoubleOrNull() ?: 0.0 } }
    val splitCount by remember { derivedStateOf { selectedFriends.size } }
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

    // Per-member share map derived from active mode
    val memberShareMap by remember {
        derivedStateOf {
            val selectedMembers = otherMembers.filter { it.id in selectedFriends }
            if (selectedMembers.isEmpty()) return@derivedStateOf emptyMap<MemberEntity, Double>()

            when (activeSplitMode) {
                SplitMode.EQUAL -> {
                    if (amountMode == AmountMode.PER_PERSON) {
                        selectedMembers.associateWith { baseAmount }
                    } else {
                        // TOTAL Mode: Handle cent remainder distribution
                        val targetTotalCents = Math.round(baseAmount * 100).toLong()
                        val rawPerPersonCents = targetTotalCents / selectedMembers.size
                        var remainderCents = targetTotalCents % selectedMembers.size

                        val map = mutableMapOf<MemberEntity, Double>()
                        for (member in selectedMembers) {
                            var shareCents = rawPerPersonCents
                            if (remainderCents > 0) {
                                shareCents += 1
                                remainderCents -= 1
                            }
                            map[member] = shareCents / 100.0
                        }
                        map
                    }
                }
                SplitMode.PERCENTAGE -> {
                    val targetTotalCents = Math.round(baseAmount * 100).toLong()
                    var sumCents = 0L

                    val map = mutableMapOf<MemberEntity, Long>()
                    for (member in selectedMembers) {
                        val pct = memberPercentages[member.id]?.toDoubleOrNull() ?: 0.0
                        val shareCents = Math.round(targetTotalCents * pct / 100.0)
                        map[member] = shareCents
                        sumCents += shareCents
                    }

                    // Distribute remainder if the percentages sum perfectly to 100 (or very close like 99.9)
                    val totalPct = selectedMembers.sumOf { memberPercentages[it.id]?.toDoubleOrNull() ?: 0.0 }
                    if (abs(totalPct - 100.0) < 0.15 && targetTotalCents > 0) {
                        var diff = targetTotalCents - sumCents
                        val membersList = selectedMembers.toList()
                        var i = 0
                        while (diff > 0) {
                            val m = membersList[i % membersList.size]
                            map[m] = map[m]!! + 1
                            diff -= 1
                            i++
                        }
                        while (diff < 0) {
                            val m = membersList[i % membersList.size]
                            map[m] = map[m]!! - 1
                            diff += 1
                            i++
                        }
                    }

                    map.mapValues { it.value / 100.0 }
                }
                SplitMode.EXACT -> {
                    selectedMembers.associateWith { m ->
                        val amount = memberAmounts[m.id]?.toDoubleOrNull() ?: 0.0
                        Math.round(amount * 100) / 100.0
                    }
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
                    val totalPct = selectedFriends.sumOf { memberPercentages[it]?.toDoubleOrNull() ?: 0.0 }
                    abs(totalPct - 100.0) < 0.15 // Allow 99.9 as valid, the algorithm will distribute the remaining 0.1
                }
                SplitMode.EXACT -> abs(totalAssigned - baseAmount) < 0.01
            }
        }
    }

    // Auto-fill per-member inputs when entering Percentage / Exact mode
    LaunchedEffect(activeSplitMode, selectedFriends.size, baseAmount) {
        when (activeSplitMode) {
            SplitMode.PERCENTAGE -> {
                if (selectedFriends.isNotEmpty() && memberPercentages.isEmpty()) {
                    val targetPctCents = 1000L // 100.0% * 10
                    val rawPctCents = targetPctCents / selectedFriends.size
                    var remainder = targetPctCents % selectedFriends.size

                    val map = mutableMapOf<Long, String>()
                    for (id in selectedFriends) {
                        var c = rawPctCents
                        if (remainder > 0) {
                            c += 1
                            remainder -= 1
                        }
                        map[id] = "%.1f".format(c / 10.0)
                    }
                    memberPercentages = map
                }
            }
            SplitMode.EXACT -> {
                if (selectedFriends.isNotEmpty() && baseAmount > 0 && memberAmounts.isEmpty()) {
                    val targetCents = Math.round(baseAmount * 100).toLong()
                    val rawCents = targetCents / selectedFriends.size
                    var remainder = targetCents % selectedFriends.size

                    val map = mutableMapOf<Long, String>()
                    for (id in selectedFriends) {
                        var c = rawCents
                        if (remainder > 0) {
                            c += 1
                            remainder -= 1
                        }
                        map[id] = "%.2f".format(c / 100.0)
                    }
                    memberAmounts = map
                }
            }
            else -> {}
        }
    }

    val canSubmit by remember {
        derivedStateOf {
            baseAmount > 0 && splitCount > 0 && description.isNotBlank() && splitValid
        }
    }

    val currencySymbol = currentSpace?.currencySymbol ?: "₹"

    // Dismiss animation
    var isDismissing by remember { mutableStateOf(false) }
    val dismissOffset by animateFloatAsState(
        targetValue = if (isDismissing) 1f else 0f,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "splitSheetDismiss",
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
                .background(SplitBgDark, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
        ) {

            // ── Custom Drag Handle ──────────────────────────────────────────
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
                        .background(SplitTextMuted, RoundedCornerShape(2.dp))
                )
            }

            // ── Header ──────────────────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(SplitSurfaceElevated, RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ReceiptLong,
                        contentDescription = "Split Bill",
                        tint = SplitGoldAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Split Bill",
                        color = SplitTextPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.3).sp
                    )
                    Text(
                        text = "GROUP EXPENSE",
                        color = SplitTextMuted,
                        fontSize = 11.sp,
                        letterSpacing = 1.4.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                // Calculator button
                IconButton(
                    onClick = { showCalculator = true },
                    modifier = Modifier
                        .size(40.dp)
                        .background(SplitSurfaceElevated, RoundedCornerShape(11.dp))
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.calculator),
                        contentDescription = "Calculator",
                        tint = Color.Unspecified,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // ── Scrollable Content ──────────────────────────────────────────
            val scrollState = rememberScrollState()
            val overscrollAtTop = remember { mutableFloatStateOf(0f) }

            val sheetScrollConnection = remember {
                object : NestedScrollConnection {
                    override fun onPreScroll(
                        available: Offset,
                        source: NestedScrollSource
                    ): Offset {
                        val delta = available.y
                        return when {
                            delta > 0 && scrollState.value == 0 -> {
                                overscrollAtTop.floatValue += delta
                                if (overscrollAtTop.floatValue > 120f) {
                                    overscrollAtTop.floatValue = 0f
                                    animateAndDismiss()
                                }
                                Offset(0f, delta)
                            }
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
                // ── Payer Context Banner ─────────────────────────────────────
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SplitGoldAccent.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, SplitGoldMuted.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(top = 4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(SplitGoldAccent.copy(alpha = 0.15f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CreditCard,
                                contentDescription = null,
                                tint = SplitGoldLight,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(color = SplitGoldLight, fontWeight = FontWeight.Bold)) {
                                        append(memberName)
                                    }
                                    withStyle(SpanStyle(color = SplitTextSecondary)) {
                                        append(" is paying")
                                    }
                                },
                                fontSize = 14.sp
                            )
                            Text(
                                text = "This expense will be split among selected members",
                                color = SplitTextMuted,
                                fontSize = 11.sp,
                                lineHeight = 14.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // ── Minimal Split Mode Chips ───────────────────────────────
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Split",
                        color = SplitTextMuted,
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
                                    if (isActive) SplitGoldAccent.copy(alpha = 0.15f) else SplitSurfaceElevated,
                                    RoundedCornerShape(8.dp)
                                )
                                .then(
                                    if (isActive) Modifier.border(1.dp, SplitGoldMuted, RoundedCornerShape(8.dp))
                                    else Modifier.border(1.dp, Color.Transparent, RoundedCornerShape(8.dp))
                                )
                                .clickable { activeSplitMode = mode }
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when (mode) {
                                    SplitMode.EQUAL -> "Equal"
                                    SplitMode.PERCENTAGE -> "%"
                                    SplitMode.EXACT -> "Exact"
                                },
                                color = if (isActive) SplitGoldLight else SplitTextMuted,
                                fontSize = 12.sp,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // ── Total / Per Person toggle (EQUAL mode only) ────────────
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
                            .background(SplitSurfaceElevated, RoundedCornerShape(10.dp))
                            .padding(3.dp)
                    ) {
                        Row(Modifier.fillMaxSize()) {
                            listOf("Total" to AmountMode.TOTAL, "Per person" to AmountMode.PER_PERSON).forEach { (label, mode) ->
                                val isSelected = amountMode == mode
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .background(
                                            if (isSelected) SplitSurfaceHighlight else Color.Transparent,
                                            RoundedCornerShape(8.dp)
                                        )
                                        .clickable { amountMode = mode },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        color = if (isSelected) SplitTextPrimary else SplitTextMuted,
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = currencySymbol,
                            color = SplitGoldAccent,
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(end = 4.dp)
                        )

                        BasicTextField(
                            value = amountInput,
                            onValueChange = { newValue ->
                                val filtered = newValue.filter { it.isDigit() || it == '.' }
                                if (filtered.count { it == '.' } <= 1 && filtered.length <= 10) {
                                    amountInput = filtered
                                }
                            },
                            textStyle = TextStyle(
                                color = SplitGoldAccent,
                                fontSize = 48.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-2).sp
                            ),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            cursorBrush = SolidColor(SplitGoldLight),
                            modifier = Modifier.width(IntrinsicSize.Min),
                            decorationBox = { innerTextField ->
                                Box {
                                    if (amountInput.isEmpty()) {
                                        Text(
                                            text = "0.00",
                                            color = SplitTextMuted,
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
                                    listOf(Color.Transparent, SplitGoldAccent, Color.Transparent)
                                )
                            )
                    )

                    // ── Quick Amount Chips ────────────────────────────────────
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(50, 100, 200, 500, 1000).forEach { amount ->
                            val isChipSelected = amountInput == amount.toString()
                            Box(
                                modifier = Modifier
                                    .height(32.dp)
                                    .background(
                                        if (isChipSelected) SplitCategorySelected else SplitSurfaceElevated,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .then(
                                        if (isChipSelected)
                                            Modifier.border(1.dp, SplitGoldMuted, RoundedCornerShape(8.dp))
                                        else Modifier
                                    )
                                    .clickable { amountInput = amount.toString() }
                                    .padding(horizontal = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$currencySymbol$amount",
                                    color = if (isChipSelected) SplitGoldLight else SplitTextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = if (isChipSelected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        }
                    }

                    // ── Smart Split Info Card ────────────────────────────────
                    val showBreakdown by remember { derivedStateOf { baseAmount > 0 && splitCount > 0 } }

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
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SplitSurfaceElevated,
                                border = BorderStroke(1.dp, SplitGoldMuted.copy(alpha = 0.3f)),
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
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .background(
                                                    SplitGoldAccent.copy(alpha = 0.12f),
                                                    CircleShape
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Info,
                                                contentDescription = null,
                                                tint = SplitGoldLight,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }

                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Paid by $memberName • Split among $splitCount",
                                                color = SplitTextSecondary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                            when (activeSplitMode) {
                                                SplitMode.EQUAL -> {
                                                    if (amountMode == AmountMode.TOTAL) {
                                                        Text(
                                                            text = "$currencySymbol${FormatUtils.formatAmount(LocalContext.current, baseAmount)} ÷ $splitCount = $currencySymbol${FormatUtils.formatAmount(LocalContext.current, perPersonAmount)} each",
                                                            color = SplitGoldLight,
                                                            fontSize = 13.sp,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                    } else {
                                                        Text(
                                                            text = "$currencySymbol${FormatUtils.formatAmount(LocalContext.current, baseAmount)} × $splitCount = $currencySymbol${FormatUtils.formatAmount(LocalContext.current, totalAmount)} total",
                                                            color = SplitGoldLight,
                                                            fontSize = 13.sp,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                    }
                                                }
                                                SplitMode.PERCENTAGE -> {
                                                    val totalPct = selectedFriends.sumOf { memberPercentages[it]?.toDoubleOrNull() ?: 0.0 }
                                                    Text(
                                                        text = "${"%.1f".format(totalPct)}% of $currencySymbol${FormatUtils.formatAmount(LocalContext.current, baseAmount)} assigned",
                                                        color = if (abs(totalPct - 100.0) < 0.01) Color(0xFF34C759) else if (totalPct > 100) Color(0xFFFF6B6B) else SplitGoldAccent,
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                                SplitMode.EXACT -> Text(
                                                    text = "$currencySymbol${FormatUtils.formatAmount(LocalContext.current, totalAssigned)} of $currencySymbol${FormatUtils.formatAmount(LocalContext.current, baseAmount)} assigned",
                                                    color = if (abs(totalAssigned - baseAmount) < 0.01) Color(0xFF34C759) else if (totalAssigned > baseAmount) Color(0xFFFF6B6B) else SplitGoldAccent,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }

                                        Icon(
                                            imageVector = if (isSmartInfoExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = "Expand",
                                            tint = SplitTextSecondary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    if (isSmartInfoExpanded) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(1.dp)
                                                .background(SplitDividerColor)
                                        )
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                        ) {
                                            val selectedMembers = otherMembers.filter { it.id in selectedFriends }
                                            val payerFirstName = memberName.split(" ").first()

                                            val annotatedText = buildAnnotatedString {
                                                withStyle(SpanStyle(color = SplitTextPrimary, fontWeight = FontWeight.SemiBold)) {
                                                    append(payerFirstName)
                                                }
                                                withStyle(SpanStyle(color = SplitTextSecondary)) {
                                                    append(" paid for ")
                                                }
                                                if (selectedMembers.size == 1) {
                                                    withStyle(SpanStyle(color = SplitTextPrimary, fontWeight = FontWeight.Medium)) {
                                                        append(selectedMembers[0].name.removeSuffix(" (You)").split(" ").first())
                                                    }
                                                } else if (selectedMembers.size == 2) {
                                                    withStyle(SpanStyle(color = SplitTextPrimary, fontWeight = FontWeight.Medium)) {
                                                        append(selectedMembers[0].name.removeSuffix(" (You)").split(" ").first())
                                                        append(" & ")
                                                        append(selectedMembers[1].name.removeSuffix(" (You)").split(" ").first())
                                                    }
                                                } else if (selectedMembers.size > 2) {
                                                    withStyle(SpanStyle(color = SplitTextPrimary, fontWeight = FontWeight.Medium)) {
                                                        append(selectedMembers[0].name.removeSuffix(" (You)").split(" ").first())
                                                        append(", ")
                                                        append(selectedMembers[1].name.removeSuffix(" (You)").split(" ").first())
                                                        append(" ")
                                                    }
                                                    withStyle(SpanStyle(color = SplitInfoBlue, fontWeight = FontWeight.Bold)) {
                                                        append("+${selectedMembers.size - 2} more")
                                                    }
                                                }
                                            }

                                            Text(
                                                text = annotatedText,
                                                fontSize = 13.sp,
                                                lineHeight = 18.sp
                                            )

                                            Spacer(modifier = Modifier.height(10.dp))

                                            selectedMembers.forEachIndexed { index, member ->
                                                val memberShare = memberShareMap[member] ?: perPersonAmount
                                                val formattedIndAmount = "$currencySymbol${FormatUtils.formatAmount(LocalContext.current, memberShare)}"
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        val memberIndex = otherMembers.indexOf(member)
                                                        Box(
                                                            modifier = Modifier
                                                                .size(22.dp)
                                                                .background(getSplitAvatarColor(memberIndex).copy(alpha = 0.15f), CircleShape),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Text(
                                                                text = getSplitInitials(member.name),
                                                                color = getSplitAvatarColor(memberIndex),
                                                                fontSize = 9.sp,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        }
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Text(
                                                            text = member.name.removeSuffix(" (You)"),
                                                            color = SplitTextPrimary,
                                                            fontSize = 13.sp
                                                        )
                                                    }
                                                    Text(
                                                        text = "owes $formattedIndAmount",
                                                        color = SplitGoldMuted,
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
                SplitSectionLabel("DESCRIPTION")
                Spacer(modifier = Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .background(SplitSurfaceElevated, RoundedCornerShape(12.dp))
                        .border(
                            1.dp,
                            if (description.isNotEmpty()) SplitGoldMuted.copy(alpha = 0.3f) else Color.Transparent,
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
                        textStyle = TextStyle(color = SplitTextPrimary, fontSize = 14.sp),
                        cursorBrush = SolidColor(SplitGoldAccent),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        decorationBox = { inner ->
                            if (description.isEmpty()) {
                                Text("What's this expense for?", color = SplitTextMuted, fontSize = 14.sp)
                            }
                            inner()
                        }
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                // ── Category ─────────────────────────────────────────────────
                SplitSectionLabel("CATEGORY")
                Spacer(modifier = Modifier.height(10.dp))

                val categoriesToShow = if (showMoreCategories) expenseCategories else expenseCategories.take(6)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categoriesToShow.forEach { cat ->
                        val isSelected = selectedCategory == cat
                        Row(
                            modifier = Modifier
                                .height(36.dp)
                                .background(
                                    if (isSelected) SplitCategorySelected else SplitSurfaceElevated,
                                    RoundedCornerShape(10.dp)
                                )
                                .then(
                                    if (isSelected)
                                        Modifier.border(1.dp, SplitGoldMuted, RoundedCornerShape(10.dp))
                                    else Modifier
                                )
                                .clickable {
                                    selectedCategory = if (selectedCategory == cat) null else cat
                                }
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = cat.emoji,
                                fontSize = 14.sp
                            )
                            Text(
                                text = cat.name,
                                color = if (isSelected) SplitGoldLight else SplitTextSecondary,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                    if (!showMoreCategories) {
                        Box(
                            modifier = Modifier
                                .height(36.dp)
                                .background(SplitSurfaceElevated, RoundedCornerShape(10.dp))
                                .clickable { showMoreCategories = true }
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "More ›",
                                color = SplitGoldAccent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .padding(horizontal = 20.dp)
                        .background(SplitDividerColor)
                )

                Spacer(modifier = Modifier.height(20.dp))

                // ── Split Among ──────────────────────────────────────────────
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
                            text = "SPLIT AMONG",
                            color = SplitTextMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.2.sp
                        )
                        if (selectedFriends.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .background(SplitGoldAccent.copy(alpha = 0.15f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "${selectedFriends.size}",
                                    color = SplitGoldLight,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Text(
                        text = if (selectedFriends.size == otherMembers.size) "DESELECT ALL" else "SELECT ALL",
                        color = SplitGoldAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.8.sp,
                        modifier = Modifier.clickable {
                            selectedFriends = if (selectedFriends.size == otherMembers.size) {
                                emptySet()
                            } else {
                                otherMembers.map { it.id }.toSet()
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // ── Member Rows ──────────────────────────────────────────────
                if (otherMembers.isEmpty()) {
                    Text(
                        text = "No other members to split with",
                        color = SplitTextMuted,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                    )
                } else {
                    otherMembers.forEachIndexed { index, friend ->
                        val isSelected = selectedFriends.contains(friend.id)
                        val color = getSplitAvatarColor(index)
                        val currentUid = remember { com.google.firebase.auth.FirebaseAuth.getInstance().uid }
                        val displayName = friend.name.removeSuffix(" (You)")
                        val friendName = if (friend.userId == currentUid) "$displayName (You)" else displayName
                        SplitBillMemberRow(
                            name = friendName,
                            initials = getSplitInitials(displayName),
                            avatarColor = color,
                            isSelected = isSelected,
                            shareAmount = if (isSelected && baseAmount > 0 && splitCount > 0) {
                                val share = memberShareMap.entries.find { it.key.id == friend.id }?.value ?: 0.0
                                "$currencySymbol${FormatUtils.formatAmount(LocalContext.current, share)}"
                            } else null,
                            editableValue = if (isSelected) when (activeSplitMode) {
                                SplitMode.PERCENTAGE -> memberPercentages[friend.id] ?: ""
                                SplitMode.EXACT -> memberAmounts[friend.id] ?: ""
                                SplitMode.EQUAL -> null
                            } else null,
                            editableSuffix = when (activeSplitMode) {
                                SplitMode.PERCENTAGE -> "%"
                                else -> ""
                            },
                            onEditableValueChange = if (isSelected && activeSplitMode != SplitMode.EQUAL) {
                                { newValue: String ->
                                    when (activeSplitMode) {
                                        SplitMode.PERCENTAGE -> memberPercentages = memberPercentages + (friend.id to newValue)
                                        SplitMode.EXACT -> memberAmounts = memberAmounts + (friend.id to newValue)
                                        else -> {}
                                    }
                                }
                            } else null,
                            onToggle = {
                                selectedFriends = if (isSelected) {
                                    selectedFriends - friend.id
                                } else {
                                    selectedFriends + friend.id
                                }
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // ── Validation Status ──
                val validationColor = when {
                    splitCount == 0 -> SplitTextMuted
                    splitValid -> Color(0xFF34C759)
                    else -> {
                        val progress = when (activeSplitMode) {
                            SplitMode.PERCENTAGE -> selectedFriends.sumOf { memberPercentages[it]?.toDoubleOrNull() ?: 0.0 } / 100.0
                            SplitMode.EXACT -> if (baseAmount > 0) totalAssigned / baseAmount else 0.0
                            else -> 1.0
                        }
                        if (progress > 1.0) Color(0xFFFF6B6B) else SplitGoldAccent
                    }
                }
                val validationIcon = when {
                    splitCount == 0 -> "⊘"
                    splitValid -> "✔"
                    else -> {
                        val progress = when (activeSplitMode) {
                            SplitMode.PERCENTAGE -> selectedFriends.sumOf { memberPercentages[it]?.toDoubleOrNull() ?: 0.0 } / 100.0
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
                            SplitMode.EQUAL -> if (amountMode == AmountMode.TOTAL) "Equally split" else "Per person • $currencySymbol${FormatUtils.formatAmount(LocalContext.current, totalAmount)} total"
                            SplitMode.PERCENTAGE -> {
                                val totalPct = selectedFriends.sumOf { memberPercentages[it]?.toDoubleOrNull() ?: 0.0 }
                                if (splitValid) "Balanced ✓" else "${"%.1f".format(totalPct)}% of 100%"
                            }
                            SplitMode.EXACT -> {
                                if (splitValid) "Balanced ✓"
                                else "$currencySymbol${FormatUtils.formatAmount(LocalContext.current, totalAssigned)} of $currencySymbol${FormatUtils.formatAmount(LocalContext.current, baseAmount)}"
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
                            val totalPct = selectedFriends.sumOf { memberPercentages[it]?.toDoubleOrNull() ?: 0.0 }
                            (totalPct / 100.0).coerceIn(0.0, 1.5)
                        }
                        SplitMode.EXACT -> (totalAssigned / baseAmount).coerceIn(0.0, 1.5)
                        else -> 1.0
                    }
                    val barColor = when {
                        abs(progress - 1.0) < 0.005 -> Color(0xFF34C759)
                        progress > 1.0 -> Color(0xFFFF6B6B)
                        else -> SplitGoldAccent
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp)
                            .height(3.dp)
                            .background(SplitSurfaceElevated, RoundedCornerShape(2.dp))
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

                // ── Smart Preview 🔥 ──────────────────────────────────────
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
                            .background(SplitSurfaceElevated.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                            .border(1.dp, SplitGoldMuted.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "PREVIEW",
                            color = SplitTextMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        val selectedMembers = otherMembers.filter { it.id in selectedFriends }
                        selectedMembers.forEach { member ->
                            val share = memberShareMap[member] ?: 0.0
                            if (share > 0) {
                                val displayName = member.name.removeSuffix(" (You)").split(" ").first()
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "$displayName owes",
                                        color = SplitTextSecondary,
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        text = "$currencySymbol${FormatUtils.formatAmount(LocalContext.current, share)}",
                                        color = SplitGoldLight,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom spacer for the sticky CTA
                Spacer(modifier = Modifier.height(100.dp))
            }

            // ── Sticky CTA ──────────────────────────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SplitBgDark)
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (!canSubmit) {
                        Text(
                            text = when {
                                baseAmount <= 0 && splitCount == 0 && description.isBlank() ->
                                    "Enter an amount, description, and select members"
                                baseAmount <= 0 ->
                                    "Enter the expense amount above"
                                description.isBlank() ->
                                    "Add a description for this expense"
                                splitCount == 0 ->
                                    "Select at least one member to split with"
                                else -> ""
                            },
                            color = SplitTextMuted,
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
                                        listOf(SplitGoldMuted, SplitGoldAccent, SplitGoldLight)
                                    )
                                else
                                    Brush.horizontalGradient(
                                        listOf(SplitSurfaceElevated, SplitSurfaceHighlight, SplitSurfaceElevated)
                                    ),
                                RoundedCornerShape(16.dp)
                            )
                            .then(
                                if (canSubmit) Modifier.clickable {
                                    onConfirm(description.trim(), memberShareMap)
                                    scope.launch { sheetState.hide() }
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
                                tint = if (canSubmit) Color(0xFF1A0E04) else SplitTextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = if (canSubmit) {
                                    "SPLIT BILL • $currencySymbol${FormatUtils.formatAmount(LocalContext.current, totalAmount)}"
                                } else {
                                    "SPLIT BILL"
                                },
                                color = if (canSubmit) Color(0xFF1A0E04) else SplitTextMuted,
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

    if (showCalculator) {
        FloatingCalculator(onDismiss = { showCalculator = false })
    }
}

// ─── Split Bill Member Row ────────────────────────────────────────────────────
@Composable
private fun SplitBillMemberRow(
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
                color = SplitTextPrimary,
                fontSize = 15.sp
            )
            if (isSelected && shareAmount != null) {
                Text(
                    text = "owes $shareAmount",
                    color = SplitGoldAccent.copy(alpha = 0.7f),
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
                        color = SplitGoldAccent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    cursorBrush = SolidColor(SplitGoldLight),
                    modifier = Modifier.width(58.dp),
                    decorationBox = { inner ->
                        Box(
                            modifier = Modifier
                                .background(SplitSurfaceElevated, RoundedCornerShape(8.dp))
                                .border(1.dp, SplitGoldMuted.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            contentAlignment = Alignment.CenterEnd
                        ) { inner() }
                    }
                )
                if (editableSuffix.isNotEmpty()) {
                    Text(
                        text = editableSuffix,
                        color = SplitTextMuted,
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
                    if (isSelected) SplitGoldAccent else SplitSurfaceElevated,
                    RoundedCornerShape(8.dp)
                )
                .then(
                    if (!isSelected)
                        Modifier.border(1.dp, SplitDividerColor, RoundedCornerShape(8.dp))
                    else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Selected",
                    tint = SplitBgDark,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

// ─── Split Bill Section Label ─────────────────────────────────────────────────
@Composable
private fun SplitSectionLabel(text: String) {
    Text(
        text = text,
        color = SplitTextMuted,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.2.sp,
        modifier = Modifier.padding(horizontal = 20.dp)
    )
}


@Composable
fun CategoryChip(
    category: ExpenseCategory,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = isSelected,
        onClick = onClick,
        label = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.wrapContentWidth()
            ) {
                Text(text = category.emoji, fontSize = 16.sp)
                Text(
                    text = category.name,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = category.color.copy(alpha = 0.2f),
            selectedLabelColor = category.color
        ),
        shape = RoundedCornerShape(8.dp),
        border = if (isSelected) {
            FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = true,
                selectedBorderColor = category.color,
                selectedBorderWidth = 2.dp
            )
        } else {
            FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = false
            )
        }
    )
}

@Composable
fun EnhancedFriendExpenseSection(
    viewModel: ExpenseViewModel,
    friendId: Long,
    friendName: String,
    paidById: Long,
    paidByName: String,
    expenses: List<ExpenseEntity>,
    currentSpace: SpaceEntity?,
    spaceId: Long,
    onSnackbar: (String) -> Unit = {}
) {
    var showAddDialog by remember { mutableStateOf(false) }
    val totalAmount    = expenses.sumOf { it.amount }
    val toastController = LocalToastController.current

    // ── Palette ───────────────────────────────────────────────────────────────
    val BgCard    = Color(0xFF161514)
    val BgSurface = Color(0xFF1C1B19)
    val Border    = Color(0xFF2A2825)
    val Gold      = Color(0xFFD4873A)
    val GoldLight = Color(0xFFE8A84C)
    val GoldDim   = Color(0xFF8B5A1F)
    val TextHigh  = Color(0xFFF2EDE8)
    val TextMid   = Color(0xFF9E9690)
    val TextLow   = Color(0xFF5C5753)

    // Stable avatar color derived from name
    val avatarPalette = listOf(
        Color(0xFF8B5CF6), Color(0xFFEC4899), Color(0xFF3B82F6),
        Color(0xFF10B981), Color(0xFFF59E0B), Color(0xFFEF4444),
        Color(0xFF6366F1), Color(0xFF14B8A6), Color(0xFFF97316)
    )
    val avatarColor = avatarPalette[kotlin.math.abs(friendName.hashCode()) % avatarPalette.size]

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(6.dp, RoundedCornerShape(20.dp), ambientColor = Color.Black.copy(0.3f))
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    listOf(BgCard, BgSurface),
                    start = Offset(0f, 0f), end = Offset(0f, 300f)
                )
            )
            .border(
                0.5.dp,
                Brush.linearGradient(
                    listOf(TextHigh.copy(0.07f), Color.Transparent),
                    start = Offset(0f, 0f), end = Offset(0f, 160f)
                ),
                RoundedCornerShape(20.dp)
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {

            // ── Header ────────────────────────────────────────────────────────
            Row(
                modifier              = Modifier.fillMaxWidth(),
                verticalAlignment     = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Avatar circle
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(avatarColor.copy(0.14f))
                        .border(1.5.dp, avatarColor.copy(0.35f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        friendName.first().uppercase(),
                        fontSize   = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color      = avatarColor
                    )
                }

                // Name + total
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        friendName,
                        fontSize     = 17.sp,
                        fontWeight   = FontWeight.Bold,
                        color        = TextHigh,
                        maxLines     = 1,
                        overflow     = TextOverflow.Ellipsis,
                        letterSpacing = (-0.2).sp
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        verticalAlignment    = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Total amount pill
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Gold.copy(0.1f))
                                .border(0.5.dp, Gold.copy(0.25f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                "${currentSpace?.currencySymbol}${FormatUtils.formatAmount(LocalContext.current, totalAmount)}",
                                fontSize   = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color      = Gold
                            )
                        }
                        // Expense count dot + label
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(TextLow)
                        )
                        Text(
                            "${expenses.size} expense${if (expenses.size != 1) "s" else ""}",
                            fontSize = 11.sp,
                            color    = TextMid
                        )
                    }
                }

                // Add button
                Box(
                    modifier = Modifier
                        .height(36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(GoldDim, Gold, GoldLight),
                                start = Offset(0f, 0f), end = Offset(160f, 0f)
                            )
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication        = null
                        ) { showAddDialog = true }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment    = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            Icons.Default.Add, null,
                            tint     = Color.Black,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            "Add",
                            fontSize   = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color      = Color.Black
                        )
                    }
                }
            }

            // ── Expenses list or empty ────────────────────────────────────────
            if (expenses.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))

                // Hairline divider
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.5.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, Border, Color.Transparent)
                            )
                        )
                )

                Spacer(modifier = Modifier.height(12.dp))

                expenses.forEachIndexed { index, expense ->
                    EnhancedExpenseItem(
                        expense  = expense,
                        onEdit   = { edited ->
                            viewModel.updateExpense(
                                expenseId   = edited.id,
                                description = edited.description,
                                amount      = edited.amount,
                                paidById    = edited.paidById,
                                paidForId   = edited.paidForId,
                                spaceId     = spaceId
                            )
                        },
                        onDelete = {
                            viewModel.deleteExpense(expense)
                            toastController.show(
                                message     = "Expense deleted",
                                type        = ToastType.INFO,
                                durationMs  = 4000L,
                                actionLabel = "UNDO",
                                onAction    = { viewModel.restoreExpense(expense) }
                            )
                        }
                    )
                    // Row divider between expenses (not after last)
                    if (index < expenses.lastIndex) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp)
                                .height(0.5.dp)
                                .background(Border.copy(0.6f))
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    } else {
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }

                // ── Footer total row ──────────────────────────────────────────
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.5.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, Border, Color.Transparent)
                            )
                        )
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier              = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment     = Alignment.CenterVertically
                ) {
                    Text(
                        "Total with ${friendName.split(" ").first()}",
                        fontSize = 12.sp,
                        color    = TextMid
                    )
                    Text(
                        "${currentSpace?.currencySymbol}${FormatUtils.formatAmount(LocalContext.current, totalAmount)}",
                        fontSize   = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color      = Gold
                    )
                }

            } else {
                Spacer(modifier = Modifier.height(12.dp))
                EmptyExpenseState()
            }
        }
    }

    // ── Add Expense Dialog ────────────────────────────────────────────────────
    if (showAddDialog) {
        EnhancedAddExpenseDialog(
            paidByName  = paidByName,
            paidForName = friendName,
            onDismiss   = { showAddDialog = false },
            onConfirm   = { description, amount ->
                viewModel.addExpense(
                    description = description,
                    amount      = amount,
                    paidById    = paidById,
                    paidForId   = friendId,
                    spaceId     = spaceId
                )
                showAddDialog = false
                onSnackbar("Expense added")
            }
        )
    }
}

// ── Shared palette (mirrors app-wide tokens) ──────────────────────────────────
private val _BgDeep   = Color(0xFF0C0B0A)
private val _Surface1 = Color(0xFF161514)
private val _Surface2 = Color(0xFF1C1B19)
private val _Surface3 = Color(0xFF222120)
private val _Gold     = Color(0xFFD4873A)
private val _GoldL    = Color(0xFFE8A84C)
private val _GoldD    = Color(0xFF8B5A1F)
private val _TextH    = Color(0xFFF2EDE8)
private val _TextM    = Color(0xFF9E9690)
private val _TextL    = Color(0xFF5C5753)
private val _Border   = Color(0xFF2A2825)
private val _RedV     = Color(0xFFFF6B6B)
private val _RedBg    = Color(0xFF200F0F)
private val _GreenV   = Color(0xFF34C759)

// ─────────────────────────────────────────────────────────────────────────────
//  EnhancedExpenseItem
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun EnhancedExpenseItem(
    expense: ExpenseEntity,
    onEdit: (ExpenseEntity) -> Unit,
    onDelete: () -> Unit
) {
    var showEditDialog     by remember { mutableStateOf(false) }
    var showDeleteConfirm  by remember { mutableStateOf(false) }

    Row(
        modifier              = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(_Surface1)
            .border(
                0.5.dp,
                Brush.linearGradient(
                    listOf(_TextH.copy(0.06f), Color.Transparent),
                    start = Offset(0f, 0f), end = Offset(0f, 80f)
                ),
                RoundedCornerShape(14.dp)
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment     = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Receipt icon badge
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(_Gold.copy(0.1f))
                .border(0.5.dp, _Gold.copy(0.2f), RoundedCornerShape(11.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Outlined.Receipt, null,
                tint     = _Gold,
                modifier = Modifier.size(18.dp)
            )
        }

        // Description + timestamp
        Column(modifier = Modifier.weight(1f)) {
            Text(
                expense.description,
                fontSize   = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color      = _TextH,
                maxLines   = 1,
                overflow   = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                formatTimestamp(expense.createdAt),
                fontSize = 11.sp,
                color    = _TextL
            )
        }

        // Amount
        Text(
            "${currentSpace?.currencySymbol}${FormatUtils.formatAmount(LocalContext.current, expense.amount)}",
            fontSize   = 14.sp,
            fontWeight = FontWeight.ExtraBold,
            color      = _Gold
        )

        // Edit button
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(_Surface3)
                .border(0.5.dp, _Border, CircleShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication        = null
                ) { showEditDialog = true },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Edit, null, tint = _TextM, modifier = Modifier.size(14.dp))
        }

        // Delete button
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(_RedBg)
                .border(0.5.dp, _RedV.copy(0.25f), CircleShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication        = null
                ) { showDeleteConfirm = true },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Delete, null, tint = _RedV, modifier = Modifier.size(14.dp))
        }
    }

    // Edit dialog
    if (showEditDialog) {
        EditExpenseDialog(
            expense   = expense,
            onDismiss = { showEditDialog = false },
            onConfirm = { updated ->
                onEdit(updated)
                showEditDialog = false
            }
        )
    }

    // Delete confirmation
    if (showDeleteConfirm) {
        DarkAlertDialog(
            icon        = Icons.Default.Delete,
            iconTint    = _RedV,
            iconBg      = _RedBg,
            title       = "Delete Expense?",
            body        = "\"${expense.description}\" will be permanently removed.",
            confirmText = "Delete",
            confirmColor = _RedV,
            onConfirm   = { onDelete(); showDeleteConfirm = false },
            onDismiss   = { showDeleteConfirm = false }
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  EditExpenseDialog  –  dark bottom-sheet style modal
// ─────────────────────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditExpenseDialog(
    expense: ExpenseEntity,
    onDismiss: () -> Unit,
    onConfirm: (ExpenseEntity) -> Unit
) {
    var description      by remember { mutableStateOf(expense.description) }
    var amount           by remember { mutableStateOf(expense.amount.toString()) }
    var selectedCategory by remember { mutableStateOf<ExpenseCategory?>(null) }

    LaunchedEffect(selectedCategory) {
        if (selectedCategory != null) description = selectedCategory!!.name
    }

    val amountValue = amount.toDoubleOrNull()
    val isValid     = amountValue != null && amountValue > 0 && description.isNotBlank()

    ExpenseFormSheet(
        title       = "Edit Expense",
        subtitle    = "Update the details below",
        confirmText = "Save Changes",
        isValid     = isValid,
        amount      = amount,
        onAmountChange   = { if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) amount = it },
        description      = description,
        onDescChange     = { description = it },
        selectedCategory = selectedCategory,
        onCategorySelect = { selectedCategory = if (selectedCategory == it) null else it },
        onDismiss        = onDismiss,
        onConfirm        = {
            if (isValid) onConfirm(expense.copy(description = description.trim(), amount = amountValue!!))
        }
    )
}

// ─────────────────────────────────────────────────────────────────────────────
//  EnhancedAddExpenseDialog
// ─────────────────────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EnhancedAddExpenseDialog(
    paidByName: String,
    paidForName: String,
    onDismiss: () -> Unit,
    onConfirm: (String, Double) -> Unit
) {
    var description      by remember { mutableStateOf("") }
    var amount           by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<ExpenseCategory?>(null) }

    LaunchedEffect(selectedCategory) {
        if (selectedCategory != null && description.isEmpty()) description = selectedCategory!!.name
    }

    val amountValue = amount.toDoubleOrNull()
    val isValid     = amountValue != null && amountValue > 0 && description.isNotBlank()

    ExpenseFormSheet(
        title            = "Add Expense",
        subtitle         = "$paidByName → $paidForName",
        confirmText      = "Add Expense",
        isValid          = isValid,
        amount           = amount,
        onAmountChange   = { if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) amount = it },
        description      = description,
        onDescChange     = { description = it },
        selectedCategory = selectedCategory,
        onCategorySelect = { selectedCategory = if (selectedCategory == it) null else it },
        onDismiss        = onDismiss,
        onConfirm        = {
            if (isValid) onConfirm(description.trim(), amountValue!!)
        }
    )
}

// ─────────────────────────────────────────────────────────────────────────────
//  ExpenseFormSheet  –  shared dark bottom-sheet for Add + Edit
// ─────────────────────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpenseFormSheet(
    title: String,
    subtitle: String,
    confirmText: String,
    isValid: Boolean,
    amount: String,
    onAmountChange: (String) -> Unit,
    description: String,
    onDescChange: (String) -> Unit,
    selectedCategory: ExpenseCategory?,
    onCategorySelect: (ExpenseCategory) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    // Shimmer on confirm button
    val shimmer  = rememberInfiniteTransition(label = "sh")
    val shimmerX by shimmer.animateFloat(
        initialValue  = -400f, targetValue = 500f,
        animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing)),
        label         = "sx"
    )

    var amountFocused by remember { mutableStateOf(false) }
    var descFocused   by remember { mutableStateOf(false) }

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .shadow(24.dp, RoundedCornerShape(28.dp), ambientColor = _Gold.copy(0.1f))
                .clip(RoundedCornerShape(28.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF242220), _Surface2, Color(0xFF141312)),
                        start = Offset(0f, 0f), end = Offset(0f, 700f)
                    )
                )
                .border(
                    0.5.dp,
                    Brush.linearGradient(
                        listOf(_Gold.copy(0.35f), _Gold.copy(0.06f), Color.Transparent),
                        start = Offset(0f, 0f), end = Offset(0f, 160f)
                    ),
                    RoundedCornerShape(28.dp)
                )
        ) {
            Column(
                modifier            = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                // Header
                Row(
                    modifier              = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment     = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            title,
                            fontSize      = 20.sp,
                            fontWeight    = FontWeight.Bold,
                            color         = _TextH,
                            letterSpacing = (-0.3).sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(subtitle, fontSize = 12.sp, color = _TextL)
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(_TextH.copy(0.06f))
                            .border(0.5.dp, _Border, CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication        = null,
                                onClick           = onDismiss
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Close, null, tint = _TextM, modifier = Modifier.size(15.dp))
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Amount field
                FormFieldLabel("Amount")
                Spacer(modifier = Modifier.height(6.dp))
                DarkInputField(
                    value        = amount,
                    onValueChange = onAmountChange,
                    placeholder  = "0.00",
                    prefix       = currentSpace?.currencySymbol ?: "₹",
                    icon         = Icons.Outlined.CurrencyRupee,
                    isFocused    = amountFocused,
                    onFocusChange = { amountFocused = it },
                    keyboardType = KeyboardType.Decimal,
                    imeAction    = ImeAction.Next
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Category chips
                FormFieldLabel("Category")
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier              = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    expenseCategories.take(5).forEach { cat ->
                        val isSelected = selectedCategory == cat
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50.dp))
                                .background(if (isSelected) _Gold.copy(0.15f) else _Surface3)
                                .border(
                                    0.5.dp,
                                    if (isSelected) _Gold.copy(0.45f) else _Border,
                                    RoundedCornerShape(50.dp)
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication        = null
                                ) { onCategorySelect(cat) }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(
                                cat.name,
                                fontSize   = 12.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color      = if (isSelected) _GoldL else _TextM
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Description field
                FormFieldLabel("Title / Description")
                Spacer(modifier = Modifier.height(6.dp))
                DarkInputField(
                    value         = description,
                    onValueChange = onDescChange,
                    placeholder   = "e.g. Juice, Snacks",
                    icon          = Icons.Outlined.Edit,
                    isFocused     = descFocused,
                    onFocusChange = { descFocused = it },
                    imeAction     = ImeAction.Done,
                    onImeAction   = { if (isValid) onConfirm() }
                )

                Spacer(modifier = Modifier.height(28.dp))

                // Confirm button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .shadow(
                            elevation    = if (isValid) 16.dp else 0.dp,
                            shape        = RoundedCornerShape(16.dp),
                            ambientColor = _Gold.copy(if (isValid) 0.3f else 0f),
                            spotColor    = _Gold.copy(if (isValid) 0.3f else 0f)
                        )
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (isValid)
                                Brush.linearGradient(listOf(_GoldD, _Gold, _GoldL), start = Offset(0f, 0f), end = Offset(600f, 0f))
                            else
                                Brush.linearGradient(listOf(_Surface3, _Surface2))
                        )
                        .clickable(enabled = isValid) { onConfirm() },
                    contentAlignment = Alignment.Center
                ) {
                    // Shimmer when valid
                    if (isValid) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color.Transparent, Color.White.copy(0.15f), Color.Transparent),
                                        start = Offset(shimmerX, 0f),
                                        end   = Offset(shimmerX + 220f, 52f)
                                    )
                                )
                        )
                    }
                    Text(
                        confirmText,
                        fontSize   = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color      = if (isValid) Color.Black else _TextL,
                        letterSpacing = 0.3.sp
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Cancel link
                Box(
                    modifier         = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Cancel",
                        fontSize   = 13.sp,
                        color      = _TextL,
                        fontWeight = FontWeight.Medium,
                        modifier   = Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication        = null,
                            onClick           = onDismiss
                        )
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  DarkInputField  –  shared styled text input
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun DarkInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isFocused: Boolean,
    onFocusChange: (Boolean) -> Unit,
    prefix: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: () -> Unit = {}
) {
    val glowDp by animateDpAsState(
        targetValue   = if (isFocused) 12.dp else 0.dp,
        label         = "inputGlow"
    )
    val borderBrush = if (isFocused)
        Brush.linearGradient(
            listOf(_Gold, _GoldL, _Gold),
            start = Offset(0f, 0f), end = Offset(400f, 0f)
        )
    else Brush.linearGradient(listOf(_Border, _Border))

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(glowDp, RoundedCornerShape(14.dp), ambientColor = _Gold.copy(0.2f), spotColor = _Gold.copy(0.2f))
            .clip(RoundedCornerShape(14.dp))
            .background(_Surface1)
            .border(0.5.dp, borderBrush, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                icon, null,
                tint     = if (isFocused) _Gold else _TextL,
                modifier = Modifier.size(17.dp)
            )
            if (prefix != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(prefix, color = _Gold, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.width(8.dp))
            androidx.compose.foundation.text.BasicTextField(
                value         = value,
                onValueChange = onValueChange,
                singleLine    = true,
                textStyle     = androidx.compose.ui.text.TextStyle(
                    color      = _TextH,
                    fontSize   = 15.sp,
                    fontWeight = FontWeight.Medium
                ),
                cursorBrush   = SolidColor(_Gold),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    keyboardType = keyboardType,
                    imeAction    = imeAction
                ),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                    onNext = { onImeAction() },
                    onDone = { onImeAction() }
                ),
                decorationBox = { inner ->
                    if (value.isEmpty()) Text(placeholder, color = _TextL, fontSize = 15.sp)
                    inner()
                },
                modifier = Modifier
                    .weight(1f)
                    .onFocusChanged { onFocusChange(it.isFocused) }
            )
        }
    }
}

@Composable
private fun FormFieldLabel(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .width(2.dp).height(11.dp)
                .clip(RoundedCornerShape(1.dp))
                .background(Brush.verticalGradient(listOf(_Gold, _GoldL)))
        )
        Spacer(modifier = Modifier.width(7.dp))
        Text(
            text,
            fontSize      = 11.sp,
            fontWeight    = FontWeight.ExtraBold,
            color         = _TextL,
            letterSpacing = 1.2.sp
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  DarkAlertDialog  –  shared dark-themed confirmation dialog
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun DarkAlertDialog(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    iconBg: Color,
    title: String,
    body: String,
    confirmText: String,
    confirmColor: Color,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(20.dp, RoundedCornerShape(24.dp), ambientColor = iconTint.copy(0.15f))
                .clip(RoundedCornerShape(24.dp))
                .background(_Surface2)
                .border(
                    0.5.dp,
                    Brush.linearGradient(
                        listOf(iconTint.copy(0.25f), Color.Transparent),
                        start = Offset(0f, 0f), end = Offset(0f, 120f)
                    ),
                    RoundedCornerShape(24.dp)
                )
                .padding(24.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(iconBg)
                        .border(0.5.dp, iconTint.copy(0.3f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, null, tint = iconTint, modifier = Modifier.size(24.dp))
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    title,
                    fontSize   = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color      = _TextH,
                    textAlign  = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    body,
                    fontSize  = 13.sp,
                    color     = _TextM,
                    textAlign = TextAlign.Center,
                    lineHeight = 19.sp
                )
                Spacer(modifier = Modifier.height(24.dp))
                Row(
                    modifier              = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Cancel
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(_Surface3)
                            .border(0.5.dp, _Border, RoundedCornerShape(12.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication        = null,
                                onClick           = onDismiss
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Cancel", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = _TextM)
                    }
                    // Confirm
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(iconBg)
                            .border(0.5.dp, confirmColor.copy(0.35f), RoundedCornerShape(12.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication        = null,
                                onClick           = onConfirm
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(confirmText, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = confirmColor)
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  EmptyExpenseState  –  inline empty within a friend card
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun EmptyExpenseState() {
    Box(
        modifier         = Modifier
            .fillMaxWidth()
            .padding(vertical = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(_Gold.copy(0.07f))
                    .border(0.5.dp, _Gold.copy(0.2f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Outlined.ReceiptLong, null,
                    tint     = _Gold.copy(0.5f),
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text("No expenses yet", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = _TextM)
            Text("Tap 'Add' to create one", fontSize = 11.sp, color = _TextL)
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  EmptyStateView  –  full-screen empty state (no members)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun EmptyStateView(modifier: Modifier = Modifier) {
    Box(
        modifier         = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .shadow(16.dp, CircleShape, ambientColor = _Gold.copy(0.2f))
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(listOf(_Surface2, _Surface1))
                    )
                    .border(
                        0.5.dp,
                        Brush.linearGradient(listOf(_Gold.copy(0.3f), _Gold.copy(0.05f))),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Outlined.Groups, null,
                    tint     = _Gold.copy(0.5f),
                    modifier = Modifier.size(36.dp)
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                "No other members found",
                fontSize      = 17.sp,
                fontWeight    = FontWeight.Bold,
                color         = _TextH,
                letterSpacing = (-0.2).sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "Add more members from the home screen",
                fontSize  = 13.sp,
                color     = _TextM,
                textAlign = TextAlign.Center
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  formatTimestamp  –  unchanged helper
// ─────────────────────────────────────────────────────────────────────────────
fun formatTimestamp(timestamp: Long): String {
    val diff = System.currentTimeMillis() - timestamp
    return when {
        diff < 60_000        -> "Just now"
        diff < 3_600_000     -> "${diff / 60_000}m ago"
        diff < 86_400_000    -> "${diff / 3_600_000}h ago"
        diff < 172_800_000   -> "Yesterday"
        else                 -> SimpleDateFormat("MMM dd", Locale.getDefault()).format(Date(timestamp))
    }
}