package com.example.sharemate.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.AccountBalanceWallet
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sharemate.R
import com.example.sharemate.data.viewmodel.AuthViewModel
import com.example.sharemate.data.viewmodel.BalanceViewModel
import com.example.sharemate.data.viewmodel.ExpenseViewModel
import com.example.sharemate.data.viewmodel.FriendViewModel
import com.example.sharemate.data.viewmodel.SpaceInvitationViewModel
import com.example.sharemate.screens.friends.FriendsScreen
import com.example.sharemate.screens.profile.ProfileScreen
import com.example.sharemate.screens.profile.BalanceScreen

// ── Tab definitions ──────────────────────────────────────────────────────────
sealed class MainTab(
    val labelResId: Int,
    val icon: ImageVector,
    val iconOutlined: ImageVector
) {
    object Spaces : MainTab(R.string.nav_spaces, Icons.Filled.Home, Icons.Outlined.Home)
    object Friends : MainTab(R.string.nav_friends, Icons.Filled.Group, Icons.Outlined.Group)
    object Balance : MainTab(R.string.nav_balance, Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet)
    object Profile : MainTab(R.string.nav_profile, Icons.Filled.Person, Icons.Outlined.Person)

    companion object {
        val items get() = listOf(Spaces, Friends, Balance, Profile)
    }
}

// ── Premium Palette ──────────────────────────────────────────────────────────
private val NavBg       = Color(0xFF1E1D1B)
private val NavBorder   = Color(0xFF2A2825)
private val GoldAccent  = Color(0xFFD4873A)
private val GoldLight   = Color(0xFFE8A84C)
private val TextMuted   = Color(0xFF5C5753)
private val BadgeRed    = Color(0xFFE05C5C)

