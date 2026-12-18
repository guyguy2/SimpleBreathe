package com.happypuppy.simplebreathe.data.local

import android.content.Context
import androidx.room.Room

fun createAndroidBreatheDatabase(context: Context): BreatheDatabase =
    Room.databaseBuilder(
        context.applicationContext,
        BreatheDatabase::class.java,
        BreatheDatabase.DATABASE_NAME,
    )
        .addCallback(BreatheDatabase.PrepopulateCallback)
        .build()
