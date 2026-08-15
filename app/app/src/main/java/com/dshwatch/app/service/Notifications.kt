package com.dshwatch.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.dshwatch.app.L10n
import com.dshwatch.app.R
import com.dshwatch.app.data.PendingApproval
import com.dshwatch.app.data.PendingQuestion
import com.dshwatch.app.ui.MainActivity

/** 通知渠道与构建。 */
object Notifications {

    const val CH_STATUS = "status"
    const val CH_APPROVAL = "approval"
    const val CH_QUESTION = "question"
    const val CH_EVENTS = "events"

    const val NOTIF_FG = 1001

    fun ensureChannels(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        // 渠道参数（重要性/锁屏可见性/声音）创建后不可修改：升级时删除旧渠道重建一次
        val sp = context.getSharedPreferences("dshwatch", Context.MODE_PRIVATE)
        if (sp.getInt("channelVersion", 0) < 2) {
            try {
                nm.deleteNotificationChannel(CH_STATUS)
                nm.deleteNotificationChannel(CH_APPROVAL)
                nm.deleteNotificationChannel(CH_QUESTION)
                nm.deleteNotificationChannel(CH_EVENTS)
            } catch (_: Exception) {}
            sp.edit().putInt("channelVersion", 2).apply()
        }
        nm.createNotificationChannel(
            NotificationChannel(CH_STATUS, context.getString(R.string.notif_channel_status), NotificationManager.IMPORTANCE_LOW)
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_APPROVAL, context.getString(R.string.notif_channel_approval), NotificationManager.IMPORTANCE_HIGH).apply {
                description = "智能体请求授权（允许/拒绝操作）"
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 300, 200, 300)
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_QUESTION, context.getString(R.string.notif_channel_question), NotificationManager.IMPORTANCE_HIGH).apply {
                description = "智能体向你提问"
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 300, 200, 300)
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_EVENTS, context.getString(R.string.notif_channel_events), NotificationManager.IMPORTANCE_HIGH).apply {
                description = "后台任务完成/失败等进度事件"
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 300, 200, 300)
            }
        )
    }

    private fun openAppIntent(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    /** 前台服务常驻通知。 */
    fun foregroundNotification(context: Context, text: String): Notification {
        val base = NotificationCompat.Builder(context, CH_STATUS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("DSH Watch 正在监控")
            .setContentText(text)
            .setOngoing(true)
            .setContentIntent(openAppIntent(context))
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
        return base.build()
    }

    /** 更新前台通知文本（服务在状态变化时调用）。 */
    fun updateForeground(context: Context, text: String) {
        try {
            NotificationManagerCompat.from(context).notify(NOTIF_FG, foregroundNotification(context, text))
        } catch (_: SecurityException) {}
    }

    /** 授权请求通知：高优先级 + 允许/拒绝动作按钮。 */
    fun postApproval(context: Context, p: PendingApproval) {
        val reason = p.reason ?: L10n.s.approvalReason
        val base = NotificationCompat.Builder(context, CH_APPROVAL)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("${L10n.s.notifApprovalTitle}${p.toolName}")
            .setContentText(reason)
            .setStyle(NotificationCompat.BigTextStyle().bigText(reason))
            .setContentIntent(openAppIntent(context))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_VIBRATE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setFullScreenIntent(openAppIntent(context), true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(false)

        // 懒人模式：倒计时后自动授权（在通知里提示）
        if (p.autoApproveAt != null) {
            val seconds = ((p.autoApproveAt - System.currentTimeMillis()) / 1000).coerceAtLeast(0)
            base.setSubText("${seconds}${L10n.s.autoApproveCountdown}")
        }

        val approvePi = actionIntent(context, "approve", p, 100 + p.approvalId.hashCode() % 10000)
        val rejectPi = actionIntent(context, "reject", p, 200 + p.approvalId.hashCode() % 10000)
        base.addAction(0, L10n.s.allow, approvePi)
        base.addAction(0, L10n.s.reject, rejectPi)

        try {
            NotificationManagerCompat.from(context).notify(approvalId(p.approvalId), base.build())
        } catch (_: SecurityException) {}
    }

    fun cancelApproval(context: Context, approvalId: String) {
        try {
            NotificationManagerCompat.from(context).cancel(approvalId(approvalId))
        } catch (_: Exception) {}
    }

    private fun actionIntent(context: Context, action: String, p: PendingApproval, requestCode: Int): PendingIntent =
        PendingIntent.getBroadcast(
            context, requestCode,
            Intent(context, ActionReceiver::class.java)
                .setAction("com.dshwatch.app.action.$action")
                .putExtra("action", action)
                .putExtra("rpcId", p.rpcId)
                .putExtra("approvalId", p.approvalId)
                .putExtra("sessionId", p.sessionId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun approvalId(approvalId: String): Int = 2000 + (approvalId.hashCode() and 0x7fffffff) % 10000

    /** 提问通知：点击进入 App 回答。 */
    fun postQuestion(context: Context, q: PendingQuestion) {
        val question = q.questions.firstOrNull()?.question ?: "需要你的回答"
        val base = NotificationCompat.Builder(context, CH_QUESTION)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(L10n.s.notifQuestionTitle)
            .setContentText(question)
            .setStyle(NotificationCompat.BigTextStyle().bigText(question))
            .setContentIntent(openAppIntent(context))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
        try {
            NotificationManagerCompat.from(context).notify(questionId(q.rpcId), base.build())
        } catch (_: SecurityException) {}
    }

    fun cancelQuestion(context: Context, rpcId: String) {
        try {
            NotificationManagerCompat.from(context).cancel(questionId(rpcId))
        } catch (_: Exception) {}
    }

    private fun questionId(rpcId: String): Int = 3000 + (rpcId.hashCode() and 0x7fffffff) % 10000

    /**
     * 每轮处理完成通知：只有标题 + 自定义文本，其余一概不要。
     * 同一天多轮用 TaskNNN 编号区分，编号进标题，每条通知单独一条。
     */
    fun postTurnDone(context: Context, taskNumber: Int, text: String) {
        val title = "${L10n.s.notifTaskTitle} · Task%03d".format(taskNumber)
        val notif = NotificationCompat.Builder(context, CH_EVENTS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_VIBRATE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(5000 + taskNumber % 10000, notif)
        } catch (_: SecurityException) {}
    }

    /** 任务完成/失败通知。 */
    fun postJobEvent(context: Context, label: String, status: String, sessionId: String) {
        val title = when (status) {
            "completed" -> "任务完成"
            "failed" -> "任务失败"
            "killed" -> "任务已终止"
            else -> "任务状态: $status"
        }
        val notif = NotificationCompat.Builder(context, CH_EVENTS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(label)
            .setStyle(NotificationCompat.BigTextStyle().bigText(label))
            .setContentIntent(openAppIntent(context))
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_VIBRATE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(4000 + (sessionId.hashCode() and 0x7fffffff) % 1000, notif)
        } catch (_: SecurityException) {}
    }
}
