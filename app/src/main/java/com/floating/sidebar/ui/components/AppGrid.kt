package com.floating.sidebar.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.floating.sidebar.data.model.AppInfo

@Composable
fun AppGrid(
    apps: List<AppInfo>,
    modifier: Modifier = Modifier,
    selected: Set<String> = emptySet(),
    iconSize: Dp = 52.dp,
    onLongClick: ((AppInfo) -> Unit)? = null,
    onClick: (AppInfo) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(76.dp),
        modifier = modifier,
        contentPadding = PaddingValues(8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(apps, key = { it.packageName }) { app ->
            AppIcon(
                app = app,
                iconSize = iconSize,
                selected = app.packageName in selected,
                onLongClick = onLongClick?.let { handler -> { handler(app) } },
                onClick = { onClick(app) }
            )
        }
    }
}
