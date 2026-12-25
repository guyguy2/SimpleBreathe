package com.happypuppy.simplebreathe.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.happypuppy.simplebreathe.data.local.entity.ExerciseEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ExerciseDao {

    @Query("SELECT * FROM exercises WHERE isDefault = 1 ORDER BY sortOrder ASC, id ASC")
    fun observeDefaultExercises(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises WHERE isDefault = 0 ORDER BY sortOrder ASC, id ASC")
    fun observeCustomExercises(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises ORDER BY isDefault DESC, sortOrder ASC, id ASC")
    suspend fun getAllExercisesOnce(): List<ExerciseEntity>

    @Query("SELECT * FROM exercises WHERE id = :id")
    fun observeById(id: Long): Flow<ExerciseEntity?>

    @Query("SELECT * FROM exercises WHERE id = :id")
    suspend fun getById(id: Long): ExerciseEntity?

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM exercises WHERE isDefault = 0")
    suspend fun getMaxCustomSortOrder(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ExerciseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<ExerciseEntity>): List<Long>

    @Update
    suspend fun update(entity: ExerciseEntity)

    @Query("UPDATE exercises SET sortOrder = :sortOrder WHERE id = :id")
    suspend fun updateSortOrder(id: Long, sortOrder: Int)

    @Transaction
    suspend fun updateSortOrders(orderedIds: List<Long>) {
        orderedIds.forEachIndexed { index, id ->
            updateSortOrder(id = id, sortOrder = index)
        }
    }

    @Query("DELETE FROM exercises WHERE id = :id AND isDefault = 0")
    suspend fun deleteCustomById(id: Long)

    @Query("DELETE FROM exercises")
    suspend fun deleteAll()
}
