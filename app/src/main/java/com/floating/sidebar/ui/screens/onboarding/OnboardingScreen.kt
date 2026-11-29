package com.floating.sidebar.ui.screens.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.floating.sidebar.data.model.AppInfo
import com.floating.sidebar.data.model.SidebarSide
import com.floating.sidebar.ui.components.AppGrid

private const val LAST_STEP = 5

@Composable
fun OnboardingScreen(
    apps: List<AppInfo>,
    favorites: Set<String>,
    side: SidebarSide,
    overlayGranted: Boolean,
    notificationsGranted: Boolean,
    onRequestOverlay: () -> Unit,
    onRequestNotifications: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onSideChange: (SidebarSide) -> Unit,
    onFinish: () -> Unit
) {
    var step by rememberSaveable { mutableStateOf(0) }
    val canContinue = if (step == 2) overlayGranted else true

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            StepIndicator(
                current = step,
                total = LAST_STEP + 1,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Spacer(Modifier.height(16.dp))

            AnimatedContent(
                targetState = step,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                transitionSpec = {
                    val forward = targetState > initialState
                    (slideInHorizontally { if (forward) it else -it } + fadeIn()) togetherWith
                        (slideOutHorizontally { if (forward) -it else it } + fadeOut())
                },
                label = "onboarding_step"
            ) { current ->
                when (current) {
                    0 -> WelcomeStep()
                    1 -> ExplanationStep()
                    2 -> PermissionsStep(
                        overlayGranted = overlayGranted,
                        notificationsGranted = notificationsGranted,
                        onRequestOverlay = onRequestOverlay,
                        onRequestNotifications = onRequestNotifications
                    )
                    3 -> FavoritesStep(
                        apps = apps,
                        favorites = favorites,
                        onToggleFavorite = onToggleFavorite
                    )
                    4 -> SideStep(side = side, onSideChange = onSideChange)
                    else -> ActivateStep(favoritesCount = favorites.size, side = side)
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (step > 0) {
                    TextButton(onClick = { step -= 1 }) { Text("Atrás") }
                } else {
                    Spacer(Modifier.width(1.dp))
                }
                Button(
                    onClick = { if (step == LAST_STEP) onFinish() else step += 1 },
                    enabled = canContinue
                ) {
                    Text(if (step == LAST_STEP) "Activar barra" else "Siguiente")
                }
            }
        }
    }
}

@Composable
private fun StepIndicator(current: Int, total: Int, modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(total) { index ->
            val width by animateDpAsState(
                targetValue = if (index == current) 24.dp else 8.dp,
                label = "dot_width"
            )
            Box(
                modifier = Modifier
                    .height(8.dp)
                    .width(width)
                    .clip(CircleShape)
                    .background(
                        if (index <= current) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant
                    )
            )
        }
    }
}

@Composable
private fun StepLayout(
    icon: ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    centered: Boolean = true,
    iconBox: Dp = 88.dp,
    content: @Composable ColumnScope.() -> Unit = {}
) {
    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = if (centered) Arrangement.Center else Arrangement.Top
    ) {
        Box(
            modifier = Modifier
                .size(iconBox)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(iconBox / 2)
            )
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(16.dp))
        content()
    }
}

@Composable
private fun WelcomeStep() {
    StepLayout(
        icon = Icons.Rounded.Dashboard,
        title = "Bienvenido a Floating Sidebar",
        body = "Una barra lateral flotante para abrir tus apps favoritas desde cualquier pantalla."
    )
}

@Composable
private fun ExplanationStep() {
    StepLayout(
        icon = Icons.Rounded.SwapHoriz,
        title = "Así funciona",
        body = "La barra vive en el borde de tu pantalla. Tócala para expandirla, " +
            "arrástrala para moverla y úsala para lanzar apps, buscar o ver las recientes. " +
            "Se oculta sola cuando no la usas."
    )
}

@Composable
private fun PermissionsStep(
    overlayGranted: Boolean,
    notificationsGranted: Boolean,
    onRequestOverlay: () -> Unit,
    onRequestNotifications: () -> Unit
) {
    StepLayout(
        icon = Icons.Rounded.Security,
        title = "Permisos necesarios",
        body = "Solo pedimos lo imprescindible. Puedes revocarlos cuando quieras desde los ajustes del sistema.",
        centered = false
    ) {
        PermissionRow(
            title = "Mostrar sobre otras apps",
            description = "Obligatorio. Permite dibujar la barra encima de otras aplicaciones.",
            granted = overlayGranted,
            onRequest = onRequestOverlay
        )
        Spacer(Modifier.height(12.dp))
        PermissionRow(
            title = "Notificaciones",
            description = "Opcional. Muestra el aviso del servicio que mantiene activa la barra.",
            granted = notificationsGranted,
            onRequest = onRequestNotifications
        )
    }
}

@Composable
private fun PermissionRow(
    title: String,
    description: String,
    granted: Boolean,
    onRequest: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(12.dp))
            if (granted) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Concedido",
                    tint = MaterialTheme.colorScheme.primary
                )
            } else {
                FilledTonalButton(onClick = onRequest) { Text("Conceder") }
            }
        }
    }
}

@Composable
private fun FavoritesStep(
    apps: List<AppInfo>,
    favorites: Set<String>,
    onToggleFavorite: (String) -> Unit
) {
    StepLayout(
        icon = Icons.Rounded.Star,
        title = "Elige tus favoritas",
        body = "Toca las apps que quieres tener siempre a mano.",
        centered = false,
        iconBox = 56.dp
    ) {
        AppGrid(
            apps = apps,
            selected = favorites,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            onClick = { onToggleFavorite(it.packageName) }
        )
    }
}

@Composable
private fun SideStep(side: SidebarSide, onSideChange: (SidebarSide) -> Unit) {
    StepLayout(
        icon = Icons.Rounded.SwapHoriz,
        title = "¿En qué lado?",
        body = "Elige el borde de la pantalla donde aparecerá la barra. Podrás cambiarlo después.",
        centered = false
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally)
        ) {
            SideOption("Izquierda", SidebarSide.LEFT, side == SidebarSide.LEFT) {
                onSideChange(SidebarSide.LEFT)
            }
            SideOption("Derecha", SidebarSide.RIGHT, side == SidebarSide.RIGHT) {
                onSideChange(SidebarSide.RIGHT)
            }
        }
    }
}

@Composable
private fun SideOption(
    label: String,
    option: SidebarSide,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    Surface(
        modifier = Modifier
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(width = 70.dp, height = 120.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Box(
                    modifier = Modifier
                        .align(
                            if (option == SidebarSide.LEFT) Alignment.CenterStart
                            else Alignment.CenterEnd
                        )
                        .padding(horizontal = 6.dp)
                        .size(width = 10.dp, height = 52.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}

@Composable
private fun ActivateStep(favoritesCount: Int, side: SidebarSide) {
    val sideText = if (side == SidebarSide.LEFT) "izquierda" else "derecha"
    StepLayout(
        icon = Icons.Rounded.CheckCircle,
        title = "Todo listo",
        body = "Has elegido $favoritesCount favoritas y la barra a la $sideText. " +
            "Pulsa «Activar barra» para empezar. Podrás cambiarlo todo en Ajustes."
    )
}
