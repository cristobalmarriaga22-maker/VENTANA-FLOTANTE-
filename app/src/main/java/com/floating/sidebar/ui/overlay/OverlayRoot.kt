package com.floating.sidebar.ui.overlay

import android.content.Context
import android.view.KeyEvent
import android.view.MotionEvent
import android.widget.FrameLayout

/**
 * Raíz de la ventana overlay. Detecta toques fuera de la barra y la tecla Atrás
 * (solo llega cuando la ventana tiene foco, es decir, durante la búsqueda).
 */
class OverlayRoot(context: Context) : FrameLayout(context) {

    var onBack: (() -> Unit)? = null
    var onOutsideTouch: (() -> Unit)? = null

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_BACK) {
            if (event.action == KeyEvent.ACTION_UP) onBack?.invoke()
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (ev.action == MotionEvent.ACTION_OUTSIDE) {
            onOutsideTouch?.invoke()
            return true
        }
        return super.dispatchTouchEvent(ev)
    }
}
