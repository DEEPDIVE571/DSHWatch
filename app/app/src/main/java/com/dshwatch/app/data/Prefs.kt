package com.dshwatch.app.data

import android.content.Context
import android.content.SharedPreferences

/** 本地配置存储。 */
class Prefs(context: Context) {
    private val sp: SharedPreferences =
        context.applicationContext.getSharedPreferences("dshwatch", Context.MODE_PRIVATE)

    var serverUrl: String
        get() = sp.getString(KEY_URL, "") ?: ""
        set(v) = sp.edit().putString(KEY_URL, v.trim().trimEnd('/')).apply()

    var token: String
        get() = sp.getString(KEY_TOKEN, "") ?: ""
        set(v) = sp.edit().putString(KEY_TOKEN, v.trim()).apply()

    /** 是否开启后台监控（前台服务 + 自启动）。 */
    var monitoringEnabled: Boolean
        get() = sp.getBoolean(KEY_ENABLED, true)
        set(v) = sp.edit().putBoolean(KEY_ENABLED, v).apply()

    /** 开机自启。 */
    var autostart: Boolean
        get() = sp.getBoolean(KEY_AUTOSTART, true)
        set(v) = sp.edit().putBoolean(KEY_AUTOSTART, v).apply()

    var notifyApproval: Boolean
        get() = sp.getBoolean(KEY_NOTIFY_APPROVAL, true)
        set(v) = sp.edit().putBoolean(KEY_NOTIFY_APPROVAL, v).apply()

    var notifyQuestion: Boolean
        get() = sp.getBoolean(KEY_NOTIFY_QUESTION, true)
        set(v) = sp.edit().putBoolean(KEY_NOTIFY_QUESTION, v).apply()

    var notifyJobs: Boolean
        get() = sp.getBoolean(KEY_NOTIFY_JOBS, true)
        set(v) = sp.edit().putBoolean(KEY_NOTIFY_JOBS, v).apply()

    /** 懒人模式：自动授权所有操作（危险）。默认关闭，需用户主动开启。 */
    var autoApprove: Boolean
        get() = sp.getBoolean(KEY_AUTO_APPROVE, false)
        set(v) = sp.edit().putBoolean(KEY_AUTO_APPROVE, v).apply()

    /** 任务完成通知的自定义文本（替换默认文案，可在设置中修改）。 */
    var notifyText: String
        get() = sp.getString(KEY_NOTIFY_TEXT, DEFAULT_NOTIFY_TEXT) ?: DEFAULT_NOTIFY_TEXT
        set(v) = sp.edit().putString(KEY_NOTIFY_TEXT, v.trim().ifEmpty { DEFAULT_NOTIFY_TEXT }).apply()

    /**
     * 当天下一轮处理的任务编号（task001/task002…）：按自然日重置。
     * 每次调用自增并持久化，App 重启后同一天继续累加。
     */
    fun nextTaskNumber(): Int {
        val today = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US).format(java.util.Date())
        val lastDate = sp.getString(KEY_TASK_DATE, "") ?: ""
        val count = if (lastDate == today) sp.getInt(KEY_TASK_COUNT, 0) else 0
        val next = count + 1
        sp.edit().putString(KEY_TASK_DATE, today).putInt(KEY_TASK_COUNT, next).apply()
        return next
    }

    /** 当天已完成的轮次编号（只读，不自增）；跨天返回 0。 */
    fun currentTaskNumber(): Int {
        val today = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US).format(java.util.Date())
        val lastDate = sp.getString(KEY_TASK_DATE, "") ?: ""
        return if (lastDate == today) sp.getInt(KEY_TASK_COUNT, 0) else 0
    }

    /** 重置当日任务计数（下一次完成轮次回到 Task001）。 */
    fun resetTaskCounter() {
        sp.edit().remove(KEY_TASK_DATE).remove(KEY_TASK_COUNT).apply()
    }

    /** 界面语言：zh / en。 */
    var lang: String
        get() = sp.getString(KEY_LANG, "zh") ?: "zh"
        set(v) = sp.edit().putString(KEY_LANG, if (v == "en") "en" else "zh").apply()

    companion object {
        private const val KEY_URL = "serverUrl"
        private const val KEY_TOKEN = "token"
        private const val KEY_ENABLED = "monitoringEnabled"
        private const val KEY_AUTOSTART = "autostart"
        private const val KEY_NOTIFY_APPROVAL = "notifyApproval"
        private const val KEY_NOTIFY_QUESTION = "notifyQuestion"
        private const val KEY_NOTIFY_JOBS = "notifyJobs"
        private const val KEY_AUTO_APPROVE = "autoApprove"
        private const val KEY_NOTIFY_TEXT = "notifyText"
        private const val KEY_LANG = "lang"
        private const val KEY_TASK_DATE = "taskDate"
        private const val KEY_TASK_COUNT = "taskCount"

        /** 默认的任务完成通知文本（可在设置中自定义替换）。 */
        const val DEFAULT_NOTIFY_TEXT = "任务已完成"
    }
}
