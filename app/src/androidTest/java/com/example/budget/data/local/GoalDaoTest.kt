package com.example.budget.data.local

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.budget.data.createTestDatabase
import com.example.budget.data.local.entity.GainGoalEntity
import com.example.budget.data.local.entity.GoalContributionEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GoalDaoTest {
    private lateinit var database: BudgetDatabase

    @Before
    fun setUp() {
        database = createTestDatabase()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun savedTotals_sumContributionsPerGoal() = runBlocking {
        val goalDao = database.gainGoalDao()
        val contributionDao = database.goalContributionDao()
        val firstGoal = goalDao.insert(GainGoalEntity(name = "Laptop", targetMinor = 500_00L, createdAtMillis = 1))
        val secondGoal = goalDao.insert(GainGoalEntity(name = "Phone", targetMinor = 300_00L, createdAtMillis = 2))
        contributionDao.insert(GoalContributionEntity(goalId = firstGoal, amountMinor = 100_00L, dateEpochDay = 1, note = ""))
        contributionDao.insert(GoalContributionEntity(goalId = firstGoal, amountMinor = 50_00L, dateEpochDay = 2, note = ""))
        contributionDao.insert(GoalContributionEntity(goalId = secondGoal, amountMinor = 25_00L, dateEpochDay = 3, note = ""))

        val saved = contributionDao.observeSavedTotals().first().associate { it.goalId to it.savedMinor }
        assertEquals(150_00L, saved[firstGoal])
        assertEquals(25_00L, saved[secondGoal])
        assertEquals(150_00L, contributionDao.getSavedMinor(firstGoal))
    }

    @Test
    fun archive_hidesGoalFromActiveQuery() = runBlocking {
        val goalDao = database.gainGoalDao()
        val goalId = goalDao.insert(GainGoalEntity(name = "Laptop", targetMinor = 500_00L, createdAtMillis = 1))
        goalDao.archive(goalId)

        assertTrue(goalDao.observeActive().first().isEmpty())
        assertTrue(goalDao.getById(goalId)!!.isArchived)
    }

    @Test
    fun deleteGoal_cascadesContributions() = runBlocking {
        val goalDao = database.gainGoalDao()
        val contributionDao = database.goalContributionDao()
        val goalId = goalDao.insert(GainGoalEntity(name = "Laptop", targetMinor = 500_00L, createdAtMillis = 1))
        contributionDao.insert(GoalContributionEntity(goalId = goalId, amountMinor = 100_00L, dateEpochDay = 1, note = ""))

        goalDao.deleteById(goalId)

        assertEquals(0L, contributionDao.getSavedMinor(goalId))
        assertTrue(contributionDao.observeByGoal(goalId).first().isEmpty())
    }
}
