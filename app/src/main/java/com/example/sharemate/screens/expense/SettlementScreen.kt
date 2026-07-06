package com.example.sharemate.screens.expense

import android.app.Activity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.sharemate.R
import com.example.sharemate.data.model.SplitMode
import com.example.sharemate.data.models.Balance
import com.example.sharemate.data.models.Expense
import com.example.sharemate.data.models.PairwiseBreakdown
import com.example.sharemate.data.models.Settlement
import com.example.sharemate.data.viewmodel.ExpenseViewModel
import com.example.sharemate.screens.helperscreen.QuickExpenseScreen
import com.example.sharemate.ui.components.EmptyState
import com.example.sharemate.ui.components.ErrorState
import com.example.sharemate.util.PreferencesManager
import com.example.sharemate.util.SpaceManager.currentSpace
import kotlin.math.abs

// ── Palette ───────────────────────────────────────────────────────────────────
private val BgDeep = Color(0xFF0C0B0A)
private val BgDark = Color(0xFF0F0E0D)
private val Surface1 = Color(0xFF161514)
private val Surface2 = Color(0xFF1C1B19)
private val Surface3 = Color(0xFF222120)
private val GoldPrimary = Color(0xFFD4873A)
private val GoldLight = Color(0xFFE8A84C)
private val GoldDim = Color(0xFF8B5A1F)
private val TextHigh = Color(0xFFF2EDE8)
private val TextMid = Color(0xFF9E9690)
private val TextLow = Color(0xFF5C5753)
private val Divider = Color(0xFF252320)

private val GreenV = Color(0xFF34C759)
private val GreenBg = Color(0xFF0E2115)
private val RedV = Color(0xFFFF6B6B)
private val RedBg = Color(0xFF200F0F)

private val AvatarPal = listOf(
    Color(0xFF8B5CF6), Color(0xFFEC4899), Color(0xFF3B82F6),
    Color(0xFF10B981), Color(0xFFF59E0B), Color(0xFFEF4444),
    Color(0xFF6366F1), Color(0xFF14B8A6), Color(0xFFF97316), Color(0xFF84CC16)
)

// helper: stable color per name
private fun avatarColor(name: String) =
    AvatarPal[abs(name.hashCode()) % AvatarPal.size]

