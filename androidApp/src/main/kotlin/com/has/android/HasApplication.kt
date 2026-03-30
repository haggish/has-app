package com.has.android

import android.app.Application
import com.has.platformModule
import com.has.sharedModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class HasApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@HasApplication)
            modules(sharedModule, platformModule)
        }
    }
}
