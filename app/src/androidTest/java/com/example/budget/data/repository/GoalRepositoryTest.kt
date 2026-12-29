package com.example.budget.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.budget.data.createTestDatabase
import com.example.budget.data.local.BudgetDatabase
import com.example.budget.domain.model.TransactionType
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GoalRepositoryTest {
    private lateinit var database: BudgetDatabase
    private lateinit var repository: GoalRepository
    private var incomeCategoryId: Long = 0

    @Before
    fun setUp() {
        database = createTestDatabase()
        repository = GoalRepository(
            gainGoalDao = database.gainGoalDao(),
            goalContributionDao = database.goalContributionDao(),
            transactionDao = database.transactionDao(),
            database = database,
        )
        runBlocking {
            incomeCategoryId = database.categoryDao().getActiveByType(TransactionType.INCOME)
                .first { it.name == "Part-time" }.id
        }
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun contributionByDefault_doesNotCreateIncomeTransaction() = runBlocking {
        val goalId = repository.addGoal("Laptop", 500_00L)
        val contributionId = repository.addContribution(
            goalId = goalId,
            amountMinor = 100_00L,
            date = LocalDate.of(2026, 12, 29),
            note = "first payout",
        )

        assertTrue(contributionId > 0)
        val totals = database.transactionDao().observeAllTimeTotals().first()
        assertEquals(0L, totals.incomeMinor)
        assertEquals(0L, totals.expensesMinor)
        assertEquals(100_00L, database.goalContributionDao().getSavedMinor(goalId))
    }

    @Test
    fun contributionWithIncomeSwitch_createsMatchingIncomeTransaction() = runBlocking {
        val goalId = repository.addGoal("Laptop", 500_00L)
        repository.addContribution(
            goalId = goalId,
            amountMinor = 50_00L,
            date = LocalDate.of(2026, 12, 29),
            note = "payout",
            alsoRecordAsIncome = true,
            incomeCategoryId = incomeCategoryId,
        )

        val totals = database.transactionDao().observeAllTimeTotals().first()
        assertEquals(50_00L, totals.incomeMinor)
        assertEquals(0L, totals.expensesMinor)

        val transactions = database.transactionDao()
            .observeWithCategoryBetween(Long.MIN_VALUE, Long.MAX_VALUE)
            .first()
        assertEquals(1, transactions.size)
        assertEquals(TransactionType.INCOME, transactions.first().transaction.type)
        assertEquals(incomeCategoryId, transactions.first().transaction.categoryId)
        assertEquals(50_00L, transactions.first().transaction.amountMinor)
    }

    @Test
    fun contributionWithIncomeSwitchWithoutCategory_throwsAndRollsBack() = runBlocking {
        val goalId = repository.addGoal("Laptop", 500_00L)
        try {
            repository.addContribution(
                goalId = goalId,
                amountMinor = 50_00L,
                date = LocalDate.of(2026, 12, 29),
                alsoRecordAsIncome = true,
                incomeCategoryId = null,
            )
            fail("Expected IllegalArgumentException")
        } catch (_: IllegalArgumentException) {
            // expected
        }

        assertEquals(0L, database.goalContributionDao().getSavedMinor(goalId))
        assertEquals(0L, database.transactionDao().observeAllTimeTotals().first().incomeMinor)
    }

    @Test
    fun archiveGoal_hidesItFromActiveGoals() = runBlocking {
        val goalId = repository.addGoal("Laptop", 500_00L)
        repository.archiveGoal(goalId)

        assertTrue(repository.observeActiveGoals().first().isEmpty())
    }
}
