package com.unrot.data.usage

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Process
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UsageStatsReader @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val usageStatsManager: UsageStatsManager? =
        context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager

    fun hasUsageAccess(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun currentForegroundPackage(sinceMillis: Long, nowMillis: Long = System.currentTimeMillis()): String? {
        val manager = usageStatsManager ?: return null
        
        // Strategy 1: Recent transition events
        val events = manager.queryEvents(sinceMillis, nowMillis)
        val event = UsageEvents.Event()
        var lastForegroundFromEvents: String? = null
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND ||
                event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
            ) {
                lastForegroundFromEvents = event.packageName
            }
        }
        if (lastForegroundFromEvents != null) return lastForegroundFromEvents

        // Strategy 2: Fallback to querying most recently used app in the window
        // Using a slightly larger window to catch the latest state if polling missed the event
        val stats = manager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, nowMillis - 5000, nowMillis)
        return stats?.maxByOrNull { it.lastTimeUsed }?.packageName
    }

    fun getTotalScreenTime(startTime: Long, endTime: Long = System.currentTimeMillis()): Int {
        val manager = usageStatsManager ?: return 0
        val pm = context.packageManager
        
        // Get all packages with a launcher icon
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val launcherPackages = pm.queryIntentActivities(launcherIntent, 0)
            .map { it.activityInfo.packageName }
            .toSet()

        val stats = manager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startTime, endTime)
        
        // Sum foreground time only for launcher apps, excluding our own app
        val totalMillis = stats?.filter { it.packageName in launcherPackages && it.packageName != context.packageName }
            ?.sumOf { it.totalTimeInForeground } ?: 0L

        return (totalMillis / 1000).toInt()
    }
}
