package com.happypuppy.simplebreathe.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.happypuppy.simplebreathe.data.local.entity.SessionRecordEntity
import com.happypuppy.simplebreathe.domain.model.SessionKind
import kotlinx.coroutines.flow.Flow

@Dao
interface SessionRecordDao {

    @Query("SELECT * FROM session_records ORDER BY completedAtEpochMs DESC, id DESC")
    fun observeAll(): Flow<List<SessionRecordEntity>>

    @Query("SELECT * FROM session_records WHERE kind = :kind ORDER BY completedAtEpochMs DESC, id DESC")
    fun observeByKind(kind: SessionKind): Flow<List<SessionRecordEntity>>

    @Query("SELECT * FROM session_records ORDER BY completedAtEpochMs DESC, id DESC")
    suspend fun getAllOnce(): List<SessionRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: SessionRecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<SessionRecordEntity>)

    @Update
    suspend fun update(entity: SessionRecordEntity)

    @Query("DELETE FROM session_records WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM session_records")
    suspend fun deleteAll()
}
