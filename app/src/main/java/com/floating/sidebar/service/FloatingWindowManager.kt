package com.floating.sidebar.service

import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.floating.sidebar.AppContainer
import com.floating.sidebar.MainActivity
import com.floating.sidebar.data.model.SidebarSettings
import com.floating.sidebar.data.model.SidebarSide
import com.floating.sidebar.ui.overlay.OverlayLifecycleOwner
import com.floating.sidebar.ui.overlay.OverlayRoot
import com.floating.sidebar.ui.overlay.SidebarActions
import com.floating.sidebar.ui.overlay.SidebarController
import com.floating.sidebar.ui.overlay.SidebarOverlay
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Gestiona la ventana overlay (TYPE_APPLICATION_OVERLAY) que contiene la barra.
 * - Se ancla al borde izquierdo o derecho.
 * - Al arrastrar, se mueve libremente y al soltar se pega al borde más cercano.
 * - Solo pide foco de teclado mientras el panel de búsqueda está abierto.
 */
class FloatingWindowManager(
    private val context: Context,
    private val container: AppContainer,
    private val scope: CoroutineScope,
    private val onStopRequested: () -> Unit
) {
    private val windowManager =
        context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

    private val controller = SidebarController()
    private val lifecycleOwner = OverlayLifecycleOwner()

    private var root: OverlayRoot? = null
    private var job: Job? = null

    private var currentSettings by mutableStateOf<SidebarSettings?>(null)

    private var edgeSide = SidebarSide.RIGHT
    private var posX = 0f
    private var posY = 0f
    private var lastPointerX = 0f
    private var lastPointerY = 0f
    private var dragging = false

    private val screenWidth get() = context.resources.displayMetrics.widthPixels
    private val screenHeight get() = context.resources.displayMetrics.heightPixels

    private val params = WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT
    ).apply {
        gravity = Gravity.TOP or Gravity.END
        softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
    }

    private val actions = SidebarActions(
        launch = ::launchApp,
        toggleFavorite = ::toggleFavorite,
        openSettings = ::openSettings,
        stop = { onStopRequested() },
        dragStart = ::startDrag,
        drag = ::moveDrag,
        dragEnd = ::endDrag,
        setSearchFocus = ::setFocusable,
        refreshRecents = ::refreshRecents
    )

    fun attach() {
        if (job != null) return
        job = scope.launch {
            container.settingsManager.settings.collect { settings ->
                currentSettings = settings
                if (!dragging) applyEdge(settings.side, settings.verticalOffsetPx)
                if (root == null) addWindow()
            }
        }
    }

    fun detach() {
        job?.cancel()
        job = null
        controller.collapse()
        root?.let { view ->
            try {
                windowManager.removeView(view)
            } catch (_: IllegalArgumentException) {
                // La vista ya no estaba añadida.
            }
        }
        root = null
        lifecycleOwner.destroy()
    }

    // ------------------------------------------------------------------ ventana

    private fun addWindow() {
        val view = OverlayRoot(context).apply {
            onBack = { controller.collapse() }
            onOutsideTouch = { controller.collapse() }
        }

        val compose = ComposeView(context).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val settings = currentSettings
                if (settings != null) {
                    val apps by container.appRepository.apps.collectAsState()
                    SidebarOverlay(
                        controller = controller,
                        actions = actions,
                        settings = settings,
                        apps = apps,
                        supportsWindowed = container.appLauncher.supportsWindowed
                    )
                }
            }
        }
        view.addView(
            compose,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        lifecycleOwner.create()
        view.setViewTreeLifecycleOwner(lifecycleOwner)
        view.setViewTreeSavedStateRegistryOwner(lifecycleOwner)
        view.setViewTreeViewModelStoreOwner(lifecycleOwner)

        view.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> clampToScreen() }

        windowManager.addView(view, params)
        root = view
        lifecycleOwner.resume()
    }

    private fun updateLayout() {
        val view = root ?: return
        try {
            windowManager.updateViewLayout(view, params)
        } catch (_: IllegalArgumentException) {
            // La vista ya no estaba añadida.
        }
    }

    private fun applyEdge(side: SidebarSide, y: Int) {
        edgeSide = side
        params.gravity = Gravity.TOP or
            if (side == SidebarSide.RIGHT) Gravity.END else Gravity.START
        params.x = 0
        posX = 0f
        val clampedY = y.coerceIn(0, (screenHeight - MIN_VISIBLE_PX).coerceAtLeast(0))
        posY = clampedY.toFloat()
        params.y = clampedY
        updateLayout()
    }

    /** Evita que la barra se salga por abajo cuando crece (panel abierto). */
    private fun clampToScreen() {
        val view = root ?: return
        if (dragging || view.height == 0) return
        val maxY = (screenHeight - view.height).coerceAtLeast(0)
        if (params.y > maxY) {
            params.y = maxY
            posY = maxY.toFloat()
            updateLayout()
        }
    }

    private fun setFocusable(focusable: Boolean) {
        val hasFlag = params.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE != 0
        if (focusable && hasFlag) {
            params.flags = params.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()
            updateLayout()
        } else if (!focusable && !hasFlag) {
            params.flags = params.flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            updateLayout()
        }
    }

    // ------------------------------------------------------------------ arrastre

    private fun startDrag(localX: Float, localY: Float) {
        val view = root ?: return
        if (controller.expanded) {
            // Primero se cierra el panel; el siguiente arrastre mueve la barra.
            controller.collapse()
            return
        }
        dragging = true
        posX = if (edgeSide == SidebarSide.RIGHT) (screenWidth - view.width).toFloat() else 0f
        posY = params.y.toFloat()
        params.gravity = Gravity.TOP or Gravity.START
        params.x = posX.roundToInt()
        updateLayout()
        lastPointerX = posX + localX
        lastPointerY = posY + localY
    }

    /**
     * Las coordenadas locales cambian al mover la ventana, así que se convierten
     * a coordenadas de pantalla (posición de ventana + posición local).
     */
    private fun moveDrag(localX: Float, localY: Float) {
        if (!dragging) return
        val view = root ?: return
        val pointerX = posX + localX
        val pointerY = posY + localY
        val dx = pointerX - lastPointerX
        val dy = pointerY - lastPointerY
        lastPointerX = pointerX
        lastPointerY = pointerY

        posX = (posX + dx).coerceIn(0f, (screenWidth - view.width).coerceAtLeast(0).toFloat())
        posY = (posY + dy).coerceIn(0f, (screenHeight - view.height).coerceAtLeast(0).toFloat())
        params.x = posX.roundToInt()
        params.y = posY.roundToInt()
        updateLayout()
    }

    private fun endDrag() {
        val view = root ?: return
        if (!dragging) return
        dragging = false

        val side = if (posX + view.width / 2f < screenWidth / 2f) SidebarSide.LEFT
        else SidebarSide.RIGHT
        val y = posY.roundToInt()
        applyEdge(side, y)

        scope.launch {
            container.settingsManager.update { it.copy(side = side, verticalOffsetPx = y) }
        }
    }

    // ------------------------------------------------------------------ acciones

    private fun launchApp(packageName: String, windowed: Boolean) {
        controller.collapse()
        container.appLauncher.launch(packageName, windowed)
    }

    private fun toggleFavorite(packageName: String) {
        scope.launch { container.settingsManager.toggleFavorite(packageName) }
    }

    private fun openSettings() {
        controller.collapse()
        context.startActivity(
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        )
    }

    private fun refreshRecents() {
        scope.launch {
            val repo = container.recentAppsRepository
            controller.usageAccess = repo.hasUsageAccess()
            val packages = repo.recentPackages(MAX_RECENTS * 2)
            val byPackage = container.appRepository.apps.value.associateBy { it.packageName }
            controller.recents = packages.mapNotNull { byPackage[it] }.take(MAX_RECENTS)
        }
    }

    private companion object {
        const val MAX_RECENTS = 12
        const val MIN_VISIBLE_PX = 120
    }
}
