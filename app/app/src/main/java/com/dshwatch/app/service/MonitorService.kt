package com.dshwatch.app.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.ServiceCompat
import com.dshwatch.app.data.MonitorRepository
import com.dshwatch.app.data.Prefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * 前台监控服务：持有进程优先级 + 常驻通知，承载 MonitorRepository 的
 * WebSocket 连接与授权/提问通知。START_STICKY 保证被系统回收后重建。
 */
class MonitorService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var stateJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    /** 部分唤醒锁：锁屏时保持 CPU 运行，确保 WebSocket 帧实时处理、通知即时弹出。 */
    private fun acquireWakeLock() {
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "DSHWatch::monitor").apply {
                setReferenceCounted(false)
                acquire()
            }
        } catch (_: Exception) {}
    }

    private fun releaseWakeLock() {
        try { wakeLock?.release() } catch (_: Exception) {}
        wakeLock = null
    }

    override fun onCreate() {
        super.onCreate()
        Notifications.ensureChannels(this)
        ServiceCompat.startForeground(
            this,
            Notifications.NOTIF_FG,
            Notifications.foregroundNotification(this, "正在连接…"),
            if (android.os.Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0
        )
        acquireWakeLock()
        observeState()
        MonitorRepository.init(this)
        MonitorRepository.startIfConfigured(Prefs(this))
    }

    private fun observeState() {
        stateJob = scope.launch {
            MonitorRepository.state.collectLatest { s ->
                val text = when (s.phase) {
                    com.dshwatch.app.data.Phase.Connected -> {
                        val running = s.runningSessions.size
                        val base = "外部供电 · ${s.serverUrl}"
                        if (running > 0) "$base · $running 个会话运行中" else base
                    }
                    com.dshwatch.app.data.Phase.Connecting -> "正在连接 ${s.serverUrl}…"
                    com.dshwatch.app.data.Phase.Disconnected -> s.lastError ?: "内部供电"
                }
                Notifications.updateForeground(this@MonitorService, text)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        MonitorRepository.init(this)
        MonitorRepository.startIfConfigured(Prefs(this))
        return START_STICKY
    }

    override fun onDestroy() {
        stateJob?.cancel()
        MonitorRepository.stop()
        releaseWakeLock()
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
