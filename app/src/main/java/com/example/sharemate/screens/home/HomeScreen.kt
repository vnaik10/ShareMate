package com.example.sharemate.screens.home// ui/screens/HomeScreen.kt  –  Premium "Obsidian & Gold" Redesign
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.example.sharemate.data.viewmodel.FriendViewModel
import com.example.sharemate.data.viewmodel.SpaceInvitationViewModel
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.sharemate.R
import com.example.sharemate.data.entity.MemberEntity
import com.example.sharemate.data.entity.SpaceEntity
import com.example.sharemate.data.viewmodel.ExpenseViewModel
import com.example.sharemate.data.model.SplitMode
import com.example.sharemate.data.viewmodel.AuthViewModel
import com.example.sharemate.screens.helperscreen.QuickExpenseScreen
import com.example.sharemate.ui.components.EmptyState
import com.example.sharemate.ui.components.ErrorState
import com.example.sharemate.ui.components.LocalToastController
import com.example.sharemate.ui.components.ToastType
import com.example.sharemate.util.FormatUtils
import com.example.sharemate.util.PreferencesManager
import com.example.sharemate.util.SpaceManager.currentSpace
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

// ── Palette  (mirrors SettlementScreen exactly) ──────────────────────────────
private val HBgDeep    = Color(0xFF0C0B0A)
private val HSurface1  = Color(0xFF161514)
private val HSurface2  = Color(0xFF1C1B19)
private val HSurface3  = Color(0xFF222120)
private val HGold      = Color(0xFFD4873A)
private val HGoldLight = Color(0xFFE8A84C)
private val HGoldDim   = Color(0xFF8B5A1F)
private val HTextHigh  = Color(0xFFF2EDE8)
private val HTextMid   = Color(0xFF9E9690)
private val HTextLow   = Color(0xFF5C5753)
private val HDivider   = Color(0xFF252320)
private val HGreen     = Color(0xFF34C759)
private val HGreenBg   = Color(0xFF0E2115)
private val HRed       = Color(0xFFFF6B6B)
private val HRedBg     = Color(0xFF200F0F)

private val HAvatarPal = listOf(
    Color(0xFF8B5CF6), Color(0xFFEC4899), Color(0xFF3B82F6),
    Color(0xFF10B981), Color(0xFFF59E0B), Color(0xFFEF4444),
    Color(0xFF6366F1), Color(0xFF14B8A6), Color(0xFFF97316), Color(0xFF84CC16)
)
private fun hAvatarColor(name: String) = HAvatarPal[abs(name.hashCode()) % HAvatarPal.size]

// ─────────────────────────────────────────────────────────────────────────────
//  Sort Option (unchanged)
// ─────────────────────────────────────────────────────────────────────────────
enum class SortOption(val labelRes: Int, val icon: @Composable () -> Unit) {
    NAME_ASC(R.string.sort_name_asc, { Icon(Icons.Default.ArrowUpward, null, modifier = Modifier.size(18.dp)) }),
    NAME_DESC(R.string.sort_name_desc, { Icon(Icons.Default.ArrowDownward, null, modifier = Modifier.size(18.dp)) }),
    BALANCE_HIGH(R.string.sort_balance_high, { Icon(Icons.Default.TrendingUp, null, modifier = Modifier.size(18.dp)) }),
    BALANCE_LOW(R.string.sort_balance_low, { Icon(Icons.Default.TrendingDown, null, modifier = Modifier.size(18.dp)) })
}

