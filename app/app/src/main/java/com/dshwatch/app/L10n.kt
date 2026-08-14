package com.dshwatch.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * 应用内中英文文案（L10n）。
 * 中文模式：EVA 梗「外部供电/内部供电」用繁体「外部供電/內部供電」。
 * lang 是 Compose 可观察状态，切换后界面自动重组。
 */
object L10n {
    var lang by mutableStateOf("zh")
        private set

    fun setLanguage(value: String) {
        if (value == "zh" || value == "en") lang = value
    }

    val s: Strings get() = if (lang == "en") En else Zh
    val isZh: Boolean get() = lang != "en"

    interface Strings {
        // 导航
        val tabOverview: String
        val tabFeed: String
        val tabSettings: String
        // 头部状态
        val extPower: String
        val intPower: String
        val connecting: String
        val running: String
        val session: String
        val workProgress: String
        val details: String
        val path: String
        val latest: String
        val reset: String
        val resetTitle: String
        val resetBody: String
        val resetConfirm: String
        val cancel: String
        // 概览
        val pendingApproval: String
        val pendingQuestion: String
        val approvalNeeded: String
        val approvalReason: String
        val dshQuestion: String
        val answer: String
        val submit: String
        val cancelQuestion: String
        val inputAnswer: String
        val reject: String
        val allow: String
        // 动态
        val latestFeed: String
        val historyFeed: String
        val feedHint: String
        val roundComplete: String
        val syncRate: String
        val groupError: String
        val groupMessage: String
        val groupTool: String
        val groupEvent: String
        val groupTask: String
        val groupApproval: String
        val groupQuestion: String
        val groupSystem: String
        // 设置
        val connection: String
        val serverUrl: String
        val token: String
        val showToken: String
        val testConnection: String
        val saveReconnect: String
        val testOk: String
        val testFail: String
        val monitoring: String
        val monitoringDesc: String
        val autostartDesc: String
        val notifApprovalDesc: String
        val notifQuestionDesc: String
        val notifTaskDesc: String
        val autostart: String
        val notifApproval: String
        val notifQuestion: String
        val notifTask: String
        val notifyTextLabel: String
        val notifyTextHint: String
        val saveNotifyText: String
        val saved: String
        val resetOverview: String
        val battery: String
        val batteryExempt: String
        val language: String
        val zhLang: String
        val enLang: String
        // 事件行（动态）
        val evTurnStart: String
        val evTurnEnd: String
        val evToolCall: String
        val evToolResult: String
        val evToolError: String
        val evTodoUpdate: String
        val evAwaitApproval: String
        val evApprovalOutcome: String
        val evUserMessage: String
        val evMessage: String
        val evApprovalNeeded: String
        val evQuestion: String
        val evStreamError: String
        val evAgentError: String
        val msg: String
        // 通知
        val notifTaskTitle: String
        val notifApprovalTitle: String
        val notifQuestionTitle: String
        // 其他
        val about: String
        val emptySessions: String
        val emptySessionsHint: String
        val waiting: String
    }

    private object Zh : Strings {
        override val tabOverview = "概览"
        override val tabFeed = "动态"
        override val tabSettings = "设置"
        override val extPower = "外部供電"
        override val intPower = "內部供電"
        override val connecting = "連接中…"
        override val running = "運行中"
        override val session = "會話"
        override val workProgress = "工作進度"
        override val details = "展開詳情"
        override val path = "目錄"
        override val latest = "最近"
        override val reset = "重置"
        override val resetTitle = "重置狀態與概覽？"
        override val resetBody = "將清除當前會話列表、動態記錄和當日任務計數（Task 編號回到 001），然後重新拉取數據。連接配置不受影響。"
        override val resetConfirm = "確認重置"
        override val cancel = "取消"
        override val pendingApproval = "待授權"
        override val pendingQuestion = "待回答"
        override val approvalNeeded = "需要授權："
        override val approvalReason = "智能體請求執行需要授權的操作"
        override val dshQuestion = "DSH 提問"
        override val answer = "回答"
        override val submit = "提交"
        override val cancelQuestion = "取消提問"
        override val inputAnswer = "輸入回答…"
        override val reject = "拒絕"
        override val allow = "允許"
        override val latestFeed = "最新動態"
        override val historyFeed = "歷史動態"
        override val feedHint = "按類型分組，點擊分組展開查看"
        override val roundComplete = "本輪處理完成"
        override val syncRate = "同步率100%"
        override val groupError = "報錯"
        override val groupMessage = "消息"
        override val groupTool = "工具調用"
        override val groupEvent = "事件"
        override val groupTask = "任務"
        override val groupApproval = "授權"
        override val groupQuestion = "提問"
        override val groupSystem = "系統"
        override val connection = "連接設置"
        override val serverUrl = "服務器地址"
        override val token = "訪問令牌"
        override val showToken = "顯示令牌"
        override val testConnection = "測試連接"
        override val saveReconnect = "保存並重連"
        override val testOk = "連接成功"
        override val testFail = "連接失敗：請檢查地址、橋接器與令牌"
        override val monitoring = "後台監控"
        override val monitoringDesc = "保持前台服務連接，接收授權與進度通知"
        override val autostartDesc = "重啟手機後自動開始監控（部分廠商需額外授權）"
        override val notifApprovalDesc = "需要新一輪授權時推送高優先級通知"
        override val notifQuestionDesc = "智能體提問時推送通知"
        override val notifTaskDesc = "每輪處理完成時推送 TaskNNN 通知"
        override val autostart = "開機自啟動"
        override val notifApproval = "授權通知"
        override val notifQuestion = "提問通知"
        override val notifTask = "任務完成通知"
        override val notifyTextLabel = "任務完成通知文本"
        override val notifyTextHint = "替換默認文案，留空恢復默認"
        override val saveNotifyText = "保存通知文本"
        override val saved = "✓ 已保存"
        override val resetOverview = "重置狀態與概覽"
        override val battery = "請求忽略電池優化（提升後台存活率）"
        override val batteryExempt = "電池優化：已豁免"
        override val language = "語言 / Language"
        override val zhLang = "中文"
        override val enLang = "English"
        override val evTurnStart = "開始一輪處理"
        override val evTurnEnd = "本輪處理完成"
        override val evToolCall = "調用工具 "
        override val evToolResult = "工具返回結果"
        override val evToolError = "工具調用報錯"
        override val evTodoUpdate = "更新任務清單"
        override val evAwaitApproval = "等待授權："
        override val evApprovalOutcome = "授權結果："
        override val evUserMessage = "收到用戶消息"
        override val evMessage = "消息: "
        override val evApprovalNeeded = "需要授權: "
        override val evQuestion = "提問: "
        override val evStreamError = "流錯誤: "
        override val evAgentError = "智能體錯誤: "
        override val msg = "消息: "
        override val notifTaskTitle = "任務完成"
        override val notifApprovalTitle = "需要授權："
        override val notifQuestionTitle = "DSH Watch：需要回答"
        override val about = "關於"
        override val emptySessions = "暫無會話"
        override val emptySessionsHint = "連接後，智能體的工作步驟會以流程圖形式顯示在這裡"
        override val waiting = "等待處理中…"
    }

