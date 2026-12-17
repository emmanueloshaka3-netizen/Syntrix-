package com.syntrix.ui

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.syntrix.ui.home.HomeScreen
import com.syntrix.ui.settings.SettingsScreen
import com.syntrix.ui.workshop.WorkshopScreen

private object Routes {
    const val HOME = "home"
    const val SETTINGS = "settings"
    const val WORKSHOP = "workshop/{projectId}"
    fun workshop(projectId: String) = "workshop/$projectId"
}

@Composable
fun SyntrixNavHost() {
    val nav = rememberNavController()
    NavHost(navController = nav, startDestination = Routes.HOME) {
        composable(Routes.HOME) {
            HomeScreen(
                onOpenWorkshop = { nav.navigate(Routes.workshop(it)) },
                onOpenSettings = { nav.navigate(Routes.SETTINGS) },
            )
        }
        composable(
            Routes.WORKSHOP,
            arguments = listOf(navArgument("projectId") { type = NavType.StringType }),
        ) { entry ->
            val id = entry.arguments?.getString("projectId")
            if (id != null) WorkshopScreen(projectId = id, onBack = { nav.popBackStack() })
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(onBack = { nav.popBackStack() })
        }
    }
}