// ─────────────────────────────────────────────────────────────────────────────
//  HomeScreen
// ─────────────────────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    viewModel: ExpenseViewModel,
    spaceId: Long,
    spaceName: String,
    onMemberClick: (Long, String) -> Unit = { _, _ -> },
    onBackClick: () -> Unit,
    friendViewModel: FriendViewModel? = null,
    spaceInvitationViewModel: SpaceInvitationViewModel? = null,
    authViewModel: AuthViewModel
) {
    val context = LocalContext.current
    val currentAvatarUrl by authViewModel.avatarUrl.collectAsStateWithLifecycle()
    
    val membersState by viewModel.getMembersForSpace(spaceId).collectAsStateWithLifecycle()
    val members      = membersState ?: emptyList()
    val isLoading    = membersState == null
    val repoError by viewModel.repositoryError.collectAsStateWithLifecycle()
    val currentUserId = remember { FirebaseAuth.getInstance().uid }

    LaunchedEffect(spaceId) { currentSpace = viewModel.getSpaceById(spaceId) }

    val allExpensesRaw  by viewModel.getExpensesForSpace(spaceId).collectAsStateWithLifecycle()
    val allExpenses     = allExpensesRaw ?: emptyList()


    var searchQuery          by remember { mutableStateOf("") }
    var isSearchActive       by remember { mutableStateOf(false) }
    var sortOption           by remember { mutableStateOf(SortOption.NAME_ASC) }
    var showSortSheet        by remember { mutableStateOf(false) }
    var isFabExpanded        by remember { mutableStateOf(false) }
    var showQuickAddExpense  by remember { mutableStateOf(false) }
    var showAddMemberSheet   by remember { mutableStateOf(false) }

    val hasSeenTip        = remember { PreferencesManager.hasSeenQuickTip(context) }
    var showInstructionCard by remember { mutableStateOf(!hasSeenTip) }
    
    val isQuickAddEnabled = remember { PreferencesManager.isQuickAddEnabled(context) }

    val toastController = LocalToastController.current
    fun showSnackbar(message: String) =
        toastController.show(message, ToastType.SUCCESS)

    // No-Internet dialog state
    var showNoInternet by remember { mutableStateOf(false) }
    var pendingRetryAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    // Handle delayed loading to prevent UI flash
    var showLoading by remember { mutableStateOf(false) }
    LaunchedEffect(isLoading) {
        if (isLoading) {
            kotlinx.coroutines.delay(150)
            showLoading = true
        } else {
            showLoading = false
        }
    }

    val memberBalances = remember(members, allExpenses) {
        members.associate { member ->
            val paid     = allExpenses.filter { it.paidById  == member.id }.sumOf { it.amount }
            val received = allExpenses.filter { it.paidForId == member.id }.sumOf { it.amount }
            member.id to (paid - received)
        }
    }

    val filteredAndSortedMembers = remember(members, searchQuery, sortOption, memberBalances) {
        members.filter { it.name.contains(searchQuery, ignoreCase = true) }
            .sortedWith(when (sortOption) {
                SortOption.NAME_ASC     -> compareBy { it.name }
                SortOption.NAME_DESC    -> compareByDescending { it.name }
                SortOption.BALANCE_HIGH -> compareByDescending { memberBalances[it.id] ?: 0.0 }
                SortOption.BALANCE_LOW  -> compareBy { memberBalances[it.id] ?: 0.0 }
            })
    }

    // ── FAB animation ─────────────────────────────────────────────────────────
    val fabRotation by animateFloatAsState(
        targetValue  = if (isFabExpanded) 135f else 0f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 250f),
        label        = "fabRot"
    )
    val shimmerFab   = rememberInfiniteTransition(label = "fsh")
    val fabShimmerX by shimmerFab.animateFloat(
        initialValue  = -400f, targetValue = 600f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing)),
        label         = "fsx"
    )

    Scaffold(
        containerColor = HBgDeep,
        snackbarHost   = {},
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            InlineSearchTopBar(
                spaceName           = spaceName,
                memberCount         = members.size,
                searchQuery         = searchQuery,
                isSearchActive      = isSearchActive,
                onSearchQueryChange = { searchQuery = it },
                onSearchActiveChange = {
                    isSearchActive = it
                    if (!it) searchQuery = ""
                },
                showSortButton      = members.isNotEmpty(),
                onSortClick         = { showSortSheet = true },
                onBackClick         = onBackClick
            )
        },
        floatingActionButton = {
            Box(contentAlignment = Alignment.BottomEnd) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // ── Add Member action ──────────────────────────────────
                    AnimatedVisibility(
                        visible = isFabExpanded,
                        enter = slideInVertically(initialOffsetY = { 50 },
                            animationSpec = spring(0.75f, 200f)) +
                                fadeIn(animationSpec = tween(200)) + scaleIn(initialScale = 0.8f, animationSpec = spring(0.75f, 200f)),
                        exit  = slideOutVertically(targetOffsetY = { 50 }, animationSpec = tween(150, easing = FastOutLinearInEasing)) +
                                fadeOut(animationSpec = tween(150, easing = FastOutLinearInEasing)) +
                                scaleOut(targetScale = 0.8f, animationSpec = tween(150, easing = FastOutLinearInEasing))
                    ) {
                        FabActionChip(
                            icon       = Icons.Default.PersonAdd,
                            title      = stringResource(R.string.add_member_title),
                            subtitle   = stringResource(R.string.add_member_subtitle),
                            iconColor  = Color(0xFF8B5CF6),
                            iconBg     = Color(0xFF8B5CF6).copy(alpha = 0.12f),
                            onClick    = {
                                isFabExpanded = false
                                if (!com.example.sharemate.util.NetworkUtils.isNetworkAvailable(context)) {
                                    pendingRetryAction = { showAddMemberSheet = true }
                                    showNoInternet = true
                                } else {
                                    showAddMemberSheet = true
                                }
                            }
                        )
                    }
                    // ── Add Expense action ──────────────────────────────────
                    AnimatedVisibility(
                        visible = isFabExpanded,
                        enter = slideInVertically(initialOffsetY = { 50 },
                            animationSpec = spring(0.75f, 200f)) +
                                fadeIn(animationSpec = tween(200)) + scaleIn(initialScale = 0.8f, animationSpec = spring(0.75f, 200f)),
                        exit  = slideOutVertically(targetOffsetY = { 50 }, animationSpec = tween(150, easing = FastOutLinearInEasing)) +
                                fadeOut(animationSpec = tween(150, easing = FastOutLinearInEasing)) +
                                scaleOut(targetScale = 0.8f, animationSpec = tween(150, easing = FastOutLinearInEasing))
                    ) {
                        FabActionChip(
                            icon       = Icons.Default.Receipt,
                            title      = stringResource(R.string.add_expense_title),
                            subtitle   = stringResource(R.string.add_expense_subtitle),
                            iconColor  = HGoldLight,
                            iconBg     = HGold.copy(alpha = 0.12f),
                            onClick    = {
                                isFabExpanded = false
                                if (members.size >= 2) {
                                    if (!com.example.sharemate.util.NetworkUtils.isNetworkAvailable(context)) {
                                        pendingRetryAction = { showQuickAddExpense = true }
                                        showNoInternet = true
                                    } else {
                                        showQuickAddExpense = true
                                    }
                                } else {
                                    showSnackbar(context.getString(R.string.err_need_more_members))
                                }
                            }
                        )
                    }
                    // ── Main FAB ────────────────────────────────────────────
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .shadow(16.dp, RoundedCornerShape(18.dp),
                                ambientColor = HGold.copy(0.35f), spotColor = HGold.copy(0.35f))
                            .clip(RoundedCornerShape(18.dp))
                            .background(Brush.linearGradient(listOf(HGoldDim, HGold, HGoldLight)))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication        = null
                            ) { isFabExpanded = !isFabExpanded },
                        contentAlignment = Alignment.Center
                    ) {
                        // Shimmer on FAB
                        Box(
                            modifier = Modifier.matchParentSize().background(
                                Brush.linearGradient(
                                    listOf(Color.Transparent, Color.White.copy(0.22f), Color.Transparent),
                                    start = Offset(fabShimmerX, 0f), end = Offset(fabShimmerX + 120f, 58f)
                                )
                            )
                        )
                        Icon(
                            Icons.Default.Add,
                            contentDescription = if (isFabExpanded) "Close" else "Actions",
                            tint     = Color(0xFF1A0E04),
                            modifier = Modifier.size(28.dp).rotate(fabRotation)
                        )
                    }
                }
            }
        }
    ) { paddingValues ->
        when {
            isLoading -> {
                if (showLoading) {
                    HomeShimmer(
                        modifier = Modifier.fillMaxSize().padding(paddingValues)
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize())
                }
            }
            repoError != null && members.isEmpty() -> ErrorState(
                message   = repoError ?: stringResource(R.string.err_check_connection),
                onRetry   = { viewModel.clearError() },
                modifier  = Modifier.fillMaxSize().padding(paddingValues)
            )
            members.isEmpty() -> EmptyState(
                imageRes    = R.drawable.empty_space,
                title       = stringResource(R.string.no_members_title),
                description = stringResource(R.string.no_members_desc),
                modifier    = Modifier.fillMaxSize().padding(paddingValues)
            )
            filteredAndSortedMembers.isEmpty() -> NoSearchResults(
                modifier      = Modifier.fillMaxSize().padding(paddingValues),
                searchQuery   = searchQuery,
                onClearSearch = { searchQuery = ""; isSearchActive = false }
            )
            else -> {
                val totalSpend     = allExpenses.sumOf { it.amount }
                val pendingMembers = memberBalances.values.count { abs(it) > 0.01 }

                LazyColumn(
                    modifier       = Modifier.fillMaxSize().padding(paddingValues),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 12.dp, top = 0.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // ── Group Stats ───────────────────────────────────────────
                    item {
                        GroupStatsCard(
                            totalSpend     = totalSpend,
                            memberCount    = members.size,
                            pendingMembers = pendingMembers,
                            currencySymbol = currentSpace?.currencySymbol ?: "¤",
                            modifier       = Modifier.padding(bottom = 4.dp)
                        )
                    }

                    // ── Instruction card ──────────────────────────────────────
                    if (showInstructionCard) {
                        item {
                            AnimatedVisibility(
                                visible = true,
                                enter   = fadeIn() + expandVertically(),
                                exit    = fadeOut() + shrinkVertically()
                            ) {
                                InstructionCard(onDismiss = {
                                    showInstructionCard = false
                                    PreferencesManager.setQuickTipSeen(context)
                                })
                            }
                        }
                    }

                    // ── Section label ─────────────────────────────────────────
                    item {
                        Row(
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp).height(13.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(Brush.verticalGradient(listOf(HGold, HGoldLight)))
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                stringResource(R.string.members_section_title),
                                fontSize      = 10.sp,
                                fontWeight    = FontWeight.ExtraBold,
                                color         = HTextLow,
                                letterSpacing = 2.sp
                            )
                        }
                    }

                    // ── Member cards ──────────────────────────────────────────
                    items(items = filteredAndSortedMembers, key = { it.id }) { member ->
                        CompactMemberCard(
                            member     = member,
                            balance    = memberBalances[member.id] ?: 0.0,
                            onClick    = { onMemberClick(member.id, member.name.removeSuffix(" (You)")) },
                            modifier   = Modifier.animateItem(
                                fadeInSpec  = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow),
                                fadeOutSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow),
                                placementSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow)
                            ),
                            currentSpace = currentSpace,
                            currentUserId = currentUserId,
                            currentUserAvatarUrl = currentAvatarUrl
                        )
                    }
                    item { Spacer(modifier = Modifier.height(80.dp)) }
                }
            }
        }

        // ── Scrim when FAB is expanded ────────────────────────────────────────
        if (isFabExpanded) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.6f))
                    .clickable { isFabExpanded = false }
                    .zIndex(1f)
            )
        }

        // ── Sort sheet ────────────────────────────────────────────────────────
        if (showSortSheet) {
            SortBottomSheet(
                currentSort    = sortOption,
                onSortSelected = { sortOption = it; showSortSheet = false },
                onDismiss      = { showSortSheet = false }
            )
        }

        val coroutineScope = rememberCoroutineScope()



        if (showQuickAddExpense && members.size >= 2) {
            val splitMode = remember {
                try { SplitMode.valueOf(PreferencesManager.getSplitMode(context)) }
                catch (_: Exception) { SplitMode.EQUAL }
            }
            QuickExpenseScreen(
                groupName        = spaceName,
                members          = members,
                currencySymbol   = currentSpace?.currencySymbol ?: "¤",
                defaultSplitMode = splitMode,
                onDismiss        = { showQuickAddExpense = false },
                onAddExpense     = { desc, amount, category, paidById, memberShares ->
                    memberShares.forEach { (memberId, shareAmount) ->
                        viewModel.addExpense(
                            description = desc,
                            amount      = shareAmount,
                            paidById    = paidById,
                            paidForId   = memberId,
                            spaceId     = spaceId
                        )
                    }
                    showQuickAddExpense = false
                    showSnackbar(context.getString(R.string.expense_added_msg, desc))
                }
            )
        }



        if (showAddMemberSheet && friendViewModel != null && spaceInvitationViewModel != null) {
            AddMemberSheet(
                spaceId                  = spaceId,
                spaceName                = spaceName,
                friendViewModel          = friendViewModel,
                spaceInvitationViewModel = spaceInvitationViewModel,
                existingMembers          = members,
                onDismiss                = { showAddMemberSheet = false },
                onAddManualMember        = { memberName: String ->
                    showAddMemberSheet = false
                    coroutineScope.launch {
                        viewModel.addMember(memberName, spaceId)
                        val space = viewModel.getSpaceById(spaceId)
                        if (space != null) {
                            viewModel.editSpace(
                                spaceId        = space.id,
                                name           = space.name,
                                numberOfPeople = space.numberOfPeople + 1
                            )
                        }
                        showSnackbar(context.getString(R.string.member_added_msg, memberName))
                    }
                }
            )
        }

        // ── No Internet Dialog ────────────────────────────────────────────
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
}

