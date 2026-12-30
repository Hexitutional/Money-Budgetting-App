package com.example.budget.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.budget.domain.model.TransactionType
import com.example.budget.ui.balance.BalanceScreen
import com.example.budget.ui.balance.GoalDetailScreen
import com.example.budget.ui.balance.NewGoalScreen
import com.example.budget.ui.calendar.CalendarScreen
import com.example.budget.ui.category.CategoryEditorScreen
import com.example.budget.ui.chart.ChartScreen
import com.example.budget.ui.components.BudgetBottomBar
import com.example.budget.ui.entry.EntryScreen
import com.example.budget.ui.home.HomeScreen
import com.example.budget.ui.settings.SettingsScreen

/** App shell: hosts the navigation graph and the five-slot bottom bar. */
@Composable
fun BudgetApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute != BudgetRoutes.ENTRY_ROUTE &&
        currentRoute != BudgetRoutes.CATEGORY_ROUTE &&
        currentRoute != BudgetRoutes.CALENDAR &&
        currentRoute != BudgetRoutes.GOAL_ROUTE &&
        currentRoute != BudgetRoutes.NEW_GOAL

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            if (showBottomBar) {
                BudgetBottomBar(
                    currentRoute = currentRoute,
                    onDestinationSelected = { destination ->
                        navController.navigate(destination.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onAddClick = { navController.navigate(BudgetRoutes.entryRoute()) },
                )
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = BudgetRoutes.HOME,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(BudgetRoutes.HOME) {
                HomeScreen(
                    onEditEntry = { transactionId ->
                        navController.navigate(BudgetRoutes.entryRoute(transactionId))
                    },
                    onOpenCalendar = { navController.navigate(BudgetRoutes.CALENDAR) },
                )
            }
            composable(BudgetRoutes.CALENDAR) {
                CalendarScreen(onDone = { navController.popBackStack() })
            }
            composable(BudgetRoutes.CHART) { ChartScreen() }
            composable(BudgetRoutes.BALANCE) {
                BalanceScreen(
                    onMonthClick = { month ->
                        runCatching {
                            navController.getBackStackEntry(BudgetRoutes.HOME)
                                .savedStateHandle[BudgetRoutes.HOME_MONTH_ARG] = month.toString()
                        }
                        navController.navigate(BudgetRoutes.HOME) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onGoalClick = { goalId ->
                        navController.navigate(BudgetRoutes.goalRoute(goalId))
                    },
                    onNewGoalClick = { navController.navigate(BudgetRoutes.NEW_GOAL) },
                )
            }
            composable(BudgetRoutes.SETTINGS) { SettingsScreen() }
            composable(BudgetRoutes.NEW_GOAL) {
                NewGoalScreen(onDone = { navController.popBackStack() })
            }
            composable(
                route = BudgetRoutes.GOAL_ROUTE,
                arguments = listOf(
                    navArgument(BudgetRoutes.GOAL_ARG_ID) {
                        type = NavType.LongType
                        defaultValue = -1L
                    },
                ),
            ) {
                GoalDetailScreen(onDone = { navController.popBackStack() })
            }
            composable(
                route = BudgetRoutes.ENTRY_ROUTE,
                arguments = listOf(
                    navArgument(BudgetRoutes.ENTRY_ARG_TRANSACTION_ID) {
                        type = NavType.LongType
                        defaultValue = -1L
                    },
                ),
            ) {
                EntryScreen(
                    onDone = { navController.popBackStack() },
                    onAddCategory = { type ->
                        navController.navigate(BudgetRoutes.categoryRoute(type))
                    },
                    onEditCategory = { categoryId, type ->
                        navController.navigate(BudgetRoutes.categoryRoute(type, categoryId))
                    },
                )
            }
            composable(
                route = BudgetRoutes.CATEGORY_ROUTE,
                arguments = listOf(
                    navArgument(BudgetRoutes.CATEGORY_ARG_ID) {
                        type = NavType.LongType
                        defaultValue = -1L
                    },
                    navArgument(BudgetRoutes.CATEGORY_ARG_TYPE) {
                        type = NavType.StringType
                        defaultValue = TransactionType.EXPENSE.name
                    },
                ),
            ) {
                CategoryEditorScreen(onDone = { navController.popBackStack() })
            }
        }
    }
}
