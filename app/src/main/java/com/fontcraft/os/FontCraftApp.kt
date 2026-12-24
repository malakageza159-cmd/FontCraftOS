package com.fontcraft.os

import android.app.Application
import com.fontcraft.os.di.AppContainer

class FontCraftApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