// ─────────────────────────────────────────────────────────────────────────────
//  Reusable: FAB action chip
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun FabActionChip(
    icon: ImageVector,
    title: String,
    subtitle: String,
    iconColor: Color,
    iconBg: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick       = onClick,
        shape         = RoundedCornerShape(16.dp),
        color         = HSurface2,
        border        = BorderStroke(1.dp, HDivider),
        shadowElevation = 12.dp
    ) {
        Row(
            modifier              = Modifier.padding(start = 6.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment     = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier.size(40.dp).background(iconBg, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = iconColor, modifier = Modifier.size(20.dp))
            }
            Column {
                Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = HTextHigh)
                Text(subtitle, fontSize = 11.sp, color = HTextMid)
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Premium Search Top Bar
// ─────────────────────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InlineSearchTopBar(
    spaceName: String,
    memberCount: Int,
    searchQuery: String,
    isSearchActive: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onSearchActiveChange: (Boolean) -> Unit,
    showSortButton: Boolean,
    onSortClick: () -> Unit,
    onBackClick: () -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(isSearchActive) {
        if (isSearchActive) { delay(150); focusRequester.requestFocus() }
    }

    Surface(color = HBgDeep, shadowElevation = 0.dp) {
        Box {
            Column {
                TopAppBar(
                    navigationIcon = {
                        Box(
                            modifier = Modifier
                                .padding(start = 8.dp)
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(HSurface3)
                                .border(1.dp, HDivider, CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication        = null
                                ) {
                                    if (isSearchActive) onSearchActiveChange(false) else onBackClick()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.back_desc),
                                tint     = HTextHigh,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    },
                    title = {
                        AnimatedContent(
                            targetState  = isSearchActive,
                            transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                            label        = "searchToggle"
                        ) { searching ->
                            if (searching) {
                                // ── Search field ─────────────────────────────
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(42.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(HSurface2)
                                        .border(1.dp, HGold.copy(0.3f), RoundedCornerShape(14.dp))
                                        .padding(horizontal = 14.dp),
                                    verticalAlignment     = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Default.Search, null, tint = HTextLow, modifier = Modifier.size(18.dp))
                                    BasicTextField(
                                        value         = searchQuery,
                                        onValueChange = onSearchQueryChange,
                                        modifier      = Modifier.weight(1f).focusRequester(focusRequester),
                                        singleLine    = true,
                                        textStyle     = TextStyle(fontSize = 15.sp, color = HTextHigh),
                                        cursorBrush   = SolidColor(HGold),
                                        decorationBox = { inner ->
                                            Box(Modifier.fillMaxWidth()) {
                                                if (searchQuery.isEmpty())
                                                    Text(stringResource(R.string.search_members_hint), color = HTextLow, fontSize = 14.sp)
                                                inner()
                                            }
                                        }
                                    )
                                    if (searchQuery.isNotEmpty()) {
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .background(HSurface3, CircleShape)
                                                .clickable { onSearchQueryChange("") },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Default.Close, null, tint = HTextMid, modifier = Modifier.size(13.dp))
                                        }
                                    }
                                }
                            } else {
                                // ── Title mode ───────────────────────────────
                                Column(modifier = Modifier.padding(vertical = 2.dp)) {
                                    Text(
                                        text          = spaceName,
                                        fontWeight    = FontWeight.ExtraBold,
                                        fontSize      = 21.sp,
                                        color         = HTextHigh,
                                        letterSpacing = (-0.4).sp
                                    )
                                    if (memberCount > 0) {
                                        Row(
                                            verticalAlignment     = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.People, null,
                                                modifier = Modifier.size(11.dp),
                                                tint     = HGold
                                            )
                                            Text(
                                                stringResource(R.string.members_count_label, memberCount.toString(), if (memberCount != 1) "s" else ""),
                                                fontSize   = 11.sp,
                                                color      = HTextLow,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    },
                    actions = {
                        if (!isSearchActive) {
                            if (memberCount > 0) {
                                IconButton(onClick = { onSearchActiveChange(true) }) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .background(HSurface3, RoundedCornerShape(10.dp))
                                            .border(1.dp, HDivider, RoundedCornerShape(10.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Search, stringResource(R.string.search_desc), tint = HTextMid, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            if (showSortButton) {
                                IconButton(onClick = onSortClick) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .background(HSurface3, RoundedCornerShape(10.dp))
                                            .border(1.dp, HDivider, RoundedCornerShape(10.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Sort, stringResource(R.string.sort_desc), tint = HTextMid, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor         = Color.Transparent,
                        titleContentColor      = HTextHigh,
                        actionIconContentColor = HTextMid,
                        navigationIconContentColor = HTextHigh
                    )
                )
                // Gold gradient bottom divider
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, HGold.copy(0.4f), HGold.copy(0.2f), Color.Transparent)
                            )
                        )
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Group Stats Card  (new)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun GroupStatsCard(
    totalSpend: Double,
    memberCount: Int,
    pendingMembers: Int,
    currencySymbol: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val shimmer  = rememberInfiniteTransition(label = "gsc")
    val shimmerX by shimmer.animateFloat(
        initialValue  = -500f, targetValue = 700f,
        animationSpec = infiniteRepeatable(tween(2800, easing = LinearEasing)),
        label         = "gscX"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(12.dp, RoundedCornerShape(22.dp), ambientColor = HGold.copy(0.15f))
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    listOf(HSurface2, HSurface1, HSurface2),
                    start = Offset(0f, 0f), end = Offset(0f, 120f)
                )
            )
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(HGold.copy(0.35f), HGold.copy(0.08f), Color.Transparent),
                    start = Offset(0f, 0f), end = Offset(0f, 120f)
                ),
                RoundedCornerShape(22.dp)
            )
    ) {
        // Shimmer sweep
        Box(
            modifier = Modifier.matchParentSize().background(
                Brush.linearGradient(
                    listOf(Color.Transparent, HTextHigh.copy(0.03f), Color.Transparent),
                    start = Offset(shimmerX, 0f), end = Offset(shimmerX + 280f, 100f)
                )
            )
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment     = Alignment.CenterVertically
        ) {
            // Total Spend
            StatColumn(
                value     = "${currencySymbol}${FormatUtils.formatAmount(context, totalSpend)}",
                label     = stringResource(R.string.total_spend_label),
                valueColor = HGoldLight
            )

            // Vertical divider
            Box(
                modifier = Modifier
                    .width(1.dp).height(36.dp)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, HDivider, Color.Transparent)))
            )

            // Members
            StatColumn(
                value     = memberCount.toString(),
                label     = stringResource(R.string.members_label),
                valueColor = HTextHigh
            )

            // Vertical divider
            Box(
                modifier = Modifier
                    .width(1.dp).height(36.dp)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, HDivider, Color.Transparent)))
            )

            // Pending
            StatColumn(
                value      = if (pendingMembers == 0) stringResource(R.string.balance_clear) else stringResource(R.string.balance_pending, pendingMembers),
                label      = stringResource(R.string.balance_label),
                valueColor = if (pendingMembers == 0) HGreen else HRed
            )
        }
    }
}

@Composable
private fun StatColumn(value: String, label: String, valueColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text       = value,
            fontSize   = 16.sp,
            fontWeight = FontWeight.ExtraBold,
            color      = valueColor,
            maxLines   = 1,
            softWrap   = false,
            overflow   = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text          = label,
            fontSize      = 9.sp,
            fontWeight    = FontWeight.Bold,
            color         = HTextLow,
            letterSpacing = 1.2.sp
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Sort Bottom Sheet  (dark themed)
// ─────────────────────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SortBottomSheet(
    currentSort: SortOption,
    onSortSelected: (SortOption) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor   = HSurface1,
        dragHandle       = {
            Column(
                modifier            = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 10.dp)
                        .width(36.dp).height(4.dp)
                        .clip(CircleShape)
                        .background(HTextLow.copy(0.3f))
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    verticalAlignment     = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier.size(28.dp).clip(RoundedCornerShape(8.dp))
                            .background(HGold.copy(0.12f)).border(1.dp, HGold.copy(0.3f), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Sort, null, tint = HGoldLight, modifier = Modifier.size(15.dp))
                    }
                    Text(
                        stringResource(R.string.sort_members_title),
                        fontWeight = FontWeight.Bold,
                        fontSize   = 16.sp,
                        color      = HTextHigh
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(HDivider))
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SortOption.entries.forEach { option ->
                val isSelected = option == currentSort
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) HGold.copy(0.1f) else HSurface2)
                        .border(
                            1.dp,
                            if (isSelected) HGold.copy(0.4f) else HDivider,
                            RoundedCornerShape(14.dp)
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication        = null
                        ) { onSortSelected(option) }
                ) {
                    Row(
                        modifier              = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment     = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) HGold.copy(0.15f) else HSurface3)
                                .border(1.dp, if (isSelected) HGold.copy(0.3f) else HDivider, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            // Tint the icon gold when selected
                            CompositionLocalProvider(
                                LocalContentColor provides if (isSelected) HGoldLight else HTextMid
                            ) { option.icon() }
                        }
                        Text(
                            text       = stringResource(option.labelRes),
                            fontSize   = 14.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color      = if (isSelected) HGoldLight else HTextHigh,
                            modifier   = Modifier.weight(1f)
                        )
                        if (isSelected) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = "Selected",
                                tint     = HGold,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Instruction Card  (dark themed)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun InstructionCard(onDismiss: () -> Unit = {}) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(HGold.copy(0.08f))
            .border(1.dp, HGold.copy(0.25f), RoundedCornerShape(14.dp))
    ) {
        Row(
            modifier              = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment     = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(32.dp).clip(RoundedCornerShape(10.dp))
                    .background(HGold.copy(0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Lightbulb, null, tint = HGoldLight, modifier = Modifier.size(17.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.quick_tips_title), fontWeight = FontWeight.SemiBold, color = HGoldLight, fontSize = 13.sp)
                Text(
                    stringResource(R.string.quick_tips_desc),
                    fontSize  = 11.sp,
                    color     = HTextMid,
                    lineHeight = 16.sp
                )
            }
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(HSurface3)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication        = null,
                        onClick           = onDismiss
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Close, null, tint = HTextMid, modifier = Modifier.size(14.dp))
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Compact Member Card  –  premium dark redesign
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun CompactMemberCard(
    member: MemberEntity,
    balance: Double,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    currentSpace: SpaceEntity?,
    currentUserId: String?,
    currentUserAvatarUrl: String?
) {
    val memberColor = hAvatarColor(member.name)
    val isPositive  = balance > 0.005
    val isNegative  = balance < -0.005
    val balColor    = when { isPositive -> HGreen; isNegative -> HRed; else -> HTextMid }
    val balBg       = when { isPositive -> HGreenBg; isNegative -> HRedBg; else -> HSurface3 }

    // Pulse on non-zero balance
    val pulse = rememberInfiniteTransition(label = "bpulse")
    val borderAlpha by pulse.animateFloat(
        initialValue  = 0.12f, targetValue = if (isPositive || isNegative) 0.35f else 0.12f,
        animationSpec = infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label         = "ba"
    )

    Surface(
        modifier = modifier.fillMaxWidth().height(86.dp).clip(RoundedCornerShape(18.dp)),
        onClick  = onClick
    ) {
        // ── Card ──────────────────────────────────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(86.dp)
                .shadow(6.dp, RoundedCornerShape(18.dp), ambientColor = Color.Black.copy(0.4f))
                .clip(RoundedCornerShape(18.dp))
                .background(HSurface2)
                .border(
                    1.dp,
                    Brush.linearGradient(
                        listOf(memberColor.copy(borderAlpha), HDivider, Color.Transparent),
                        start = Offset(0f, 0f), end = Offset(0f, 86f)
                    ),
                    RoundedCornerShape(18.dp)
                )
        ) {
            Row(
                modifier              = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                verticalAlignment     = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Left: accent bar + avatar + info
                Row(
                    verticalAlignment     = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier              = Modifier.weight(1f)
                ) {
                    // Colored accent bar
                    Box(
                        modifier = Modifier
                            .width(4.dp).height(52.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(memberColor.copy(0.9f), memberColor.copy(0.2f))
                                )
                            )
                    )

                    // Avatar with ring
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(52.dp)) {
                        // Outer glow ring
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .background(
                                    Brush.radialGradient(listOf(memberColor.copy(0.2f), Color.Transparent)),
                                    CircleShape
                                )
                        )
                        val livePhotoUrl = if (member.userId != null && member.userId == currentUserId) {
                            currentUserAvatarUrl.takeIf { !it.isNullOrBlank() } ?: FirebaseAuth.getInstance().currentUser?.photoUrl?.toString()
                        } else null
                        
                        val displayAvatarUrl = (livePhotoUrl ?: member.avatarUrl).takeIf { it.isNotBlank() && it != "null" } ?: ""

                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(memberColor.copy(0.15f))
                                .border(1.5.dp, memberColor.copy(0.45f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (displayAvatarUrl.isNotEmpty()) {
                                AsyncImage(
                                    model = displayAvatarUrl,
                                    contentDescription = "Avatar",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text(
                                    text       = member.name.removeSuffix(" (You)").trim().firstOrNull()?.uppercase() ?: "?",
                                    fontSize   = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color      = memberColor
                                )
                            }
                        }
                    }

                    // Name + info
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            verticalAlignment     = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text       = member.name.removeSuffix(" (You)"),
                                fontSize   = 16.sp,
                                maxLines   = 1,
                                overflow   = TextOverflow.Ellipsis,
                                fontWeight = FontWeight.Bold,
                                color      = HTextHigh,
                                modifier   = Modifier.weight(1f, fill = false)
                            )
                            if (member.userId == currentUserId) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(HGold.copy(0.12f))
                                        .border(1.dp, HGold.copy(0.3f), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(stringResource(R.string.you_label), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = HGoldLight)
                                }
                            }
                        }
                        Row(
                            verticalAlignment     = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                Icons.Default.AccountBalanceWallet, null,
                                modifier = Modifier.size(11.dp),
                                tint     = HTextLow
                            )
                            Text(
                                text = stringResource(getBalanceStatusRes(balance)),
                                fontSize   = 12.sp,
                                color      = HTextMid,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                // Right: Balance pill
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(balBg)
                        .border(1.dp, balColor.copy(0.3f), RoundedCornerShape(50)),
                ) {
                    Row(
                        modifier              = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment     = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = when {
                                isPositive -> Icons.Default.ArrowUpward
                                isNegative -> Icons.Default.ArrowDownward
                                else       -> Icons.Default.CheckCircle
                            },
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint     = balColor
                        )
                        Text(
                            text       = if (balance == 0.0) stringResource(R.string.settled_label)
                            else "${currentSpace?.currencySymbol}${String.format("%.0f", abs(balance))}",
                            fontSize   = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color      = balColor
                        )
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Shimmer loading skeleton
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun HomeShimmer(modifier: Modifier = Modifier) {
    val shimmer  = rememberInfiniteTransition(label = "hsk")
    val shimmerX by shimmer.animateFloat(
        initialValue  = -600f, targetValue = 1200f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing)),
        label         = "hskX"
    )
    val brush = Brush.linearGradient(
        listOf(HSurface2, HSurface3, HSurface2),
        start = Offset(shimmerX, 0f), end = Offset(shimmerX + 600f, 0f)
    )

    Column(
        modifier = modifier.background(HBgDeep).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Stats card skeleton
        Box(modifier = Modifier.fillMaxWidth().height(80.dp).clip(RoundedCornerShape(22.dp)).background(brush))
        Spacer(modifier = Modifier.height(4.dp))
        // Section label skeleton
        Box(modifier = Modifier.width(80.dp).height(10.dp).clip(RoundedCornerShape(4.dp)).background(brush))
        // Member card skeletons
        repeat(5) {
            Box(modifier = Modifier.fillMaxWidth().height(86.dp).clip(RoundedCornerShape(18.dp)).background(brush))
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  No Search Results  (dark themed)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun NoSearchResults(
    modifier: Modifier = Modifier,
    searchQuery: String,
    onClearSearch: () -> Unit
) {
    Column(
        modifier              = modifier,
        horizontalAlignment   = Alignment.CenterHorizontally,
        verticalArrangement   = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.size(72.dp).clip(CircleShape).background(HSurface2)
                .border(1.dp, HDivider, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.SearchOff, null, modifier = Modifier.size(34.dp), tint = HTextLow)
        }
        Spacer(modifier = Modifier.height(18.dp))
        Text(stringResource(R.string.no_results_for, searchQuery), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = HTextHigh)
        Spacer(modifier = Modifier.height(4.dp))
        Text(stringResource(R.string.try_different_search), fontSize = 13.sp, color = HTextMid)
        Spacer(modifier = Modifier.height(18.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(HGold.copy(0.1f))
                .border(1.dp, HGold.copy(0.3f), RoundedCornerShape(12.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication        = null,
                    onClick           = onClearSearch
                )
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            Text(stringResource(R.string.clear_search_btn), color = HGoldLight, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Helpers
// ─────────────────────────────────────────────────────────────────────────────

fun getBalanceStatusRes(balance: Double): Int = when {
    balance > 0  -> R.string.gets_back_label
    balance < 0  -> R.string.owes_label
    else         -> R.string.settled_label
}

fun getBalanceColor(balance: Double): Color = when {
    balance > 0  -> HGreen
    balance < 0  -> HRed
    else         -> HTextMid
}

