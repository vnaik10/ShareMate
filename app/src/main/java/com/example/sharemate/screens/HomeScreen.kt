// ui/screens/HomeScreen.kt
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.sharemate.data.entity.MemberEntity
import com.example.sharemate.data.entity.SpaceEntity
import com.example.sharemate.data.viewmodel.ExpenseViewModel
import com.example.sharemate.util.SpaceManager.currentSpace
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class SortOption {
    NAME_ASC, NAME_DESC, BALANCE_HIGH, BALANCE_LOW
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    viewModel: ExpenseViewModel,
    spaceId: Long,
    spaceName: String,
    onMemberClick: (Long, String) -> Unit = { _, _ -> },
    onBackClick: () -> Unit
) {
    val members by viewModel.getMembersForSpace(spaceId)
        .collectAsStateWithLifecycle(initialValue = emptyList())


    LaunchedEffect(spaceId) {
        currentSpace = viewModel.getSpaceById(spaceId)
    }


    val allExpenses by viewModel.getExpensesForSpace(spaceId)
        .collectAsStateWithLifecycle(initialValue = emptyList())

    var showAddMemberDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf<MemberEntity?>(null) }
    var showEditDialog by remember { mutableStateOf<MemberEntity?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var isSearchExpanded by remember { mutableStateOf(false) }
    var sortOption by remember { mutableStateOf(SortOption.NAME_ASC) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showInstructionCard by remember { mutableStateOf(true) }

    val memberBalances = remember(members, allExpenses) {
        members.associate { member ->
            val paid = allExpenses.filter { it.paidById == member.id }.sumOf { it.amount }
            val received = allExpenses.filter { it.paidForId == member.id }.sumOf { it.amount }
            member.id to (paid - received)
        }
    }

    val filteredAndSortedMembers = remember(members, searchQuery, sortOption, memberBalances) {
        members.filter { it.name.contains(searchQuery, ignoreCase = true) }
            .sortedWith(
                when (sortOption) {
                    SortOption.NAME_ASC -> compareBy { it.name }
                    SortOption.NAME_DESC -> compareByDescending { it.name }
                    SortOption.BALANCE_HIGH -> compareByDescending { memberBalances[it.id] ?: 0.0 }
                    SortOption.BALANCE_LOW -> compareBy { memberBalances[it.id] ?: 0.0 }
                }
            )
    }

    Scaffold(
        topBar = {
            EnhancedTopBar(
                spaceName = spaceName,
                memberCount = members.size,
                searchQuery = searchQuery,
                isSearchExpanded = isSearchExpanded,
                onSearchQueryChange = { searchQuery = it },
                onSearchExpandedChange = {
                    isSearchExpanded = it
                    if (!it) searchQuery = ""
                },
                showSortButton = members.isNotEmpty(),
                onSortClick = { showSortMenu = true },
                onBackClick = onBackClick
            )

            DropdownMenu(
                expanded = showSortMenu,
                onDismissRequest = { showSortMenu = false }
            ) {
                DropdownMenuItem(
                    text = { Text("Name (A-Z)") },
                    onClick = {
                        sortOption = SortOption.NAME_ASC
                        showSortMenu = false
                    },
                    leadingIcon = { Icon(Icons.Default.ArrowUpward, null, modifier = Modifier.size(20.dp)) }
                )
                DropdownMenuItem(
                    text = { Text("Name (Z-A)") },
                    onClick = {
                        sortOption = SortOption.NAME_DESC
                        showSortMenu = false
                    },
                    leadingIcon = { Icon(Icons.Default.ArrowDownward, null, modifier = Modifier.size(20.dp)) }
                )
                DropdownMenuItem(
                    text = { Text("Balance (High-Low)") },
                    onClick = {
                        sortOption = SortOption.BALANCE_HIGH
                        showSortMenu = false
                    },
                    leadingIcon = { Icon(Icons.Default.TrendingUp, null, modifier = Modifier.size(20.dp)) }
                )
                DropdownMenuItem(
                    text = { Text("Balance (Low-High)") },
                    onClick = {
                        sortOption = SortOption.BALANCE_LOW
                        showSortMenu = false
                    },
                    leadingIcon = { Icon(Icons.Default.TrendingDown, null, modifier = Modifier.size(20.dp)) }
                )
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddMemberDialog = true },
                icon = { Icon(Icons.Default.Add, "Add Member") },
                text = { Text("Add Member") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.padding(bottom = 80.dp)
            )
        }
    ) { paddingValues ->
        if (members.isEmpty()) {
            EmptyState(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            )
        } else if (filteredAndSortedMembers.isEmpty()) {
            NoSearchResults(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                searchQuery = searchQuery,
                onClearSearch = {
                    searchQuery = ""
                    isSearchExpanded = false
                }
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (showInstructionCard) {
                    item {
                        AnimatedVisibility(
                            visible = true,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            InstructionCard(
                                onDismiss = { showInstructionCard = false }
                            )
                        }
                    }
                }

                items(
                    items = filteredAndSortedMembers,
                    key = { it.id }
                ) { member ->
                    CompactMemberCard(
                        member = member,

                        balance = memberBalances[member.id] ?: 0.0,
                        onClick = { onMemberClick(member.id, member.name) },
                        onLongPress = { showDeleteDialog = member },
                        onEdit = { showEditDialog = member },
                        modifier = Modifier.animateItem(
                            fadeInSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessLow
                            ),
                            fadeOutSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessLow
                            ),
                            placementSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessLow
                            )
                        ),
                        currentSpace
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(80.dp))
                }
            }
        }

        val coroutineScope = rememberCoroutineScope()

        if (showAddMemberDialog) {
            AddMemberDialog(
                onDismiss = { showAddMemberDialog = false },
                onConfirm = { memberName ->
                    coroutineScope.launch {
                        viewModel.addMember(memberName, spaceId)
                        val space = currentSpace
                        if (space != null) {
                            viewModel.editSpace(
                                spaceId = space.id,
                                name = space.name,
                                numberOfPeople = space.numberOfPeople + 1
                            )
                        }
                        showAddMemberDialog = false
                    }
                }
            )
        }

        showDeleteDialog?.let { member ->
            DeleteConfirmationDialog(
                member = member,
                onDismiss = { showDeleteDialog = null },
                onConfirm = {
                    viewModel.deleteMember(member)
                    showDeleteDialog = null
                }
            )
        }

        showEditDialog?.let { member ->
            EditMemberDialog(
                member = member,
                onDismiss = { showEditDialog = null },
                onConfirm = { newName ->
                    viewModel.editMember(member.id, newName)
                    showEditDialog = null
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EnhancedTopBar(
    spaceName: String,
    memberCount: Int,
    searchQuery: String,
    isSearchExpanded: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onSearchExpandedChange: (Boolean) -> Unit,
    showSortButton: Boolean,
    onSortClick: () -> Unit,
    onBackClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 4.dp
    ) {
        Column {
            // Main Top Bar
            TopAppBar(
                title = {
                    AnimatedVisibility(
                        visible = !isSearchExpanded,
                        enter = fadeIn() + expandHorizontally(),
                        exit = fadeOut() + shrinkHorizontally()
                    ) {
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            Text(
                                text = spaceName,
                                fontWeight = FontWeight.ExtraBold, // Increased weight
                                fontSize = 26.sp, // Increased size
                                color = MaterialTheme.colorScheme.onSurface // Explicit color
                            )
                            if (memberCount > 0) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Default.People,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.primary // Use primary color for icon
                                    )
                                    Text(
                                        text = "$memberCount member${if (memberCount != 1) "s" else ""}",
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                },
                navigationIcon = {
                    // Removed back button to ensure back navigation goes to Space List screen
                },
                actions = {
                    AnimatedVisibility(
                        visible = !isSearchExpanded && showSortButton,
                        enter = fadeIn() + scaleIn(),
                        exit = fadeOut() + scaleOut()
                    ) {
                        Row {
                            if (memberCount > 0) {
                                IconButton(onClick = { onSearchExpandedChange(true) }) {
                                    Icon(
                                        Icons.Default.Search,
                                        contentDescription = "Search",
                                        tint = MaterialTheme.colorScheme.onSurface, // Explicit color
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                            IconButton(onClick = onSortClick) {
                                Icon(
                                    Icons.Default.Sort,
                                    contentDescription = "Sort",
                                    tint = MaterialTheme.colorScheme.onSurface, // Explicit color
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    actionIconContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface
                )
            )

            // Expandable Search Bar
            AnimatedVisibility(
                visible = isSearchExpanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                SearchBar(
                    query = searchQuery,
                    onQueryChange = onSearchQueryChange,
                    onClose = { onSearchExpandedChange(false) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier,
        placeholder = { Text("Search members...", fontSize = 14.sp) },
        leadingIcon = {
            Icon(
                Icons.Default.Search,
                contentDescription = "Search",
                modifier = Modifier.size(20.dp)
            )
        },
        trailingIcon = {
            IconButton(onClick = onClose) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Close search",
                    modifier = Modifier.size(20.dp)
                )
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
        )
    )
}

@Composable
fun InstructionCard(
    onDismiss: () -> Unit = {}
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Quick Tips",
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontSize = 14.sp
                )
                Text(
                    "Tap: Add expenses • Long press: Delete • Swipe: Edit",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                    lineHeight = 16.sp
                )
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Dismiss",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CompactMemberCard(
    member: MemberEntity,
    balance: Double,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
    currentSpace: SpaceEntity?
) {
    val haptic = LocalHapticFeedback.current
    var offsetX by remember { mutableFloatStateOf(0f) }
    val animatedOffset by animateFloatAsState(
        targetValue = offsetX,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "offset"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(90.dp) // Increased height
            .clip(RoundedCornerShape(16.dp)) // More rounded corners
    ) {
        // Background layer - ADD clickable edit button
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.tertiary)
                .padding(end = 16.dp) // Increased padding
                .clickable(enabled = offsetX < -30f) {
                    onEdit()
                    offsetX = 0f
                },
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    Icons.Default.Edit,
                    contentDescription = "Edit",
                    tint = MaterialTheme.colorScheme.onTertiary,
                    modifier = Modifier.size(28.dp)
                )
                Text(
                    "Edit",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onTertiary,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Foreground card (with offset)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(90.dp) // Increased height
                .offset { IntOffset(animatedOffset.roundToInt(), 0) }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            offsetX = if (offsetX < -30f) -120f else 0f
                            if (offsetX < -30f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        },
                        onHorizontalDrag = { _, dragAmount ->
                            val newOffset = (offsetX + dragAmount).coerceIn(-120f, 0f)
                            offsetX = newOffset
                        }
                    )
                }
                .combinedClickable(
                    onClick = {
                        if (offsetX < -10f) {
                            offsetX = 0f
                        } else {
                            onClick()
                        }
                    },
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongPress()
                    }
                ),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant // Use surfaceVariant for better contrast
            ),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)), // Subtle border
            shape = RoundedCornerShape(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(90.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    // Avatar with Ring
                    Box(
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(58.dp) // Ring size
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Box(
                            modifier = Modifier
                                .size(54.dp) // Avatar size
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant), // Gap color
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp) // Inner avatar
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = member.name.first().uppercase(),
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = member.name,
                            fontSize = 18.sp, // Larger name
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.AccountBalanceWallet,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = getBalanceStatus(balance),
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                // Balance Pill
                Surface(
                    shape = RoundedCornerShape(50), // Pill shape
                    color = getBalanceColor(balance).copy(alpha = 0.15f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, getBalanceColor(balance).copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = when {
                                balance > 0 -> Icons.Default.ArrowUpward
                                balance < 0 -> Icons.Default.ArrowDownward
                                else -> Icons.Default.CheckCircle // Changed icon for settled
                            },
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = getBalanceColor(balance)
                        )
                        Text(
                            text = if (balance == 0.0) "Settled" else "${currentSpace?.currencySymbol}${String.format("%.0f", kotlin.math.abs(balance))}",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = getBalanceColor(balance)
                        )
                    }
                }
            }
        }
    }
}



fun getBalanceStatus(balance: Double): String = when {
    balance > 0 -> "Gets back"
    balance < 0 -> "Owes"
    else -> "Settled"
}

fun getBalanceColor(balance: Double): Color = when {
    balance > 0 -> Color(0xFF4CAF50)
    balance < 0 -> Color(0xFFF44336)
    else -> Color(0xFF9E9E9E)
}

@Composable
fun EmptyState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(100.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Outlined.Person,
                contentDescription = null,
                modifier = Modifier.size(56.dp),
                tint = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "No Members Yet",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Add your first member to start\ntracking expenses together",
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            lineHeight = 20.sp
        )
    }
}

@Composable
fun NoSearchResults(
    modifier: Modifier = Modifier,
    searchQuery: String,
    onClearSearch: () -> Unit
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Default.SearchOff,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "No results for \"$searchQuery\"",
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Try a different search term",
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))
        TextButton(onClick = onClearSearch) {
            Text("Clear Search")
        }
    }
}

