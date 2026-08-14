package com.dshwatch.app.ui

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 相对时间："刚刚 / n分钟前 / n小时前 / 日期"。 */
fun Long.relativeTime(): String {
    val now = System.currentTimeMillis()
    val diff = now - this
    return when {
        diff < 60_000 -> "刚刚"
        diff < 3_600_000 -> "${diff / 60_000}分钟前"
        diff < 86_400_000 -> "${diff / 3_600_000}小时前"
        else -> SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(this))
    }
}

fun Long.clockTime(): String =
    SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(this))
