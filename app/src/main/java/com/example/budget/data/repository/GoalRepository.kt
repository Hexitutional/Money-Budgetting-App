package com.example.budget.data.repository

import androidx.room.withTransaction
import com.example.budget.data.local.BudgetDatabase
import com.example.budget.data.local.dao.GainGoalDao
import com.example.budget.data.local.dao.GoalContributionDao
import com.example.budget.data.local.dao.TransactionDao
import com.example.budget.data.local.entity.GainGoalEntity
import com.example.budget.data.local.entity.GoalContributionEntity
import com.example.budget.data.local.entity.TransactionEntity
import com.example.budget.domain.model.GainGoal
import com.example.budget.domain.model.GoalContribution
import com.example.budget.domain.model.TransactionType
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Repository for gain goals and their contributions. */
@Singleton
class GoalRepository @Inject constructor(
    private val gainGoalDao: GainGoalDao,
    private val goalContributionDao: GoalContributionDao,
    private val transactionDao: TransactionDao,
    private val database: BudgetDatabase,
) {
    /** Observes active gain goals, newest created first. */
    fun observeActiveGoals(): Flow<List<GainGoal>> =
        gainGoalDao.observeActive().map { entities -> entities.map { it.toDomain() } }

    /** Observes the gain goal with [id], emitting null when it does not exist. */
    fun observeGoal(id: Long): Flow<GainGoal?> =
        gainGoalDao.observeById(id).map { it?.toDomain() }

    /** Observes total saved per goal id in minor units. */
    fun observeSavedTotals(): Flow<Map<Long, Long>> =
        goalContributionDao.observeSavedTotals()
            .map { rows -> rows.associate { it.goalId to it.savedMinor } }

    /** Observes contributions of [goalId], newest date first. */
    fun observeContributions(goalId: Long): Flow<List<GoalContribution>> =
        goalContributionDao.observeByGoal(goalId).map { entities -> entities.map { it.toDomain() } }

    /** Adds a gain goal and returns its generated id. */
    suspend fun addGoal(name: String, targetMinor: Long): Long {
        require(name.isNotBlank()) { "Goal name must not be blank" }
        require(targetMinor > 0) { "Target must be positive" }
        return gainGoalDao.insert(
            GainGoalEntity(
                name = name.trim(),
                targetMinor = targetMinor,
                createdAtMillis = System.currentTimeMillis(),
            ),
        )
    }

    /** Archives a goal instead of deleting it. */
    suspend fun archiveGoal(id: Long) = gainGoalDao.archive(id)

    /**
     * Adds a contribution to [goalId].
     *
     * By default no income transaction is created. When [alsoRecordAsIncome] is true,
     * an income transaction of the same amount is recorded in [incomeCategoryId].
     */
    suspend fun addContribution(
        goalId: Long,
        amountMinor: Long,
        date: LocalDate,
        note: String = "",
        alsoRecordAsIncome: Boolean = false,
        incomeCategoryId: Long? = null,
    ): Long {
        require(amountMinor > 0) { "Amount must be positive" }
        val dateEpochDay = date.toEpochDay()
        val trimmedNote = note.trim()
        return database.withTransaction {
            val contributionId = goalContributionDao.insert(
                GoalContributionEntity(
                    goalId = goalId,
                    amountMinor = amountMinor,
                    dateEpochDay = dateEpochDay,
                    note = trimmedNote,
                ),
            )
            if (alsoRecordAsIncome) {
                val categoryId = requireNotNull(incomeCategoryId) {
                    "Income category is required when recording a contribution as income"
                }
                transactionDao.insert(
                    TransactionEntity(
                        type = TransactionType.INCOME,
                        amountMinor = amountMinor,
                        categoryId = categoryId,
                        note = trimmedNote,
                        dateEpochDay = dateEpochDay,
                        createdAtMillis = System.currentTimeMillis(),
                    ),
                )
            }
            contributionId
        }
    }

    /** Updates an existing contribution. */
    suspend fun updateContribution(contribution: GoalContribution) {
        require(contribution.amountMinor > 0) { "Amount must be positive" }
        goalContributionDao.update(contribution.toEntity())
    }

    /** Restores a previously deleted contribution, keeping its id. */
    suspend fun restoreContribution(contribution: GoalContribution): Long {
        require(contribution.amountMinor > 0) { "Amount must be positive" }
        return goalContributionDao.insert(contribution.toEntity())
    }

    /** Deletes the contribution with [id]. */
    suspend fun deleteContribution(id: Long) = goalContributionDao.deleteById(id)
}
