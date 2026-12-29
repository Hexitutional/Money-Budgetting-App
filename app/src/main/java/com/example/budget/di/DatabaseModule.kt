package com.example.budget.di

import android.content.Context
import androidx.room.Room
import com.example.budget.data.local.BudgetDatabase
import com.example.budget.data.local.dao.CategoryDao
import com.example.budget.data.local.dao.GainGoalDao
import com.example.budget.data.local.dao.GoalContributionDao
import com.example.budget.data.local.dao.TransactionDao
import com.example.budget.data.local.seed.PresetSeedCallback
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Provides the Room database and its DAOs. */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    /** Creates the singleton Budget database with preset category seeding. */
    @Provides
    @Singleton
    fun provideBudgetDatabase(@ApplicationContext context: Context): BudgetDatabase =
        Room.databaseBuilder(context, BudgetDatabase::class.java, BudgetDatabase.NAME)
            .addCallback(PresetSeedCallback)
            .build()

    /** Provides the category DAO. */
    @Provides
    fun provideCategoryDao(database: BudgetDatabase): CategoryDao = database.categoryDao()

    /** Provides the transaction DAO. */
    @Provides
    fun provideTransactionDao(database: BudgetDatabase): TransactionDao = database.transactionDao()

    /** Provides the gain goal DAO. */
    @Provides
    fun provideGainGoalDao(database: BudgetDatabase): GainGoalDao = database.gainGoalDao()

    /** Provides the goal contribution DAO. */
    @Provides
    fun provideGoalContributionDao(database: BudgetDatabase): GoalContributionDao =
        database.goalContributionDao()
}
