package com.cleanswipe.app

import android.app.Application
import com.cleanswipe.app.di.AppContainer

class CleanSwipeApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
