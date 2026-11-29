package com.floating.sidebar.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.floating.sidebar.data.model.AppInfo
import com.floating.sidebar.data.model.SidebarSettings
import com.floating.sidebar.ui.components.AppIcon

@Composable
fun HomeScreen(
    settings: SidebarSettings,
    apps: List<AppInfo>,
    recents: List<AppInfo>,
    overlayGranted: Boolean,
    usageAccessGranted: Boolean,
    batteryUnrestricted: Boolean,
    serviceRunning: Boolean,
    onToggleService: (Boolean) -> Unit,
    onRequestOverlay: () -> Unit,
    onRequestUsageAccess: () -> Unit,
    onRequestBattery: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onLaunch: (String) -> Unit,
    onOpenSettings: () -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    val byPackage = remember(apps) { apps.associateBy { it.packageName } }
    val favoriteApps = remember(apps, settings.favorites) {
        settings.favorites.mapNotNull { byPackage[it] }
    }
    val favoriteSet = remember(settings.favorites) { settings.favorites.toSet() }
    val filtered = remember(apps, query) {
        if (query.isBlank()) apps
        else apps.filter { it.label.contains(query, ignoreCase = true) }
    }
    val fullLine: LazyGridItemSpanScope.() -> GridItemSpan = { GridItemSpan(maxLineSpan) }

    Scaffold { padding ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(80.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(span = fullLine) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Floating Sidebar",
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Ajustes")
                    }
                }
            }

            item(span = fullLine) {
                StatusCard(
                    running = serviceRunning,
                    enabled = overlayGranted,
                    onToggle = onToggleService
                )
            }

            if (!overlayGranted) {
                item(span = fullLine) {
                    PermissionCard(
                        title = "Falta un permiso",
                        body = "Para mostrar la barra necesitas permitir «Mostrar sobre otras apps».",
                        action = "Conceder",
                        required = true,
                        onAction = onRequestOverlay
                    )
                }
            }
            if (!batteryUnrestricted) {
                item(span = fullLine) {
                    PermissionCard(
                        title = "Mantener la barra activa",
                        body = "Excluye la app de la optimización de batería para que el sistema no cierre la barra.",
                        action = "Ajustar",
                        required = false,
                        onAction = onRequestBattery
                    )
                }
            }
            if (!usageAccessGranted) {
                item(span = fullLine) {
                    PermissionCard(
                        title = "Apps recientes (opcional)",
                        body = "Concede «Acceso de uso» para mostrar tus apps usadas recientemente.",
                        action = "Conceder",
                        required = false,
                        onAction = onRequestUsageAccess
                    )
                }
            }

            if (recents.isNotEmpty()) {
                item(span = fullLine) {
                    Column {
                        SectionTitle("Recientes", "Toca para abrir")
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            items(recents, key = { it.packageName }) { app ->
                                AppIcon(app = app, onClick = { onLaunch(app.packageName) })
                            }
                        }
                    }
                }
            }

            item(span = fullLine) {
                SectionTitle("Favoritas", "Toca para abrir, mantén pulsado para quitar")
            }
            if (favoriteApps.isEmpty()) {
                item(span = fullLine) {
                    Text(
                        text = "Aún no tienes favoritas. Añádelas desde la lista de abajo.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(favoriteApps, key = { "fav:${it.packageName}" }) { app ->
                    AppIcon(
                        app = app,
                        onLongClick = { onToggleFavorite(app.packageName) },
                        onClick = { onLaunch(app.packageName) }
                    )
                }
            }

            item(span = fullLine) {
                Column {
                    SectionTitle("Todas las apps", "Toca para añadir o quitar de favoritas")
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        placeholder = { Text("Buscar aplicaciones") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Borrar búsqueda")
                                }
                            }
                        }
                    )
                }
            }
            if (filtered.isEmpty()) {
                item(span = fullLine) {
                    Text(
                        text = "Sin resultados",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(filtered, key = { "app:${it.packageName}" }) { app ->
                    AppIcon(
                        app = app,
                        selected = app.packageName in favoriteSet,
                        onClick = { onToggleFavorite(app.packageName) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String, subtitle: String) {
    Column(modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun StatusCard(
    running: Boolean,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (running) "Barra activa" else "Barra desactivada",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = if (running) "Visible en el borde de la pantalla"
                    else "Actívala para usarla sobre otras apps",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Spacer(Modifier.width(12.dp))
            Switch(checked = running, onCheckedChange = onToggle, enabled = enabled)
        }
    }
}

@Composable
private fun PermissionCard(
    title: String,
    body: String,
    action: String,
    required: Boolean,
    onAction: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (required) MaterialTheme.colorScheme.errorContainer
            else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(body, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(12.dp))
            Button(onClick = onAction) { Text(action) }
        }
    }
}
