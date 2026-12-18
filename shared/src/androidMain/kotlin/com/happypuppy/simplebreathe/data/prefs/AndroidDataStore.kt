package com.happypuppy.simplebreathe.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore

private val Context.breatheDataStore: DataStore<Preferences> by preferencesDataStore(
    name = BREATHE_DATASTORE_NAME,
)

fun createAndroidBreatheDataStore(context: Context): DataStore<Preferences> =
    context.applicationContext.breatheDataStore