// ─────────────────────────────────────────────────────────────────────────────
//  SettlementScreen
// ─────────────────────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettlementScreen(
    viewModel: ExpenseViewModel,
    spaceId: Long,
    onBackClick: () -> Unit
) {
    val membersState by viewModel.getMembersForSpace(spaceId)
        .collectAsStateWithLifecycle(initialValue = null)
    val expensesState by viewModel.getExpensesForSpace(spaceId)
        .collectAsStateWithLifecycle(initialValue = null)

    val isLoading = membersState == null || expensesState == null
    val members = membersState ?: emptyList()
    val expenses = expensesState ?: emptyList()
    val repoError by viewModel.repositoryError.collectAsStateWithLifecycle()

    val memberNames = remember(members) { members.map { it.name } }

    val expenseList = remember(members, expenses) {
        expenses.map { e ->
            Expense(
                id = e.id,
                description = e.description,
                amount = e.amount,
                paidBy = members.find { it.id == e.paidById }?.name ?: "Unknown",
                paidFor = members.find { it.id == e.paidForId }?.name ?: "Unknown",
                isSettled = e.isSettled
            )
        }
    }

    val settlements =
        remember(memberNames, expenseList) { calculateSettlements(memberNames, expenseList) }
    val balances =
        remember(memberNames, expenseList) { calculateBalances(memberNames, expenseList) }
    val pairwiseBreakdown =
        remember(memberNames, expenseList) { calculatePairwiseBreakdown(memberNames, expenseList) }

    val toastController = com.example.sharemate.ui.components.LocalToastController.current
    var showAnalyticsSheet by remember { mutableStateOf(false) }
    var showQuickAddExpense by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = androidx.compose.ui.platform.LocalContext.current

    // No-Internet dialog state
    var showNoInternet by remember { mutableStateOf(false) }
    var pendingRetryAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    // Handle delayed loading to prevent UI flash
    var showLoading by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(isLoading) {
        if (isLoading) {
            kotlinx.coroutines.delay(150)
            showLoading = true
        } else {
            showLoading = false
        }
    }

    // ── Ad gating state ───────────────────────────────────────────────────────
    val activity = context as? Activity
    val adPrefs = com.example.sharemate.ads.AdPreferencesManager
    val adManager = com.example.sharemate.ads.AdManager
    val isGracePeriod = remember { adPrefs.isInGracePeriod(context) }

    // Per-space unlock: check if settlement is unlocked for THIS space
    val currentExpenseCount = expenses.size
    var isSettlementUnlocked by remember {
        mutableStateOf(
            isGracePeriod || adPrefs.isSettlementUnlocked(context, spaceId, currentExpenseCount)
        )
    }
    // Recheck unlock when expense count changes (invalidates if new expense added)
    androidx.compose.runtime.LaunchedEffect(currentExpenseCount) {
        isSettlementUnlocked = isGracePeriod || adPrefs.isSettlementUnlocked(context, spaceId, currentExpenseCount)
    }
    var isAdLoading by remember { mutableStateOf(false) }

    // Remaining unlock time for badge display
    val remainingMs = remember(isSettlementUnlocked) {
        if (isSettlementUnlocked && !isGracePeriod) adPrefs.remainingUnlockTimeMs(context, spaceId)
        else 0L
    }
    val remainingMinutes = (remainingMs / 60_000).toInt()

    // Analytics per-session unlock
    var isAnalyticsUnlocked by remember { mutableStateOf(isGracePeriod || adPrefs.isAnalyticsUnlocked()) }

    // Pre-load rewarded ads when screen opens
    androidx.compose.runtime.LaunchedEffect(Unit) {
        if (!isGracePeriod) {
            adManager.preloadSettlementAd(context)
            adManager.preloadAnalyticsAd(context)
        }
    }

    Box(modifier = Modifier
        .fillMaxSize()
        .background(BgDeep)) {
        when {
            isLoading -> {
                if (showLoading) {
                    SettlementShimmer(onBackClick = onBackClick)
                } else {
                    Box(modifier = Modifier.fillMaxSize())
                }
            }

            repoError != null && (members.isEmpty() || expenses.isEmpty()) -> {
                ErrorState(
                    message = repoError ?: androidx.compose.ui.res.stringResource(R.string.err_check_connection),
                    onRetry = { viewModel.clearError() }
                )
            }

            members.isEmpty() || expenses.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize()) {
                    EmptyState(
                        imageRes = R.drawable.empty_settlement,
                        title = if (members.isEmpty()) androidx.compose.ui.res.stringResource(R.string.empty_no_members_title)
                        else androidx.compose.ui.res.stringResource(R.string.empty_no_expenses_title),
                        description = if (members.isEmpty()) androidx.compose.ui.res.stringResource(R.string.empty_no_members_desc)
                        else androidx.compose.ui.res.stringResource(R.string.empty_no_expenses_desc),
                        modifier = Modifier
                    )

                    // Show "Add Expense" button only when members exist but expenses don't
                    if (members.size >= 2 && expenses.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 85.dp) // Moved down slightly
                                .height(50.dp) // Fixed height to match other primary buttons
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.linearGradient(listOf(GoldDim, GoldPrimary, GoldLight))
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { showQuickAddExpense = true }
                                .padding(horizontal = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = null,
                                    tint = Color(0xFF1A0E04),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    androidx.compose.ui.res.stringResource(R.string.add_expense_btn_text),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1A0E04)
                                )
                            }
                        }
                    }
                }
            }

            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(BgDeep),
                contentPadding = PaddingValues(bottom = 60.dp)
            ) {
                // ── Header (ALWAYS FREE) ──────────────────────────────────────
                item {
                    SettlementHeroHeader(
                        spaceName = currentSpace?.name ?: "Space",
                        totalExpenses = expenseList.sumOf { it.amount },
                        settlementCount = settlements.size,
                        onBackClick = onBackClick,
                        onAnalyticsClick = {
                            if (isAnalyticsUnlocked) {
                                showAnalyticsSheet = true
                            } else if (activity != null && adPrefs.canShowRewardedAd(context)) {
                                isAdLoading = true
                                adManager.showAnalyticsAd(
                                    activity = activity,
                                    onRewardEarned = {
                                        adPrefs.recordRewardedAdShown(context)
                                        adPrefs.unlockAnalytics()
                                        isAnalyticsUnlocked = true
                                        isAdLoading = false
                                        showAnalyticsSheet = true
                                        toastController.show(
                                            context.getString(R.string.analytics_unlocked_msg),
                                            com.example.sharemate.ui.components.ToastType.SUCCESS
                                        )
                                    },
                                    onAdNotReady = {
                                        isAdLoading = false
                                        // Gracefully fallback: show analytics anyway
                                        showAnalyticsSheet = true
                                    }
                                )
                            } else {
                                // Daily cap reached or grace period — show freely
                                showAnalyticsSheet = true
                            }
                        }
                    )
                }

                // ── Unlocked badge (when settlement is accessible) ────────────
                if (isSettlementUnlocked && !isGracePeriod && remainingMinutes > 0) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            com.example.sharemate.ads.UnlockedBadge(
                                remainingMinutes = remainingMinutes
                            )
                        }
                    }
                }

                // ── Ad Gate OR Full Content ───────────────────────────────────
                if (!isSettlementUnlocked) {
                    // Show the ad gate card
                    item {
                        com.example.sharemate.ads.RewardedAdGate(
                            onWatchAdClick = {
                                if (activity != null && adPrefs.canShowRewardedAd(context)) {
                                    isAdLoading = true
                                    adManager.showSettlementAd(
                                        activity = activity,
                                        onRewardEarned = {
                                            adPrefs.recordRewardedAdShown(context)
                                            adPrefs.unlockSettlement(context, spaceId, currentExpenseCount)
                                            isSettlementUnlocked = true
                                            isAdLoading = false
                                            toastController.show(
                                                context.getString(R.string.report_unlocked_msg),
                                                com.example.sharemate.ui.components.ToastType.SUCCESS
                                            )
                                        },
                                        onAdNotReady = {
                                            isAdLoading = false
                                            toastController.show(
                                                context.getString(R.string.ad_not_ready_msg),
                                                com.example.sharemate.ui.components.ToastType.ERROR
                                            )
                                        }
                                    )
                                } else if (!adPrefs.canShowRewardedAd(context)) {
                                    // Daily cap reached — unlock for free
                                    isSettlementUnlocked = true
                                    toastController.show(
                                        context.getString(R.string.ad_limit_reached_msg),
                                        com.example.sharemate.ui.components.ToastType.SUCCESS
                                    )
                                }
                            },
                            isAdLoading = isAdLoading,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                } else {
                    // ── Individual Balances (UNLOCKED) ────────────────────────
                    item {
                        SLabel(
                            androidx.compose.ui.res.stringResource(R.string.individual_balances_title),
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
                        )
                    }
                    item {
                        IndividualBalancesSection(
                            balances = balances,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }

                    // ── Pairwise Breakdown (UNLOCKED) ─────────────────────────
                    if (pairwiseBreakdown.isNotEmpty()) {
                        item {
                            SLabel(
                                androidx.compose.ui.res.stringResource(R.string.detailed_breakdown_title),
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
                            )
                        }
                        items(pairwiseBreakdown) { breakdown ->
                            PairwiseBreakdownCard(
                                breakdown = breakdown,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
                            )
                        }
                    }

                    // ── How to settle up (UNLOCKED) ───────────────────────────
                    item {
                        SLabel(
                            androidx.compose.ui.res.stringResource(R.string.how_to_settle_up_title),
                            sub = androidx.compose.ui.res.stringResource(R.string.min_txns_needed_sub),
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
                        )
                    }

                    if (settlements.isNotEmpty()) {
                        items(settlements) { s ->
                            SettlementFlowCard(
                                settlement = s,
                                onMarkPaid = {
                                    val from = members.find { it.name == s.from }
                                    val to = members.find { it.name == s.to }
                                    if (from != null && to != null) {
                                        val markPaidAction: () -> Unit = {
                                            viewModel.addExpense(
                                                description = context.getString(R.string.settlement_payment_desc),
                                                amount = s.amount,
                                                paidById = from.id,
                                                paidForId = to.id,
                                                spaceId = spaceId
                                            ) { insertedExpense ->
                                                toastController.show(
                                                    message = context.getString(R.string.settlement_marked_paid),
                                                    type = com.example.sharemate.ui.components.ToastType.SUCCESS,
                                                    durationMs = 4000L,
                                                    actionLabel = context.getString(R.string.undo_btn),
                                                    onAction = { viewModel.deleteExpense(insertedExpense) }
                                                )
                                            }
                                        }
                                        if (!com.example.sharemate.util.NetworkUtils.isNetworkAvailable(
                                                context
                                            )
                                        ) {
                                            pendingRetryAction = markPaidAction
                                            showNoInternet = true
                                        } else {
                                            markPaidAction()
                                        }
                                    }
                                },
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
                            )
                        }
                    } else {
                        item {
                            AllSettledCard(
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // ── Quick Add Expense bottom sheet (empty-state CTA) ─────────────────────
    if (showQuickAddExpense && members.size >= 2) {
        val splitMode = remember {
            try {
                SplitMode.valueOf(PreferencesManager.getSplitMode(context))
            } catch (_: Exception) {
                SplitMode.EQUAL
            }
        }
        QuickExpenseScreen(
            groupName = currentSpace?.name ?: "Space",
            members = members,
            currencySymbol = currentSpace?.currencySymbol ?: "¤",
            defaultSplitMode = splitMode,
            onDismiss = { showQuickAddExpense = false },
            onAddExpense = { desc, amount, _, paidById, memberShares ->
                memberShares.forEach { (memberId, shareAmount) ->
                    viewModel.addExpense(
                        description = desc,
                        amount = shareAmount,
                        paidById = paidById,
                        paidForId = memberId,
                        spaceId = spaceId
                    )
                }
                showQuickAddExpense = false
                toastController.show(
                    context.getString(R.string.expense_added_msg, desc),
                    com.example.sharemate.ui.components.ToastType.SUCCESS
                )
            }
        )
    }

    // ── Analytics bottom sheet ────────────────────────────────────────────────
    if (showAnalyticsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAnalyticsSheet = false },
            sheetState = sheetState,
            containerColor = Color.Transparent,
            dragHandle = null
        ) {
            AnalyticsSheet(
                expenses = expenseList,
                members = memberNames,
                balances = balances,
                totalExpenses = expenseList.sumOf { it.amount },
                onDismiss = { showAnalyticsSheet = false }
            )
        }
    }

    // ── No Internet Dialog ────────────────────────────────────────────────
    if (showNoInternet) {
        com.example.sharemate.ui.components.NoInternetDialog(
            onDismiss = { showNoInternet = false },
            onRetry = {
                showNoInternet = false
                pendingRetryAction?.invoke()
                pendingRetryAction = null
            }
        )
    }

}

// ─────────────────────────────────────────────────────────────────────────────
//  Hero Header
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun SettlementHeroHeader(
    spaceName: String,
    totalExpenses: Double,
    settlementCount: Int,
    onBackClick: () -> Unit,
    onAnalyticsClick: () -> Unit
) {
    val orbAnim = rememberInfiniteTransition(label = "orb")
    val orbAlpha by orbAnim.animateFloat(
        initialValue = 0.12f, targetValue = 0.22f,
        animationSpec = infiniteRepeatable(
            tween(3200, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "oa"
    )
    val orbScale by orbAnim.animateFloat(
        initialValue = 0.88f, targetValue = 1.1f,
        animationSpec = infiniteRepeatable(
            tween(3200, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "os"
    )
    val shimmerX by orbAnim.animateFloat(
        initialValue = -500f, targetValue = 800f,
        animationSpec = infiniteRepeatable(tween(2800, easing = LinearEasing)),
        label = "sx"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF191410), BgDeep),
                    endY = 800f
                )
            )
    ) {
        // Ambient orbs
        Box(
            modifier = Modifier
                .size((300 * orbScale).dp)
                .align(Alignment.TopEnd)
                .offset(x = 70.dp, y = (-30).dp)
                .background(
                    Brush.radialGradient(listOf(GoldPrimary.copy(orbAlpha), Color.Transparent)),
                    CircleShape
                )
        )
        Box(
            modifier = Modifier
                .size(160.dp)
                .align(Alignment.BottomStart)
                .offset(x = (-50).dp, y = 30.dp)
                .background(
                    Brush.radialGradient(
                        listOf(
                            GoldLight.copy(orbAlpha * 0.4f),
                            Color.Transparent
                        )
                    ),
                    CircleShape
                )
        )
        // Diagonal accent
        Canvas(modifier = Modifier
            .fillMaxWidth()
            .height(280.dp)) {
            drawLine(
                brush = Brush.linearGradient(
                    listOf(GoldPrimary.copy(0.06f), Color.Transparent),
                    start = Offset(0f, size.height * 0.6f), end = Offset(size.width, size.height)
                ),
                start = Offset(0f, size.height * 0.6f),
                end = Offset(size.width, size.height),
                strokeWidth = 1f
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(bottom = 28.dp)
        ) {
            // Nav row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IconCircle(onClick = onBackClick) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            null,
                            tint = TextHigh,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            androidx.compose.ui.res.stringResource(R.string.settlement_report_title),
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextHigh,
                            letterSpacing = (-0.3).sp
                        )
                        Text(
                            spaceName.uppercase(),
                            fontSize = 9.sp,
                            color = TextLow,
                            letterSpacing = 1.8.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                // Analytics button
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(GoldPrimary.copy(0.12f))
                        .border(1.dp, GoldPrimary.copy(0.3f), RoundedCornerShape(12.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onAnalyticsClick
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Default.Analytics,
                            null,
                            tint = GoldLight,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            androidx.compose.ui.res.stringResource(R.string.analytics_btn),
                            color = GoldLight,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // ── Big summary card ──────────────────────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .shadow(20.dp, RoundedCornerShape(28.dp), ambientColor = GoldPrimary.copy(0.2f))
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Surface2, Surface1, Surface2),
                            start = Offset(0f, 0f), end = Offset(0f, 300f)
                        )
                    )
                    .border(
                        1.dp,
                        Brush.linearGradient(
                            listOf(
                                GoldPrimary.copy(0.4f),
                                GoldPrimary.copy(0.08f),
                                Color.Transparent
                            ),
                            start = Offset(0f, 0f), end = Offset(0f, 180f)
                        ),
                        RoundedCornerShape(28.dp)
                    )
            ) {
                // Shimmer
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.linearGradient(
                                listOf(Color.Transparent, TextHigh.copy(0.04f), Color.Transparent),
                                start = Offset(shimmerX, 0f),
                                end = Offset(shimmerX + 300f, 200f)
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Currency symbol badge
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(GoldPrimary.copy(0.12f))
                            .border(1.dp, GoldPrimary.copy(0.3f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            currentSpace?.currencySymbol ?: "₹",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = GoldLight
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        "${currentSpace?.currencySymbol ?: "₹"}${formatAmount(totalExpenses)}",
                        fontSize = 46.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextHigh,
                        letterSpacing = (-2).sp,
                        lineHeight = 46.sp
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        androidx.compose.ui.res.stringResource(R.string.total_expenses_label),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextLow,
                        letterSpacing = 2.sp
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    // Horizontal divider
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.7f)
                            .height(1.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color.Transparent, Divider, Color.Transparent)
                                )
                            )
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Status chip
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50.dp))
                            .background(
                                if (settlementCount == 0) GreenBg
                                else GoldDim.copy(0.18f)
                            )
                            .border(
                                1.dp,
                                if (settlementCount == 0) GreenV.copy(0.3f) else GoldPrimary.copy(
                                    0.3f
                                ),
                                RoundedCornerShape(50.dp)
                            )
                            .padding(horizontal = 20.dp, vertical = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                if (settlementCount == 0) Icons.Default.CheckCircle else Icons.Outlined.SwapHoriz,
                                null,
                                tint = if (settlementCount == 0) GreenV else GoldLight,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                if (settlementCount == 0) androidx.compose.ui.res.stringResource(R.string.all_settled_up_msg)
                                else androidx.compose.ui.res.stringResource(R.string.settlements_needed_msg, settlementCount, if (settlementCount != 1) "s" else ""),
                                color = if (settlementCount == 0) GreenV else GoldLight,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Individual Balances Section
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun IndividualBalancesSection(
    balances: List<Balance>,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var isSearchVisible by remember { mutableStateOf(false) }

    val filtered = remember(balances, searchQuery) {
        if (searchQuery.isBlank()) balances
        else balances.filter { it.name.contains(searchQuery, ignoreCase = true) }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // Search bar
        AnimatedVisibility(
            visible = isSearchVisible,
            enter = fadeIn(tween(200)) + expandVertically(),
            exit = fadeOut(tween(200)) + shrinkVertically()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Surface2)
                    .border(1.dp, Divider, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Search,
                        null,
                        tint = TextLow,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    androidx.compose.foundation.text.BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(
                            color = TextHigh,
                            fontSize = 14.sp
                        ),
                        cursorBrush = SolidColor(GoldPrimary),
                        decorationBox = { inner ->
                            if (searchQuery.isEmpty()) Text(
                                androidx.compose.ui.res.stringResource(R.string.search_member_hint),
                                color = TextLow,
                                fontSize = 14.sp
                            )
                            inner()
                        },
                        modifier = Modifier.weight(1f)
                    )
                    if (searchQuery.isNotEmpty()) {
                        Icon(
                            Icons.Default.Close, null, tint = TextLow,
                            modifier = Modifier
                                .size(14.dp)
                                .clickable { searchQuery = "" }
                        )
                    }
                }
            }
        }

        // Balance cards
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Surface1)
                .border(
                    1.dp,
                    Brush.linearGradient(
                        listOf(TextHigh.copy(0.07f), Color.Transparent),
                        start = Offset(0f, 0f), end = Offset(0f, 200f)
                    ),
                    RoundedCornerShape(20.dp)
                )
        ) {
            Column {
                // Section title row inside card
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        androidx.compose.ui.res.stringResource(R.string.members_count_label, balances.size.toString(), if (balances.size != 1) "s" else ""),
                        color = TextMid,
                        fontSize = 12.sp
                    )
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(if (isSearchVisible) GoldPrimary.copy(0.15f) else Surface3)
                            .border(
                                1.dp,
                                if (isSearchVisible) GoldPrimary.copy(0.4f) else Divider,
                                CircleShape
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                isSearchVisible = !isSearchVisible
                                if (!isSearchVisible) searchQuery = ""
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (isSearchVisible) Icons.Default.Close else Icons.Default.Search,
                            null,
                            tint = if (isSearchVisible) GoldLight else TextMid,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }

                Box(modifier = Modifier
                    .fillMaxWidth()
                    .height(0.5.dp)
                    .background(Divider))

                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(androidx.compose.ui.res.stringResource(R.string.no_members_found), color = TextLow, fontSize = 13.sp)
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .heightIn(max = 320.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        filtered.forEachIndexed { i, balance ->
                            BalanceMemberRow(balance = balance)
                            if (i < filtered.lastIndex) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 68.dp)
                                        .height(0.5.dp)
                                        .background(Divider)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BalanceMemberRow(balance: Balance) {
    val epsilon = 0.005
    val isPositive = balance.amount > epsilon
    val isNegative = balance.amount < -epsilon
    val color = when {
        isPositive -> GreenV
        isNegative -> RedV
        else -> TextMid
    }
    val aColor = avatarColor(balance.name)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(aColor.copy(0.15f))
                    .border(1.5.dp, aColor.copy(0.35f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    balance.name.first().uppercase(),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = aColor
                )
            }
            Text(
                balance.name,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextHigh
            )
        }

        if (!isPositive && !isNegative) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    Icons.Default.CheckCircle,
                    null,
                    tint = GreenV,
                    modifier = Modifier.size(14.dp)
                )
                Text(androidx.compose.ui.res.stringResource(R.string.settled_label), color = GreenV, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
        } else {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isPositive) GreenBg else RedBg)
                    .border(1.dp, color.copy(0.25f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        "${currentSpace?.currencySymbol ?: "₹"}${formatAmount(abs(balance.amount))}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = color
                    )
                    Text(
                        if (isPositive) androidx.compose.ui.res.stringResource(R.string.gets_back_label) else androidx.compose.ui.res.stringResource(R.string.owes_label),
                        fontSize = 10.sp,
                        color = color.copy(0.7f)
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Pairwise Breakdown Card
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun PairwiseBreakdownCard(breakdown: PairwiseBreakdown, modifier: Modifier = Modifier) {
    val isSettled = abs(breakdown.netBalance) <= 0.01
    var expanded by remember { mutableStateOf(false) }

    val chevronRot by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(300),
        label = "rot"
    )

    val netColor = if (breakdown.netBalance >= 0) GreenV else RedV
    val netBg = if (breakdown.netBalance >= 0) GreenBg else RedBg

    Box(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(
                spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            .shadow(6.dp, RoundedCornerShape(20.dp), ambientColor = Color.Black.copy(0.4f))
            .clip(RoundedCornerShape(20.dp))
            .background(Surface2)
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(
                        if (isSettled) GreenV.copy(0.25f) else if (expanded) GoldPrimary.copy(0.25f) else Divider,
                        Color.Transparent
                    ),
                    start = Offset(0f, 0f), end = Offset(0f, 160f)
                ),
                RoundedCornerShape(20.dp)
            )
            .clickable(enabled = !isSettled) { expanded = !expanded }
    ) {
        // Left accent bar
        Box(
            modifier = Modifier
                .width(4.dp)
                .fillMaxHeight()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            if (isSettled) GreenV.copy(0.7f) else if (breakdown.netBalance >= 0) GreenV.copy(
                                0.7f
                            ) else RedV.copy(0.7f),
                            Color.Transparent
                        )
                    ),
                    RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp)
                )
                .align(Alignment.CenterStart)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AvatarInitial(name = breakdown.person1, size = 30)
                        Icon(
                            Icons.Outlined.SwapHoriz,
                            null,
                            tint = TextLow,
                            modifier = Modifier.size(16.dp)
                        )
                        AvatarInitial(name = breakdown.person2, size = 30)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            androidx.compose.ui.res.stringResource(R.string.person_and_person, breakdown.person1, breakdown.person2),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextHigh,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    if (isSettled) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Default.CheckCircle,
                                null,
                                tint = GreenV,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                androidx.compose.ui.res.stringResource(R.string.all_expenses_settled),
                                fontSize = 11.sp,
                                color = GreenV,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    } else {
                        val owesText = if (breakdown.netBalance > 0)
                            androidx.compose.ui.res.stringResource(R.string.person_owes_amount, breakdown.person2, "${currentSpace?.currencySymbol ?: "₹"}${formatAmount(breakdown.netBalance)}")
                        else
                            androidx.compose.ui.res.stringResource(R.string.person_owes_amount, breakdown.person1, "${currentSpace?.currencySymbol ?: "₹"}${formatAmount(abs(breakdown.netBalance))}")

                        Text(
                            owesText,
                            fontSize = 11.sp,
                            color = netColor.copy(0.85f),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                if (!isSettled) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(netBg)
                                .border(1.dp, netColor.copy(0.25f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                "${currentSpace?.currencySymbol ?: "₹"}${formatAmount(abs(breakdown.netBalance))}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = netColor
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(TextHigh.copy(0.06f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.ExpandMore, null,
                                tint = TextMid.copy(0.6f),
                                modifier = Modifier
                                    .size(18.dp)
                                    .rotate(chevronRot)
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(GreenBg)
                            .border(1.dp, GreenV.copy(0.25f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            androidx.compose.ui.res.stringResource(R.string.settled_caps_label),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = GreenV,
                            letterSpacing = 1.sp
                        )
                    }
                }
            }

            // Expanded detail
            AnimatedVisibility(
                visible = expanded && !isSettled,
                enter = fadeIn(tween(250)) + expandVertically(
                    spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ),
                exit = fadeOut(tween(200)) + shrinkVertically(spring(stiffness = Spring.StiffnessMediumLow))
            ) {
                Column(modifier = Modifier.padding(top = 16.dp)) {
                    Box(modifier = Modifier
                        .fillMaxWidth()
                        .height(0.5.dp)
                        .background(Divider))
                    Spacer(modifier = Modifier.height(14.dp))

                    // Person1 paid for Person2
                    if (breakdown.person1PaidForPerson2.isNotEmpty()) {
                        ExpenseSubSection(
                            title = androidx.compose.ui.res.stringResource(R.string.person_paid_for_person, breakdown.person1, breakdown.person2),
                            expenses = breakdown.person1PaidForPerson2,
                            color = GoldPrimary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                    // Person2 paid for Person1
                    if (breakdown.person2PaidForPerson1.isNotEmpty()) {
                        ExpenseSubSection(
                            title = androidx.compose.ui.res.stringResource(R.string.person_paid_for_person, breakdown.person2, breakdown.person1),
                            expenses = breakdown.person2PaidForPerson1,
                            color = Color(0xFF64B5F6)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                    // Final settlement summary
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(netBg)
                            .border(1.dp, netColor.copy(0.3f), RoundedCornerShape(14.dp))
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Default.AccountBalance,
                                    null,
                                    tint = netColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (breakdown.netBalance > 0)
                                        androidx.compose.ui.res.stringResource(R.string.person_pays_person, breakdown.person2, breakdown.person1)
                                    else
                                        androidx.compose.ui.res.stringResource(R.string.person_pays_person, breakdown.person1, breakdown.person2),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextHigh
                                )
                            }
                            Text(
                                "${currentSpace?.currencySymbol ?: "₹"}${formatAmount(abs(breakdown.netBalance))}",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = netColor
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpenseSubSection(title: String, expenses: List<Expense>, color: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(color.copy(0.07f))
            .border(1.dp, color.copy(0.2f), RoundedCornerShape(14.dp))
            .padding(12.dp)
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    Icons.Default.ArrowForward,
                    null,
                    tint = color,
                    modifier = Modifier.size(13.dp)
                )
                Text(title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextHigh)
            }
            Spacer(modifier = Modifier.height(8.dp))
            expenses.forEach { expense ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(color.copy(0.6f))
                        )
                        Text(
                            expense.description,
                            fontSize = 12.sp,
                            color = TextMid,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        "${currentSpace?.currencySymbol ?: "₹"}${formatAmount(expense.amount)}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextHigh
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp, horizontal = 18.dp)
                    .height(0.5.dp)
                    .background(color.copy(0.2f))
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(androidx.compose.ui.res.stringResource(R.string.subtotal_label), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextMid)
                Text(
                    "${currentSpace?.currencySymbol ?: "₹"}${formatAmount(expenses.sumOf { it.amount })}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = color
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Settlement Flow Card  –  premium person→person payment card
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun SettlementFlowCard(
    settlement: Settlement,
    onMarkPaid: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val glow by animateDpAsState(
        targetValue = if (isPressed) 20.dp else 8.dp,
        animationSpec = tween(150),
        label = "sg"
    )

    // Pulsing arrow animation
    val arrowAnim = rememberInfiniteTransition(label = "arr")
    val arrowOffset by arrowAnim.animateFloat(
        initialValue = 0f, targetValue = 6f,
        animationSpec = infiniteRepeatable(
            tween(900, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "ao"
    )

    // Shimmer on button
    val shimmer = rememberInfiniteTransition(label = "sh")
    val shimmerX by shimmer.animateFloat(
        initialValue = -400f, targetValue = 600f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing)),
        label = "sx"
    )
    val pulse by shimmer.animateFloat(
        initialValue = 0.5f, targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(1200, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "p"
    )

    val fromColor = avatarColor(settlement.from)
    val toColor = avatarColor(settlement.to)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(8.dp, RoundedCornerShape(24.dp), ambientColor = Color.Black.copy(0.4f))
            .clip(RoundedCornerShape(24.dp))
            .background(Surface2)
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(TextHigh.copy(0.07f), Color.Transparent),
                    start = Offset(0f, 0f), end = Offset(0f, 200f)
                ),
                RoundedCornerShape(24.dp)
            )
            .padding(20.dp)
    ) {
        Column {
            // ── Flow row ──────────────────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // FROM
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    // Avatar with glow ring
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(68.dp)) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .background(
                                    Brush.radialGradient(
                                        listOf(
                                            RedV.copy(0.2f),
                                            Color.Transparent
                                        )
                                    ),
                                    CircleShape
                                )
                        )
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(fromColor.copy(0.15f))
                                .border(2.dp, fromColor.copy(0.4f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                settlement.from.first().uppercase(),
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = fromColor
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        settlement.from,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextHigh,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Box(
                        modifier = Modifier
                            .padding(top = 3.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(RedBg)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(androidx.compose.ui.res.stringResource(R.string.pays_label), fontSize = 10.sp, color = RedV, fontWeight = FontWeight.Bold)
                    }
                }

                // ARROW + AMOUNT (center)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1.2f)
                ) {
                    // Amount pill
                    Box(
                        modifier = Modifier
                            .shadow(
                                glow,
                                RoundedCornerShape(50.dp),
                                ambientColor = GoldPrimary.copy(pulse * 0.3f)
                            )
                            .clip(RoundedCornerShape(50.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(GoldDim, GoldPrimary, GoldLight, GoldPrimary),
                                    start = Offset(0f, 0f), end = Offset(300f, 0f)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        // Shimmer on amount
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            Color.Transparent,
                                            Color.White.copy(0.2f),
                                            Color.Transparent
                                        ),
                                        start = Offset(shimmerX, 0f),
                                        end = Offset(shimmerX + 160f, 40f)
                                    )
                                )
                        )
                        Text(
                            "${currentSpace?.currencySymbol ?: "₹"}${formatAmount(settlement.amount)}",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.Black,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Animated arrow
                    Icon(
                        Icons.Default.ArrowForward, null,
                        tint = GoldPrimary.copy(0.8f),
                        modifier = Modifier
                            .size(28.dp)
                            .offset(x = arrowOffset.dp)
                    )
                }

                // TO
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(68.dp)) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .background(
                                    Brush.radialGradient(
                                        listOf(
                                            GreenV.copy(0.2f),
                                            Color.Transparent
                                        )
                                    ),
                                    CircleShape
                                )
                        )
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(toColor.copy(0.15f))
                                .border(2.dp, toColor.copy(0.4f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                settlement.to.first().uppercase(),
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = toColor
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        settlement.to,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextHigh,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Box(
                        modifier = Modifier
                            .padding(top = 3.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(GreenBg)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            androidx.compose.ui.res.stringResource(R.string.receives_label),
                            fontSize = 10.sp,
                            color = GreenV,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // ── Mark as Paid button ───────────────────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .shadow(
                        elevation = 14.dp,
                        shape = RoundedCornerShape(16.dp),
                        ambientColor = GoldPrimary.copy(pulse * 0.4f),
                        spotColor = GoldPrimary.copy(pulse * 0.4f)
                    )
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(GoldDim, GoldPrimary, GoldLight, GoldPrimary),
                            start = Offset(0f, 0f), end = Offset(700f, 0f)
                        )
                    )
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onMarkPaid
                    ),
                contentAlignment = Alignment.Center
            ) {
                // Button shimmer
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color.Transparent,
                                    Color.White.copy(0.18f),
                                    Color.Transparent
                                ),
                                start = Offset(shimmerX * 0.5f, 0f),
                                end = Offset(shimmerX * 0.5f + 200f, 48f)
                            )
                        )
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.CheckCircle,
                        null,
                        tint = Color.Black,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        androidx.compose.ui.res.stringResource(R.string.mark_as_paid_btn),
                        color = Color.Black,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.2.sp
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  All Settled Card
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun AllSettledCard(modifier: Modifier = Modifier) {
    val pulse = rememberInfiniteTransition(label = "sp")
    val alpha by pulse.animateFloat(
        initialValue = 0.08f, targetValue = 0.18f,
        animationSpec = infiniteRepeatable(
            tween(2000, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "sa"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(16.dp, RoundedCornerShape(24.dp), ambientColor = GreenV.copy(0.2f))
            .clip(RoundedCornerShape(24.dp))
            .background(GreenBg)
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(GreenV.copy(0.4f), GreenV.copy(0.08f), Color.Transparent),
                    start = Offset(0f, 0f), end = Offset(0f, 120f)
                ),
                RoundedCornerShape(24.dp)
            )
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        // Ambient glow
        Box(
            modifier = Modifier
                .size(140.dp)
                .align(Alignment.Center)
                .background(
                    Brush.radialGradient(listOf(GreenV.copy(alpha), Color.Transparent)),
                    CircleShape
                )
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .shadow(12.dp, CircleShape, ambientColor = GreenV.copy(0.3f))
                    .clip(CircleShape)
                    .background(GreenV.copy(0.15f))
                    .border(1.5.dp, GreenV.copy(0.4f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.CheckCircle,
                    null,
                    tint = GreenV,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                androidx.compose.ui.res.stringResource(R.string.all_settled_up_title),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = GreenV,
                letterSpacing = (-0.3).sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                androidx.compose.ui.res.stringResource(R.string.all_settled_up_desc),
                fontSize = 13.sp,
                color = GreenV.copy(0.65f),
                textAlign = TextAlign.Center,
                lineHeight = 19.sp
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Analytics Bottom Sheet
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun AnalyticsSheet(
    expenses: List<Expense>,
    members: List<String>,
    balances: List<Balance>,
    totalExpenses: Double,
    onDismiss: () -> Unit
) {
    val shimmer = rememberInfiniteTransition(label = "ash")
    val shimmerX by shimmer.animateFloat(
        initialValue = -500f, targetValue = 700f,
        animationSpec = infiniteRepeatable(tween(2500, easing = LinearEasing)),
        label = "asx"
    )

    Box(modifier = Modifier
        .fillMaxWidth()
        .wrapContentHeight()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .matchParentSize()
                .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                .background(Color(0xFF080706))
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF2A2825), Color(0xFF1C1A18), Color(0xFF141210)),
                        start = Offset(0f, 0f), end = Offset(0f, 800f)
                    )
                )
                .border(
                    1.dp,
                    Brush.linearGradient(
                        listOf(GoldPrimary.copy(0.45f), GoldPrimary.copy(0.08f), Color.Transparent),
                        start = Offset(0f, 0f), end = Offset(0f, 180f)
                    ),
                    RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
                )
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(top = 16.dp, bottom = 40.dp)
        ) {
            // Handle
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(0.1f))
            )
            Spacer(modifier = Modifier.height(20.dp))

            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(GoldPrimary.copy(0.12f))
                            .border(1.dp, GoldPrimary.copy(0.3f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Analytics,
                            null,
                            tint = GoldLight,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            androidx.compose.ui.res.stringResource(R.string.expense_analytics_title),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextHigh
                        )
                        Text(androidx.compose.ui.res.stringResource(R.string.full_breakdown_label), fontSize = 11.sp, color = TextLow)
                    }
                }
                IconCircle(onClick = onDismiss) {
                    Icon(Icons.Default.Close, null, tint = TextMid, modifier = Modifier.size(16.dp))
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            LazyColumn(
                modifier = Modifier.heightIn(max = 480.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Overview card
                item {
                    AnalyticsCard(title = androidx.compose.ui.res.stringResource(R.string.overview_label), icon = Icons.Outlined.TrendingUp) {
                        AnalyticsRow(
                            androidx.compose.ui.res.stringResource(R.string.total_expenses_title),
                            "${currentSpace?.currencySymbol ?: "₹"}${formatAmount(totalExpenses)}",
                            GoldLight
                        )
                        AnalyticsRow(androidx.compose.ui.res.stringResource(R.string.total_txns_title), "${expenses.size}")
                        if (expenses.isNotEmpty())
                            AnalyticsRow(
                                androidx.compose.ui.res.stringResource(R.string.avg_per_txn_title),
                                "${currentSpace?.currencySymbol ?: "₹"}${formatAmount(totalExpenses / expenses.size)}"
                            )
                    }
                }

                // Top contributors
                item {
                    val contributions = remember(expenses, members) {
                        members.map { m ->
                            m to expenses.filter { it.paidBy == m }.sumOf { it.amount }
                        }.sortedByDescending { it.second }.filter { it.second > 0 }
                    }
                    AnalyticsCard(title = androidx.compose.ui.res.stringResource(R.string.top_contributors_title), icon = Icons.Outlined.People) {
                        contributions.forEach { (name, amount) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 5.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    AvatarInitial(name = name, size = 32)
                                    Column {
                                        Text(
                                            name,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TextHigh
                                        )
                                        Text(
                                            androidx.compose.ui.res.stringResource(R.string.pct_of_total_float_format, String.format(
                                                "%.1f",
                                                (amount / totalExpenses) * 100
                                            )),
                                            fontSize = 10.sp, color = TextLow
                                        )
                                    }
                                }
                                Text(
                                    "${currentSpace?.currencySymbol ?: "₹"}${formatAmount(amount)}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GoldLight
                                )
                            }
                        }
                    }
                }

                // Recent activity
                if (expenses.isNotEmpty()) {
                    item {
                        AnalyticsCard(title = androidx.compose.ui.res.stringResource(R.string.recent_activity_title), icon = Icons.Outlined.Receipt) {
                            expenses.takeLast(5).reversed().forEach { expense ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 5.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            expense.description,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = TextHigh,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            "${expense.paidBy} → ${expense.paidFor}",
                                            fontSize = 10.sp,
                                            color = TextLow
                                        )
                                    }
                                    Text(
                                        "${currentSpace?.currencySymbol ?: "₹"}${
                                            formatAmount(
                                                expense.amount
                                            )
                                        }",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = GoldLight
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

@Composable
private fun AnalyticsCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Surface2)
            .border(1.dp, Divider, RoundedCornerShape(18.dp))
            .padding(16.dp)
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                Icon(icon, null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextHigh)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.5.dp)
                    .background(Divider)
                    .padding(bottom = 12.dp)
            )
            content()
        }
    }
}

@Composable
private fun AnalyticsRow(label: String, value: String, valueColor: Color = TextHigh) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 13.sp, color = TextMid)
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = valueColor)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Shimmer Loading
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun SettlementShimmer(onBackClick: () -> Unit) {
    val shimmer = rememberInfiniteTransition(label = "sk")
    val shimmerX by shimmer.animateFloat(
        initialValue = -600f, targetValue = 1200f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing)),
        label = "skX"
    )
    val brush = Brush.linearGradient(
        listOf(Surface2, Surface3, Surface2),
        start = Offset(shimmerX, 0f), end = Offset(shimmerX + 600f, 0f)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDeep)
            .statusBarsPadding()
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(brush)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null, onClick = onBackClick
                    )
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    null,
                    tint = TextHigh,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Box(
                    modifier = Modifier
                        .width(160.dp)
                        .height(18.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(brush)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .width(100.dp)
                        .height(10.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(brush)
                )
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(brush)
        )
        Spacer(modifier = Modifier.height(24.dp))
        repeat(4) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(brush)
            )
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}


