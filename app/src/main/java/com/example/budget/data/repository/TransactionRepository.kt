package com.example.budget.data.repository

import com.example.budget.data.local.dao.TransactionDao
import com.example.budget.domain.model.CategoryTotal
import com.example.budget.domain.model.DailyTotals
import com.example.budget.domain.model.MonthSummary
import com.example.budget.domain.model.MonthlyTotals
import com.example.budget.domain.model.Transaction
import com.example.budget.domain.model.TransactionType
import com.example.budget.domain.model.TransactionWithCategory
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Repository for income and expense entries and their SQL aggregates. */
@Singleton
class TransactionRepository @Inject constructor(
    private val transactionDao: TransactionDao,
) {
    /** Observes transactions in `[start, endExclusive)` joined with their category. */
    fun observeTransactionsInRange(
        start: LocalDate,
        endExclusive: LocalDate,
    ): Flow<List<TransactionWithCategory>> =
        transactionDao.observeWithCategoryBetween(start.toEpochDay(), endExclusive.toEpochDay())
            .map { rows -> rows.map { it.toDomain() } }

    /** Observes income and expense totals for `[start, endExclusive)`. */
    fun observeMonthSummary(
        start: LocalDate,
        endExclusive: LocalDate,
    ): Flow<MonthSummary> =
        transactionDao.observeTotalsBetween(start.toEpochDay(), endExclusive.toEpochDay())
            .map { MonthSummary(incomeMinor = it.incomeMinor, expensesMinor = it.expensesMinor) }

    /** Observes all-time income and expense totals. */
    fun observeAllTimeSummary(): Flow<MonthSummary> =
        transactionDao.observeAllTimeTotals()
            .map { MonthSummary(incomeMinor = it.incomeMinor, expensesMinor = it.expensesMinor) }

    /** Observes per-day totals in `[start, endExclusive)`, newest day first. */
    fun observeDailyTotals(
        start: LocalDate,
        endExclusive: LocalDate,
    ): Flow<List<DailyTotals>> =
        transactionDao.observeDailyTotalsBetween(start.toEpochDay(), endExclusive.toEpochDay())
            .map { rows ->
                rows.map {
                    DailyTotals(
                        date = LocalDate.ofEpochDay(it.dateEpochDay),
                        expensesMinor = it.expensesMinor,
                        incomeMinor = it.incomeMinor,
                    )
                }
            }

    /** Observes per-category totals for [type] in `[start, endExclusive)`, largest first. */
    fun observeCategoryTotals(
        type: TransactionType,
        start: LocalDate,
        endExclusive: LocalDate,
    ): Flow<List<CategoryTotal>> =
        transactionDao.observeCategoryTotals(type, start.toEpochDay(), endExclusive.toEpochDay())
            .map { rows ->
                rows.map {
                    CategoryTotal(
                        categoryId = it.categoryId,
                        categoryName = it.categoryName,
                        iconKey = it.iconKey,
                        colorArgb = it.colorArgb,
                        totalMinor = it.totalMinor,
                    )
                }
            }

    /** Observes all transactions of [type] joined with their category, newest first. */
    fun observeTransactionsByType(type: TransactionType): Flow<List<TransactionWithCategory>> =
        transactionDao.observeByTypeWithCategory(type).map { rows -> rows.map { it.toDomain() } }

    /** Observes the date of the earliest transaction, or null when there are none. */
    fun observeEarliestDate(): Flow<LocalDate?> =
        transactionDao.observeEarliestDateEpochDay().map { epochDay ->
            epochDay?.let(LocalDate::ofEpochDay)
        }

    /** Observes per-month totals, newest month first. */
    fun observeMonthlyTotals(): Flow<List<MonthlyTotals>> =
        transactionDao.observeMonthlyTotals().map { rows ->
            rows.mapNotNull { row ->
                val yearMonth = runCatching { YearMonth.parse(row.month) }.getOrNull()
                    ?: return@mapNotNull null
                MonthlyTotals(
                    yearMonth = yearMonth,
                    incomeMinor = row.incomeMinor,
                    expensesMinor = row.expensesMinor,
                )
            }
        }

    /** Returns the transaction with [id], or null if it does not exist. */
    suspend fun getTransaction(id: Long): Transaction? = transactionDao.getById(id)?.toDomain()

    /** Inserts a transaction with a positive amount and returns its generated id. */
    suspend fun insertTransaction(transaction: Transaction): Long {
        require(transaction.amountMinor > 0) { "Amount must be positive" }
        return transactionDao.insert(transaction.toEntity())
    }

    /** Updates a transaction with a positive amount. */
    suspend fun updateTransaction(transaction: Transaction) {
        require(transaction.amountMinor > 0) { "Amount must be positive" }
        transactionDao.update(transaction.toEntity())
    }

    /** Deletes the transaction with [id]. */
    suspend fun deleteTransaction(id: Long) = transactionDao.deleteById(id)
}
