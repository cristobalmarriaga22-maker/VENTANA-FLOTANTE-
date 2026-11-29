package com.floating.sidebar.ui.overlay

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.floating.sidebar.data.model.AppInfo
import com.floating.sidebar.data.model.SidebarSettings
import com.floating.sidebar.data.model.SidebarSide
import com.floating.sidebar.ui.components.AppIcon
import com.floating.sidebar.ui.components.GlassSurface
import com.floating.sidebar.ui.components.QuickTool
import com.floating.sidebar.ui.components.QuickToolsPanel
import com.floating.sidebar.ui.theme.FloatingSidebarTheme
import kotlinx.coroutines.delay

private const val MAX_BAR_FAVORITES = 4

@Composable
fun SidebarOverlay(
    controller: SidebarController,
    actions: SidebarActions,
    settings: SidebarSettings,
    apps: List<AppInfo>,
    supportsWindowed: Boolean
) {
    FloatingSidebarTheme(
        themeMode = settings.themeMode,
        accent = Color(settings.accentColor)
    ) {
        val isLeft = settings.side == SidebarSide.LEFT
        val byPackage = remember(apps) { apps.associateBy { it.packageName } }
        val favorites = remember(apps, settings.favorites) {
            settings.favorites.mapNotNull { byPackage[it] }
        }
        val hiddenNow = controller.hidden && !controller.expanded
        val searching = controller.expanded && controller.panel == SidebarPanel.SEARCH
        val screenHeightDp = LocalConfiguration.current.screenHeightDp

        // Ocultar automáticamente tras un tiempo sin interacción.
        LaunchedEffect(
            settings.autoHide,
            settings.autoHideDelaySec,
            controller.expanded,
            controller.interactionTick
        ) {
            if (settings.autoHide && !controller.expanded) {
                delay(settings.autoHideDelaySec * 1000L)
                controller.hidden = true
            } else {
                controller.hidden = false
            }
        }

        // La ventana solo pide foco (teclado) durante la búsqueda.
        LaunchedEffect(searching) { actions.setSearchFocus(searching) }

        LaunchedEffect(controller.expanded, controller.panel) {
            if (controller.expanded && controller.panel == SidebarPanel.RECENTS) {
                actions.refreshRecents()
            }
        }

        Box(
            modifier = Modifier.pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.type == PointerEventType.Press) controller.interactionTick++
                    }
                }
            }
        ) {
            AnimatedVisibility(
                visible = hiddenNow,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                HiddenHandle(isLeft = isLeft, onClick = { controller.touch() })
            }

            AnimatedVisibility(
                visible = !hiddenNow,
                enter = fadeIn() + slideInHorizontally { if (isLeft) -it else it },
                exit = fadeOut() + slideOutHorizontally { if (isLeft) -it else it }
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    if (!isLeft) {
                        PanelHost(controller, actions, settings, apps, favorites, supportsWindowed, screenHeightDp, isLeft)
                    }
                    SidebarBar(controller, actions, settings, favorites, (screenHeightDp * 0.85f).dp)
                    if (isLeft) {
                        PanelHost(controller, actions, settings, apps, favorites, supportsWindowed, screenHeightDp, isLeft)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------- barra

@Composable
private fun SidebarBar(
    controller: SidebarController,
    actions: SidebarActions,
    settings: SidebarSettings,
    favorites: List<AppInfo>,
    maxHeight: Dp
) {
    val tools = listOf(
        QuickTool("recents", Icons.Rounded.History, "Recientes") {
            controller.toggle(SidebarPanel.RECENTS)
        },
        QuickTool("search", Icons.Rounded.Search, "Buscar") {
            controller.toggle(SidebarPanel.SEARCH)
        },
        QuickTool("all", Icons.Rounded.Apps, "Todas las apps") {
            controller.toggle(SidebarPanel.ALL)
        },
        QuickTool("settings", Icons.Rounded.Settings, "Ajustes") { actions.openSettings() },
        QuickTool("close", Icons.Rounded.PowerSettingsNew, "Detener barra") { actions.stop() }
    )

    GlassSurface(
        cornerRadius = settings.cornerRadiusDp.dp,
        opacity = settings.opacity
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            DragHandle(actions)
            Column(
                modifier = Modifier
                    .heightIn(max = maxHeight)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = { controller.toggle(SidebarPanel.FAVORITES) },
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = if (controller.expanded) Icons.Rounded.Close else Icons.Rounded.Menu,
                        contentDescription = "Abrir o cerrar menú",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                favorites.take(MAX_BAR_FAVORITES).forEach { app ->
                    key(app.packageName) {
                        AppIcon(
                            app = app,
                            iconSize = settings.iconSizeDp.dp,
                            showLabel = false,
                            onClick = { actions.launch(app.packageName, controller.windowed) }
                        )
                    }
                }

                if (settings.showQuickTools) {
                    HorizontalDivider(
                        modifier = Modifier
                            .width(28.dp)
                            .padding(vertical = 4.dp)
                    )
                    QuickToolsPanel(tools = tools)
                }
            }
        }
    }
}

@Composable
private fun DragHandle(actions: SidebarActions) {
    Box(
        modifier = Modifier
            .size(width = 48.dp, height = 22.dp)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset -> actions.dragStart(offset.x, offset.y) },
                    onDragEnd = { actions.dragEnd() },
                    onDragCancel = { actions.dragEnd() }
                ) { change, _ ->
                    change.consume()
                    actions.drag(change.position.x, change.position.y)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = 28.dp, height = 4.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f))
        )
    }
}

