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
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Done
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
import com.example.sharemate.data.models.Expense
import com.example.sharemate.data.models.Balance
import com.example.sharemate.data.models.Settlement
import com.example.sharemate.data.models.PairwiseBreakdown
import com.example.sharemate.data.viewmodel.ExpenseViewModel
import com.example.sharemate.util.SpaceManager.currentSpace
import kotlin.math.abs

// HELPER FUNCTION: Format amount with commas
fun formatAmount(amount: Double): String {
    return String.format("%,.2f", amount)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettlementScreen(
    viewModel: ExpenseViewModel,
    spaceId: Long,
    onBackClick: () -> Unit
) {
    // CHANGED: Get members for specific space
    val members by viewModel.getMembersForSpace(spaceId)
        .collectAsStateWithLifecycle(initialValue = emptyList())

    val expenses by viewModel.allExpenses.collectAsStateWithLifecycle(initialValue = emptyList())

    // Filter expenses to only include those between members in this space
    val filteredExpenses = remember(members, expenses) {
        val memberIds = members.map { it.id }.toSet()
        expenses.filter { expense ->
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

    val settlements = remember(memberNames, expenseList) {
        calculateSettlements(memberNames, expenseList)
    }

    val balances = remember(memberNames, expenseList) {
        calculateBalances(memberNames, expenseList)
    }

    val pairwiseBreakdown = remember(memberNames, expenseList) {
        calculatePairwiseBreakdown(memberNames, expenseList)
    }

    // NEW: Track paid settlements
    val paidSettlements = remember {
        mutableStateOf(setOf<String>())
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Settlement Report",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, "Back")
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
                    Text(
                        text = if (members.isEmpty()) "No members added yet" else "No expenses added yet",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (members.isEmpty()) "Add members first" else "Add some expenses to see settlements",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Summary Section
                item {
                    SummaryCard(
                        totalExpenses = expenseList.sumOf { it.amount },
                        numberOfTransactions = settlements.size
                    )
                }

                // Individual Balances
                item {
                    Text(
                        text = "Individual Balances",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }

                items(balances) { balance ->
                    BalanceCard(balance = balance)
                }

                // Pair-wise Breakdown
                if (pairwiseBreakdown.isNotEmpty()) {
                    item {
                        Text(
                            text = "Detailed Breakdown",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 14.dp)
                        )
                        Text(
                            text = "See who paid for whom",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 3.dp)
                        )
                    }

                    items(pairwiseBreakdown) { breakdown ->
                        PairwiseBreakdownCard(breakdown = breakdown)
                    }
                }

                // Settlement Transactions
                item {
                    Text(
                        text = "How to Settle Up",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 14.dp)
                    )
                    Text(
                        text = "Minimum transactions to settle all debts",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 3.dp)
                    )
                }

                if (settlements.isNotEmpty()) {
                    items(settlements) { settlement ->
                        val settlementKey = "${settlement.from}-${settlement.to}-${settlement.amount}"
                        val isPaid = paidSettlements.value.contains(settlementKey)

                        SettlementCardVisual(
                            settlement = settlement,
                            isPaid = isPaid,
                            onMarkAsPaid = {
                                paidSettlements.value = paidSettlements.value.toMutableSet().apply {
                                    if (contains(settlementKey)) {
                                        remove(settlementKey)
                                    } else {
                                        add(settlementKey)
                                    }
                                }
                            }
                        )
                    }
                } else {
                    item {
                        AllSettledCard()
                    }
                }

                // Bottom spacing - FIXED: Increased from 24.dp to 60.dp
                item {
                    Spacer(modifier = Modifier.height(60.dp))
                }
            }
        }
    }
}

