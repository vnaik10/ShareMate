package com.example.sharemate// AppNavigation.kt

import com.example.sharemate.auth.LoginScreen
import android.net.Uri
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import androidx.navigation.navigation
import com.example.sharemate.data.currency.api.CurrencyViewModel
import com.example.sharemate.data.viewmodel.AuthViewModel
import com.example.sharemate.data.viewmodel.BalanceViewModel
import com.example.sharemate.data.viewmodel.ExpenseViewModel
import com.example.sharemate.data.viewmodel.NotificationViewModel
import com.example.sharemate.screens.profile.notification.NotificationCenterScreen
import com.example.sharemate.screens.profile.notification.NotificationSettingsScreen
import com.example.sharemate.screens.profile.BalanceScreen
import com.example.sharemate.screens.space.CreateSpaceScreen
import com.example.sharemate.screens.MainShell
import com.example.sharemate.screens.auth.UsernameSetupScreen
import com.example.sharemate.screens.member.MemberDetailScreen
import com.example.sharemate.screens.space.SpaceScreen
import com.example.sharemate.data.viewmodel.FriendViewModel
import com.example.sharemate.data.viewmodel.SpaceInvitationViewModel
import com.example.sharemate.ui.theme.BackgroundDark
import com.example.sharemate.ui.components.LottieLoading
import com.example.sharemate.ui.components.LocalToastController
import com.example.sharemate.ui.components.ToastType
import kotlinx.coroutines.launch
object Routes {
    const val AUTH_GRAPH = "auth_graph"
    const val MAIN_GRAPH = "main_graph"
    const val SIGN_UP = "signup"
    const val USERNAME_SETUP = "username_setup"
    const val MAIN_SHELL = "main_shell"
    const val SPACE_LIST = "space_list" // kept for backward compat
    const val PROFILE = "profile"
    const val ACCOUNT = "account"
    const val MY_BALANCE = "my_balance"
    const val LEGAL = "legal"
    const val GENERAL_SETTINGS = "general_settings"
    const val NOTIFICATIONS = "notifications"
    const val NOTIFICATION_SETTINGS = "notification_settings"
    const val FRIENDS = "friends"

    const val CREATE_SPACE = "create_space"

    const val SPACE_SCREEN = "space_screen/{spaceId}/{spaceName}"
    const val MEMBER_DETAIL = "member/{spaceId}/{memberId}/{memberName}"
    const val EDIT_SPACE = "edit_space/{spaceId}"

    fun spaceScreen(spaceId: Long, spaceName: String) = "space_screen/$spaceId/$spaceName"
    fun memberDetail(spaceId: Long, memberId: Long, memberName: String) = "member/$spaceId/$memberId/$memberName"
    fun editSpace(spaceId: Long) = "edit_space/$spaceId"
}

