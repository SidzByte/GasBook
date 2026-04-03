package com.example.cylinderlog.navigation

// Best Practice #2: Using a sealed class for routes.
// This prevents simple-but-common typo bugs, like writing "homescreen"
// instead of "home_screen". The compiler will now catch those errors!
sealed class Screen(val route: String){

    object Login : Screen("login")
    object Home: Screen ("home_screen/{type}"){
        fun createRoute(type: String) = "home_screen/$type"
    }
    object AddEntry : Screen("add_entry_screen/{type}") { // <-- UPDATED
        fun createRoute(type: String) = "add_entry_screen/$type"
    }

    object Dashboard : Screen("dashboard_screen")
}