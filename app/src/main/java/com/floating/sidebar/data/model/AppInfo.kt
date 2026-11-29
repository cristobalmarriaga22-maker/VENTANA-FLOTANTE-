package com.floating.sidebar.data.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap

@Immutable
class AppInfo(
    val packageName: String,
    val label: String,
    val icon: ImageBitmap
) {
    override fun equals(other: Any?): Boolean =
        other is AppInfo && other.packageName == packageName

    override fun hashCode(): Int = packageName.hashCode()
}
