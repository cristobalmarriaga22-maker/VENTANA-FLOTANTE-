package com.floating.sidebar.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.floating.sidebar.FloatingSidebarApp
import com.floating.sidebar.utils.PermissionUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Servicio en primer plano (tipo specialUse) que mantiene viva la barra flotante.
 */
class FloatingService : LifecycleService() {

    private val container by lazy { (application as FloatingSidebarApp).container }
    private var windowManager: FloatingWindowManager? = null
    private var startFailed = false
    private var receiverRegistered = false

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            lifecycleScope.launch { container.appRepository.refresh() }
        }
    }

    override fun onCreate() {
        super.onCreate()
        ServiceNotification.ensureChannel(this)

        if (!startInForeground()) {
            startFailed = true
            stopSelf()
            return
        }
        _running.value = true

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(
            this, packageReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED
        )
        receiverRegistered = true

        lifecycleScope.launch { container.appRepository.refresh() }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)

        if (startFailed) return START_NOT_STICKY

        if (intent?.action == ACTION_STOP) {
            shutdown()
            return START_NOT_STICKY
        }

        if (!PermissionUtils.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }

        if (windowManager == null) {
            windowManager = FloatingWindowManager(
                context = this,
                container = container,
                scope = lifecycleScope,
                onStopRequested = ::shutdown
            ).also { it.attach() }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        windowManager?.detach()
        windowManager = null
        if (receiverRegistered) {
            runCatching { unregisterReceiver(packageReceiver) }
            receiverRegistered = false
        }
        _running.value = false
        super.onDestroy()
    }

    /** Detiene la barra y deja constancia en los ajustes de que está desactivada. */
    private fun shutdown() {
        container.appScope.launch {
            container.settingsManager.update { it.copy(sidebarEnabled = false) }
        }
        stopSelf()
    }

    private fun startInForeground(): Boolean = try {
        val notification = ServiceNotification.build(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                ServiceNotification.NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(ServiceNotification.NOTIFICATION_ID, notification)
        }
        true
    } catch (e: Exception) {
        // Android 12+ puede impedir arrancar un servicio en primer plano desde segundo plano.
        false
    }

    companion object {
        const val ACTION_STOP = "com.floating.sidebar.action.STOP"

        private val _running = MutableStateFlow(false)
        val running: StateFlow<Boolean> = _running.asStateFlow()

        fun start(context: Context) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, FloatingService::class.java)
            )
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, FloatingService::class.java))
        }
    }
}
