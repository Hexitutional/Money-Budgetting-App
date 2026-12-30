package com.example.budget.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.budget.R
import com.example.budget.domain.model.TransactionType

/** Route names used by the app's navigation graph. */
object BudgetRoutes {
    const val HOME = "home"
    const val CHART = "chart"
    const val BALANCE = "balance"
    const val SETTINGS = "settings"
    const val ENTRY = "entry"
    const val ENTRY_ARG_TRANSACTION_ID = "transactionId"
    const val ENTRY_ROUTE = "$ENTRY?$ENTRY_ARG_TRANSACTION_ID={$ENTRY_ARG_TRANSACTION_ID}"
    const val CALENDAR = "calendar"
    const val CATEGORY = "category"
    const val CATEGORY_ARG_ID = "categoryId"
    const val CATEGORY_ARG_TYPE = "type"
    const val CATEGORY_ROUTE =
        "$CATEGORY?$CATEGORY_ARG_ID={$CATEGORY_ARG_ID}&$CATEGORY_ARG_TYPE={$CATEGORY_ARG_TYPE}"
    const val GOAL = "goal"
    const val GOAL_ARG_ID = "goalId"
    const val GOAL_ROUTE = "$GOAL?$GOAL_ARG_ID={$GOAL_ARG_ID}"
    const val NEW_GOAL = "new_goal"

    /** SavedStateHandle key on the Home back-stack entry to open a specific month. */
    const val HOME_MONTH_ARG = "selectedMonth"

    /** Builds the entry route, optionally opening an existing transaction for editing. */
    fun entryRoute(transactionId: Long? = null): String =
        if (transactionId == null) {
            ENTRY
        } else {
            "$ENTRY?$ENTRY_ARG_TRANSACTION_ID=$transactionId"
        }

    /** Builds the category editor route for a new ([categoryId] null) or existing category. */
    fun categoryRoute(type: TransactionType, categoryId: Long? = null): String =
        "$CATEGORY?$CATEGORY_ARG_ID=${categoryId ?: -1L}&$CATEGORY_ARG_TYPE=${type.name}"

    /** Builds the goal detail route for [goalId]. */
    fun goalRoute(goalId: Long): String = "$GOAL?$GOAL_ARG_ID=$goalId"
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
