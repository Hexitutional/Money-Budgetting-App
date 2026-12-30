package com.example.budget.data.local.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Update
import com.example.budget.data.local.entity.CategoryEntity
import com.example.budget.data.local.entity.TransactionEntity
import com.example.budget.domain.model.TransactionType
import kotlinx.coroutines.flow.Flow

/** Data access object for income and expense entries. */
@Dao
interface TransactionDao {
    /** Inserts a transaction and returns its generated id. */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(transaction: TransactionEntity): Long

    /** Updates an existing transaction. */
    @Update
    suspend fun update(transaction: TransactionEntity)

    /** Deletes the transaction with [id]. */
    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: Long)

    /** Returns the transaction with [id], or null if it does not exist. */
    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getById(id: Long): TransactionEntity?

    /** Returns all transactions ordered by id. */
    @Query("SELECT * FROM transactions ORDER BY id ASC")
    suspend fun getAll(): List<TransactionEntity>

    /** Deletes all transactions. */
    @Query("DELETE FROM transactions")
    suspend fun clearAll()

    /**
     * Observes transactions in `[startEpochDay, endEpochDayExclusive)` joined with their category,
     * newest date first and newest created first within a day.
     */
    @Transaction
    @Query(
        """
        SELECT * FROM transactions
        WHERE dateEpochDay >= :startEpochDay AND dateEpochDay < :endEpochDayExclusive
        ORDER BY dateEpochDay DESC, createdAtMillis DESC, id DESC
        """,
    )
    fun observeWithCategoryBetween(
        startEpochDay: Long,
        endEpochDayExclusive: Long,
    ): Flow<List<TransactionWithCategoryRow>>

    /** Observes aggregated income and expense totals for the half-open day range. */
    @Query(
        """
        SELECT
            COALESCE(SUM(CASE WHEN type = 'INCOME' THEN amountMinor ELSE 0 END), 0) AS incomeMinor,
            COALESCE(SUM(CASE WHEN type = 'EXPENSE' THEN amountMinor ELSE 0 END), 0) AS expensesMinor
        FROM transactions
        WHERE dateEpochDay >= :startEpochDay AND dateEpochDay < :endEpochDayExclusive
        """,
    )
    fun observeTotalsBetween(
        startEpochDay: Long,
        endEpochDayExclusive: Long,
    ): Flow<MonthTotalsRow>

    /** Observes aggregated all-time income and expense totals. */
    @Query(
        """
        SELECT
            COALESCE(SUM(CASE WHEN type = 'INCOME' THEN amountMinor ELSE 0 END), 0) AS incomeMinor,
            COALESCE(SUM(CASE WHEN type = 'EXPENSE' THEN amountMinor ELSE 0 END), 0) AS expensesMinor
        FROM transactions
        """,
    )
    fun observeAllTimeTotals(): Flow<MonthTotalsRow>

    /** Observes per-day income and expense totals in the half-open range, newest day first. */
    @Query(
        """
        SELECT
            dateEpochDay,
            COALESCE(SUM(CASE WHEN type = 'EXPENSE' THEN amountMinor ELSE 0 END), 0) AS expensesMinor,
            COALESCE(SUM(CASE WHEN type = 'INCOME' THEN amountMinor ELSE 0 END), 0) AS incomeMinor
        FROM transactions
        WHERE dateEpochDay >= :startEpochDay AND dateEpochDay < :endEpochDayExclusive
        GROUP BY dateEpochDay
        ORDER BY dateEpochDay DESC
        """,
    )
    fun observeDailyTotalsBetween(
        startEpochDay: Long,
        endEpochDayExclusive: Long,
    ): Flow<List<DayTotalsRow>>

    /** Observes per-category totals for [type] in the half-open range, largest first. */
    @Query(
        """
        SELECT
            t.categoryId AS categoryId,
            c.name AS categoryName,
            c.iconKey AS iconKey,
            c.colorArgb AS colorArgb,
            SUM(t.amountMinor) AS totalMinor
        FROM transactions t
        INNER JOIN categories c ON c.id = t.categoryId
        WHERE t.type = :type
            AND t.dateEpochDay >= :startEpochDay
            AND t.dateEpochDay < :endEpochDayExclusive
        GROUP BY t.categoryId, c.name, c.iconKey, c.colorArgb
        ORDER BY totalMinor DESC
        """,
    )
    fun observeCategoryTotals(
        type: TransactionType,
        startEpochDay: Long,
        endEpochDayExclusive: Long,
    ): Flow<List<CategoryTotalRow>>

    /**
     * Observes all transactions of [type] joined with their category, newest date first and
     * newest created first within a day.
     */
    @Transaction
    @Query(
        """
        SELECT * FROM transactions
        WHERE type = :type
        ORDER BY dateEpochDay DESC, createdAtMillis DESC, id DESC
        """,
    )
    fun observeByTypeWithCategory(type: TransactionType): Flow<List<TransactionWithCategoryRow>>

    /** Observes the earliest transaction date as epoch day, or null when there are none. */
    @Query("SELECT MIN(dateEpochDay) FROM transactions")
    fun observeEarliestDateEpochDay(): Flow<Long?>

    /** Observes per-month income and expense totals, newest month first. */
    @Query(
        """
        SELECT
            strftime('%Y-%m', date(dateEpochDay * 86400, 'unixepoch')) AS month,
            COALESCE(SUM(CASE WHEN type = 'INCOME' THEN amountMinor ELSE 0 END), 0) AS incomeMinor,
            COALESCE(SUM(CASE WHEN type = 'EXPENSE' THEN amountMinor ELSE 0 END), 0) AS expensesMinor
        FROM transactions
        GROUP BY month
        ORDER BY month DESC
        """,
    )
    fun observeMonthlyTotals(): Flow<List<MonthlyTotalsRow>>
}

/** Transaction joined with its category for display in lists. */
data class TransactionWithCategoryRow(
    @Embedded val transaction: TransactionEntity,
    @Relation(parentColumn = "categoryId", entityColumn = "id")
    val category: CategoryEntity,
)

/** Aggregated income and expense totals in minor units. */
data class MonthTotalsRow(
    val incomeMinor: Long,
    val expensesMinor: Long,
)

/** Aggregated income and expense totals for a single day in minor units. */
data class DayTotalsRow(
    val dateEpochDay: Long,
    val expensesMinor: Long,
    val incomeMinor: Long,
)

/** Aggregated total for one category in minor units. */
data class CategoryTotalRow(
    val categoryId: Long,
    val categoryName: String,
    val iconKey: String,
    val colorArgb: Int,
    val totalMinor: Long,
)

/** Aggregated income and expense totals for a calendar month in minor units. */
data class MonthlyTotalsRow(
    val month: String,
    val incomeMinor: Long,
    val expensesMinor: Long,
)
