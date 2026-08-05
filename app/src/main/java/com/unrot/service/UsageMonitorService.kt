package com.unrot.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.lifecycle.LifecycleService
import com.unrot.R
import com.unrot.data.repository.SettingsRepository
import com.unrot.data.repository.UsageRepository
import com.unrot.data.usage.UsageStatsReader
import com.unrot.domain.EscalationEngine
import com.unrot.domain.TimerEngine
import com.unrot.domain.model.BlockTrigger
import com.unrot.ui.MainActivity
import com.unrot.ui.block.BlockActivity
import com.unrot.util.DateKeys
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * A foreground service responsible for monitoring active application usage and enforcing time limits.
 *
 */
@AndroidEntryPoint
class UsageMonitorService : LifecycleService() {

    private var overlayLifecycleOwner: OverlayLifecycleOwner? = null

    @Inject lateinit var usageStatsReader: UsageStatsReader
    @Inject lateinit var timerEngine: TimerEngine
    @Inject lateinit var usageRepository: UsageRepository
    @Inject lateinit var settingsRepository: SettingsRepository
    @Inject lateinit var escalationEngine: EscalationEngine
    @Inject lateinit var blockOverlayManager: BlockOverlayManager

    private val scope = CoroutineScope(Dispatchers.Default + Job())
    private var pollJob: Job? = null
    private var lastEventTime = System.currentTimeMillis() - 5000
    private var blockShowing = false
    private var lastConfirmedForeground: String? = null
    private var pendingForeground: String? = null
    private var foregroundConsistentCount = 0

    override fun onBind(intent: Intent): IBinder? {
        super.onBind(intent)
        return null
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForegroundWithNotification(getString(R.string.monitoring_notification_title))
        startPolling()
        observeSnapshot()
    }

