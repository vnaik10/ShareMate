package com.example.sharemate.screens.space

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sharemate.data.entity.ExpenseEntity
import com.example.sharemate.data.entity.MemberEntity
import com.example.sharemate.util.FormatUtils
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit
import kotlin.math.abs

// ── Palette (same system as rest of app) ─────────────────────────────────────
private val ABgDeep      = Color(0xFF0C0B0A)
private val ASurface1    = Color(0xFF161514)
private val ASurface2    = Color(0xFF1C1B19)
private val ASurface3    = Color(0xFF222120)
private val AGoldPrimary = Color(0xFFD4873A)
private val AGoldLight   = Color(0xFFE8A84C)
private val AGoldDim     = Color(0xFF8B5A1F)
private val ATextHigh    = Color(0xFFF2EDE8)
private val ATextMid     = Color(0xFF9E9690)
private val ATextLow     = Color(0xFF5C5753)
private val ABorder      = Color(0xFF2A2825)
private val AGreenV      = Color(0xFF34C759)
private val AGreenBg     = Color(0xFF0E2115)
private val ARedV        = Color(0xFFFF6B6B)
private val ABlueAccent  = Color(0xFF64B5F6)

private val AAvatarPal = listOf(
    Color(0xFF8B5CF6), Color(0xFFEC4899), Color(0xFF3B82F6),
    Color(0xFF10B981), Color(0xFFF59E0B), Color(0xFFEF4444),
    Color(0xFF6366F1), Color(0xFF14B8A6), Color(0xFFF97316), Color(0xFF84CC16)
)
private fun aAvatarColor(name: String) = AAvatarPal[abs(name.hashCode()) % AAvatarPal.size]

// ── Date grouping helpers ────────────────────────────────────────────────────
private fun getDateGroup(timestamp: Long): String {
    val cal = Calendar.getInstance()
    val today = Calendar.getInstance()

    cal.timeInMillis = timestamp

    val todayStart = today.clone() as Calendar
    todayStart.set(Calendar.HOUR_OF_DAY, 0)
    todayStart.set(Calendar.MINUTE, 0)
    todayStart.set(Calendar.SECOND, 0)
    todayStart.set(Calendar.MILLISECOND, 0)

    val yesterdayStart = todayStart.clone() as Calendar
    yesterdayStart.add(Calendar.DAY_OF_YEAR, -1)

    val weekStart = todayStart.clone() as Calendar
    weekStart.add(Calendar.DAY_OF_YEAR, -7)

    val monthStart = todayStart.clone() as Calendar
    monthStart.add(Calendar.MONTH, -1)

    return when {
        cal.timeInMillis >= todayStart.timeInMillis     -> "Today"
        cal.timeInMillis >= yesterdayStart.timeInMillis  -> "Yesterday"
        cal.timeInMillis >= weekStart.timeInMillis       -> "This Week"
        cal.timeInMillis >= monthStart.timeInMillis      -> "This Month"
        else -> SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date(timestamp))
    }
}