    private object En : Strings {
        override val tabOverview = "Overview"
        override val tabFeed = "Feed"
        override val tabSettings = "Settings"
        override val extPower = "External Power"
        override val intPower = "Internal Power"
        override val connecting = "Connecting…"
        override val running = "Running"
        override val session = "Session"
        override val workProgress = "Work in progress"
        override val details = "Details"
        override val path = "Path"
        override val latest = "Latest"
        override val reset = "Reset"
        override val resetTitle = "Reset state & overview?"
        override val resetBody = "This clears sessions, feed and today's Task counter (back to 001), then refetches. Connection config is untouched."
        override val resetConfirm = "Reset"
        override val cancel = "Cancel"
        override val pendingApproval = "Pending approval"
        override val pendingQuestion = "Pending questions"
        override val approvalNeeded = "Approval needed: "
        override val approvalReason = "The agent requests an action that requires approval"
        override val dshQuestion = "DSH question"
        override val answer = "Answer"
        override val submit = "Submit"
        override val cancelQuestion = "Dismiss"
        override val inputAnswer = "Type your answer…"
        override val reject = "Reject"
        override val allow = "Allow"
        override val latestFeed = "Latest"
        override val historyFeed = "History"
        override val feedHint = "Grouped by type — tap to expand"
        override val roundComplete = "Round complete"
        override val syncRate = "Sync 100%"
        override val groupError = "Errors"
        override val groupMessage = "Messages"
        override val groupTool = "Tools"
        override val groupEvent = "Events"
        override val groupTask = "Tasks"
        override val groupApproval = "Approvals"
        override val groupQuestion = "Questions"
        override val groupSystem = "System"
        override val connection = "Connection"
        override val serverUrl = "Server address"
        override val token = "Access token"
        override val showToken = "Show token"
        override val testConnection = "Test connection"
        override val saveReconnect = "Save & reconnect"
        override val testOk = "Connected"
        override val testFail = "Connection failed: check address, bridge and token"
        override val monitoring = "Background monitoring"
        override val monitoringDesc = "Keep the foreground service connected for approvals and progress"
        override val autostartDesc = "Auto-start monitoring after reboot (some vendors need extra permission)"
        override val notifApprovalDesc = "High-priority notification when approval is needed"
        override val notifQuestionDesc = "Notify when the agent asks a question"
        override val notifTaskDesc = "TaskNNN notification after each finished round"
        override val autostart = "Start on boot"
        override val notifApproval = "Approval notifications"
        override val notifQuestion = "Question notifications"
        override val notifTask = "Task-complete notifications"
        override val notifyTextLabel = "Task-complete notification text"
        override val notifyTextHint = "Replaces the default text; leave blank to restore default"
        override val saveNotifyText = "Save text"
        override val saved = "✓ Saved"
        override val resetOverview = "Reset state & overview"
        override val battery = "Request battery-optimization exemption"
        override val batteryExempt = "Battery optimization: exempted"
        override val language = "语言 / Language"
        override val zhLang = "中文"
        override val enLang = "English"
        override val evTurnStart = "Turn started"
        override val evTurnEnd = "Round complete"
        override val evToolCall = "Calling tool "
        override val evToolResult = "Tool returned"
        override val evToolError = "Tool error"
        override val evTodoUpdate = "Todos updated"
        override val evAwaitApproval = "Awaiting approval: "
        override val evApprovalOutcome = "Approval result: "
        override val evUserMessage = "User message"
        override val evMessage = "Msg: "
        override val evApprovalNeeded = "Approval needed: "
        override val evQuestion = "Question: "
        override val evStreamError = "Stream error: "
        override val evAgentError = "Agent error: "
        override val msg = "Msg: "
        override val notifTaskTitle = "Task complete"
        override val notifApprovalTitle = "Approval needed: "
        override val notifQuestionTitle = "DSH Watch: question"
        override val about = "About"
        override val emptySessions = "No sessions"
        override val emptySessionsHint = "Once connected, the agent's steps appear here as a flowchart"
        override val waiting = "Waiting…"
    }
}
