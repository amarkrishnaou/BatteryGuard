package com.example.batteryguard

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Process

data class AppUsageItem(
    val appName: String,
    val packageName: String,
    val foregroundMinutes: Long
)

object UsageStatsHelper {

    fun hasUsagePermission(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun getTopAppsLast24Hours(context: Context, limit: Int = 6): List<AppUsageItem> {
        if (!hasUsagePermission(context)) return emptyList()

        val usageStatsManager =
            context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val endTime = System.currentTimeMillis()
        val startTime = endTime - 24L * 60L * 60L * 1000L

        val stats = usageStatsManager.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY,
            startTime,
            endTime
        ).orEmpty()

        val pm = context.packageManager
        val aggregated = mutableMapOf<String, Long>()
        for (entry in stats) {
            if (entry.totalTimeInForeground <= 0L) continue
            aggregated[entry.packageName] =
                (aggregated[entry.packageName] ?: 0L) + entry.totalTimeInForeground
        }

        return aggregated.entries
            .sortedByDescending { it.value }
            .filter { it.key != context.packageName }
            .map { (pkg, ms) ->
                val label = try {
                    val info = pm.getApplicationInfo(pkg, 0)
                    pm.getApplicationLabel(info).toString()
                } catch (_: PackageManager.NameNotFoundException) {
                    pkg
                }
                AppUsageItem(
                    appName = label,
                    packageName = pkg,
                    foregroundMinutes = (ms / 60_000L).coerceAtLeast(1L)
                )
            }
            .take(limit)
    }
}
