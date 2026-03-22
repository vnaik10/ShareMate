// AppNavigation.kt
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.example.sharemate.data.currency.api.CurrencyViewModel
import com.example.sharemate.data.viewmodel.AuthViewModel
import com.example.sharemate.data.viewmodel.ExpenseViewModel
import com.example.sharemate.screens.AddMembersScreen
import com.example.sharemate.screens.SettlementScreen
import com.example.sharemate.screens.SignUpScreen
import com.example.sharemate.screens.SpaceDetailsScreen
import com.example.sharemate.screens.SpaceListScreen
import com.example.sharemate.screens.UsernameSetupScreen
import androidx.compose.material.icons.filled.*
import com.example.sharemate.screens.MemberDetailScreen
import com.example.sharemate.ui.theme.BackgroundDark

@Suppress("UNUSED_PARAMETER")
@Composable
fun AppNavigation(
    viewModel: ExpenseViewModel,
    authViewModel: AuthViewModel,
    importUri: android.net.Uri? = null
) {
    val currencyViewModel: CurrencyViewModel = viewModel()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ""
    val currentSpaceId = viewModel.currentSpaceId.collectAsState().value
    val currentSpaceName = viewModel.currentSpaceName.collectAsState().value
    val context = LocalContext.current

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
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        return
    }

    // Determine start destination based on auth state
    val startDestination = when {
        !isSignedIn -> "signup"
        !hasUsername -> "username_setup"
        else -> "space_list"
    }

    Scaffold(
        bottomBar = {
            // ✅ Show bottom bar on Home, Details, and Settlement screens
            val showBottomBar = currentRoute.startsWith("home/") ||
                    currentRoute.startsWith("settlement/") ||
                    currentRoute.startsWith("details/")

            if (showBottomBar) {
                NavigationBar {
                    BottomNavItem.items.forEach { item ->
                        NavigationBarItem(
                            selected = when (item) {
                                is BottomNavItem.Spaces -> currentRoute.startsWith("home/")
                                is BottomNavItem.Settlement -> currentRoute.startsWith("settlement/")
                                is BottomNavItem.Details -> currentRoute.startsWith("details/")
                            },
                            onClick = {
                                when (item) {
                                    is BottomNavItem.Spaces -> {
                                        if (currentSpaceId != null && currentSpaceId > 0L) {
                                            navController.navigate("home/$currentSpaceId/$currentSpaceName") {
                                                popUpTo("space_list") { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        } else {
                                            Toast.makeText(context, "Please select a space first", Toast.LENGTH_SHORT).show()
                                        }
                                    }

                                    is BottomNavItem.Settlement -> {
                                        if (currentSpaceId != null && currentSpaceId > 0L) {
                                            navController.navigate("settlement/$currentSpaceId") {
                                                popUpTo("space_list") { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        } else {
                                            Toast.makeText(context, "Please select a space first", Toast.LENGTH_SHORT).show()
                                        }
                                    }

                                    is BottomNavItem.Details -> {
                                        if (currentSpaceId != null && currentSpaceId > 0L) {
                                            navController.navigate("details/$currentSpaceId") {
                                                popUpTo("space_list") { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        } else {
                                            Toast.makeText(context, "Please select a space first", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            },
                            icon = { Icon(item.icon, item.label) },
                            label = { Text(item.label) }
                        )
                    }
                }
            }
        }
    ) { _ ->
        NavHost(navController = navController, startDestination = startDestination) {
            // ==================== SIGNUP ROUTE ====================
            composable("signup") {
                SignUpScreen(
                    authViewModel = authViewModel,
                    onSignInSuccess = {
                        // After sign-in, check if user has username
                        val destination = if (authViewModel.hasUsername.value) "space_list" else "username_setup"
                        navController.navigate(destination) {
                            popUpTo("signup") { inclusive = true }
                        }
                    }
                )
            }

            // ==================== USERNAME SETUP ROUTE ====================
            composable("username_setup") {
                UsernameSetupScreen(
                    authViewModel = authViewModel,
                    onUsernameSet = {
                        navController.navigate("space_list") {
                            popUpTo("username_setup") { inclusive = true }
                        }
                    }
                )
            }

            composable("space_list") {
                SpaceListScreen(
                    viewModel = viewModel,
                    importUri = importUri,
                    onSpaceClick = { spaceId, spaceName ->
                        viewModel.setCurrentSpace(spaceId)
                        navController.navigate("home/$spaceId/$spaceName")
                    },
                    onCreateSpace = { navController.navigate("create_space") }
                )
            }

            composable("create_space") {
                CreateSpaceScreen(
                    viewModel = viewModel,
                    currencyViewModel = currencyViewModel,
                    onNext = { spaceId, spaceName, numberOfPeople ->
                        navController.navigate("add_members/$spaceId/$spaceName/$numberOfPeople")
                    },
                    onBackClick = { navController.navigateUp() }
                )
            }

            composable(
                route = "add_members/{spaceId}/{spaceName}/{numberOfPeople}",
                arguments = listOf(
                    navArgument("spaceId") { type = NavType.LongType },
                    navArgument("spaceName") { type = NavType.StringType },
                    navArgument("numberOfPeople") { type = NavType.IntType }
                )
            ) { backStackEntry ->
                val spaceId = backStackEntry.arguments?.getLong("spaceId") ?: 0L
                val spaceName = backStackEntry.arguments?.getString("spaceName") ?: ""
                val numberOfPeople = backStackEntry.arguments?.getInt("numberOfPeople") ?: 0

                AddMembersScreen(
                    viewModel = viewModel,
                    spaceId = spaceId,
                    spaceName = spaceName,
                    numberOfPeople = numberOfPeople,
                    onFinish = { finishedSpaceId ->
                        viewModel.setCurrentSpace(finishedSpaceId)
                        navController.navigate("home/$finishedSpaceId/$spaceName") {
                            popUpTo("space_list") { inclusive = true }
                        }
                    },
                    onBackClick = { navController.navigateUp() }
                )
            }

            composable(
                route = "home/{spaceId}/{spaceName}",
                arguments = listOf(
                    navArgument("spaceId") { type = NavType.LongType },
                    navArgument("spaceName") { type = NavType.StringType }
                )
            ) { backStackEntry ->
                val spaceId = backStackEntry.arguments?.getLong("spaceId") ?: 0L
                val spaceName = backStackEntry.arguments?.getString("spaceName") ?: ""

                HomeScreen(
                    viewModel = viewModel,
                    spaceId = spaceId,
                    spaceName = spaceName,
                    onMemberClick = { memberId, memberName ->
                        navController.navigate("member/$spaceId/$memberId/$memberName")
                    },
                    onBackClick = { navController.navigateUp() }
                )
            }

            composable(
                route = "member/{spaceId}/{memberId}/{memberName}",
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

            // ✅ Space Details Route
            composable(
                route = "details/{spaceId}",
                arguments = listOf(navArgument("spaceId") { type = NavType.LongType })
            ) { backStackEntry ->
                val spaceId = backStackEntry.arguments?.getLong("spaceId") ?: 0L
                SpaceDetailsScreen(
                    viewModel = viewModel,
                    spaceId = spaceId,
                    onBackClick = { navController.navigateUp() },
                    onEditSpace = { navController.navigate("edit_space/$spaceId") }
                )
            }

            composable(
                route = "settlement/{spaceId}",
                arguments = listOf(navArgument("spaceId") { type = NavType.LongType })
            ) { backStackEntry ->
                val spaceId = backStackEntry.arguments?.getLong("spaceId") ?: 0L
                SettlementScreen(
                    viewModel = viewModel,
                    spaceId = spaceId,
                    onBackClick = { navController.navigateUp() }
                )
            }

            // ✅ Edit Space Route
            composable(
                route = "edit_space/{spaceId}",
                arguments = listOf(navArgument("spaceId") { type = NavType.LongType })
            ) { backStackEntry ->
                val spaceId = backStackEntry.arguments?.getLong("spaceId") ?: 0L
                CreateSpaceScreen(
                    viewModel = viewModel,
                    currencyViewModel = currencyViewModel,
                    onNext = { _, _, _ -> }, // Not used in edit mode
                    onBackClick = { navController.navigateUp() },
                    spaceId = spaceId
                )
            }
        }
    }
}

// ✅ FIXED: Bottom Navigation Items
sealed class BottomNavItem(val label: String, val icon: ImageVector) {
    object Spaces : BottomNavItem("Home", Icons.Filled.Home)
    object Details : BottomNavItem("Details", Icons.Filled.Info)
    object Settlement : BottomNavItem("Settlement", Icons.Filled.Receipt)

    companion object {
        val items = listOf(Spaces, Settlement, Details)
    }
}
