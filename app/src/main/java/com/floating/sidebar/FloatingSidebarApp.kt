package com.floating.sidebar

import android.app.Application

class FloatingSidebarApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
