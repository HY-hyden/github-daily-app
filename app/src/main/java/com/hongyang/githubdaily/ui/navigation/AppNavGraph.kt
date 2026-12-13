package com.hongyang.githubdaily.ui.navigation

import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.hongyang.githubdaily.ui.home.HomeScreen

object Routes {
    const val HOME = "home"
    const val DETAIL = "detail/{id}"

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
        composable(Routes.DETAIL) { backStackEntry ->
            val projectId = backStackEntry.arguments
                ?.getString("id")
                ?.let { Uri.decode(it) }
                .orEmpty()
            DetailPlaceholderScreen(
                projectId = projectId,
                onBack = { navController.popBackStack() },
            )
        }
    }
}

/**
 * Minimal destination for Task 5. The full detail page (all spec sections and
 * bottom actions) is owned by Task 6 and will replace this placeholder.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DetailPlaceholderScreen(projectId: String, onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "项目详情") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "详情页占位\n$projectId",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
        }
    }
}
