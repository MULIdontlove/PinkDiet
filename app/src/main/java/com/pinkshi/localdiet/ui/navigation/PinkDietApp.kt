package com.pinkshi.localdiet.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.pinkshi.localdiet.data.model.MealType
import com.pinkshi.localdiet.ui.AppState
import com.pinkshi.localdiet.ui.AppViewModel
import com.pinkshi.localdiet.ui.screens.AddMealScreen
import com.pinkshi.localdiet.ui.screens.GuideScreen
import com.pinkshi.localdiet.ui.screens.HistoryScreen
import com.pinkshi.localdiet.ui.screens.ProfileScreen
import com.pinkshi.localdiet.ui.screens.TodayScreen

private data class BottomItem(val route: String, val label: String, val icon: ImageVector)

@Composable
fun PinkDietApp(viewModel: AppViewModel) {
    val navController = rememberNavController()
    val state by viewModel.state.collectAsState()
    val message by viewModel.message.collectAsState()
    val undoEvent by viewModel.undoEvent.collectAsState()
    val selectedDay by viewModel.selectedDay.collectAsState()
    val today by viewModel.today.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route.orEmpty()

    LaunchedEffect(message, undoEvent) {
        message?.let { msg ->
            val result = if (undoEvent != null) {
                snackbarHostState.showSnackbar(
                    message = msg,
                    actionLabel = "撤销",
                    duration = SnackbarDuration.Long
                )
            } else {
                snackbarHostState.showSnackbar(msg)
            }
            if (result == SnackbarResult.ActionPerformed && undoEvent != null) {
                viewModel.undoDelete()
            }
            viewModel.consumeUndoEvent()
            viewModel.clearMessage()
        }
    }

    val items = listOf(
        BottomItem("today", "今日手账", Icons.Default.AutoStories),
        BottomItem("add/LUNCH", "记一餐", Icons.Default.Restaurant),
        BottomItem("history", "回顾", Icons.Default.DateRange),
        BottomItem("guide", "行动指南", Icons.Default.Explore),
        BottomItem("profile", "我的", Icons.Default.Person)
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                items.forEach { item ->
                    val selected = when (item.route) {
                        "add/LUNCH" -> currentRoute.startsWith("add/")
                        else -> currentRoute == item.route
                    }
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            if (item.route == "add/LUNCH") {
                                // 从底部进入「记一餐」时总是新建，避免残留编辑态
                                viewModel.clearDraft()
                                viewModel.selectDay(today)
                            }
                            navController.navigate(item.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Text(item.label) }
                    )
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = "today",
            modifier = Modifier.padding(padding)
        ) {
            composable("today") {
                TodayScreen(
                    state = state,
                    today = today,
                    onAddMeal = { mealType ->
                        viewModel.clearDraft()
                        viewModel.selectDay(today)
                        navController.navigate("add/${mealType.name}") { launchSingleTop = true }
                    },
                    onOpenHistory = { navController.navigate("history") { launchSingleTop = true } }
                )
            }
            composable(
                route = "add/{mealType}",
                arguments = listOf(navArgument("mealType") { type = NavType.StringType })
            ) { entry ->
                val type = runCatching {
                    MealType.valueOf(entry.arguments?.getString("mealType").orEmpty())
                }.getOrDefault(MealType.LUNCH)
                AddMealScreen(
                    viewModel = viewModel,
                    initialMealType = type,
                    onSaved = {
                        navController.navigate("today") {
                            popUpTo("today") { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable("history") {
                HistoryScreen(
                    state = state,
                    viewModel = viewModel,
                    selectedDay = selectedDay,
                    onEditMeal = { record ->
                        viewModel.startEditing(record)
                        navController.navigate("add/${record.mealType.name}") { launchSingleTop = true }
                    },
                    onAddMealForDay = { type ->
                        viewModel.clearDraft()
                        navController.navigate("add/${type.name}") { launchSingleTop = true }
                    }
                )
            }
            composable("guide") { GuideScreen(state) }
            composable("profile") { ProfileScreen(state, viewModel) }
        }
    }
}
