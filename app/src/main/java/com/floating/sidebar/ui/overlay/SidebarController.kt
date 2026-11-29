package com.floating.sidebar.ui.overlay

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.floating.sidebar.data.model.AppInfo

enum class SidebarPanel { FAVORITES, RECENTS, SEARCH, ALL }

/** Estado observable de la barra (lo comparten la ventana y la UI Compose). */
class SidebarController {
    var expanded by mutableStateOf(false)
    var panel by mutableStateOf(SidebarPanel.FAVORITES)
    var hidden by mutableStateOf(false)
    var windowed by mutableStateOf(false)
    var interactionTick by mutableIntStateOf(0)
    var recents by mutableStateOf<List<AppInfo>>(emptyList())
    var usageAccess by mutableStateOf(false)

    fun toggle(target: SidebarPanel) {
        if (expanded && panel == target) {
            expanded = false
        } else {
            panel = target
            expanded = true
        }
    }

    fun collapse() {
        expanded = false
    }

    fun touch() {
        hidden = false
        interactionTick++
    }
}

/** Acciones que la UI delega en el gestor de ventana. */
class SidebarActions(
    val launch: (packageName: String, windowed: Boolean) -> Unit,
    val toggleFavorite: (packageName: String) -> Unit,
    val openSettings: () -> Unit,
    val stop: () -> Unit,
    val dragStart: (localX: Float, localY: Float) -> Unit,
    val drag: (localX: Float, localY: Float) -> Unit,
    val dragEnd: () -> Unit,
    val setSearchFocus: (Boolean) -> Unit,
    val refreshRecents: () -> Unit
)
