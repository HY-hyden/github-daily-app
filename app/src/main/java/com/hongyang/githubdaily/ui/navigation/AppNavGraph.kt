package com.hongyang.githubdaily.ui.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.hongyang.githubdaily.ui.detail.DetailScreen
import com.hongyang.githubdaily.ui.home.HomeScreen

object Routes {
    const val HOME = "home"
    const val DETAIL = "detail/{projectId}"

    fun detail(projectId: String): String = "detail/${Uri.encode(projectId)}"
}

@Composable
fun AppNavGraph(navController: NavHostController = rememberNavController()) {
    NavHost(navController = navController, startDestination = Routes.HOME) {
        composable(Routes.HOME) {
            HomeScreen(
                onProjectClick = { projectId ->
                    navController.navigate(Routes.detail(projectId))
                },
                onSearchClick = {
                    // Cross-snapshot search arrives with history in Task 7.
                },
            )
        }
        composable(
            route = Routes.DETAIL,
            arguments = listOf(
                navArgument("projectId") { type = NavType.StringType },
            ),
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments
                ?.getString("projectId")
                ?.let(Uri::decode)
                .orEmpty()
            DetailScreen(
                projectId = projectId,
                onBack = { navController.popBackStack() },
                // Task 7 supplies persistence-backed favorite and note callbacks.
                onFavoriteClick = null,
                onWriteNoteClick = null,
            )
        }
    }
}
