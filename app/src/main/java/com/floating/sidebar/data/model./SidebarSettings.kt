package com.floating.sidebar.data.model

enum class SidebarSide { LEFT, RIGHT }

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class SidebarSettings(
    val onboardingDone: Boolean = false,
    val sidebarEnabled: Boolean = false,
    val side: SidebarSide = SidebarSide.RIGHT,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentColor: Long = 0xFF6750A4L,
    val opacity: Float = 0.85f,
    val iconSizeDp: Int = 44,
    val cornerRadiusDp: Int = 24,
    val autoHide: Boolean = true,
    val autoHideDelaySec: Int = 3,
    val showQuickTools: Boolean = true,
    val verticalOffsetPx: Int = 400,
    val favorites: List<String> = emptyList()
)
