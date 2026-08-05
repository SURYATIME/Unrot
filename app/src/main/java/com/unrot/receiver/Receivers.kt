package com.unrot.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.unrot.data.repository.SettingsRepository
import com.unrot.data.repository.UsageRepository
import com.unrot.service.UsageMonitorService
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {
    @Inject lateinit var settingsRepository: SettingsRepository

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = settingsRepository.getSettings()
                if (settings.onboardingComplete) {
                    UsageMonitorService.start(context)
                    DailyResetScheduler.schedule(context, settings.dailyResetHour)
                }
            } finally {
                pending.finish()
            }
        }
    }
}

@AndroidEntryPoint
class DailyResetReceiver : BroadcastReceiver() {
    @Inject lateinit var settingsRepository: SettingsRepository

    override fun onReceive(context: Context, intent: Intent?) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = settingsRepository.getSettings()
                DailyResetScheduler.schedule(context, settings.dailyResetHour)
            } finally {
                pending.finish()
            }
        }
    }
}

@AndroidEntryPoint
class PackageReplacedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        UsageMonitorService.start(context)
    }
}
