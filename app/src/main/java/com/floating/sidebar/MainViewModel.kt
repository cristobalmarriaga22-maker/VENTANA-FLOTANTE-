package com.floating.sidebar

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.floating.sidebar.data.model.AppInfo
import com.floating.sidebar.data.model.SidebarSettings
import com.floating.sidebar.service.FloatingService
import com.floating.sidebar.utils.PermissionUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PermissionState(
    val overlay: Boolean,
    val notifications: Boolean,
    val usageAccess: Boolean,
    val batteryUnrestricted: Boolean
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as FloatingSidebarApp
    private val container = app.container

    /** null mientras DataStore aún no ha emitido (evita parpadeo del asistente). */
    val settings: StateFlow<SidebarSettings?> = container.settingsManager.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val apps: StateFlow<List<AppInfo>> = container.appRepository.apps

    private val _recents = MutableStateFlow<List<AppInfo>>(emptyList())
    val recents: StateFlow<List<AppInfo>> = _recents.asStateFlow()

    private val _permissions = MutableStateFlow(readPermissions())
    val permissions: StateFlow<PermissionState> = _permissions.asStateFlow()

    val serviceRunning: StateFlow<Boolean> = FloatingService.running

    private fun readPermissions() = PermissionState(
        overlay = PermissionUtils.canDrawOverlays(app),
        notifications = PermissionUtils.notificationsGranted(app),
        usageAccess = PermissionUtils.hasUsageAccess(app),
        batteryUnrestricted = PermissionUtils.isIgnoringBatteryOptimizations(app)
    )

    fun refreshPermissions() {
        _permissions.value = readPermissions()
    }

    /** Se llama en onResume: permisos, apps instaladas, recientes y estado del servicio. */
    fun refreshAll() {
        refreshPermissions()
        viewModelScope.launch {
            container.appRepository.refresh()
            refreshRecents()
            syncService()
        }
    }

    private suspend fun refreshRecents() {
        val packages = container.recentAppsRepository.recentPackages(MAX_RECENTS * 2)
        val byPackage = container.appRepository.apps.value.associateBy { it.packageName }
        _recents.value = packages.mapNotNull { byPackage[it] }.take(MAX_RECENTS)
    }

    /** Alinea el servicio real con lo que dicen los ajustes. */
    private suspend fun syncService() {
        val current = container.settingsManager.settings.first()
        val overlay = PermissionUtils.canDrawOverlays(app)
        val running = FloatingService.running.value
        when {
            current.sidebarEnabled && !overlay -> {
                container.settingsManager.update { it.copy(sidebarEnabled = false) }
                if (running) FloatingService.stop(app)
            }
            current.sidebarEnabled && !running -> FloatingService.start(app)
            !current.sidebarEnabled && running -> FloatingService.stop(app)
        }
    }

    fun setSidebarEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val allowed = enabled && PermissionUtils.canDrawOverlays(app)
            container.settingsManager.update { it.copy(sidebarEnabled = allowed) }
            if (allowed) FloatingService.start(app) else FloatingService.stop(app)
        }
    }

    fun toggleFavorite(packageName: String) {
        viewModelScope.launch { container.settingsManager.toggleFavorite(packageName) }
    }

    /**
     * Guarda solo los campos que edita la pantalla de ajustes, sobre el último valor
     * guardado. Así no pisa favoritos ni posición cambiados desde la barra.
     */
    fun saveSettingsFromUi(edited: SidebarSettings) {
        viewModelScope.launch {
            container.settingsManager.update { cur ->
                cur.copy(
                    side = edited.side,
                    themeMode = edited.themeMode,
                    accentColor = edited.accentColor,
                    opacity = edited.opacity,
                    iconSizeDp = edited.iconSizeDp,
                    cornerRadiusDp = edited.cornerRadiusDp,
                    autoHide = edited.autoHide,
                    autoHideDelaySec = edited.autoHideDelaySec,
                    showQuickTools = edited.showQuickTools
                )
            }
        }
    }

    fun setSide(side: com.floating.sidebar.data.model.SidebarSide) {
        viewModelScope.launch { container.settingsManager.update { it.copy(side = side) } }
    }

    fun finishOnboarding() {
        viewModelScope.launch {
            val overlay = PermissionUtils.canDrawOverlays(app)
            container.settingsManager.update {
                it.copy(onboardingDone = true, sidebarEnabled = overlay)
            }
            if (overlay) FloatingService.start(app)
        }
    }

    fun reopenOnboarding() {
        viewModelScope.launch {
            container.settingsManager.update { it.copy(onboardingDone = false) }
        }
    }

    fun launch(packageName: String) {
        container.appLauncher.launch(packageName)
        viewModelScope.launch { refreshRecents() }
    }

    private companion object {
        const val MAX_RECENTS = 12
    }
}