private fun activityRelativeTime(timestamp: Long): String {
    val diff  = System.currentTimeMillis() - timestamp
    val mins  = TimeUnit.MILLISECONDS.toMinutes(diff)
    val hours = TimeUnit.MILLISECONDS.toHours(diff)
    val days  = TimeUnit.MILLISECONDS.toDays(diff)
    return when {
        mins  < 1  -> "Just now"
        mins  < 60 -> "${mins}m ago"
        hours < 24 -> "${hours}h ago"
        days  < 2  -> "Yesterday"
        days  < 7  -> "${days}d ago"
        else       -> SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(timestamp))
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  ActivityScreen
// ─────────────────────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityScreen(
    expenses: List<ExpenseEntity>?,
    members: List<MemberEntity>,
    currentUserId: String?,
    currencySymbol: String,
    spaceName: String
) {
    val sortedExpenses = remember(expenses) {
        expenses?.sortedByDescending { it.createdAt } ?: emptyList()
    }

    // Group expenses by date
    val groupedExpenses = remember(sortedExpenses) {
        sortedExpenses.groupBy { getDateGroup(it.createdAt) }
    }

    // Flatten into a list of (header | item) for LazyColumn
    val flatList = remember(groupedExpenses) {
        buildList {
            groupedExpenses.forEach { (dateGroup, items) ->
                add(ActivityListItem.Header(dateGroup, items.size))
                items.forEach { add(ActivityListItem.ExpenseItem(it)) }
            }
        }
    }

    Scaffold(
        containerColor = ABgDeep,
        topBar = {
            ActivityTopBar(
                spaceName     = spaceName,
                totalCount    = sortedExpenses.size
            )
        }
    ) { padding ->
        // Handle delayed loading to prevent UI flash
        var showLoading by remember { mutableStateOf(false) }
        LaunchedEffect(expenses) {
            if (expenses == null) {
                kotlinx.coroutines.delay(150)
                showLoading = true
            } else {
                showLoading = false
            }
        }

        if (expenses == null) {
            if (showLoading) {
                // Show a simple loading indicator
                Box(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = AGoldPrimary)
                }
            }
        } else if (sortedExpenses.isEmpty()) {
            // ── Empty state ──────────────────────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .clip(CircleShape)
                            .background(ASurface2)
                            .border(1.dp, ABorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.ReceiptLong,
                            contentDescription = null,
                            tint     = ATextLow.copy(0.5f),
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    Text(
                        "No Activity Yet",
                        fontSize   = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color      = ATextHigh
                    )
                    Text(
                        "Expenses added to this space\nwill appear here as activity",
                        fontSize  = 13.sp,
                        color     = ATextMid,
                        textAlign = TextAlign.Center,
                        lineHeight = 18.sp
                    )
                }
            }
        } else {
            // ── Activity timeline ────────────────────────────────────────
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding      = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                itemsIndexed(
                    items = flatList,
                    key   = { index, item ->
                        when (item) {
                            is ActivityListItem.Header      -> "header_${item.title}"
                            is ActivityListItem.ExpenseItem -> "expense_${item.expense.id}_$index"
                        }
                    }
                ) { index, item ->
                    when (item) {
                        is ActivityListItem.Header -> {
                            DateGroupHeader(
                                title = item.title,
                                count = item.count,
                                isFirst = index == 0
                            )
                        }
                        is ActivityListItem.ExpenseItem -> {
                            val isLastInGroup = index + 1 >= flatList.size ||
                                    flatList[index + 1] is ActivityListItem.Header

                            ActivityExpenseCard(
                                expense        = item.expense,
                                members        = members,
                                currentUserId  = currentUserId,
                                currencySymbol = currencySymbol,
                                isLastInGroup  = isLastInGroup
                            )
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }
}

// ── Sealed class for flat list items ─────────────────────────────────────────
private sealed class ActivityListItem {
    data class Header(val title: String, val count: Int) : ActivityListItem()
    data class ExpenseItem(val expense: ExpenseEntity) : ActivityListItem()
}

// ─────────────────────────────────────────────────────────────────────────────
//  Activity Top Bar
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun ActivityTopBar(
    spaceName: String,
    totalCount: Int
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(ASurface1)
    ) {
        // Bottom border
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .height(0.5.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, AGoldPrimary.copy(0.2f), Color.Transparent)
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment     = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    "Activity",
                    fontSize      = 22.sp,
                    fontWeight    = FontWeight.Bold,
                    color         = ATextHigh,
                    letterSpacing = (-0.5).sp
                )
                Row(
                    verticalAlignment     = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        spaceName,
                        fontSize   = 12.sp,
                        color      = ATextLow,
                        fontWeight = FontWeight.Medium,
                        maxLines   = 1,
                        overflow   = TextOverflow.Ellipsis
                    )
                    if (totalCount > 0) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(AGoldPrimary.copy(0.12f))
                                .border(0.5.dp, AGoldPrimary.copy(0.25f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                "$totalCount transaction${if (totalCount != 1) "s" else ""}",
                                fontSize   = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color      = AGoldPrimary
                            )
                        }
                    }
                }
            }

            // Timeline icon badge
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(AGoldPrimary.copy(0.1f))
                    .border(0.5.dp, AGoldPrimary.copy(0.2f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Timeline,
                    contentDescription = null,
                    tint     = AGoldPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Date Group Header
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun DateGroupHeader(
    title: String,
    count: Int,
    isFirst: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                top    = if (isFirst) 4.dp else 20.dp,
                bottom = 10.dp,
                start  = 4.dp,
                end    = 4.dp
            ),
        verticalAlignment     = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment     = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Gold accent bar
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(16.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        Brush.verticalGradient(listOf(AGoldPrimary, AGoldLight))
                    )
            )
            Text(
                title.uppercase(),
                fontSize      = 11.sp,
                fontWeight    = FontWeight.ExtraBold,
                color         = ATextMid,
                letterSpacing = 1.5.sp
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(ASurface3)
                .border(0.5.dp, ABorder, RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Text(
                "$count",
                fontSize   = 10.sp,
                fontWeight = FontWeight.Bold,
                color      = ATextLow
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Activity Expense Card — with "Added by" attribution
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun ActivityExpenseCard(
    expense: ExpenseEntity,
    members: List<MemberEntity>,
    currentUserId: String?,
    currencySymbol: String,
    isLastInGroup: Boolean
) {
    val context = LocalContext.current

    val paidByMember  = members.find { it.id == expense.paidById }
    val paidForMember = members.find { it.id == expense.paidForId }

    val paidByBase  = paidByMember?.name?.removeSuffix(" (You)") ?: "Unknown"
    val paidForBase = paidForMember?.name?.removeSuffix(" (You)") ?: "Unknown"
    val isPaidByYou = paidByMember?.userId == currentUserId
    val isPaidForYou = paidForMember?.userId == currentUserId
    val addedByDisplay = if (isPaidByYou) "You" else paidByBase
    val paidForDisplay = if (isPaidForYou) "You" else paidForBase
    val avatarColor = aAvatarColor(paidByBase)

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ASurface2)
                .border(
                    0.5.dp,
                    Brush.linearGradient(
                        listOf(ATextHigh.copy(0.06f), Color.Transparent),
                        start = Offset(0f, 0f), end = Offset(0f, 100f)
                    ),
                    RoundedCornerShape(16.dp)
                )
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ── Left: Avatar with timeline connector ─────────────────
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(avatarColor.copy(0.13f))
                        .border(1.5.dp, avatarColor.copy(0.35f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        paidByBase.take(1).uppercase(),
                        fontSize   = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color      = avatarColor
                    )
                }
            }

            // ── Right: Content ───────────────────────────────────────
            Column(
                modifier            = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Row 1: "Added by [Name]" + Amount
                Row(
                    modifier          = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment     = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                "Added by",
                                fontSize = 10.sp,
                                color    = ATextLow
                            )
                            Text(
                                addedByDisplay,
                                fontSize   = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color      = if (isPaidByYou) AGoldPrimary else ATextHigh,
                                maxLines   = 1,
                                overflow   = TextOverflow.Ellipsis
                            )
                        }

                        // Description
                        if (expense.description.isNotEmpty()) {
                            Text(
                                expense.description,
                                fontSize   = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color      = ATextHigh,
                                maxLines   = 2,
                                overflow   = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Amount
                    Text(
                        "$currencySymbol${FormatUtils.formatAmount(context, expense.amount)}",
                        fontSize   = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color      = AGoldPrimary
                    )
                }

                // Row 2: Paid flow + badges
                Row(
                    modifier          = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // "Paid by X for Y"
                    Row(
                        verticalAlignment     = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier              = Modifier.weight(1f, fill = false)
                    ) {
                        Icon(
                            Icons.Default.SwapHoriz,
                            contentDescription = null,
                            tint     = ATextLow,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            if (isPaidByYou) "You" else paidByBase,
                            fontSize   = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color      = if (isPaidByYou) AGoldPrimary else ATextMid,
                            maxLines   = 1,
                            overflow   = TextOverflow.Ellipsis
                        )
                        Icon(
                            Icons.Default.ArrowForward,
                            contentDescription = null,
                            tint     = ATextLow.copy(0.6f),
                            modifier = Modifier.size(9.dp)
                        )
                        Text(
                            paidForDisplay,
                            fontSize   = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color      = if (isPaidForYou) AGoldPrimary else ATextMid,
                            maxLines   = 1,
                            overflow   = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // Settled badge
                    if (expense.isSettled) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(AGreenBg)
                                .border(0.5.dp, AGreenV.copy(0.3f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                "Settled",
                                fontSize   = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color      = AGreenV
                            )
                        }
                    }
                }

                // Row 3: Timestamp
                Text(
                    activityRelativeTime(expense.createdAt),
                    fontSize = 10.sp,
                    color    = ATextLow.copy(0.7f)
                )
            }
        }

        // Timeline connector between cards
        if (!isLastInGroup) {
            Box(
                modifier = Modifier
                    .padding(start = 34.dp)
                    .width(1.dp)
                    .height(8.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(ABorder, ABorder.copy(0.3f))
                        )
                    )
            )
        } else {
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}