@Composable
fun SummaryCard(
    totalExpenses: Double,
    numberOfTransactions: Int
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
                .padding(19.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Total Expenses",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = "${currentSpace?.currencySymbol}${formatAmount(totalExpenses)}",
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 7.dp),
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.3f)
            )
            Text(
                text = if (numberOfTransactions == 0) "All settled!"
                else "$numberOfTransactions settlement${if (numberOfTransactions != 1) "s" else ""} needed",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@Composable
fun BalanceCard(balance: Balance) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp, horizontal = 0.dp),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        colors = CardDefaults.cardColors(
            containerColor = when {
                balance.amount > 0 -> Color(0xFF1B5E20).copy(alpha = 0.15f)   // Light green tint
                balance.amount < 0 -> Color(0xFFB71C1C).copy(alpha = 0.15f)   // Light red tint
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
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                balance.amount > 0 -> Color(0xFF43A047) // Green
                                balance.amount < 0 -> Color(0xFFD32F2F) // Red
                                else -> MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = balance.name.first().toString().uppercase(),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                Text(
                    text = balance.name,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface  // Now works correctly
                )
            }

            Column(
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = when {
                        balance.amount > 0 -> "Gets back"
                        balance.amount < 0 -> "Owes"
                        else -> "Settled"
                    },
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant  // Better contrast
                )
                Text(
                    text = "${currentSpace?.currencySymbol}${formatAmount(abs(balance.amount))}",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        balance.amount > 0 -> Color(0xFF2E7D32)
                        balance.amount < 0 -> Color(0xFFC62828)
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                )
            }
        }
    }
}



@Composable
fun SettlementCardVisual(
    settlement: Settlement,
    isPaid: Boolean = false,
    onMarkAsPaid: () -> Unit = {}
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (isPaid) 0.8f else 1f),
        colors = CardDefaults.cardColors(
            containerColor = if (isPaid) Color(0xFFE8F5E9) else MaterialTheme.colorScheme.surface
        ),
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
                // From person - Left side
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    // Avatar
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

                    Spacer(modifier = Modifier.height(7.dp))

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

                // Arrow and amount - Center
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    // CHANGED: Image arrow from drawable
                    Image(
                        painter = painterResource(id = com.example.sharemate.R.drawable.right_arrow),
                        contentDescription = "Payment arrow",
                        modifier = Modifier.size(44.dp),
                        contentScale = ContentScale.Fit,
                        colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.primary)
                    )

                    Spacer(modifier = Modifier.height(7.dp))

                    // Amount card - FIXED: Comma formatting + text wrapping fix
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        tonalElevation = 2.dp,
                        modifier = Modifier.widthIn(min = 110.dp)  // Minimum width constraint
                    ) {
                        Text(
                            text = "${currentSpace?.currencySymbol}${formatAmount(settlement.amount)}",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            maxLines = 1,
                            softWrap = false,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // To person - Right side
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    // Avatar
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

                    Spacer(modifier = Modifier.height(7.dp))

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

            // Mark as Paid Button
            if (!isPaid) {
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onMarkAsPaid,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier
                            .size(18.dp)
                            .padding(end = 6.dp)
                    )
                    Text(
                        text = "Mark as Paid",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                // Show paid status
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .background(
                            color = Color(0xFFE8F5E9),
                            shape = RoundedCornerShape(8.dp)
                        ),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Done,
                        contentDescription = null,
                        tint = Color(0xFF4CAF50),
                        modifier = Modifier
                            .size(18.dp)
                            .padding(end = 6.dp)
                    )
                    Text(
                        text = "Paid",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF2E7D32)
                    )
                }
            }
        }
    }
}


