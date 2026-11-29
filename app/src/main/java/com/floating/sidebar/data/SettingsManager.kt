package com.floating.sidebar.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.floating.sidebar.data.model.SidebarSettings
import com.floating.sidebar.data.model.SidebarSide
import com.floating.sidebar.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.sidebarDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "sidebar_settings"
)

class SettingsManager(context: Context) {

    private val store = context.applicationContext.sidebarDataStore

    val settings: Flow<SidebarSettings> = store.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { it.toSettings() }
        .distinctUntilChanged()

    /** Lectura-modificación-escritura atómica de todos los ajustes. */
    suspend fun update(transform: (SidebarSettings) -> SidebarSettings) {
        store.edit { prefs -> prefs.write(transform(prefs.toSettings())) }
    }

    suspend fun toggleFavorite(packageName: String) {
        update { s ->
            val favs = if (packageName in s.favorites) s.favorites - packageName
            else s.favorites + packageName
            s.copy(favorites = favs)
        }
    }

    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val SIDEBAR_ENABLED = booleanPreferencesKey("sidebar_enabled")
        val SIDE = stringPreferencesKey("side")
        val THEME = stringPreferencesKey("theme_mode")
        val ACCENT = longPreferencesKey("accent_color")
        val OPACITY = floatPreferencesKey("opacity")
        val ICON_SIZE = intPreferencesKey("icon_size_dp")
        val CORNER = intPreferencesKey("corner_radius_dp")
        val AUTO_HIDE = booleanPreferencesKey("auto_hide")
        val AUTO_HIDE_DELAY = intPreferencesKey("auto_hide_delay_sec")
        val QUICK_TOOLS = booleanPreferencesKey("show_quick_tools")
        val OFFSET_Y = intPreferencesKey("vertical_offset_px")
        val FAVORITES = stringPreferencesKey("favorites")
    }

    private companion object {
        const val SEP = "|"
    }

    private fun Preferences.toSettings(): SidebarSettings {
        val d = SidebarSettings()
        return SidebarSettings(
            onboardingDone = this[Keys.ONBOARDING_DONE] ?: d.onboardingDone,
            sidebarEnabled = this[Keys.SIDEBAR_ENABLED] ?: d.sidebarEnabled,
            side = this[Keys.SIDE]
                ?.let { runCatching { SidebarSide.valueOf(it) }.getOrNull() } ?: d.side,
            themeMode = this[Keys.THEME]
                ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: d.themeMode,
            accentColor = this[Keys.ACCENT] ?: d.accentColor,
            opacity = this[Keys.OPACITY] ?: d.opacity,
            iconSizeDp = this[Keys.ICON_SIZE] ?: d.iconSizeDp,
            cornerRadiusDp = this[Keys.CORNER] ?: d.cornerRadiusDp,
            autoHide = this[Keys.AUTO_HIDE] ?: d.autoHide,
            autoHideDelaySec = this[Keys.AUTO_HIDE_DELAY] ?: d.autoHideDelaySec,
            showQuickTools = this[Keys.QUICK_TOOLS] ?: d.showQuickTools,
            verticalOffsetPx = this[Keys.OFFSET_Y] ?: d.verticalOffsetPx,
            favorites = this[Keys.FAVORITES]
                ?.split(SEP)
                ?.filter { it.isNotBlank() } ?: d.favorites
        )
    }

    private fun MutablePreferences.write(s: SidebarSettings) {
        this[Keys.ONBOARDING_DONE] = s.onboardingDone
        this[Keys.SIDEBAR_ENABLED] = s.sidebarEnabled
        this[Keys.SIDE] = s.side.name
        this[Keys.THEME] = s.themeMode.name
        this[Keys.ACCENT] = s.accentColor
        this[Keys.OPACITY] = s.opacity
        this[Keys.ICON_SIZE] = s.iconSizeDp
        this[Keys.CORNER] = s.cornerRadiusDp
        this[Keys.AUTO_HIDE] = s.autoHide
        this[Keys.AUTO_HIDE_DELAY] = s.autoHideDelaySec
        this[Keys.QUICK_TOOLS] = s.showQuickTools
        this[Keys.OFFSET_Y] = s.verticalOffsetPx
        this[Keys.FAVORITES] = s.favorites.joinToString(SEP)
    }
}
