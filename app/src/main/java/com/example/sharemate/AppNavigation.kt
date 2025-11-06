// AppNavigation.kt
import android.widget.Toast
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Workspaces
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.example.sharemate.data.currency.api.CurrencyViewModel
import com.example.sharemate.data.viewmodel.ExpenseViewModel
import com.example.sharemate.screens.AddMembersScreen
import com.example.sharemate.screens.SettlementScreen
import com.example.sharemate.screens.SpaceDetailsScreen

import com.example.sharemate.screens.SpaceListScreen
import androidx.compose.material.icons.filled.*


@Suppress("UNUSED_PARAMETER")
@Composable
fun AppNavigation(viewModel: ExpenseViewModel) {
    val currencyViewModel: CurrencyViewModel = viewModel()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ""
    val currentSpaceId = viewModel.currentSpaceId.collectAsState().value
    val currentSpaceName = viewModel.currentSpaceName.collectAsState().value  // ✅ Add .value
    val context = LocalContext.current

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
                                                popUpTo(navController.graph.startDestinationId) { saveState = true }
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
                                                popUpTo(navController.graph.startDestinationId) { saveState = true }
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
                                                popUpTo(navController.graph.startDestinationId) { saveState = true }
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
        NavHost(navController = navController, startDestination = "space_list") {
            composable("space_list") {
                SpaceListScreen(
                    viewModel = viewModel,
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
                        navController.navigate("add_members/$spaceId/$spaceName/$numberOfPeople") {
                            popUpTo("create_space") { inclusive = true }
                        }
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
