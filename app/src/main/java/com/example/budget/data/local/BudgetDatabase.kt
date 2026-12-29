package com.example.budget.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.budget.data.local.dao.CategoryDao
import com.example.budget.data.local.dao.GainGoalDao
import com.example.budget.data.local.dao.GoalContributionDao
import com.example.budget.data.local.dao.TransactionDao
import com.example.budget.data.local.entity.CategoryEntity
import com.example.budget.data.local.entity.GainGoalEntity
import com.example.budget.data.local.entity.GoalContributionEntity
import com.example.budget.data.local.entity.TransactionEntity

/** Room database for Budget (schema version 1). */
@Database(
    entities = [
        CategoryEntity::class,
        TransactionEntity::class,
        GainGoalEntity::class,
        GoalContributionEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class BudgetDatabase : RoomDatabase() {
    /** DAO for categories. */
    abstract fun categoryDao(): CategoryDao

    /** DAO for transactions. */
    abstract fun transactionDao(): TransactionDao

    /** DAO for gain goals. */
    abstract fun gainGoalDao(): GainGoalDao

    /** DAO for goal contributions. */
    abstract fun goalContributionDao(): GoalContributionDao

    companion object {
        const val NAME = "budget.db"
    }
}
