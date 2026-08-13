package com.dshwatch.app.ui

/**
 * EVA（新世纪福音战士）主题的 MAGI 状态与指导文案，全英文。
 * MAGI：NERV 三位一体超算，按赤木直子的三个侧面命名——
 * MELCHIOR（科学家）/ BALTHASAR（母亲）/ CASPER（女性），
 * 总部位于第三新东京市地下 GeoFront。
 */
object Magi {

    /** 顶部连接状态行。 */
    fun status(connected: Boolean, connecting: Boolean): String = when {
        connected -> "MAGI SYSTEM ONLINE — NERV HQ, TOKYO-3"
        connecting -> "MAGI: acquiring uplink…"
        else -> "MAGI OFFLINE — awaiting uplink"
    }

    /** 根据步骤进度给出 MAGI 指导语（三机轮换，英文）。 */
    fun guidance(progress: Float, doneSteps: Int, totalSteps: Int): String {
        if (totalSteps <= 0) return "MAGI: Initializing mission parameters."
        val p = progress.coerceIn(0f, 1f)
        val pct = (p * 100).toInt()
        return when {
            p >= 1f -> "CASPER: Objective complete. Third Impact averted. Well done, Commander."
            p >= 0.66f -> "BALTHASAR: Plan integrity confirmed. Final phase in progress."
            p >= 0.33f -> "MELCHIOR: Development proceeding on schedule. Sync rate $pct%."
            else -> "MAGI: AT-Field synchronization at $pct%. Stay focused, Pilot."
        }
    }
}
