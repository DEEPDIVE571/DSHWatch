package com.dshwatch.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.dshwatch.app.data.Prefs

/**
 * 开机 / 应用更新后自动启动前台服务。
 * 注意：Android 8.0+ 的隐式 BOOT_COMPLETED 启动前台服务是被允许的；
 * 部分厂商 ROM 需要用户在系统设置里额外允许自启动（见 README）。
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val prefs = Prefs(context)
        if (!prefs.monitoringEnabled || !prefs.autostart) return
        if (prefs.serverUrl.isBlank()) return
        try {
            ContextCompat.startForegroundService(context, Intent(context, MonitorService::class.java))
        } catch (_: Exception) {}
    }
}
