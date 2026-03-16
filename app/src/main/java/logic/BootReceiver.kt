package com.example.resq.logic

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        val settingsManager = SettingsManager(context)

        // restart AutoSosService ถ้าเปิดไว้ก่อน reboot
        if (settingsManager.isAutoSosEnabled) {
            val serviceIntent = Intent(context, AutoSosService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                context.startForegroundService(serviceIntent)
            else
                context.startService(serviceIntent)
        }

        // restart HiddenSos ถ้าเปิดไว้ก่อน reboot
        if (settingsManager.isHiddenVolumeEnabled || settingsManager.isHiddenVoiceEnabled) {
            val hiddenIntent = Intent(context, HiddenSos::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                context.startForegroundService(hiddenIntent)
            else
                context.startService(hiddenIntent)
        }
    }
}
