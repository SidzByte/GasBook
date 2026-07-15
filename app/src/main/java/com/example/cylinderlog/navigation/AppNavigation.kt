package com.example.cylinderlog.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.cylinderlog.appui.screens.AddEntryScreen
import com.example.cylinderlog.appui.screens.DashboardScreen
import com.example.cylinderlog.appui.screens.HomeScreen
import com.example.cylinderlog.appui.screens.LoginScreen
import com.example.cylinderlog.appui.screens.ReceiptViewModel
import com.example.cylinderlog.data.ReceiptType
import com.example.cylinderlog.utils.AnalyticsHelper
import com.google.firebase.auth.ktx.auth
import com.google.firebase.ktx.Firebase


@Composable
fun AppNavigation(navController: NavHostController) {

    val receiptViewModel: ReceiptViewModel = viewModel()
    val receiptList by receiptViewModel.receiptList.collectAsState()

    // Check if user is logged in. If not, start at Login.
    val currentUser = Firebase.auth.currentUser
    val startDestination = if (currentUser == null) Screen.Login.route else Screen.Dashboard.route

    DisposableEffect(navController) {
        val listener = NavController.OnDestinationChangedListener { _, destination, _ ->
            destination.route?.let { route ->
                AnalyticsHelper.logScreenView(route.substringBefore("/"))
            }
        }
        navController.addOnDestinationChangedListener(listener)
        onDispose {
            navController.removeOnDestinationChangedListener(listener)
        }
    }

    // NavHost is the "controller" that swaps the screens.
    NavHost(navController = navController, startDestination = startDestination) {

        // 0. Login Screen
        composable(route = Screen.Login.route) {
            LoginScreen(
                onLoginSuccess = {
                    // When login works, go to Dashboard and clear the backstack
                    // so the user can't "back" into the login screen.
                    navController.navigate(Screen.Dashboard.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                }
            )
        }

        // 1. Dashboard Screen
        composable(route = Screen.Dashboard.route) {
            DashboardScreen(
                onNavigateToList = { type ->
                    // Navigate to Home, passing the TYPE (ConsumerId or PhoneNumber)
                    navController.navigate(Screen.Home.createRoute(type.name))
                }
            )
        }


        // 2. Home Screen (The List)
        composable(
            route = Screen.Home.route,
            arguments = listOf(navArgument("type") { type = NavType.StringType })
        ) { backStackEntry ->
            // Extract the "type" passed from the Dashboard
            val typeString = backStackEntry.arguments?.getString("type") ?: ReceiptType.ConsumerId.name
            val currentType = ReceiptType.valueOf(typeString)

            // Filter the list based on the type!
            val filteredList = receiptList.filter { it.type == currentType }

            HomeScreen(
                receipts = filteredList,
                onUpdateReceipt = { receiptViewModel.updateReceipt(it) },
                onToggleCompleted = { receiptViewModel.toggleReceiptCompleted(it) },
                // Pass the type so we know what kind of entry to add
                currentType = currentType,
                onAddClick = {
                    // Navigate to AddEntry with the CURRENT type
                    navController.navigate(Screen.AddEntry.createRoute(currentType.name))
                }
            )
        }

        // 3. Add Entry
        composable(
            route = Screen.AddEntry.route,
            arguments = listOf(navArgument("type") { type = NavType.StringType })
        ) { backStackEntry ->
            val typeString = backStackEntry.arguments?.getString("type") ?: ReceiptType.ConsumerId.name
            val currentType = ReceiptType.valueOf(typeString)

            // --- NEW: Determine the hint text based on type ---
            val hintText = if (currentType == ReceiptType.ConsumerId) {
                "Paste: ConsumerID Name (e.g. '1234 Rahul')"
            } else {
                "Paste: Name PhoneNumber (e.g. 'Rahul 9876543210')"
            }

            AddEntryScreen(
                hintText = hintText,
                receiptType = currentType,
                onSave = { rawText, status, source, remark, date ->
                    receiptViewModel.addReceipts(rawText, status, source, currentType, remark, date)
                    navController.popBackStack()
                }
            )
        }
    }
}