@Composable
fun AppNavigation(
    viewModel: ExpenseViewModel,
    authViewModel: AuthViewModel,
    importUri: Uri? = null
) {
    val currencyViewModel: CurrencyViewModel = androidx.hilt.navigation.compose.hiltViewModel()
    val balanceViewModel: BalanceViewModel = androidx.hilt.navigation.compose.hiltViewModel()
    val notificationViewModel: NotificationViewModel = androidx.hilt.navigation.compose.hiltViewModel()
    val friendViewModel: FriendViewModel = androidx.hilt.navigation.compose.hiltViewModel()
    val spaceInvitationViewModel: SpaceInvitationViewModel = androidx.hilt.navigation.compose.hiltViewModel()
    val navController = rememberNavController()
    val toastController = LocalToastController.current
    val coroutineScope = rememberCoroutineScope()

    // Notification state (shared across screens)
    val notifications by notificationViewModel.notifications.collectAsStateWithLifecycle()
    val unreadCount by notificationViewModel.unreadCount.collectAsStateWithLifecycle()

    // --- Auth state for determining start destination ---
    val isSignedIn by authViewModel.isSignedIn.collectAsState()
    val hasUsername by authViewModel.hasUsername.collectAsState()
    val isAuthLoading by authViewModel.isLoading.collectAsState()

    // Show loading while checking auth state
    if (isAuthLoading) {
        Box(
            modifier = Modifier.fillMaxSize().background(BackgroundDark),
            contentAlignment = Alignment.Center
        ) {
            LottieLoading(useOverlay = false)
        }
        return
    }

    // Determine graph start destination based on auth state
    val startGraph = if (isSignedIn && hasUsername) Routes.MAIN_GRAPH else Routes.AUTH_GRAPH

    NavHost(
        navController = navController,
        startDestination = startGraph,
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { ExitTransition.None }
    ) {
        // ==================== AUTH GRAPH ====================
        navigation(
            startDestination = Routes.SIGN_UP,
            route = Routes.AUTH_GRAPH
        ) {
            composable(Routes.SIGN_UP) {
                LoginScreen(
                    authViewModel = authViewModel,
                    onSignInSuccess = {
                        val dest = if (authViewModel.hasUsername.value) Routes.MAIN_GRAPH else Routes.USERNAME_SETUP
                        navController.navigate(dest) {
                            popUpTo(Routes.AUTH_GRAPH) { inclusive = true }
                        }
                    }
                )
            }

            composable(Routes.USERNAME_SETUP) {
                UsernameSetupScreen(
                    authViewModel = authViewModel,
                    onUsernameSet = {
                        navController.navigate(Routes.MAIN_GRAPH) {
                            popUpTo(Routes.AUTH_GRAPH) { inclusive = true }
                        }
                    }
                )
            }
        }

        // ==================== MAIN GRAPH ====================
        navigation(
            startDestination = Routes.MAIN_SHELL,
            route = Routes.MAIN_GRAPH
        ) {
            composable(Routes.MAIN_SHELL) {
                MainShell(
                    viewModel = viewModel,
                    authViewModel = authViewModel,
                    friendViewModel = friendViewModel,
                    balanceViewModel = balanceViewModel,
                    spaceInvitationViewModel = spaceInvitationViewModel,
                    importUri = importUri,
                    unreadNotificationCount = unreadCount,
                    onSpaceClick = { spaceId, spaceName ->
                        viewModel.setCurrentSpace(spaceId)
                        navController.navigate(Routes.spaceScreen(spaceId, spaceName))
                    },
                    onCreateSpace = { navController.navigate(Routes.CREATE_SPACE) },
                    onNotificationsClick = { navController.navigate(Routes.NOTIFICATIONS) },
                    onBalanceClick = { navController.navigate(Routes.MY_BALANCE) },
                    onPrivacyClick = { navController.navigate(Routes.LEGAL) },
                    onAccountClick = { navController.navigate(Routes.ACCOUNT) },
                    onGeneralSettingsClick = { navController.navigate(Routes.GENERAL_SETTINGS) },
                    onNotificationSettingsClick = { navController.navigate(Routes.NOTIFICATION_SETTINGS) }
                )
            }

            composable(Routes.MY_BALANCE) {
                BalanceScreen(
                    viewModel = balanceViewModel,
                    onBackClick = { navController.navigateUp() }
                )
            }

            composable(Routes.ACCOUNT) {
                com.example.sharemate.screens.profile.account.AccountPage(
                    onBackClick = { navController.navigateUp() },
                    loginMethod = authViewModel.loginProvider,
                    onSignOut = { 
                        authViewModel.signOut()
                    },
                )
            }

            composable(Routes.GENERAL_SETTINGS) {
                com.example.sharemate.screens.profile.account.GeneralSettingsPage(
                    onBackClick = { navController.navigateUp() }
                )
            }

            composable(Routes.LEGAL) {
                com.example.sharemate.auth.LegalScreen(
                    onBack = { navController.navigateUp() }
                )
            }

            composable(Routes.NOTIFICATIONS) {
                NotificationCenterScreen(
                    notifications = notifications,
                    spaceInvitationViewModel = spaceInvitationViewModel,
                    friendViewModel = friendViewModel,
                    unreadCount = unreadCount,
                    onBackClick = { navController.navigateUp() },
                    onMarkAsRead = { notificationViewModel.markAsRead(it) },
                    onMarkAllAsRead = { notificationViewModel.markAllAsRead() },
                    onDelete = { notificationViewModel.deleteNotification(it) },
                    onClearAll = { notificationViewModel.clearAll() },
                    onNotificationClick = { notification ->
                        // Deep link to the space if spaceId is available
                        if (notification.spaceId != 0L) {
                            coroutineScope.launch {
                                val isMember = viewModel.isCurrentUserMemberOfSpace(notification.spaceId)
                                if (isMember) {
                                    navController.navigate(
                                        Routes.spaceScreen(notification.spaceId, notification.spaceName)
                                    ) {
                                        popUpTo(Routes.NOTIFICATIONS) { inclusive = true }
                                    }
                                } else {
                                    toastController.show(
                                        message = "You are no longer a member of this space",
                                        type = ToastType.ERROR
                                    )
                                }
                            }
                        }
                    }
                )
            }

            composable(Routes.NOTIFICATION_SETTINGS) {
                NotificationSettingsScreen(
                    onBackClick = { navController.navigateUp() }
                )
            }

            composable(Routes.CREATE_SPACE) {
                CreateSpaceScreen(
                    viewModel = viewModel,
                    currencyViewModel = currencyViewModel,
                    onNext = { spaceId, spaceName ->
                        navController.navigate(Routes.spaceScreen(spaceId, spaceName)) {
                            popUpTo(Routes.CREATE_SPACE) { inclusive = true }
                        }
                    },
                    onBackClick = { navController.navigateUp() }
                )
            }

            composable(
                route = Routes.SPACE_SCREEN,
                arguments = listOf(
                    navArgument("spaceId") { type = NavType.LongType },
                    navArgument("spaceName") { type = NavType.StringType }
                ),
                deepLinks = listOf(
                    navDeepLink { uriPattern = "sharemate://space/{spaceId}/{spaceName}" }
                )
            ) { backStackEntry ->
                val spaceId = backStackEntry.arguments?.getLong("spaceId") ?: 0L
                val spaceName = backStackEntry.arguments?.getString("spaceName") ?: ""

                // Centralized Space Wrapper maintaining state across Bottom Tabs
                SpaceScreen(
                    viewModel = viewModel,
                    authViewModel = authViewModel,
                    friendViewModel = friendViewModel,
                    spaceInvitationViewModel = spaceInvitationViewModel,
                    spaceId = spaceId,
                    spaceName = spaceName,
                    onMemberClick = { memberId, memberName ->
                        navController.navigate(Routes.memberDetail(spaceId, memberId, memberName))
                    },
                    onEditSpace = { id ->
                        navController.navigate(Routes.editSpace(id))
                    },
                    onBackClick = { navController.navigateUp() }
                )
            }

            composable(
                route = Routes.MEMBER_DETAIL,
                arguments = listOf(
                    navArgument("spaceId") { type = NavType.LongType },
                    navArgument("memberId") { type = NavType.LongType },
                    navArgument("memberName") { type = NavType.StringType }
                )
            ) { backStackEntry ->
                val spaceId = backStackEntry.arguments?.getLong("spaceId") ?: 0L
                val memberId = backStackEntry.arguments?.getLong("memberId") ?: 0L
                val memberName = backStackEntry.arguments?.getString("memberName") ?: ""

                MemberDetailScreen(
                    viewModel = viewModel,
                    spaceId = spaceId,
                    memberId = memberId,
                    memberName = memberName,
                    onBackClick = { navController.navigateUp() }
                )
            }

            composable(
                route = Routes.EDIT_SPACE,
                arguments = listOf(navArgument("spaceId") { type = NavType.LongType })
            ) { backStackEntry ->
                val spaceId = backStackEntry.arguments?.getLong("spaceId") ?: 0L
                CreateSpaceScreen(
                    viewModel = viewModel,
                    currencyViewModel = currencyViewModel,
                    onNext = { _: Long, _: String -> },
                    onBackClick = { navController.navigateUp() },
                    spaceId = spaceId
                )
            }
        }
    }
}
