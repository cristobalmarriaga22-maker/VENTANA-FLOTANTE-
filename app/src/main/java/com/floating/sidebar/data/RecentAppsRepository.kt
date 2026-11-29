package com.floating.sidebar.data

import android.app.usage.UsageStatsManager
import android.content.Context
import com.floating.sidebar.utils.PermissionUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Apps recientes:
 *  - Con "Acceso de uso" concedido: uso real del sistema (UsageStatsManager).
 *  - Siempre: las apps abiertas desde Floating Sidebar.
 */
class RecentAppsRepository(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("recent_apps", Context.MODE_PRIVATE)

    fun hasUsageAccess(): Boolean = PermissionUtils.hasUsageAccess(appContext)

    fun record(packageName: String) {
        val list = loadOwn().toMutableList()
        list.remove(packageName)
        list.add(0, packageName)
        prefs.edit()
            .putString(KEY_OWN, list.take(MAX_OWN).joinToString(SEP))
            .apply()
    }

    suspend fun recentPackages(limit: Int): List<String> = withContext(Dispatchers.IO) {
        val usage = if (hasUsageAccess()) queryUsage() else emptyList()
        (usage + loadOwn())
            .distinct()
            .filter { it != appContext.packageName }
            .take(limit)
    }

    private fun loadOwn(): List<String> =
        prefs.getString(KEY_OWN, null)
            ?.split(SEP)
            ?.filter { it.isNotBlank() }
            ?: emptyList()

    private fun queryUsage(): List<String> {
        val usm = appContext.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val end = System.currentTimeMillis()
        val stats = runCatching {
            usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, end - THREE_DAYS_MS, end)
        }.getOrNull().orEmpty()
        return stats
            .filter { it.lastTimeUsed > 0 }
            .sortedByDescending { it.lastTimeUsed }
            .map { it.packageName }
    }

    private companion object {
        const val KEY_OWN = "own"
        const val SEP = "|"
        const val MAX_OWN = 20
        const val THREE_DAYS_MS = 3L * 24 * 60 * 60 * 1000
    }
}