@Composable
fun AddMemberDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var memberName by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Default.PersonAdd,
                contentDescription = null,
                modifier = Modifier.size(28.dp),
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                "Add New Member",
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = memberName,
                    onValueChange = {
                        memberName = it
                        showError = false
                    },
                    label = { Text("Member Name") },
                    placeholder = { Text("e.g., Vikas") },
                    singleLine = true,
                    isError = showError,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                if (showError) {
                    Text(
                        text = "Name cannot be empty",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (memberName.isNotBlank()) {
                        onConfirm(memberName.trim())
                    } else if (memberName.isBlank()) {
                        showError = true
                    } else {
                        onDismiss()
                    }
                },
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Cancel")
            }
        },
        shape = RoundedCornerShape(20.dp)
    )
}

@Composable
fun EditMemberDialog(
    member: MemberEntity,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit  // Just passes the new name
) {
    var memberName by remember { mutableStateOf(member.name) }
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Default.Edit,
                contentDescription = null,
                modifier = Modifier.size(30.4.dp),
                tint = MaterialTheme.colorScheme.tertiary
            )
        },
        title = {
            Text(
                "Edit Member",
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(7.6.dp)) {
                OutlinedTextField(
                    value = memberName,
                    onValueChange = {
                        memberName = it
                        showError = false
                    },
                    label = { Text("Member Name") },
                    singleLine = true,
                    isError = showError,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(11.4.dp)
                )
                if (showError) {
                    Text(
                        text = "Name cannot be empty",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (memberName.isNotBlank() && memberName != member.name) {
                        onConfirm(memberName.trim())
                    } else if (memberName.isBlank()) {
                        showError = true
                    } else {
                        onDismiss()
                    }
                },
                shape = RoundedCornerShape(11.4.dp),
                modifier = Modifier.scale(0.95f)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(11.4.dp),
                modifier = Modifier.scale(0.95f)
            ) {
                Text("Cancel")
            }
        },
        shape = RoundedCornerShape(22.8.dp),
        modifier = Modifier.scale(0.95f)
    )
}

@Composable
fun DeleteConfirmationDialog(
    member: MemberEntity,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Default.Warning,
                contentDescription = null,
                modifier = Modifier.size(30.4.dp),
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = {
            Text(
                "Delete Member?",
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(7.6.dp)) {
                Text(
                    "Are you sure you want to delete ${member.name}?",
                    fontSize = 15.2.sp
                )
                Text(
                    "This will permanently delete all their expense history. This action cannot be undone.",
                    fontSize = 13.3.sp,
                    color = MaterialTheme.colorScheme.error,
                    lineHeight = 19.sp
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error
                ),
                shape = RoundedCornerShape(11.4.dp),
                modifier = Modifier.scale(0.95f)
            ) {
                Text("Delete")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(11.4.dp),
                modifier = Modifier.scale(0.95f)
            ) {
                Text("Cancel")
            }
        },
        shape = RoundedCornerShape(22.8.dp),
        modifier = Modifier.scale(0.95f)
    )
}

