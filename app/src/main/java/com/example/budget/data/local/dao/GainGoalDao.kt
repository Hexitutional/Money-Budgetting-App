package com.example.budget.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.budget.data.local.entity.GainGoalEntity
import kotlinx.coroutines.flow.Flow

/** Data access object for gain goals. */
@Dao
interface GainGoalDao {
    /** Inserts a goal and returns its generated id. */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(goal: GainGoalEntity): Long

    /** Updates an existing goal. */
    @Update
    suspend fun update(goal: GainGoalEntity)

    /** Archives a goal instead of deleting it. */
    @Query("UPDATE gain_goals SET isArchived = 1 WHERE id = :id")
    suspend fun archive(id: Long)

    /** Deletes a goal; its contributions cascade-delete. */
    @Query("DELETE FROM gain_goals WHERE id = :id")
    suspend fun deleteById(id: Long)

    /** Observes active goals, newest created first. */
    @Query("SELECT * FROM gain_goals WHERE isArchived = 0 ORDER BY createdAtMillis DESC, id DESC")
    fun observeActive(): Flow<List<GainGoalEntity>>

    /** Returns the goal with [id], or null if it does not exist. */
    @Query("SELECT * FROM gain_goals WHERE id = :id")
    suspend fun getById(id: Long): GainGoalEntity?

    /** Returns all goals, including archived ones, ordered by id. */
    @Query("SELECT * FROM gain_goals ORDER BY id ASC")
    suspend fun getAll(): List<GainGoalEntity>

    /** Deletes all goals; their contributions cascade-delete. */
    @Query("DELETE FROM gain_goals")
    suspend fun clearAll()

    /** Observes the goal with [id], emitting null when it does not exist. */
    @Query("SELECT * FROM gain_goals WHERE id = :id")
    fun observeById(id: Long): Flow<GainGoalEntity?>
}
