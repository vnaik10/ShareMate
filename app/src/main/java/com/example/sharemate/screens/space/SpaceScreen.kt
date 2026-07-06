package com.example.sharemate.screens.space

import com.example.sharemate.screens.home.HomeScreen
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.example.sharemate.R
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.sharemate.data.viewmodel.ExpenseViewModel
import com.example.sharemate.data.viewmodel.FriendViewModel
import com.example.sharemate.data.viewmodel.SpaceInvitationViewModel
import com.example.sharemate.screens.expense.SettlementScreen

sealed class BottomNavItem(
    val label: String,
    val icon: ImageVector,
    val iconOutlined: ImageVector
) {
    object Spaces : BottomNavItem("bottom_nav_home", Icons.Filled.Home, Icons.Outlined.Home)
    object Members : BottomNavItem("bottom_nav_members", Icons.Filled.Group, Icons.Outlined.Group)
    object Activity : BottomNavItem("bottom_nav_activity", Icons.Filled.Timeline, Icons.Outlined.Timeline)
    object Settlement : BottomNavItem("bottom_nav_settle", Icons.Filled.Receipt, Icons.Outlined.Receipt)
    object Details : BottomNavItem("bottom_nav_details", Icons.Filled.Info, Icons.Outlined.Info)

    companion object {
        val items get() = listOf(Spaces, Members, Activity, Settlement, Details)
    }
}

