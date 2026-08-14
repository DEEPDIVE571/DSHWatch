package com.dshwatch.app.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.dshwatch.app.data.Prefs
import com.dshwatch.app.service.MonitorService
import com.dshwatch.app.ui.theme.DshWatchTheme

class MainActivity : ComponentActivity() {

    private val notifPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Android 13+ 通知权限
        if (Build.VERSION.SDK_INT >= 33) {
            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        // 确保前台服务在运行（首次打开即启动监控）
        val prefs = Prefs(this)
        if (prefs.monitoringEnabled) {
            ContextCompat.startForegroundService(this, Intent(this, MonitorService::class.java))
        }

        setContent {
            DshWatchTheme {
                MainScreen()
            }
        }
    }
}
