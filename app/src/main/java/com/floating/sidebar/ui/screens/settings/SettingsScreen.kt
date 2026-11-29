package com.floating.sidebar.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.floating.sidebar.BuildConfig
import com.floating.sidebar.data.model.SidebarSettings
import com.floating.sidebar.data.model.SidebarSide
import com.floating.sidebar.data.model.ThemeMode
import com.floating.sidebar.ui.theme.AccentOptions
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: SidebarSettings,
    onChange: (SidebarSettings) -> Unit,
    onBack: () -> Unit,
    onReopenOnboarding: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Ajustes") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Atrás")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            SettingsSection("Apariencia") {
                Text("Tema", style = MaterialTheme.typography.bodyLarge)
                ChoiceChips(
                    options = listOf(
                        "Sistema" to ThemeMode.SYSTEM,
                        "Claro" to ThemeMode.LIGHT,
                        "Oscuro" to ThemeMode.DARK
                    ),
                    selected = settings.themeMode,
                    onSelect = { onChange(settings.copy(themeMode = it)) }
                )

                Text("Color de acento", style = MaterialTheme.typography.bodyLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AccentOptions.forEach { argb ->
                        AccentDot(
                            color = Color(argb),
                            selected = settings.accentColor == argb,
                            onClick = { onChange(settings.copy(accentColor = argb)) }
                        )
                    }
                }

                SliderSetting(
                    title = "Transparencia",
                    value = settings.opacity,
                    range = 0.3f..1f,
                    label = { "${(it * 100).roundToInt()} %" },
                    onCommit = { onChange(settings.copy(opacity = it)) }
                )
                SliderSetting(
                    title = "Tamaño de iconos",
                    value = settings.iconSizeDp.toFloat(),
                    range = 32f..64f,
                    label = { "${it.roundToInt()} dp" },
                    onCommit = { onChange(settings.copy(iconSizeDp = it.roundToInt())) }
                )
                SliderSetting(
                    title = "Esquinas redondeadas",
                    value = settings.cornerRadiusDp.toFloat(),
                    range = 8f..36f,
                    label = { "${it.roundToInt()} dp" },
                    onCommit = { onChange(settings.copy(cornerRadiusDp = it.roundToInt())) }
                )
            }

            SettingsSection("Barra") {
                Text("Lado de la pantalla", style = MaterialTheme.typography.bodyLarge)
                ChoiceChips(
                    options = listOf(
                        "Izquierda" to SidebarSide.LEFT,
                        "Derecha" to SidebarSide.RIGHT
                    ),
                    selected = settings.side,
                    onSelect = { onChange(settings.copy(side = it)) }
                )
                SwitchRow(
                    title = "Ocultar automáticamente",
                    subtitle = "La barra se contrae sola cuando no la usas",
                    checked = settings.autoHide,
                    onCheckedChange = { onChange(settings.copy(autoHide = it)) }
                )
                if (settings.autoHide) {
                    SliderSetting(
                        title = "Tiempo antes de ocultarse",
                        value = settings.autoHideDelaySec.toFloat(),
                        range = 1f..10f,
                        label = { "${it.roundToInt()} s" },
                        onCommit = { onChange(settings.copy(autoHideDelaySec = it.roundToInt())) }
                    )
                }
                SwitchRow(
                    title = "Herramientas rápidas",
                    subtitle = "Muestra búsqueda, recientes y ajustes en la barra",
                    checked = settings.showQuickTools,
                    onCheckedChange = { onChange(settings.copy(showQuickTools = it)) }
                )
            }

            SettingsSection("Acerca de") {
                Text(
                    text = "Floating Sidebar ${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodyLarge
                )
                OutlinedButton(onClick = onReopenOnboarding) {
                    Text("Repetir asistente de configuración")
                }
            }
        }
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> ChoiceChips(
    options: List<Pair<String, T>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (label, value) ->
            FilterChip(
                selected = value == selected,
                onClick = { onSelect(value) },
                label = { Text(label) }
            )
        }
    }
}

@Composable
private fun AccentDot(color: Color, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(color)
            .then(
                if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                else Modifier
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Seleccionado",
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun SliderSetting(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    label: (Float) -> String,
    onCommit: (Float) -> Unit
) {
    var local by remember(value) { mutableFloatStateOf(value) }
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = label(local),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = local,
            onValueChange = { local = it },
            onValueChangeFinished = { onCommit(local) },
            valueRange = range
        )
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
