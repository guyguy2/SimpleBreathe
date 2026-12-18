package com.happypuppy.simplebreathe.data.local

import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

fun getIosDatabaseBuilder(
    dbFilePath: String = defaultIosDatabasePath(),
): RoomDatabase.Builder<BreatheDatabase> =
    Room.databaseBuilder<BreatheDatabase>(name = dbFilePath)
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .addCallback(BreatheDatabase.PrepopulateCallback)

@OptIn(ExperimentalForeignApi::class)
fun defaultIosDatabasePath(): String {
    val documentsDir = NSFileManager.defaultManager.URLForDirectory(
        directory = NSDocumentDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = false,
        error = null,
    )
    val basePath = requireNotNull(documentsDir?.path) {
        "Unable to resolve iOS Documents directory for Room database"
    }
    return "$basePath/${BreatheDatabase.DATABASE_NAME}"
}
