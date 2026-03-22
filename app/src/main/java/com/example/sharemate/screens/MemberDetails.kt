package com.example.sharemate.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import com.example.sharemate.ui.components.FloatingCalculator
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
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
import androidx.compose.ui.res.painterResource
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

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
    val members by viewModel.getMembersForSpace(spaceId)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val allExpenses by viewModel.getExpensesForSpace(spaceId)
        .collectAsStateWithLifecycle(initialValue = emptyList())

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

    val totalAmount = remember(memberExpenses) {
        memberExpenses.sumOf { it.amount }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            memberName,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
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
                    memberName = memberName,
                    totalAmount = totalAmount,
                    expenseCount = memberExpenses.size,
                    currentSpace = currentSpace
                )
            }
            item {
                EnhancedPayForAllSection(
                    viewModel = viewModel,
                    paidById = memberId,
                    paidByName = memberName,
                    otherMembers = otherMembers,
                    spaceId = spaceId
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
                        paidByName = memberName,
                        expenses = expensesByFriend[friend] ?: emptyList(),
                        currentSpace = currentSpace,
                        spaceId = spaceId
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
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primaryContainer,
                            MaterialTheme.colorScheme.secondaryContainer
                        )
                    )
                )
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Total Spent",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "${currentSpace?.currencySymbol}${String.format("%.2f", totalAmount)}",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Receipt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.6f),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "$expenseCount ${if (expenseCount == 1) "expense" else "expenses"}",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.6f)
                        )
                    }
                }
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
    spaceId: Long
) {
    var showBottomSheet by remember { mutableStateOf(false) }
    var showCalculator by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.secondaryContainer,
                            MaterialTheme.colorScheme.secondary
                        )
                    )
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
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Groups icon circle
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Groups,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    // Title + subtitle
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Split Bill",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Divide equally among friends",
                            fontSize = 14.sp,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }

                    // ── Calculator button — right end of header row ──
                    IconButton(
                        onClick = { showCalculator = true },
                        modifier = Modifier
                            .size(40.dp)
                            .background(Color.White.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.calculator),
                            contentDescription = "Open Calculator",
                            tint = Color.Unspecified,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // ── Action Button ────────────────────────────────────────────
                Button(
                    onClick = { showBottomSheet = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = MaterialTheme.colorScheme.secondaryContainer
                    ),
                    contentPadding = PaddingValues(vertical = 16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Add Group Expense",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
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
            onConfirm = { description, totalAmount, selectedFriends ->
                val perPersonAmount = totalAmount / selectedFriends.size
                selectedFriends.forEach { friend ->
                    viewModel.addExpense(
                        description = description,
                        amount = perPersonAmount,
                        paidById = paidById,
                        paidForId = friend.id,
                        spaceId = spaceId
                    )
                }
                showBottomSheet = false
            }
        )
    }

    // ── Floating Calculator ───────────────────────────────────────────────────
    if (showCalculator) {
        FloatingCalculator(onDismiss = { showCalculator = false })
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfessionalSplitBillBottomSheet(
    memberName: String,
    otherMembers: List<MemberEntity>,
    onDismiss: () -> Unit,
    onConfirm: (String, Double, List<MemberEntity>) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    // State variables
    var totalAmount by rememberSaveable { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<ExpenseCategory?>(null) }
    var description by rememberSaveable { mutableStateOf("") }
    var selectedFriends by remember {
        mutableStateOf(otherMembers.map { it.id }.toSet())
    }
    var showMoreCategories by remember { mutableStateOf(false) }
    var showCalculator by remember { mutableStateOf(false) }


    LaunchedEffect(selectedCategory) {
        if (selectedCategory != null) {
            description = selectedCategory!!.name
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        scrimColor = Color.Black.copy(alpha = 0.32f),
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = {
            Column(modifier = Modifier.fillMaxWidth()) {
                BottomSheetDefaults.DragHandle()
                Row(
                    modifier = Modifier.padding(start = 24.dp, bottom = 12.dp, end = 24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Split Bill",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { showCalculator = true },
                        modifier = Modifier
                            .size(36.dp)
                            .background(Color.Gray.copy(0.5f), CircleShape)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.calculator),
                            contentDescription = "Calculator",
                            tint = Color.Unspecified,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant
                )
            }
        },contentWindowInsets = { BottomSheetDefaults.windowInsets }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(top = 0.dp, bottom = 24.dp)
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. TOTAL AMOUNT FIRST
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Total Amount",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                OutlinedTextField(
                    value = totalAmount,
                    onValueChange = { totalAmount = it },
                    placeholder = { Text("0", fontSize = 32.sp) },
                    prefix = {
                        Text(
                            "${currentSpace?.currencySymbol} ",
                            fontSize = 32.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    singleLine = true
                )

                // Quick amount buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(50, 100, 200, 500, 1000).forEach { amount ->
                        FilterChip(
                            selected = totalAmount == amount.toString(),
                            onClick = { totalAmount = amount.toString() },
                            label = {
                                Text(
                                    "${currentSpace?.currencySymbol}$amount",
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier
                                .wrapContentWidth()
                                .defaultMinSize(minWidth = 50.dp),
                            shape = RoundedCornerShape(8.dp),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = totalAmount == amount.toString()
                            )
                        )
                    }
                }
            }

            // 2. DESCRIPTION INPUT - PRIMARY METHOD (Manual Entry)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Description",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { newDescription ->
                        description = newDescription

                    },
                    label = { Text("What's this for?") },
                    placeholder = { Text("e.g., Juice, lunch") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = {
                        if (description.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    description = ""
                                    selectedCategory = null
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Clear",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                )
            }

            // 3. CATEGORY SELECTION - SECONDARY METHOD (Quick Selection)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Or select category",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    // Show which category is selected
                    if (selectedCategory != null) {
                        Surface(
                            color = selectedCategory!!.color.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = selectedCategory!!.emoji,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = selectedCategory!!.name,
                                    fontSize = 11.sp,
                                    color = selectedCategory!!.color,
                                    fontWeight = FontWeight.SemiBold
                                )
                                IconButton(
                                    onClick = { selectedCategory = null },
                                    modifier = Modifier.size(16.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Clear category",
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                val categoriesToShow = if (showMoreCategories) {
                    expenseCategories
                } else {
                    expenseCategories.take(5)
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(categoriesToShow) { category ->
                        CategoryChip(
                            category = category,
                            isSelected = selectedCategory == category,
                            onClick = {
                                // Toggle category selection
                                // If clicking same category, deselect; if different, select
                                selectedCategory = if (selectedCategory == category) null else category
                                // LaunchedEffect will auto-fill description
                            }
                        )
                    }

                    if (!showMoreCategories) {
                        item {
                            FilterChip(
                                selected = false,
                                onClick = { showMoreCategories = true },
                                label = { Text("More", fontSize = 11.sp) },
                                shape = RoundedCornerShape(8.dp)
                            )
                        }
                    }
                }

                // Help text
                Text(
                    text = "Tap a category to auto-fill description",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    fontStyle = FontStyle.Italic
                )
            }

            // 4. PEOPLE SELECTION
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Paid For",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${selectedFriends.size} of ${otherMembers.size} selected",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    TextButton(
                        onClick = {
                            selectedFriends = if (selectedFriends.size == otherMembers.size) {
                                emptySet()
                            } else {
                                otherMembers.map { it.id }.toSet()
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = if (selectedFriends.size == otherMembers.size)
                                Icons.Outlined.CheckBox
                            else
                                Icons.Outlined.CheckBoxOutlineBlank,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            if (selectedFriends.size == otherMembers.size)
                                "Deselect All"
                            else
                                "Select All",
                            fontSize = 12.sp
                        )
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    otherMembers.forEach { friend ->
                        Surface(
                            onClick = {
                                selectedFriends = if (selectedFriends.contains(friend.id)) {
                                    selectedFriends - friend.id
                                } else {
                                    selectedFriends + friend.id
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selectedFriends.contains(friend.id))
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                            else
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Checkbox(
                                    checked = selectedFriends.contains(friend.id),
                                    onCheckedChange = null,
                                    modifier = Modifier.scale(0.9f)
                                )

                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = friend.name.first().uppercase(),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }

                                Text(
                                    text = friend.name,
                                    fontSize = 14.sp,
                                    fontWeight = if (selectedFriends.contains(friend.id))
                                        FontWeight.SemiBold
                                    else
                                        FontWeight.Normal,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // 5. LIVE SPLIT PREVIEW
            if (totalAmount.isNotEmpty() && totalAmount.toDoubleOrNull() != null && selectedFriends.isNotEmpty()) {
                val perPerson = totalAmount.toDouble() / selectedFriends.size

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Each person pays",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                            )
                            Text(
                                text = "${currentSpace?.currencySymbol}${String.format("%.0f", perPerson)}",
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "× ${selectedFriends.size}",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,

                            )
                            Text(
                                text = if (selectedFriends.size == 1) "person" else "people",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            }

            // 6. CONFIRM BUTTON
            val isValid = totalAmount.toDoubleOrNull()?.let { it > 0 } == true &&
                    description.isNotBlank() &&
                    selectedFriends.isNotEmpty()

            Button(
                onClick = {
                    val selectedMembers = otherMembers.filter {
                        selectedFriends.contains(it.id)
                    }
                    onConfirm(description.trim(), totalAmount.toDouble(), selectedMembers)
                    scope.launch { sheetState.hide() }
                },
                enabled = isValid,
                modifier = Modifier
                    .fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Outlined.Done,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isValid) "Split & Add" else "Complete form",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (showCalculator) {
        FloatingCalculator(onDismiss = { showCalculator = false })
    }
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
    spaceId: Long
) {
    var showAddDialog by remember { mutableStateOf(false) }
    val totalAmount = expenses.sumOf { it.amount }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = friendName.first().uppercase(),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = friendName,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            overflow = TextOverflow.Ellipsis,
                            maxLines = 1
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "${currentSpace?.currencySymbol}${String.format("%.2f", totalAmount)}",
                                fontSize = 14.sp,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "• ${expenses.size}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                FilledTonalButton(
                    onClick = { showAddDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add", fontSize = 12.sp)
                }
            }

            // Expenses List
            if (expenses.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(12.dp))

                expenses.forEach { expense ->
                    EnhancedExpenseItem(
                        expense = expense,
                        onEdit = { editedExpense ->
                            viewModel.updateExpense(
                                expenseId = editedExpense.id,
                                description = editedExpense.description,
                                amount = editedExpense.amount,
                                paidById = editedExpense.paidById,
                                paidForId = editedExpense.paidForId,
                                spaceId = spaceId
                            )
                        },
                        onDelete = { viewModel.deleteExpense(expense) }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
            } else {
                Spacer(modifier = Modifier.height(12.dp))
                EmptyExpenseState()
            }
        }
    }

    if (showAddDialog) {
        EnhancedAddExpenseDialog(
            paidByName = paidByName,
            paidForName = friendName,
            onDismiss = { showAddDialog = false },
            onConfirm = { description, amount ->
                viewModel.addExpense(
                    description = description,
                    amount = amount,
                    paidById = paidById,
                    paidForId = friendId,
                    spaceId = spaceId
                )
                showAddDialog = false
            },

        )
    }
}

@Composable
fun EnhancedExpenseItem(
    expense: ExpenseEntity,
    onEdit: (ExpenseEntity) -> Unit,
    onDelete: () -> Unit
) {
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Receipt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = expense.description,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    // Show timestamp
                    Text(
                        text = formatTimestamp(expense.createdAt),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${currentSpace?.currencySymbol}${String.format("%.2f", expense.amount)}",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                // Edit Button
                IconButton(
                    onClick = { showEditDialog = true },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Delete Button
                IconButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }

    // Edit Dialog
    if (showEditDialog) {
        EditExpenseDialog(
            expense = expense,
            onDismiss = { showEditDialog = false },
            onConfirm = { updatedExpense ->
                onEdit(updatedExpense)
                showEditDialog = false
            }
        )
    }

    // Delete Confirmation
    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Expense?") },
            text = { Text("Are you sure you want to delete \"${expense.description}\"?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete()
                        showDeleteConfirm = false
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            },
            shape = RoundedCornerShape(16.dp)
        )
    }
}

// NEW: Edit Expense Dialog
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditExpenseDialog(
    expense: ExpenseEntity,
    onDismiss: () -> Unit,
    onConfirm: (ExpenseEntity) -> Unit
) {
    var description by remember { mutableStateOf(expense.description) }
    var amount by remember { mutableStateOf(expense.amount.toString()) }
    var selectedCategory by remember { mutableStateOf<ExpenseCategory?>(null) }

    LaunchedEffect(selectedCategory) {
        if (selectedCategory != null) {
            description = selectedCategory!!.name
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "Edit Expense",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {

                OutlinedTextField(
                    value = amount,
                    onValueChange = { input ->
                        // Validate decimal format
                        if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                            amount = input
                        }
                    },
                    label = { Text("Amount") },
                    placeholder = { Text("${currentSpace?.currencySymbol} 50") },
                    prefix = { Text("${currentSpace?.currencySymbol} ") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.CurrencyRupee,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Category Selection
                Text(
                    text = "Category",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(expenseCategories.take(5)) { category ->
                        CategoryChip(
                            category = category,
                            isSelected = selectedCategory == category,
                            onClick = {
                                selectedCategory = if (selectedCategory == category) null else category

                            }
                        )
                    }
                }

                // Description Field
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Title") },
                    placeholder = { Text("e.g., Juice, Snacks") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val amountValue = amount.toDoubleOrNull()
            val isValid = amountValue != null && amountValue > 0 && description.isNotBlank()

            Button(
                onClick = {
                    if (isValid) {
                        onConfirm(
                            expense.copy(
                                description = description.trim(),
                                amount = amountValue!!
                            )
                        )
                    }
                },
                enabled = isValid,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Save Changes", fontSize = 14.sp)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
        shape = RoundedCornerShape(20.dp)
    )
}

// Helper function to format timestamp
fun formatTimestamp(timestamp: Long): String {
    val now = System.currentTimeMillis()
    val diff = now - timestamp

    return when {
        diff < 60_000 -> "Just now"
        diff < 3_600_000 -> "${diff / 60_000}m ago"
        diff < 86_400_000 -> "${diff / 3_600_000}h ago"
        diff < 172_800_000 -> "Yesterday"
        else -> {
            val sdf = SimpleDateFormat("MMM dd", Locale.getDefault())
            sdf.format(Date(timestamp))
        }
    }
}

@Composable
fun EmptyExpenseState() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.ReceiptLong,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.size(48.dp)
            )
            Text(
                text = "No expenses yet",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "Tap 'Add' to create one",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EnhancedAddExpenseDialog(
    paidByName: String,
    paidForName: String,
    onDismiss: () -> Unit,
    onConfirm: (String, Double) -> Unit
) {
    var description by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<ExpenseCategory?>(null) }

    // Auto-fill description when category is selected
    LaunchedEffect(selectedCategory) {
        if (selectedCategory != null && description.isEmpty()) {
            description = selectedCategory!!.name
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "Add Expense for $paidForName",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Amount First
                OutlinedTextField(
                    value = amount,
                    onValueChange = { input ->
                        // FIX: Validate decimal format
                        if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                            amount = input
                        }
                    },
                    label = { Text("Amount") },
                    placeholder = { Text("${currentSpace?.currencySymbol} 50") },
                    prefix = { Text("${currentSpace?.currencySymbol} ") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.CurrencyRupee,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Category Selection
                Text(
                    text = "Category",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    expenseCategories.take(5).forEach { category ->
                        CategoryChip(
                            category = category,
                            isSelected = selectedCategory == category,
                            onClick = {
                                selectedCategory = if (selectedCategory == category) null else category
                            }
                        )
                    }
                }

                // Description Field
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Title") },
                    placeholder = { Text("e.g., Juice, Snacks") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val amountValue = amount.toDoubleOrNull()
            val isValid = amountValue != null && amountValue > 0 && description.isNotBlank()

            Button(
                onClick = {
                    if (isValid) {
                        onConfirm(description.trim(), amountValue)
                    }
                },
                enabled = isValid,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Add Expense", maxLines = 1, fontSize = 14.sp)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
        shape = RoundedCornerShape(20.dp)
    )
}

@Composable
fun EmptyStateView(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Groups,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.size(64.dp)
            )
            Text(
                text = "No other members found",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "Add more members from home screen",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}