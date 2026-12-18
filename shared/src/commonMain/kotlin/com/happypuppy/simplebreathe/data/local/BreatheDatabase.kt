package com.happypuppy.simplebreathe.data.local

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.TypeConverters
import androidx.sqlite.SQLiteConnection
import com.happypuppy.simplebreathe.data.local.dao.ExerciseDao
import com.happypuppy.simplebreathe.data.local.dao.SessionRecordDao
import com.happypuppy.simplebreathe.data.local.entity.ExerciseEntity
import com.happypuppy.simplebreathe.data.local.entity.SessionRecordEntity

@Database(
    entities = [
        ExerciseEntity::class,
        SessionRecordEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
@ConstructedBy(BreatheDatabaseConstructor::class)
abstract class BreatheDatabase : RoomDatabase() {
    abstract fun exerciseDao(): ExerciseDao
    abstract fun sessionRecordDao(): SessionRecordDao

    companion object {
        const val DATABASE_NAME = "simple_breathe.db"

        val PrepopulateCallback = object : Callback() {
            override fun onCreate(connection: SQLiteConnection) {
                super.onCreate(connection)
                val sql = """
                    INSERT OR IGNORE INTO exercises (
                        stableKey, name, subtitle, isDefault, isBreathHoldTest,
                        inhaleMs, holdAfterInhaleMs, exhaleMs, holdAfterExhaleMs,
                        defaultCycles, colorArgb, sortOrder, description, benefits,
                        method, prepCycles, prepInhaleMs, prepExhaleMs
                    ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """.trimIndent()

                DefaultExercisesSeed.defaultEntities().forEach { entity ->
                    val stmt = connection.prepare(sql)
                    try {
                        val stableKey = entity.stableKey
                        if (stableKey == null) stmt.bindNull(1) else stmt.bindText(1, stableKey)
                        stmt.bindText(2, entity.name)
                        stmt.bindText(3, entity.subtitle)
                        stmt.bindLong(4, if (entity.isDefault) 1L else 0L)
                        stmt.bindLong(5, if (entity.isBreathHoldTest) 1L else 0L)
                        stmt.bindLong(6, entity.inhaleMs)
                        stmt.bindLong(7, entity.holdAfterInhaleMs)
                        stmt.bindLong(8, entity.exhaleMs)
                        stmt.bindLong(9, entity.holdAfterExhaleMs)
                        stmt.bindLong(10, entity.defaultCycles.toLong())
                        stmt.bindLong(11, entity.colorArgb)
                        stmt.bindLong(12, entity.sortOrder.toLong())
                        stmt.bindText(13, entity.description)
                        stmt.bindText(14, entity.benefits)
                        stmt.bindText(15, entity.method)
                        stmt.bindLong(16, entity.prepCycles.toLong())
                        stmt.bindLong(17, entity.prepInhaleMs)
                        stmt.bindLong(18, entity.prepExhaleMs)
                        stmt.step()
                    } finally {
                        stmt.close()
                    }
                }
            }
        }
    }
}

// Room KSP compiler generates platform actuals for Android and iOS targets.
@Suppress("KotlinNoActualForExpect")
expect object BreatheDatabaseConstructor : RoomDatabaseConstructor<BreatheDatabase> {
    override fun initialize(): BreatheDatabase
}
