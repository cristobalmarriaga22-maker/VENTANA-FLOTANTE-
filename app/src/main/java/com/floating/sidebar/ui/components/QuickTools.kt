package com.floating.sidebar.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

data class QuickTool(
    val id: String,
    val icon: ImageVector,
    val label: String,
    val onClick: () -> Unit
)

@Composable
fun QuickToolButton(
    tool: QuickTool,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    tint: Color = MaterialTheme.colorScheme.onSurface
) {
    IconButton(
        onClick = tool.onClick,
        modifier = modifier.size(size)
    ) {
        Icon(
            imageVector = tool.icon,
            contentDescription = tool.label,
            tint = tint
        )
    }
}

@Composable
fun QuickToolsPanel(
    tools: List<QuickTool>,
    modifier: Modifier = Modifier,
    vertical: Boolean = true,
    buttonSize: Dp = 40.dp
) {
    if (vertical) {
        Column(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            tools.forEach { QuickToolButton(it, size = buttonSize) }
        }
    } else {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            tools.forEach { QuickToolButton(it, size = buttonSize) }
        }
    }
}