@Composable
private fun HiddenHandle(isLeft: Boolean, onClick: () -> Unit) {
    val shape = if (isLeft) {
        RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp)
    } else {
        RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp)
    }
    Box(
        modifier = Modifier
            .size(width = 26.dp, height = 80.dp)
            .clickable(onClick = onClick),
        contentAlignment = if (isLeft) Alignment.CenterStart else Alignment.CenterEnd
    ) {
        Box(
            modifier = Modifier
                .size(width = 10.dp, height = 64.dp)
                .clip(shape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
        )
    }
}

// ---------------------------------------------------------------------- panel

@Composable
private fun PanelHost(
    controller: SidebarController,
    actions: SidebarActions,
    settings: SidebarSettings,
    apps: List<AppInfo>,
    favorites: List<AppInfo>,
    supportsWindowed: Boolean,
    screenHeightDp: Int,
    isLeft: Boolean
) {
    AnimatedVisibility(
        visible = controller.expanded,
        enter = expandHorizontally(
            expandFrom = if (isLeft) Alignment.Start else Alignment.End
        ) + fadeIn(),
        exit = shrinkHorizontally(
            shrinkTowards = if (isLeft) Alignment.Start else Alignment.End
        ) + fadeOut()
    ) {
        GlassSurface(
            modifier = Modifier
                .padding(start = if (isLeft) 8.dp else 0.dp, end = if (isLeft) 0.dp else 8.dp)
                .width(272.dp)
                .heightIn(max = (screenHeightDp * 0.8f).dp),
            cornerRadius = settings.cornerRadiusDp.dp,
            opacity = settings.opacity
        ) {
            PanelContent(controller, actions, settings, apps, favorites, supportsWindowed)
        }
    }
}

@Composable
private fun PanelContent(
    controller: SidebarController,
    actions: SidebarActions,
    settings: SidebarSettings,
    apps: List<AppInfo>,
    favorites: List<AppInfo>,
    supportsWindowed: Boolean
) {
    val iconSize = minOf(settings.iconSizeDp, 48).dp
    val title = when (controller.panel) {
        SidebarPanel.FAVORITES -> "Favoritas"
        SidebarPanel.RECENTS -> "Recientes"
        SidebarPanel.SEARCH -> "Buscar"
        SidebarPanel.ALL -> "Todas las apps"
    }

    Column(modifier = Modifier.padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            if (supportsWindowed) {
                Text(
                    text = "Ventana",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Switch(
                    checked = controller.windowed,
                    onCheckedChange = { controller.windowed = it },
                    modifier = Modifier.scale(0.75f)
                )
            }
        }
        Spacer(Modifier.height(8.dp))

        val onLaunch: (AppInfo) -> Unit = { actions.launch(it.packageName, controller.windowed) }
        val onFavorite: (AppInfo) -> Unit = { actions.toggleFavorite(it.packageName) }

        when (controller.panel) {
            SidebarPanel.FAVORITES -> PanelGrid(
                items = favorites,
                emptyText = "Aún no tienes favoritas. Añádelas desde la app o con pulsación larga en «Todas las apps».",
                iconSize = iconSize,
                onClick = onLaunch,
                onLongClick = onFavorite
            )

            SidebarPanel.RECENTS -> PanelGrid(
                items = controller.recents,
                emptyText = if (controller.usageAccess) {
                    "Aún no hay apps recientes."
                } else {
                    "Concede «Acceso de uso» en Floating Sidebar para ver tus apps recientes."
                },
                iconSize = iconSize,
                onClick = onLaunch,
                onLongClick = onFavorite
            )

            SidebarPanel.ALL -> {
                Text(
                    text = "Mantén pulsado para añadir o quitar de favoritas",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                PanelGrid(
                    items = apps,
                    emptyText = "No se encontraron aplicaciones.",
                    iconSize = iconSize,
                    onClick = onLaunch,
                    onLongClick = onFavorite
                )
            }

            SidebarPanel.SEARCH -> SearchPanel(
                apps = apps,
                iconSize = iconSize,
                onClick = onLaunch,
                onLongClick = onFavorite
            )
        }
    }
}

@Composable
private fun SearchPanel(
    apps: List<AppInfo>,
    iconSize: Dp,
    onClick: (AppInfo) -> Unit,
    onLongClick: (AppInfo) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val results = remember(apps, query) {
        if (query.isBlank()) apps
        else apps.filter { it.label.contains(query, ignoreCase = true) }
    }

    // La ventana tarda un instante en volverse enfocable antes de poder pedir foco.
    LaunchedEffect(Unit) {
        delay(200)
        runCatching { focusRequester.requestFocus() }
    }

    Column {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester),
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            placeholder = { Text("Buscar apps") }
        )
        Spacer(Modifier.height(8.dp))
        PanelGrid(
            items = results,
            emptyText = "Sin resultados",
            iconSize = iconSize,
            onClick = onClick,
            onLongClick = onLongClick
        )
    }
}

@Composable
private fun PanelGrid(
    items: List<AppInfo>,
    emptyText: String,
    iconSize: Dp,
    onClick: (AppInfo) -> Unit,
    onLongClick: (AppInfo) -> Unit
) {
    if (items.isEmpty()) {
        Text(
            text = emptyText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 8.dp)
        )
    } else {
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(items, key = { it.packageName }) { app ->
                AppIcon(
                    app = app,
                    iconSize = iconSize,
                    onLongClick = { onLongClick(app) },
                    onClick = { onClick(app) }
                )
            }
        }
    }
}
