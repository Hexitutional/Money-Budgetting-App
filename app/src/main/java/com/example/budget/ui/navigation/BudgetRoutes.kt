package com.example.budget.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.budget.R

/** Route names used by the app's navigation graph. */
object BudgetRoutes {
    const val HOME = "home"
    const val CHART = "chart"
    const val BALANCE = "balance"
    const val SETTINGS = "settings"
    const val ENTRY = "entry"
}

/** Tabs shown in the bottom navigation bar; the centre "+" is not a tab. */
enum class BudgetDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
) {
    HOME(BudgetRoutes.HOME, R.string.nav_home, Icons.Outlined.Home),
    CHART(BudgetRoutes.CHART, R.string.nav_chart, Icons.Outlined.PieChart),
    BALANCE(BudgetRoutes.BALANCE, R.string.nav_balance, Icons.Outlined.AccountBalanceWallet),
    SETTINGS(BudgetRoutes.SETTINGS, R.string.nav_settings, Icons.Outlined.Settings),
}
