package com.floating.sidebar

import android.app.Application
import com.floating.sidebar.data.AppRepository
import com.floating.sidebar.data.RecentAppsRepository
import com.floating.sidebar.data.SettingsManager
import com.floating.sidebar.launcher.AppLauncher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Inyección de dependencias manual: un único punto de creación. */
class AppContainer(app: Application) {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val settingsManager = SettingsManager(app)
    val appRepository = AppRepository(app)
    val recentAppsRepository = RecentAppsRepository(app)
    val appLauncher = AppLauncher(app, recentAppsRepository)
}
