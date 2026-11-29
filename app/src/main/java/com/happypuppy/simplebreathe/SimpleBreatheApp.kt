package com.happypuppy.simplebreathe

import android.app.Application
import com.happypuppy.simplebreathe.di.appModules
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class SimpleBreatheApp : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@SimpleBreatheApp)
            modules(appModules)
        }
    }
}
