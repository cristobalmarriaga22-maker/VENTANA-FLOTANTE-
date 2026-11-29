package com.floating.sidebar.launcher

import android.app.ActivityOptions
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Rect
import com.floating.sidebar.data.RecentAppsRepository

/**
 * Lanza apps instaladas mediante su intent de lanzador oficial.
 *
 * El modo "ventana" usa launch bounds y LAUNCH_ADJACENT: solo tiene efecto en
 * dispositivos con ventanas libres / multiventana. En el resto, la app se abre normal.
 */
class AppLauncher(
    context: Context,
    private val recents: RecentAppsRepository
) {
    private val appContext = context.applicationContext

    val supportsWindowed: Boolean =
        appContext.packageManager.hasSystemFeature(PackageManager.FEATURE_FREEFORM_WINDOW_MANAGEMENT)

    fun launch(packageName: String, windowed: Boolean = false): Boolean {
        val intent = appContext.packageManager.getLaunchIntentForPackage(packageName)
            ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        val options = if (windowed && supportsWindowed) {
            intent.addFlags(Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT)
            ActivityOptions.makeBasic().setLaunchBounds(windowBounds()).toBundle()
        } else {
            null
        }

        return try {
            appContext.startActivity(intent, options)
            recents.record(packageName)
            true
        } catch (e: ActivityNotFoundException) {
            false
        } catch (e: SecurityException) {
            false
        }
    }

    private fun windowBounds(): Rect {
        val dm = appContext.resources.displayMetrics
        val w = (dm.widthPixels * 0.8f).toInt()
        val h = (dm.heightPixels * 0.7f).toInt()
        val left = (dm.widthPixels - w) / 2
        val top = (dm.heightPixels - h) / 2
        return Rect(left, top, left + w, top + h)
    }
}