@Composable
fun PairwiseBreakdownCard(breakdown: PairwiseBreakdown) {
    var expanded by remember { mutableStateOf(false) }

    // Only show if there's an unsettled amount
    if (abs(breakdown.netBalance) <= 0.01) {
        // Settled - show green card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFFE8F5E9)
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(15.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = Color(0xFF4CAF50),
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "${breakdown.person1} ↔ ${breakdown.person2} - Settled",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF2E7D32)
                )
            }
        }
    } else {
        // Not settled - show details
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(15.dp)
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

                        if (breakdown.netBalance > 0.01) {
                            Text(
                                text = "${breakdown.person1} needs to get ${currentSpace?.currencySymbol}${formatAmount(breakdown.netBalance)} from ${breakdown.person2}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 3.dp),
                                fontWeight = FontWeight.Medium
                            )
                        } else if (breakdown.netBalance < -0.01) {
                            Text(
                                text = "${breakdown.person2} needs to get ${currentSpace?.currencySymbol}${formatAmount(abs(breakdown.netBalance))} from ${breakdown.person1}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 3.dp),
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
                            contentDescription = if (expanded) "Collapse" else "Expand"
                        )
                    }
                }

                // Expanded details
                if (expanded) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                    if (breakdown.person1PaidForPerson2.isNotEmpty()) {
                        Text(
                            text = "${breakdown.person1} paid for ${breakdown.person2}:",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(7.dp))
                        breakdown.person1PaidForPerson2.forEach { expense ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 15.dp, bottom = 3.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = expense.description,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${currentSpace?.currencySymbol}${formatAmount(expense.amount)}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Text(
                            text = "Subtotal: ${currentSpace?.currencySymbol}${formatAmount(breakdown.person1PaidForPerson2.sumOf { it.amount })}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 15.dp, top = 3.dp, bottom = 10.dp)
                        )
                    }

                    if (breakdown.person2PaidForPerson1.isNotEmpty()) {
                        Text(
                            text = "${breakdown.person2} paid for ${breakdown.person1}:",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(7.dp))
                        breakdown.person2PaidForPerson1.forEach { expense ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 15.dp, bottom = 3.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = expense.description,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${currentSpace?.currencySymbol}${formatAmount(expense.amount)}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Text(
                            text = "Subtotal: ${currentSpace?.currencySymbol}${formatAmount(breakdown.person2PaidForPerson1.sumOf { it.amount })}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 15.dp, top = 3.dp, bottom = 10.dp)
                        )
                    }

                    // Final calculation
                    HorizontalDivider(modifier = Modifier.padding(vertical = 7.dp))
                    Text(
                        text = "Final Settlement",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 3.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 15.dp, top = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (breakdown.netBalance > 0) {
                                "${breakdown.person1} gets from ${breakdown.person2}"
                            } else {
                                "${breakdown.person2} gets from ${breakdown.person1}"
                            },
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${currentSpace?.currencySymbol}${formatAmount(abs(breakdown.netBalance))}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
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
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = Color(0xFF4CAF50),
                modifier = Modifier.size(30.dp)
            )
            Spacer(modifier = Modifier.width(11.dp))
            Text(
                text = "All Settled Up!",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF2E7D32)
            )
        }
    }
}

// Calculation functions remain the same
fun calculateBalances(members: List<String>, expenses: List<Expense>): List<Balance> {
    val balanceMap = mutableMapOf<String, Double>()

    members.forEach { balanceMap[it] = 0.0 }

    expenses.forEach { expense ->
        balanceMap[expense.paidBy] = (balanceMap[expense.paidBy] ?: 0.0) + expense.amount
        balanceMap[expense.paidFor] = (balanceMap[expense.paidFor] ?: 0.0) - expense.amount
    }

    return balanceMap.map { Balance(it.key, it.value) }
        .sortedByDescending { it.amount }
}

fun calculateSettlements(members: List<String>, expenses: List<Expense>): List<Settlement> {
    val balanceMap = mutableMapOf<String, Double>()
    val EPSILON = 0.01

    members.forEach { balanceMap[it] = 0.0 }

    expenses.forEach { expense ->
        balanceMap[expense.paidBy] = (balanceMap[expense.paidBy] ?: 0.0) + expense.amount
        balanceMap[expense.paidFor] = (balanceMap[expense.paidFor] ?: 0.0) - expense.amount
    }

    val settlements = mutableListOf<Settlement>()
    val balances = balanceMap.toMutableMap()

    while (true) {
        val maxCreditor = balances
            .filter { it.value > EPSILON }
            .maxByOrNull { it.value } ?: break

        val maxDebtor = balances
            .filter { it.value < -EPSILON }
            .minByOrNull { it.value } ?: break

        val creditAmount = maxCreditor.value
        val debtAmount = abs(maxDebtor.value)

        val settleAmount = minOf(creditAmount, debtAmount)

        if (settleAmount <= EPSILON) break

        settlements.add(
            Settlement(
                from = maxDebtor.key,
                to = maxCreditor.key,
                amount = settleAmount
            )
        )

        balances[maxCreditor.key] = creditAmount - settleAmount
        balances[maxDebtor.key] = maxDebtor.value + settleAmount
    }

    return settlements
}

fun calculatePairwiseBreakdown(members: List<String>, expenses: List<Expense>): List<PairwiseBreakdown> {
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

            val total1to2 = person1ToP2.sumOf { it.amount }
            val total2to1 = person2ToP1.sumOf { it.amount }
            val netBalance = total1to2 - total2to1

            if (person1ToP2.isNotEmpty() || person2ToP1.isNotEmpty()) {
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

    return breakdowns
}