    private fun observeSnapshot() {
        scope.launch {
            timerEngine.snapshot.collect { snapshot ->
                if (snapshot != null) {
                    updateCountdownNotification(snapshot.targetName, snapshot.remainingSeconds)
                } else {
                    updateMonitoringNotification()
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        when (intent?.action) {
            ACTION_STOP -> {
                scope.launch { dismissBlock() }
                stopSelf()
            }
            ACTION_REFRESH -> {
                scope.launch { dismissBlock() }
                blockShowing = false
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        scope.launch { dismissBlock() }
        pollJob?.cancel()
        super.onDestroy()
    }

    private fun startPolling() {
        pollJob?.cancel()
        pollJob = scope.launch {
            while (isActive) {
                if (!usageStatsReader.hasUsageAccess()) {
                    delay(POLL_INTERVAL_MS)
                    continue
                }
                val now = System.currentTimeMillis()
                val deltaMillis = now - lastEventTime
                val elapsedSeconds = (deltaMillis / 1000).toInt()
                val foregroundRaw = usageStatsReader.currentForegroundPackage(lastEventTime, now)
                
                if (elapsedSeconds > 0) {
                    lastEventTime += elapsedSeconds * 1000L
                }

                // Debounce foreground detection to avoid flickering resets
                if (foregroundRaw == pendingForeground) {
                    foregroundConsistentCount++
                } else {
                    pendingForeground = foregroundRaw
                    foregroundConsistentCount = 1
                }

                // Threshold of 2 polls (~3s total) to confirm a switch away from a restricted app.
                // But switches TO a restricted app or TO Unrot should be faster.
                val confirmedForeground = if (foregroundConsistentCount >= 2 || foregroundRaw == packageName) {
                    lastConfirmedForeground = foregroundRaw
                    foregroundRaw
                } else {
                    lastConfirmedForeground
                }

                val foreground = confirmedForeground
                timerEngine.onForegroundChanged(foreground)

                val snapshot = timerEngine.snapshot.value
                val isRestrictedApp = snapshot != null && foreground == snapshot.packageName
                val isUnrot = foreground == packageName

                if (isRestrictedApp) {
                    if (elapsedSeconds > 0) {
                        timerEngine.tick(foreground, elapsedSeconds)
                    }
                    val (shouldBlock, trigger) = timerEngine.shouldBlock(
                        snapshot.targetId,
                        snapshot.hardMode
                    )
                    if (shouldBlock && trigger != null) {
                        if (!blockShowing) {
                            blockShowing = true
                            usageRepository.recordBlock(snapshot.targetId, trigger.name)
                            showBlockScreen(snapshot, trigger)
                        }
                    } else {
                        if (blockShowing) dismissBlock()
                        blockShowing = false
                    }
                } else if (isUnrot) {
                    if (blockShowing) dismissBlock()
                    blockShowing = false
                } else {
                    if (blockShowing) dismissBlock()
                    blockShowing = false
                }
                delay(POLL_INTERVAL_MS)
            }
        }
    }

    private suspend fun dismissBlock() = withContext(Dispatchers.Main) {
        blockOverlayManager.dismiss()
        overlayLifecycleOwner?.destroy()
        overlayLifecycleOwner = null
    }

    private suspend fun showBlockScreen(
        snapshot: com.unrot.domain.TimerSnapshot,
        trigger: BlockTrigger
    ) {
        val hasOverlay = android.provider.Settings.canDrawOverlays(this)
        Log.d("UsageMonitor", "showBlockScreen: hasOverlay=$hasOverlay")
        val settings = settingsRepository.getSettings()
        val dateKey = DateKeys.today(settings.dailyResetHour)
        val state = usageRepository.getOrCreateState(snapshot.targetId, dateKey)
        val preview = escalationEngine.previewTopUp(state, settings.defaultTopUpMinutes)
        val topUpSummary = if (snapshot.topUpCount > 0) {
            getString(
                R.string.top_up_summary,
                snapshot.targetName,
                snapshot.topUpCount,
                DateKeys.formatMinutes(snapshot.topUpSeconds)
            )
        } else null

        val isHard = snapshot.hardMode || trigger == BlockTrigger.SCHEDULE

        if (hasOverlay) {
            withContext(Dispatchers.Main) {
                if (overlayLifecycleOwner == null) {
                    overlayLifecycleOwner = OverlayLifecycleOwner()
                }
            }
            blockOverlayManager.show(
                targetName = snapshot.targetName,
                secondsUsed = snapshot.secondsUsed,
                hardMode = isHard,
                scheduledBlock = trigger == BlockTrigger.SCHEDULE,
                topUpSummary = topUpSummary,
                lifecycleOwner = overlayLifecycleOwner!!,
                onBreathRequested = {
                    val intent = BlockActivity.createIntent(
                        context = this,
                        targetId = snapshot.targetId,
                        targetName = snapshot.targetName,
                        packageName = snapshot.packageName,
                        secondsUsed = snapshot.secondsUsed,
                        trigger = trigger.name,
                        hardMode = isHard,
                        breathingSeconds = preview.breathingSeconds,
                        topUpMinutes = preview.topUpMinutes,
                        topUpCount = snapshot.topUpCount,
                        topUpSeconds = snapshot.topUpSeconds
                    ).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
                        addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    }
                    startActivity(intent)
                    scope.launch { dismissBlock() }
                }
            )
        } else {
            val intent = BlockActivity.createIntent(
                context = this,
                targetId = snapshot.targetId,
                targetName = snapshot.targetName,
                packageName = snapshot.packageName,
                secondsUsed = snapshot.secondsUsed,
                trigger = trigger.name,
                hardMode = isHard,
                breathingSeconds = preview.breathingSeconds,
                topUpMinutes = preview.topUpMinutes,
                topUpCount = snapshot.topUpCount,
                topUpSeconds = snapshot.topUpSeconds
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
                addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            Log.d("UsageMonitor", "Starting BlockActivity directly (no overlay perm)")
            startActivity(intent)
        }
    }

    private fun createNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.monitoring_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.monitoring_channel_desc)
        }
        manager.createNotificationChannel(channel)
    }

    private fun startForegroundWithNotification(text: String) {
        val notification = buildNotification(text)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateMonitoringNotification() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(
            NOTIFICATION_ID,
            buildNotification(getString(R.string.monitoring_notification_title))
        )
    }

    private fun updateCountdownNotification(targetName: String, remainingSeconds: Int) {
        val manager = getSystemService(NotificationManager::class.java)
        val text = getString(
            R.string.remaining_time,
            "$targetName · ${DateKeys.formatDuration(remainingSeconds)}"
        )
        manager.notify(NOTIFICATION_ID, buildNotification(text))
    }

    private fun buildNotification(text: String): Notification {
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    companion object {
        const val CHANNEL_ID = "unrot_monitoring"
        const val NOTIFICATION_ID = 1001
        private const val POLL_INTERVAL_MS = 1500L
        const val ACTION_STOP = "com.unrot.action.STOP_MONITOR"
        const val ACTION_REFRESH = "com.unrot.action.REFRESH"

        fun start(context: Context) {
            val intent = Intent(context, UsageMonitorService::class.java)
            val name = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.startService(
                Intent(context, UsageMonitorService::class.java).setAction(ACTION_STOP)
            )
        }

        fun refresh(context: Context) {
            context.startService(
                Intent(context, UsageMonitorService::class.java).setAction(ACTION_REFRESH)
            )
        }
    }
}
