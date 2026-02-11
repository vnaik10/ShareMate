// ui/screens/SettlementScreen.kt
package com.example.sharemate.screens

import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.sharemate.R
import com.example.sharemate.data.entity.ExpenseEntity
import com.example.sharemate.data.entity.MemberEntity
import com.example.sharemate.data.entity.PaymentTransactionEntity
import com.example.sharemate.data.entity.SpaceEntity
import com.example.sharemate.data.models.Expense
import com.example.sharemate.data.models.Balance
import com.example.sharemate.data.models.Settlement
import com.example.sharemate.data.models.PairwiseBreakdown
import com.example.sharemate.data.viewmodel.ExpenseViewModel
import kotlin.math.abs

// HELPER FUNCTION: Format amount with commas
fun formatAmount(amount: Double): String {
    return String.format("%,.2f", amount)
}

// HELPER FUNCTION: Format timestamp
fun formatTimestamp(timestamp: Long): String {
    val now = System.currentTimeMillis()
    val diff = now - timestamp

    return when {
        diff < 60000 -> "Just now"
        diff < 3600000 -> "${diff / 60000}m ago"
        diff < 86400000 -> "${diff / 3600000}h ago"
        diff < 604800000 -> "${diff / 86400000}d ago"
        else -> {
            val date = java.util.Date(timestamp)
            val format = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault())
            format.format(date)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettlementScreen(
    viewModel: ExpenseViewModel,
    spaceId: Long,
    onBackClick: () -> Unit
) {
    // Collect members for this space
    val members by viewModel.getMembersForSpace(spaceId)
        .collectAsStateWithLifecycle(initialValue = emptyList())

    val allExpenses by viewModel.allExpenses
        .collectAsStateWithLifecycle(initialValue = emptyList())

    // NEW: Collect payment transactions for this space
    val payments by viewModel.getPaymentsForSpace(spaceId)
        .collectAsStateWithLifecycle(initialValue = emptyList())

    // Get current space for currency
    val currentSpace = remember { mutableStateOf<SpaceEntity?>(null) }

    LaunchedEffect(spaceId) {
        currentSpace.value = viewModel.getSpaceById(spaceId)
    }

    // Filter expenses to only include those between members in this space
    val filteredExpenses = remember(members, allExpenses) {
        val memberIds = members.map { it.id }.toSet()
        allExpenses.filter { expense ->
            memberIds.contains(expense.paidById) && memberIds.contains(expense.paidForId)
        }
    }

    // Convert to simple data structures for calculations
    val memberNames = remember(members) {
        members.map { it.name }
    }

    val expenseList = remember(members, filteredExpenses) {
        filteredExpenses.map { expense ->
            val paidByName = members.find { it.id == expense.paidById }?.name ?: "Unknown"
            val paidForName = members.find { it.id == expense.paidForId }?.name ?: "Unknown"

            Expense(
                id = expense.id,
                description = expense.description,
                amount = expense.amount,
                paidBy = paidByName,
                paidFor = paidForName
            )
        }
    }

    // UPDATED: Calculate balances with payments included
    val balances = remember(members, filteredExpenses, payments) {
        calculateBalancesWithPayments(members, filteredExpenses, payments)
    }

    // UPDATED: Calculate settlements with payments included
    val settlements = remember(members, filteredExpenses, payments) {
        calculateSettlementsWithPayments(members, filteredExpenses, payments)
    }

    val pairwiseBreakdown = remember(memberNames, expenseList) {
        calculatePairwiseBreakdown(memberNames, expenseList)
    }

    var selectedTab by remember { mutableStateOf(0) }
    var showPaymentHistory by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            "Settlement Report",
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                        Text(
                            currentSpace.value?.name ?: "",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, "Back")
                    }
                },
                actions = {
                    // Show payment history badge if there are payments
                    if (payments.isNotEmpty()) {
                        IconButton(onClick = { showPaymentHistory = true }) {
                            BadgedBox(
                                badge = {
                                    Badge {
                                        Text("${payments.size}", fontSize = 10.sp)
                                    }
                                }
                            ) {
                                Icon(Icons.Default.History, "Payment History")
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { paddingValues ->
        if (members.isEmpty() || filteredExpenses.isEmpty()) {
            // Empty state
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.AccountBalanceWallet,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (members.isEmpty()) "No members added yet" else "No expenses added yet",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (members.isEmpty()) "Add members first" else "Add some expenses to see settlements",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                // Tab Row
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.primary
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = {
                            Text(
                                "Settlements",
                                fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = {
                            Text(
                                "Balances",
                                fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = {
                            Text(
                                "Details",
                                fontWeight = if (selectedTab == 2) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    )
                }

                // Content based on selected tab
                when (selectedTab) {
                    0 -> SettlementsTabContent(
                        settlements = settlements,
                        members = members,
                        currentSpace = currentSpace.value,
                        totalExpenses = expenseList.sumOf { it.amount },
                        onRecordPayment = { settlement ->
                            viewModel.recordPayment(
                                spaceId = spaceId,
                                fromMemberId = settlement.from,
                                toMemberId = settlement,
                                amount = settlement.amount
                            )
                        }
                    )
                    1 -> BalancesTabContent(
                        members = members,
                        balances = balances,
                        currentSpace = currentSpace.value
                    )
                    2 -> PairwiseDetailsTabContent(
                        pairwiseBreakdown = pairwiseBreakdown,
                        currentSpace = currentSpace.value
                    )
                }
            }
        }
    }

    // Payment History Bottom Sheet
    if (showPaymentHistory) {
        PaymentHistoryBottomSheet(
            payments = payments,
            members = members,
            currentSpace = currentSpace.value,
            onDismiss = { showPaymentHistory = false },
            onDeletePayment = { payment ->
                viewModel.deletePayment(payment)
            }
        )
    }
}

@Composable
fun SettlementsTabContent(
    settlements: List<Settlement>,
    members: List<MemberEntity>,
    currentSpace: SpaceEntity?,
    totalExpenses: Double,
    onRecordPayment: (Settlement) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Summary Card
        item {
            SummaryCard(
                totalExpenses = totalExpenses,
                numberOfTransactions = settlements.size,
                currentSpace = currentSpace
            )
        }

        if (settlements.isEmpty()) {
            item {
                AllSettledCard()
            }
        } else {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.3f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                        Column {
                            Text(
                                "Optimized Settlements",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                            Text(
                                "These ${settlements.size} transaction${if (settlements.size != 1) "s" else ""} will settle all debts",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            items(settlements) { settlement ->
                SettlementCard(
                    settlement = settlement,
                    currentSpace = currentSpace,
                    onRecordPayment = { onRecordPayment(settlement) }
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}

@Composable
fun BalancesTabContent(
    members: List<MemberEntity>,
    balances: Map<Long, Double>,
    currentSpace: SpaceEntity?
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text(
                text = "Individual Balances",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        items(members.sortedByDescending { balances[it.id] ?: 0.0 }) { member ->
            val balance = balances[member.id] ?: 0.0
            BalanceCard(
                memberName = member.name,
                balance = balance,
                currentSpace = currentSpace
            )
        }

        item {
            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}

@Composable
fun PairwiseDetailsTabContent(
    pairwiseBreakdown: List<PairwiseBreakdown>,
    currentSpace: SpaceEntity?
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Column {
                Text(
                    text = "Detailed Breakdown",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "See who paid for whom",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 3.dp, bottom = 8.dp)
                )
            }
        }

        if (pairwiseBreakdown.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "No transactions between members yet",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(pairwiseBreakdown) { breakdown ->
                PairwiseBreakdownCard(
                    breakdown = breakdown,
                    currentSpace = currentSpace
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}

@Composable
fun SummaryCard(
    totalExpenses: Double,
    numberOfTransactions: Int,
    currentSpace: SpaceEntity?
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Total Expenses",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = "${currentSpace?.currencySymbol ?: "₹"}${formatAmount(totalExpenses)}",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.3f)
            )
            Text(
                text = if (numberOfTransactions == 0) "🎉 All settled!"
                else "$numberOfTransactions settlement${if (numberOfTransactions != 1) "s" else ""} needed",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                fontWeight = if (numberOfTransactions == 0) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}

@Composable
fun BalanceCard(
    memberName: String,
    balance: Double,
    currentSpace: SpaceEntity?
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        colors = CardDefaults.cardColors(
            containerColor = when {
                balance > 0.01 -> Color(0xFF1B5E20).copy(alpha = 0.12f)
                balance < -0.01 -> Color(0xFFB71C1C).copy(alpha = 0.12f)
                else -> MaterialTheme.colorScheme.surfaceVariant
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                balance > 0.01 -> Color(0xFF43A047)
                                balance < -0.01 -> Color(0xFFD32F2F)
                                else -> MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = memberName.first().toString().uppercase(),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                Text(
                    text = memberName,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Column(
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = when {
                        balance > 0.01 -> "Gets back"
                        balance < -0.01 -> "Owes"
                        else -> "Settled"
                    },
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${currentSpace?.currencySymbol ?: "₹"}${formatAmount(abs(balance))}",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        balance > 0.01 -> Color(0xFF2E7D32)
                        balance < -0.01 -> Color(0xFFC62828)
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                )
            }
        }
    }
}

@Composable
fun SettlementCard(
    settlement: Settlement,
    currentSpace: SpaceEntity?,
    onRecordPayment: () -> Unit
) {
    var showConfirmDialog by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            // Visual flow representation
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // From person
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF44336)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = settlement.from.first().uppercase(),
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = settlement.from,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Pays",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Arrow and amount
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.right_arrow),
                        contentDescription = "Payment arrow",
                        modifier = Modifier.size(44.dp),
                        contentScale = ContentScale.Fit,
                        colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.primary)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        tonalElevation = 2.dp,
                        modifier = Modifier.widthIn(min = 100.dp)
                    ) {
                        Text(
                            text = "${currentSpace?.currencySymbol ?: "₹"}${formatAmount(settlement.amount)}",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            maxLines = 1,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // To person
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF4CAF50)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = settlement.to.first().uppercase(),
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = settlement.to,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Receives",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Record Payment Button
            Button(
                onClick = { showConfirmDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF4CAF50)
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    Icons.Default.Done,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "Record Payment",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }

    // Confirmation Dialog
    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            icon = {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = Color(0xFF4CAF50),
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text("Confirm Payment", fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    "Record that ${settlement.from} has paid ${currentSpace?.currencySymbol ?: "₹"}${formatAmount(settlement.amount)} to ${settlement.to}?\n\nThis will update all settlement calculations.",
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRecordPayment()
                        showConfirmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF4CAF50)
                    )
                ) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentHistoryBottomSheet(
    payments: List<PaymentTransactionEntity>,
    members: List<MemberEntity>,
    currentSpace: SpaceEntity?,
    onDismiss: () -> Unit,
    onDeletePayment: (PaymentTransactionEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var paymentToDelete by remember { mutableStateOf<PaymentTransactionEntity?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "Payment History",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "${payments.size} recorded payment${if (payments.size != 1) "s" else ""}",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, "Close")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider()

            // Payment list
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 450.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                items(payments.sortedByDescending { it.paidAt }) { payment ->
                    val fromMember = members.find { it.id == payment.fromMemberId }
                    val toMember = members.find { it.id == payment.toMemberId }

                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFF4CAF50).copy(alpha = 0.1f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${fromMember?.name ?: "Unknown"} → ${toMember?.name ?: "Unknown"}",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.Schedule,
                                        contentDescription = null,
                                        modifier = Modifier.size(12.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        formatTimestamp(payment.paidAt),
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${currentSpace?.currencySymbol ?: "₹"}${formatAmount(payment.amount)}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = Color(0xFF2E7D32)
                                )

                                IconButton(
                                    onClick = { paymentToDelete = payment },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Undo payment",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(80.dp))
        }
    }

    // Delete confirmation dialog
    paymentToDelete?.let { payment ->
        val fromMember = members.find { it.id == payment.fromMemberId }
        val toMember = members.find { it.id == payment.toMemberId }

        AlertDialog(
            onDismissRequest = { paymentToDelete = null },
            icon = {
                Icon(
                    Icons.Default.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(28.dp)
                )
            },
            title = {
                Text("Undo Payment?", fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    "Remove this ${currentSpace?.currencySymbol ?: "₹"}${formatAmount(payment.amount)} payment from ${fromMember?.name} to ${toMember?.name}?\n\nThis will adjust the settlement calculations.",
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeletePayment(payment)
                        paymentToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Undo Payment")
                }
            },
            dismissButton = {
                TextButton(onClick = { paymentToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun PairwiseBreakdownCard(
    breakdown: PairwiseBreakdown,
    currentSpace: SpaceEntity?
) {
    var expanded by remember { mutableStateOf(false) }

    // Only show if there's a transaction
    if (abs(breakdown.netBalance) <= 0.01 &&
        breakdown.person1PaidForPerson2.isEmpty() &&
        breakdown.person2PaidForPerson1.isEmpty()) {
        return
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (abs(breakdown.netBalance) <= 0.01)
                Color(0xFFE8F5E9)
            else
                MaterialTheme.colorScheme.surfaceVariant
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${breakdown.person1} ↔ ${breakdown.person2}",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (abs(breakdown.netBalance) <= 0.01) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = Color(0xFF4CAF50)
                            )
                            Text(
                                text = "Settled",
                                fontSize = 12.sp,
                                color = Color(0xFF2E7D32),
                                fontWeight = FontWeight.Medium
                            )
                        }
                    } else if (breakdown.netBalance > 0.01) {
                        Text(
                            text = "${breakdown.person1} gets ${currentSpace?.currencySymbol ?: "₹"}${formatAmount(breakdown.netBalance)}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 4.dp),
                            fontWeight = FontWeight.Medium
                        )
                    } else {
                        Text(
                            text = "${breakdown.person2} gets ${currentSpace?.currencySymbol ?: "₹"}${formatAmount(abs(breakdown.netBalance))}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 4.dp),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                IconButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Collapse" else "Expand",
                        modifier = Modifier.then(
                            if (expanded) Modifier else Modifier
                        )
                    )
                }
            }

            // Expanded details
            if (expanded) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                if (breakdown.person1PaidForPerson2.isNotEmpty()) {
                    Text(
                        text = "${breakdown.person1} paid for ${breakdown.person2}:",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    breakdown.person1PaidForPerson2.forEach { expense ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, bottom = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = expense.description,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${currentSpace?.currencySymbol ?: "₹"}${formatAmount(expense.amount)}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Text(
                        text = "Subtotal: ${currentSpace?.currencySymbol ?: "₹"}${formatAmount(breakdown.person1PaidForPerson2.sumOf { it.amount })}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 16.dp, top = 4.dp, bottom = 12.dp)
                    )
                }

                if (breakdown.person2PaidForPerson1.isNotEmpty()) {
                    Text(
                        text = "${breakdown.person2} paid for ${breakdown.person1}:",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    breakdown.person2PaidForPerson1.forEach { expense ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, bottom = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = expense.description,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${currentSpace?.currencySymbol ?: "₹"}${formatAmount(expense.amount)}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Text(
                        text = "Subtotal: ${currentSpace?.currencySymbol ?: "₹"}${formatAmount(breakdown.person2PaidForPerson1.sumOf { it.amount })}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 16.dp, top = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun AllSettledCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFFE8F5E9)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = Color(0xFF4CAF50),
                modifier = Modifier.size(48.dp)
            )
            Text(
                text = "All Settled Up! 🎉",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF2E7D32)
            )
            Text(
                text = "Everyone is square. No outstanding payments needed.",
                fontSize = 14.sp,
                color = Color(0xFF1B5E20),
                textAlign = TextAlign.Center
            )
        }
    }
}

// UPDATED: Calculation functions with payment support

fun calculateBalancesWithPayments(
    members: List<MemberEntity>,
    expenses: List<ExpenseEntity>,
    payments: List<PaymentTransactionEntity>
): Map<Long, Double> {
    val balanceMap = mutableMapOf<Long, Double>()

    // Initialize all members with 0 balance
    members.forEach { balanceMap[it.id] = 0.0 }

    // Calculate from expenses
    expenses.forEach { expense ->
        balanceMap[expense.paidById] = (balanceMap[expense.paidById] ?: 0.0) + expense.amount
        balanceMap[expense.paidForId] = (balanceMap[expense.paidForId] ?: 0.0) - expense.amount
    }

    // Subtract payments from balances
    payments.forEach { payment ->
        balanceMap[payment.fromMemberId] = (balanceMap[payment.fromMemberId] ?: 0.0) + payment.amount
        balanceMap[payment.toMemberId] = (balanceMap[payment.toMemberId] ?: 0.0) - payment.amount
    }

    return balanceMap
}

fun calculateSettlementsWithPayments(
    members: List<MemberEntity>,
    expenses: List<ExpenseEntity>,
    payments: List<PaymentTransactionEntity>
): List<Settlement> {
    val balanceMap = calculateBalancesWithPayments(members, expenses, payments).toMutableMap()
    val EPSILON = 0.01

    val settlements = mutableListOf<Settlement>()
    val creditors = mutableListOf<Triple<Long, String, Double>>()
    val debtors = mutableListOf<Triple<Long, String, Double>>()

    // Separate creditors and debtors
    balanceMap.forEach { (memberId, balance) ->
        val memberName = members.find { it.id == memberId }?.name ?: "Unknown"
        when {
            balance > EPSILON -> creditors.add(Triple(memberId, memberName, balance))
            balance < -EPSILON -> debtors.add(Triple(memberId, memberName, -balance))
        }
    }

    // Sort by amount (largest first)
    creditors.sortByDescending { it.third }
    debtors.sortByDescending { it.third }

    var i = 0
    var j = 0

    while (i < creditors.size && j < debtors.size) {
        val creditor = creditors[i]
        val debtor = debtors[j]

        val settleAmount = minOf(creditor.third, debtor.third)

        settlements.add(
            Settlement(
                from = debtor.second,
                to = creditor.second,
                amount = settleAmount,
                fromId = debtor.first,
                toId = creditor.first
            )
        )

        creditors[i] = creditor.copy(third = creditor.third - settleAmount)
        debtors[j] = debtor.copy(third = debtor.third - settleAmount)

        if (creditors[i].third < EPSILON) i++
        if (debtors[j].third < EPSILON) j++
    }

    return settlements
}

fun calculatePairwiseBreakdown(
    members: List<String>,
    expenses: List<Expense>
): List<PairwiseBreakdown> {
    val breakdowns = mutableListOf<PairwiseBreakdown>()

    for (i in members.indices) {
        for (j in i + 1 until members.size) {
            val person1 = members[i]
            val person2 = members[j]

            val person1ToP2 = expenses.filter {
                it.paidBy == person1 && it.paidFor == person2
            }

            val person2ToP1 = expenses.filter {
                it.paidBy == person2 && it.paidFor == person1
            }

            if (person1ToP2.isNotEmpty() || person2ToP1.isNotEmpty()) {
                val total1to2 = person1ToP2.sumOf { it.amount }
                val total2to1 = person2ToP1.sumOf { it.amount }
                val netBalance = total1to2 - total2to1

                breakdowns.add(
                    PairwiseBreakdown(
                        person1 = person1,
                        person2 = person2,
                        person1PaidForPerson2 = person1ToP2,
                        person2PaidForPerson1 = person2ToP1,
                        netBalance = netBalance
                    )
                )
            }
        }
    }

    return breakdowns.sortedByDescending { abs(it.netBalance) }
}
