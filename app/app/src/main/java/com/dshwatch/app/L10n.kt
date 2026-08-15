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
        val otherSessions: String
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
        val previous: String
        val next: String
        val subAgent: String
        val online: String
        val offline: String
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
        val lazyMode: String
        val lazyModeDesc: String
        val lazyModeConfirmTitle: String
        val lazyModeConfirmBody: String
        val confirmEnable: String
        val evAutoApproved: String
        val autoApproveCountdown: String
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
        override val connecting = "连接中…"
        override val running = "运行中"
        override val session = "会话"
        override val otherSessions = "其他会话"
        override val workProgress = "工作进度"
        override val details = "展开详情"
        override val path = "目录"
        override val latest = "最近"
        override val reset = "重置"
        override val resetTitle = "重置状态与概览？"
        override val resetBody = "将清除当前会话列表、动态记录和当日任务计数（Task 编号回到 001），然后重新拉取数据。连接配置不受影响。"
        override val resetConfirm = "确认重置"
        override val cancel = "取消"
        override val pendingApproval = "待授权"
        override val pendingQuestion = "待回答"
        override val approvalNeeded = "需要授权："
        override val approvalReason = "智能体请求执行需要授权的操作"
        override val dshQuestion = "DSH 提问"
        override val answer = "回答"
        override val submit = "提交"
        override val cancelQuestion = "取消提问"
        override val inputAnswer = "输入回答…"
        override val previous = "上一页"
        override val next = "下一页"
        override val subAgent = "子代理"
        override val online = "在线"
        override val offline = "离线"
        override val reject = "拒絕"
        override val allow = "允許"
        override val latestFeed = "最新动态"
        override val historyFeed = "历史动态"
        override val feedHint = "按类型分组，点击分组展开查看"
        override val roundComplete = "本轮处理完成"
        override val syncRate = "同步率100%"
        override val groupError = "报错"
        override val groupMessage = "消息"
        override val groupTool = "工具调用"
        override val groupEvent = "事件"
        override val groupTask = "任务"
        override val groupApproval = "授权"
        override val groupQuestion = "提问"
        override val groupSystem = "系统"
        override val connection = "连接设置"
        override val serverUrl = "服务器地址"
        override val token = "访问令牌"
        override val showToken = "显示令牌"
        override val testConnection = "测试连接"
        override val saveReconnect = "保存并重连"
        override val testOk = "连接成功"
        override val testFail = "连接失败：请检查地址、桥接器与令牌"
        override val monitoring = "后台监控"
        override val monitoringDesc = "保持前台服务连接，接收授权与进度通知"
        override val autostartDesc = "重启手机后自动开始监控（部分厂商需额外授权）"
        override val notifApprovalDesc = "需要新一轮授权时推送高优先级通知"
        override val notifQuestionDesc = "智能体提问时推送通知"
        override val notifTaskDesc = "每轮处理完成时推送 TaskNNN 通知"
        override val autostart = "开机自启动"
        override val notifApproval = "授权通知"
        override val notifQuestion = "提问通知"
        override val notifTask = "任务完成通知"
        override val notifyTextLabel = "任务完成通知文本"
        override val notifyTextHint = "替换默认文案，留空恢复默认"
        override val saveNotifyText = "保存通知文本"
        override val saved = "✓ 已保存"
        override val resetOverview = "重置状态与概览"
        override val battery = "请求忽略电池优化（提升后台存活率）"
        override val batteryExempt = "电池优化：已豁免"
        override val lazyMode = "懒人模式 · 自动授权？？？"
        override val lazyModeDesc = "自动允许所有授权请求，跳过人工确认（危险）"
        override val lazyModeConfirmTitle = "开启懒人模式？？？"
        override val lazyModeConfirmBody = "开启后将自动允许所有授权请求，不再弹窗确认。这可能让智能体直接执行危险操作，确定开启？"
        override val confirmEnable = "确认开启"
        override val evAutoApproved = "已自动授权："
        override val autoApproveCountdown = "秒后自动授权"
        override val language = "语言 / Language"
        override val zhLang = "中文"
        override val enLang = "English"
        override val evTurnStart = "开始一轮处理"
        override val evTurnEnd = "本轮处理完成"
        override val evToolCall = "调用工具 "
        override val evToolResult = "工具返回结果"
        override val evToolError = "工具调用报错"
        override val evTodoUpdate = "更新任务清单"
        override val evAwaitApproval = "等待授权："
        override val evApprovalOutcome = "授权结果："
        override val evUserMessage = "收到用户消息"
        override val evMessage = "消息: "
        override val evApprovalNeeded = "需要授权: "
        override val evQuestion = "提问: "
        override val evStreamError = "流错误: "
        override val evAgentError = "智能体错误: "
        override val msg = "消息: "
        override val notifTaskTitle = "任务完成"
        override val notifApprovalTitle = "需要授权："
        override val notifQuestionTitle = "DSH Watch：需要回答"
        override val about = "关于"
        override val emptySessions = "暂无会话"
        override val emptySessionsHint = "连接后，智能体的工作步骤会以流程图形式显示在这里"
        override val waiting = "等待处理中…"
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
        override val otherSessions = "Other sessions"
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
        override val previous = "Previous"
        override val next = "Next"
        override val subAgent = "Sub-agent"
        override val online = "Online"
        override val offline = "Offline"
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
        override val lazyMode = "Lazy Mode · Auto-approve???"
        override val lazyModeDesc = "Auto-approve all authorization requests (dangerous)"
        override val lazyModeConfirmTitle = "Enable Lazy Mode???"
        override val lazyModeConfirmBody = "This will auto-approve all authorization requests without confirmation, possibly allowing dangerous actions. Enable it?"
        override val confirmEnable = "Enable"
        override val evAutoApproved = "Auto-approved: "
        override val autoApproveCountdown = "s to auto-approve"
        override val language = "Language"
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