@Composable
fun SpaceScreen(
    viewModel: ExpenseViewModel,
    spaceId: Long,
    spaceName: String,
    onMemberClick: (Long, String) -> Unit,
    onEditSpace: (Long) -> Unit,
    onBackClick: () -> Unit,
    authViewModel: com.example.sharemate.data.viewmodel.AuthViewModel,
    friendViewModel: FriendViewModel? = null,
    spaceInvitationViewModel: SpaceInvitationViewModel? = null
) {
    var selectedTab by remember { mutableStateOf<BottomNavItem>(BottomNavItem.Spaces) }

    // ── Real-time membership gate ─────────────────────────────────────────────
    // Observe allSpaces (backed by Firestore snapshot listener with memberUserIds filter).
    // When a user is removed from a space, allSpaces updates instantly and the space
    // disappears. We detect this and show the "no longer a member" screen.
    val allSpaces by viewModel.allSpaces.collectAsStateWithLifecycle()
    val currentUserId = remember { com.google.firebase.auth.FirebaseAuth.getInstance().uid }
    val isStillMember = remember(allSpaces, spaceId) {
        allSpaces?.any { it.id == spaceId } ?: true
    }

    // If the user is NOT a member, show the removal screen
    if (!isStillMember && allSpaces?.isNotEmpty() == true) {
        NotAMemberScreen(spaceName = spaceName, onBackClick = onBackClick)
        return
    }

    // Collect expenses and members for the Activity tab
    // These come from cached StateFlows — shared across all tabs (Home, Members, Activity, Settlement)
    val expenses by viewModel.getExpensesForSpace(spaceId).collectAsStateWithLifecycle()
    val members  by viewModel.getMembersForSpace(spaceId).collectAsStateWithLifecycle()
    val membersList = members ?: emptyList()
    var space by remember { mutableStateOf<com.example.sharemate.data.entity.SpaceEntity?>(null) }
    val toastController = com.example.sharemate.ui.components.LocalToastController.current

    LaunchedEffect(viewModel) {
        viewModel.actionError.collect { errorMessage ->
            toastController.show(errorMessage, com.example.sharemate.ui.components.ToastType.ERROR)
        }
    }
    LaunchedEffect(spaceId) { space = viewModel.getSpaceById(spaceId) }

    // ─── Premium Palette ─────────────────────────────────────────────────
    val navBg = Color(0xFF1E1D1B)
    val navBorder = Color(0xFF2A2825)
    val goldAccent = Color(0xFFD4873A)
    val goldLight = Color(0xFFE8A84C)
    val textMuted = Color(0xFF5C5753)


    Scaffold(
        containerColor = Color(0xFF0F0E0D),
        bottomBar = {
            Column {

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(navBg, RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BottomNavItem.items.forEach { item ->
                        val isSelected = selectedTab == item

                        // Animations
                        val iconScale by animateFloatAsState(
                            targetValue = if (isSelected) 1.1f else 1f,
                            animationSpec = spring(
                                dampingRatio = 0.5f,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "iconScale_${item.label}"
                        )

                        val bgAlpha by animateFloatAsState(
                            targetValue = if (isSelected) 1f else 0f,
                            animationSpec = spring(
                                dampingRatio = 0.8f,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            label = "bgAlpha_${item.label}"
                        )

                        val iconColor by animateColorAsState(
                            targetValue = if (isSelected) goldAccent else textMuted,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "iconColor_${item.label}"
                        )

                        val labelColor by animateColorAsState(
                            targetValue = if (isSelected) goldLight else textMuted,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "labelColor_${item.label}"
                        )

                        val indicatorWidth by animateDpAsState(
                            targetValue = if (isSelected) 32.dp else 0.dp,
                            animationSpec = spring(
                                dampingRatio = 0.6f,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "indicator_${item.label}"
                        )

                        // Nav item
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { selectedTab = item }
                                .padding(vertical = 6.dp)
                        ) {
                            // Active indicator pill behind icon
                            Box(contentAlignment = Alignment.Center) {
                                // Background pill
                                Box(
                                    modifier = Modifier
                                        .width(56.dp)
                                        .height(32.dp)
                                        .background(
                                            goldAccent.copy(alpha = 0.12f * bgAlpha),
                                            RoundedCornerShape(12.dp)
                                        )
                                )
                                // Icon
                                Icon(
                                    imageVector = if (isSelected) item.icon else item.iconOutlined,
                                    contentDescription = item.label,
                                    tint = iconColor,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .scale(iconScale)
                                )
                            }

                            // Label
                            Text(
                                text = when (item.label) {
                                    "bottom_nav_home" -> stringResource(R.string.bottom_nav_home)
                                    "bottom_nav_members" -> stringResource(R.string.bottom_nav_members)
                                    "bottom_nav_activity" -> stringResource(R.string.bottom_nav_activity)
                                    "bottom_nav_settle" -> stringResource(R.string.bottom_nav_settle)
                                    "bottom_nav_details" -> stringResource(R.string.bottom_nav_details)
                                    else -> item.label
                                },
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = labelColor,
                                letterSpacing = 0.2.sp
                            )

                            // Bottom indicator dot/line
                            Box(
                                modifier = Modifier
                                    .width(indicatorWidth)
                                    .height(2.5.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(
                                        if (isSelected) goldAccent else Color.Transparent
                                    )
                            )
                        }
                    }
                }
            }
        }
    ) { paddingValues ->
        Box(modifier = Modifier.padding(bottom = paddingValues.calculateBottomPadding())) {
            when (selectedTab) {
                is BottomNavItem.Spaces -> {
                    HomeScreen(
                        viewModel = viewModel,
                        spaceId = spaceId,
                        spaceName = spaceName,
                        onMemberClick = onMemberClick,
                        onBackClick = onBackClick,
                        authViewModel = authViewModel,
                        friendViewModel = friendViewModel,
                        spaceInvitationViewModel = spaceInvitationViewModel
                    )
                }
                is BottomNavItem.Members -> {
                    com.example.sharemate.screens.home.MembersScreen(
                        spaceId = spaceId,
                        spaceName = spaceName,
                        viewModel = viewModel,
                        friendViewModel = friendViewModel,
                        spaceInvitationViewModel = spaceInvitationViewModel
                    )
                }
                is BottomNavItem.Activity -> {
                    ActivityScreen(
                        expenses       = expenses,
                        members        = membersList,
                        currentUserId  = currentUserId,
                        currencySymbol = space?.currencySymbol ?: "¤",
                        spaceName      = spaceName
                    )
                }
                is BottomNavItem.Settlement -> {
                    SettlementScreen(
                        viewModel = viewModel,
                        spaceId = spaceId,
                        onBackClick = onBackClick
                    )
                }
                is BottomNavItem.Details -> {
                    SpaceDetailsScreen(
                        viewModel = viewModel,
                        spaceId = spaceId,
                        onBackClick = onBackClick,
                        onEditSpace = { onEditSpace(spaceId) },
                        friendViewModel = friendViewModel,
                        spaceInvitationViewModel = spaceInvitationViewModel,
                        onNavigateToActivity = { selectedTab = BottomNavItem.Activity }
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  "No Longer a Member" Screen — Premium Obsidian & Gold
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun NotAMemberScreen(
    spaceName: String,
    onBackClick: () -> Unit
) {
    val goldAccent = Color(0xFFD4873A)
    val goldLight = Color(0xFFE8A84C)
    val textHigh = Color(0xFFF2EDE8)
    val textMid = Color(0xFF9E9690)
    val textLow = Color(0xFF5C5753)
    val surface2 = Color(0xFF1C1B19)
    val divider = Color(0xFF252320)
    val bgDeep = Color(0xFF0C0B0A)

    // Subtle breathing animation for the lock icon
    val infiniteTransition = rememberInfiniteTransition(label = "lockBreath")
    val lockScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = FastOutSlowInEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "lockScale"
    )
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.15f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(2500, easing = FastOutSlowInEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "glowAlpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgDeep),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier.padding(horizontal = 40.dp)
        ) {
            // Lock icon with glow
            Box(contentAlignment = Alignment.Center) {
                // Glow ring
                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .scale(lockScale)
                        .background(
                            androidx.compose.ui.graphics.Brush.radialGradient(
                                listOf(goldAccent.copy(alpha = glowAlpha), Color.Transparent)
                            ),
                            androidx.compose.foundation.shape.CircleShape
                        )
                )
                // Icon container
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .scale(lockScale)
                        .clip(RoundedCornerShape(24.dp))
                        .background(surface2)
                        .border(1.dp, goldAccent.copy(0.3f), RoundedCornerShape(24.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = null,
                        tint = goldLight,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            // Title
            Text(
                text = stringResource(R.string.not_a_member_title),
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                color = textHigh,
                letterSpacing = (-0.3).sp
            )

            // Subtitle
            Text(
                text = stringResource(R.string.not_a_member_subtitle),
                fontSize = 14.sp,
                color = textMid,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            // Space name badge
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(goldAccent.copy(0.1f))
                    .border(1.dp, goldAccent.copy(0.25f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "\"$spaceName\"",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = goldLight,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }

            Text(
                text = stringResource(R.string.not_a_member_desc),
                fontSize = 13.sp,
                color = textLow,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                lineHeight = 20.sp
            )

            Spacer(Modifier.height(12.dp))

            // Divider
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.5f)
                    .height(1.dp)
                    .background(
                        androidx.compose.ui.graphics.Brush.horizontalGradient(
                            listOf(Color.Transparent, divider, Color.Transparent)
                        )
                    )
            )

            Spacer(Modifier.height(4.dp))

            // Go back button
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        androidx.compose.ui.graphics.Brush.linearGradient(
                            listOf(Color(0xFF8B5A1F), goldAccent, goldLight)
                        )
                    )
                    .clickable { onBackClick() }
                    .padding(horizontal = 32.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.go_back_to_spaces_btn),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1A0E04)
                )
            }
        }
    }
}