// ─────────────────────────────────────────────────────────────────────────────
//  MainShell — 3-tab bottom navigation hub
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun MainShell(
    viewModel: ExpenseViewModel,
    authViewModel: AuthViewModel,
    friendViewModel: FriendViewModel,
    balanceViewModel: BalanceViewModel,
    spaceInvitationViewModel: SpaceInvitationViewModel,
    importUri: android.net.Uri? = null,
    unreadNotificationCount: Int = 0,
    onSpaceClick: (Long, String) -> Unit,
    onCreateSpace: () -> Unit,
    onNotificationsClick: () -> Unit,
    onBalanceClick: () -> Unit = {},
    // Profile sub-navigation
    onPrivacyClick: () -> Unit = {},
    onAccountClick: () -> Unit = {},
    onGeneralSettingsClick: () -> Unit = {},
    onNotificationSettingsClick: () -> Unit = {}
) {
    var selectedTab by remember { mutableStateOf<MainTab>(MainTab.Spaces) }
    val pendingRequestCount by friendViewModel.incomingRequestCount.collectAsState()
    val toastController = com.example.sharemate.ui.components.LocalToastController.current

    // No-Internet dialog state
    val context = androidx.compose.ui.platform.LocalContext.current
    var showNoInternet by remember { mutableStateOf(false) }
    var pendingRetryAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    // Listen for write-operation failures
    LaunchedEffect(viewModel) {
        viewModel.actionError.collect { errorMessage ->
            toastController.show(errorMessage, com.example.sharemate.ui.components.ToastType.ERROR)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            MainBottomBar(
                selectedTab = selectedTab,
                onTabSelected = { selectedTab = it },
                friendBadge = pendingRequestCount
            )
        },
        floatingActionButton = {
            if (selectedTab is MainTab.Spaces) {
                Box(
                    modifier = Modifier
                        .height(50.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            androidx.compose.ui.graphics.Brush.horizontalGradient(
                                listOf(Color(0xFF8B5A1F), GoldAccent, GoldLight)
                            )
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { 
                            if (!com.example.sharemate.util.NetworkUtils.isNetworkAvailable(context)) {
                                pendingRetryAction = { onCreateSpace() }
                                showNoInternet = true
                            } else {
                                onCreateSpace()
                            }
                        }
                        .padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Create Space",
                            tint = Color(0xFF1A0E04),
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            "Create Space",
                            color = Color(0xFF1A0E04),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }
    ) { paddingValues ->
        Box(modifier = Modifier.padding(bottom = paddingValues.calculateBottomPadding())) {
            when (selectedTab) {
                is MainTab.Spaces -> {
                    SpaceListScreen(
                        viewModel = viewModel,
                        authViewModel = authViewModel,
                        onSpaceClick = onSpaceClick,
                        onCreateSpace = onCreateSpace,
                        onProfileClick = { selectedTab = MainTab.Profile },
                        onBalanceClick = { selectedTab = MainTab.Balance },
                        onNotificationsClick = onNotificationsClick,
                        unreadNotificationCount = unreadNotificationCount,
                        importUri = importUri,
                        parentPadding = paddingValues
                    )
                }

                is MainTab.Friends -> {
                    FriendsScreen(
                        friendViewModel = friendViewModel,
                        onBackClick = { selectedTab = MainTab.Spaces }
                    )
                }

                is MainTab.Balance -> {
                    BalanceScreen(
                        viewModel = balanceViewModel,
                        onBackClick = { selectedTab = MainTab.Spaces }
                    )
                }

                is MainTab.Profile -> {
                    ProfileScreen(
                        onBackClick = { selectedTab = MainTab.Spaces },
                        onPrivacyClick = onPrivacyClick,
                        onAccountClick = onAccountClick,
                        onGeneralSettingsClick = onGeneralSettingsClick,
                        onNotificationsClick = onNotificationSettingsClick,
                        authViewModel = authViewModel
                    )
                }
            }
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
//  Bottom Nav Bar — premium animated gold-on-dark design
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun MainBottomBar(
    selectedTab: MainTab,
    onTabSelected: (MainTab) -> Unit,
    friendBadge: Int = 0
) {
    Column {
        // Top divider
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.5.dp)
                .background(NavBorder)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(NavBg)
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .padding(bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MainTab.items.forEach { item ->
                val isSelected = selectedTab == item

                val iconScale by animateFloatAsState(
                    targetValue = if (isSelected) 1.15f else 1f,
                    animationSpec = spring(
                        dampingRatio = 0.6f,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "iconScale_${item.javaClass.simpleName}"
                )

                val bgAlpha by animateFloatAsState(
                    targetValue = if (isSelected) 1f else 0f,
                    animationSpec = spring(
                        dampingRatio = 0.8f,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "bgAlpha_${item.javaClass.simpleName}"
                )

                val iconColor by animateColorAsState(
                    targetValue = if (isSelected) GoldAccent else TextMuted,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "iconColor_${item.javaClass.simpleName}"
                )

                val labelColor by animateColorAsState(
                    targetValue = if (isSelected) GoldLight else TextMuted,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "labelColor_${item.javaClass.simpleName}"
                )

                val indicatorWidth by animateDpAsState(
                    targetValue = if (isSelected) 32.dp else 0.dp,
                    animationSpec = spring(
                        dampingRatio = 0.6f,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "indicator_${item.javaClass.simpleName}"
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onTabSelected(item) }
                        .padding(vertical = 6.dp)
                ) {
                    // Icon with optional badge
                    Box(contentAlignment = Alignment.Center) {
                        // Background pill
                        Box(
                            modifier = Modifier
                                .width(56.dp)
                                .height(32.dp)
                                .background(
                                    GoldAccent.copy(alpha = 0.12f * bgAlpha),
                                    RoundedCornerShape(12.dp)
                                )
                        )
                        // Icon
                        Icon(
                            imageVector = if (isSelected) item.icon else item.iconOutlined,
                            contentDescription = stringResource(item.labelResId),
                            tint = iconColor,
                            modifier = Modifier
                                .size(22.dp)
                                .scale(iconScale)
                        )
                        // Badge (friends tab only)
                        if (item is MainTab.Friends && friendBadge > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 8.dp, y = (-2).dp)
                                    .size(16.dp)
                                    .background(BadgeRed, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    if (friendBadge > 9) "9+" else "$friendBadge",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    // Label
                    Text(
                        text = stringResource(item.labelResId),
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = labelColor,
                        letterSpacing = 0.2.sp
                    )

                    // Bottom indicator
                    Box(
                        modifier = Modifier
                            .width(indicatorWidth)
                            .height(2.5.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(
                                if (isSelected) GoldAccent else Color.Transparent
                            )
                    )
                }
            }
        }
    }
}
