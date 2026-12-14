package com.hongyang.githubdaily.ui.navigation

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hongyang.githubdaily.ui.detail.DetailScreen
import com.hongyang.githubdaily.ui.favorites.FavoritesScreen
import com.hongyang.githubdaily.ui.history.HistoryDateScreen
import com.hongyang.githubdaily.ui.history.HistoryScreen
import com.hongyang.githubdaily.ui.home.HomeScreen
import com.hongyang.githubdaily.ui.settings.SettingsScreen
import com.hongyang.githubdaily.ui.notes.NoteEditScreen
import com.hongyang.githubdaily.ui.notes.NotesScreen
import com.hongyang.githubdaily.ui.selection.SelectionPreviewScreen
import com.hongyang.githubdaily.ui.selection.SelectionViewModel

object Routes {
    const val HOME = "home"
    const val HISTORY = "history"
    const val HISTORY_DATE = "history/{date}"
    const val FAVORITES = "favorites"
    const val MY = "my"
    const val NOTES = "notes"
    const val SELECTION = "selection"
    const val DETAIL = "detail/{projectId}"
    const val NOTE_EDIT = "note/{projectId}"

    fun historyDate(date: String): String = "history/${Uri.encode(date)}"

    fun detail(projectId: String): String = "detail/${Uri.encode(projectId)}"
    fun note(projectId: String): String = "note/${Uri.encode(projectId)}"
}

internal data class TopLevelDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

internal val TopLevelDestinations = listOf(
    TopLevelDestination(Routes.HOME, "热榜", Icons.Filled.Home),
    TopLevelDestination(Routes.HISTORY, "历史", Icons.Filled.History),
    TopLevelDestination(Routes.FAVORITES, "收藏", Icons.Filled.Favorite),
    TopLevelDestination(Routes.NOTES, "笔记", Icons.Filled.EditNote),
    TopLevelDestination(Routes.MY, "我的", Icons.Filled.Person),
)

@Composable
fun AppNavGraph(
    navController: NavHostController = rememberNavController(),
    selectionViewModel: SelectionViewModel = hiltViewModel(),
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val selection by selectionViewModel.uiState.collectAsStateWithLifecycle()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = TopLevelDestinations.any { it.route == currentRoute }
    val showSelectionBar = selection.projects.isNotEmpty() &&
        currentRoute != Routes.SELECTION &&
        (showBottomBar || currentRoute == Routes.HISTORY_DATE)

    Scaffold(
        bottomBar = {
            if (showSelectionBar || showBottomBar) {
                Column {
                    if (showSelectionBar) {
                        GlobalSelectionBar(
                            selectedCount = selection.projects.size,
                            onClear = selectionViewModel::clear,
                            onOpenSelection = { navController.navigate(Routes.SELECTION) },
                        )
                    }
                    if (showBottomBar) {
                        AppBottomBar(
                            currentRoute = currentRoute,
                            onNavigate = { route -> navController.navigateTopLevel(route) },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    onProjectClick = { projectId -> navController.navigate(Routes.detail(projectId)) },
                    onSearchClick = { navController.navigateTopLevel(Routes.HISTORY) },
                )
            }
            composable(Routes.HISTORY) {
                HistoryScreen(
                    onProjectClick = { projectId -> navController.navigate(Routes.detail(projectId)) },
                    onOpenDate = { date -> navController.navigate(Routes.historyDate(date)) },
                )
            }
            composable(
                route = Routes.HISTORY_DATE,
                arguments = listOf(navArgument("date") { type = NavType.StringType }),
            ) { entry ->
                val date = entry.arguments?.getString("date").orEmpty()
                HistoryDateScreen(
                    onBack = { navController.popBackStack() },
                    onProjectClick = { projectId -> navController.navigate(Routes.detail(projectId)) },
                )
            }
            composable(Routes.FAVORITES) {
                FavoritesScreen(
                    onProjectClick = { projectId -> navController.navigate(Routes.detail(projectId)) },
                    onOpenNotes = { navController.navigateTopLevel(Routes.NOTES) },
                )
            }
            composable(Routes.MY) {
                SettingsScreen()
            }
            composable(Routes.SELECTION) {
                SelectionPreviewScreen(
                    onBack = { navController.popBackStack() },
                )
            }
            composable(Routes.NOTES) {
                NotesScreen(
                    onProjectClick = { projectId -> navController.navigate(Routes.detail(projectId)) },
                    onEditNote = { fullName -> navController.navigate(Routes.note(fullName)) },
                )
            }
            composable(
                route = Routes.DETAIL,
                arguments = listOf(navArgument("projectId") { type = NavType.StringType }),
            ) { entry ->
                val projectId = entry.arguments
                    ?.getString("projectId")
                    ?.let(Uri::decode)
                    .orEmpty()
                DetailScreen(
                    projectId = projectId,
                    onBack = { navController.popBackStack() },
                    onWriteNoteClick = { fullName -> navController.navigate(Routes.note(fullName)) },
                )
            }
            composable(
                route = Routes.NOTE_EDIT,
                arguments = listOf(navArgument("projectId") { type = NavType.StringType }),
            ) {
                NoteEditScreen(
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}

@Composable
internal fun GlobalSelectionBar(
    selectedCount: Int,
    onClear: () -> Unit,
    onOpenSelection: () -> Unit,
) {
    Surface(tonalElevation = 3.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        ) {
            Text(
                text = "已选 $selectedCount 项",
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onClear) { Text("清空") }
            FilledTonalButton(onClick = onOpenSelection) { Text("生成提示词") }
        }
    }
}

@Composable
internal fun AppBottomBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
) {
    Column {
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
        ) {
            TopLevelDestinations.forEach { destination ->
                NavigationBarItem(
                    selected = currentRoute == destination.route,
                    onClick = { onNavigate(destination.route) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                    icon = {
                        Icon(
                            imageVector = destination.icon,
                            contentDescription = destination.label,
                        )
                    },
                    label = { Text(destination.label) },
                    modifier = Modifier.testTag("bottom_${destination.route}"),
                )
            }
        }
    }
}

private fun NavHostController.navigateTopLevel(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}