// ─────────────────────────────────────────────────────────────────────────────
//  Shared helpers
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun SLabel(text: String, sub: String? = null, modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(13.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Brush.verticalGradient(listOf(GoldPrimary, GoldLight)))
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(
                text,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TextLow,
                letterSpacing = 2.sp
            )
            if (sub != null)
                Text(sub, fontSize = 11.sp, color = TextLow.copy(0.6f))
        }
    }
}

@Composable
private fun AvatarInitial(name: String, size: Int) {
    val color = avatarColor(name)
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(color.copy(0.15f))
            .border(1.5.dp, color.copy(0.35f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            name.first().uppercase(),
            fontSize = (size * 0.4f).sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

@Composable
private fun IconCircle(onClick: () -> Unit, content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(TextHigh.copy(0.06f))
            .border(1.dp, TextHigh.copy(0.08f), CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center,
        content = content
    )
}

// ─────────────────────────────────────────────────────────────────────────────
//  Calculation functions (unchanged)
// ─────────────────────────────────────────────────────────────────────────────
@androidx.compose.runtime.Composable
fun formatAmount(amount: Double): String {
    return com.example.sharemate.util.FormatUtils.formatAmount(
        androidx.compose.ui.platform.LocalContext.current,
        amount
    )
}

fun calculateBalances(members: List<String>, expenses: List<Expense>): List<Balance> {
    val map = mutableMapOf<String, Double>()
    members.forEach { map[it] = 0.0 }
    expenses.filter { !it.isSettled }.forEach { e ->
        map[e.paidBy] = (map[e.paidBy] ?: 0.0) + e.amount
        map[e.paidFor] = (map[e.paidFor] ?: 0.0) - e.amount
    }
    return map.map { Balance(it.key, it.value) }.sortedByDescending { it.amount }
}

fun calculateSettlements(members: List<String>, expenses: List<Expense>): List<Settlement> {
    val EPSILON = 0.01
    val map = mutableMapOf<String, Double>()
    members.forEach { map[it] = 0.0 }
    expenses.filter { !it.isSettled }.forEach { e ->
        map[e.paidBy] = (map[e.paidBy] ?: 0.0) + e.amount
        map[e.paidFor] = (map[e.paidFor] ?: 0.0) - e.amount
    }
    val settlements = mutableListOf<Settlement>()
    val bal = map.toMutableMap()
    while (true) {
        val cred = bal.filter { it.value > EPSILON }.maxByOrNull { it.value } ?: break
        val debt = bal.filter { it.value < -EPSILON }.minByOrNull { it.value } ?: break
        val amt = minOf(cred.value, abs(debt.value))
        if (amt <= EPSILON) break
        settlements.add(Settlement(from = debt.key, to = cred.key, amount = amt))
        bal[cred.key] = cred.value - amt
        bal[debt.key] = debt.value + amt
    }
    return settlements
}

fun calculatePairwiseBreakdown(
    members: List<String>,
    expenses: List<Expense>
): List<PairwiseBreakdown> {
    val EPSILON = 0.01
    val unsettled = expenses.filter { !it.isSettled }
    val result = mutableListOf<PairwiseBreakdown>()
    for (i in members.indices) {
        for (j in i + 1 until members.size) {
            val p1 = members[i];
            val p2 = members[j]
            val p1to2 = unsettled.filter { it.paidBy == p1 && it.paidFor == p2 }
            val p2to1 = unsettled.filter { it.paidBy == p2 && it.paidFor == p1 }
            if (p1to2.isNotEmpty() || p2to1.isNotEmpty()) {
                val netBalance = p1to2.sumOf { it.amount } - p2to1.sumOf { it.amount }
                // Only include pairs that actually have an outstanding balance
                if (abs(netBalance) > EPSILON) {
                    result.add(PairwiseBreakdown(p1, p2, p1to2, p2to1, netBalance))
                }
            }
        }
    }
    return result
}