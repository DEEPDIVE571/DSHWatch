package com.dshwatch.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.dshwatch.app.data.MonitorRepository

/** 通知栏操作按钮（允许/拒绝）的接收器。 */
class ActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.getStringExtra("action") ?: return
        val rpcId = intent.getStringExtra("rpcId") ?: return
        val approvalId = intent.getStringExtra("approvalId") ?: return
        val sessionId = intent.getStringExtra("sessionId") ?: return
        when (action) {
            "approve" -> MonitorRepository.approve(rpcId, approvalId, sessionId)
            "reject" -> MonitorRepository.reject(rpcId, approvalId, sessionId)
        }
    }
}
