package com.happypuppy.simplebreathe.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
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
abstract class BreatheDatabase : RoomDatabase() {
    abstract fun exerciseDao(): ExerciseDao
    abstract fun sessionRecordDao(): SessionRecordDao

    companion object {
        const val DATABASE_NAME = "simple_breathe.db"

        fun create(context: Context): BreatheDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                BreatheDatabase::class.java,
                DATABASE_NAME,
            )
                .addCallback(PrepopulateCallback)
                .build()

        internal val PrepopulateCallback = object : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                DefaultExercisesSeed.defaultEntities().forEach { entity ->
                    val values = ContentValues().apply {
                        put("stableKey", entity.stableKey)
                        put("name", entity.name)
                        put("subtitle", entity.subtitle)
                        put("isDefault", if (entity.isDefault) 1 else 0)
                        put("isBreathHoldTest", if (entity.isBreathHoldTest) 1 else 0)
                        put("inhaleMs", entity.inhaleMs)
                        put("holdAfterInhaleMs", entity.holdAfterInhaleMs)
                        put("exhaleMs", entity.exhaleMs)
                        put("holdAfterExhaleMs", entity.holdAfterExhaleMs)
                        put("defaultCycles", entity.defaultCycles)
                        put("colorArgb", entity.colorArgb)
                        put("sortOrder", entity.sortOrder)
                        put("description", entity.description)
                        put("benefits", entity.benefits)
                        put("method", entity.method)
                        put("prepCycles", entity.prepCycles)
                        put("prepInhaleMs", entity.prepInhaleMs)
                        put("prepExhaleMs", entity.prepExhaleMs)
                    }
                    db.insert("exercises", SQLiteDatabase.CONFLICT_IGNORE, values)
                }
            }
        }
    }
}
