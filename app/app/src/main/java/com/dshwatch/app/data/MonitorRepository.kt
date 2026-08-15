package com.dshwatch.app.data

import android.content.Context
import com.dshwatch.app.L10n
import com.dshwatch.app.service.Notifications
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import kotlin.math.min

enum class Phase { Disconnected, Connecting, Connected }

data class PendingApproval(
    val rpcId: String,
    val sessionId: String,
    val approvalId: String,
    val toolName: String,
    val reason: String?,
    val at: Long,
    /** 懒人模式下的自动授权时间点（毫秒）；null 表示需人工确认。 */
    val autoApproveAt: Long? = null
)

data class PendingQuestion(
    val rpcId: String,
    val sessionId: String,
    val questions: List<QuestionItem>,
    val at: Long
)

data class FeedLine(
    val at: Long,
    val sessionId: String,
    val text: String,
    val kind: String, // event | tool | message | todo | approval | question | system
    val turnEnd: Boolean = false
)

data class SessionView(
    val sessionId: String,
    val running: Boolean = false,
    val blank: Boolean = true,
    val cwd: String? = null,
    val agentPreset: String? = null,
    val parentSessionId: String? = null,
    val updatedAt: Long = 0L,
    val title: String? = null,
    val goal: String? = null,
    val stats: String? = null,
    val jobs: List<JobView> = emptyList(),
    val todos: List<TodoItem> = emptyList(),
    val lastActivity: String? = null,
    val lastEventAt: Long = 0L,
    /** 当前一轮是否已完成（turn/end 后为 true，新一轮 turn/start 后为 false）。 */
    val turnDone: Boolean = false,
) {
    val shortId: String get() = sessionId.removePrefix("session-").take(8)
    val doneTodos: Int get() = todos.count { it.status == "completed" }
}

data class MonitorState(
    val phase: Phase = Phase.Disconnected,
    val serverUrl: String = "",
    val serverInfo: String? = null,
    val lastError: String? = null,
    val lastConnectedAt: Long = 0L,
    val refreshing: Boolean = false,
    /** 当天已完成轮次编号（task001…，每天重置；0 = 今天还没完成任何一轮）。 */
    val currentTask: Int = 0,
    val sessions: Map<String, SessionView> = emptyMap(),
    val approvals: List<PendingApproval> = emptyList(),
    val questions: List<PendingQuestion> = emptyList(),
    val feed: List<FeedLine> = emptyList(),
    /** 用户聚焦查看的会话 id；null 表示尚未手动选择。 */
    val selectedSessionId: String? = null,
) {
    val connected: Boolean get() = phase == Phase.Connected
    val runningSessions: List<SessionView> get() = sessions.values.filter { it.running }.sortedByDescending { it.updatedAt }
    val allSessions: List<SessionView> get() = sessions.values.sortedByDescending { it.updatedAt }

    /** 顶层主会话（无父会话），即顶层对话。 */
    val mainSessions: List<SessionView> get() = sessions.values.filter { it.parentSessionId == null }.sortedByDescending { it.updatedAt }

    /** 指定主会话下的子代理会话。 */
    fun childrenOf(sessionId: String): List<SessionView> =
        sessions.values.filter { it.parentSessionId == sessionId }.sortedByDescending { it.updatedAt }

    /** 当前选中会话；未选中或已消失时回退到稳定默认（运行中的主会话优先，多者按 sessionId 确定性排序，避免来回跳）。 */
    val selectedSession: SessionView?
        get() = selectedSessionId?.let { sessions[it] }
            ?: mainSessions.sortedWith(compareByDescending<SessionView> { it.running }.thenBy { it.sessionId }).firstOrNull()
            ?: allSessions.sortedBy { it.sessionId }.firstOrNull()
}

/**
 * 监控仓库：维护与 DSH 服务器的 WebSocket 连接，解析事件帧，
 * 更新 UI 状态并触发系统通知。单例，进程内共享。
 */
object MonitorRepository {

    /** 懒人模式自动授权的倒计时（毫秒）。 */
    private const val AUTO_APPROVE_DELAY_MS = 5000L

    /** App 是否在前台（后台切轻量模式：只处理授权/提问/任务完成等关键帧）。 */
    @Volatile
    private var appInForeground = true

    /** App 进入前台：恢复全量处理并立即刷新数据。 */
    fun onAppForeground() {
        appInForeground = true
        if (_state.value.phase == Phase.Connected) refresh()
    }

    /** App 退到后台：切轻量模式，其他数据等进 App 再刷新。 */
    fun onAppBackground() {
        appInForeground = false
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _state = MutableStateFlow(MonitorState())
    val state: StateFlow<MonitorState> = _state

    private var appContext: Context? = null
    private var client: DshClient? = null
    private var muxSocket: WebSocket? = null
    private var hostSocket: WebSocket? = null
    private var loopJob: Job? = null
    private var active = false

    // 供通知用的上次任务状态（用于检测完成/失败转移）
    private val lastJobStatus = HashMap<String, String>()

    fun init(context: Context) {
        if (appContext == null) appContext = context.applicationContext
    }

    fun startIfConfigured(prefs: Prefs) {
        if (!prefs.monitoringEnabled || prefs.serverUrl.isBlank()) {
            stop()
            return
        }
        start(prefs.serverUrl, prefs.token)
    }

    /** 启动（或重启）连接循环。幂等。 */
    @Synchronized
    fun start(serverUrl: String, token: String) {
        active = true
        _state.value = _state.value.copy(
            serverUrl = serverUrl,
            phase = Phase.Connecting,
            lastError = null
        )
        if (loopJob?.isActive == true) return
        loopJob = scope.launch { connectLoop() }
    }

    /** 停止监控并清理。 */
    @Synchronized
    fun stop() {
        active = false
        closeSockets()
        loopJob?.cancel()
        loopJob = null
        _state.value = MonitorState(serverUrl = _state.value.serverUrl)
    }

    /** 用户手动重连。 */
    fun reconnect(serverUrl: String, token: String) {
        stop()
        start(serverUrl, token)
    }

    /**
     * 手动刷新（悬浮按钮）：轻量重新拉取 session.list + host.describe 并合并进现有状态。
     * 不重连、不拉历史、保留任务/todo/小内容等现场数据——同步量最小化。
     */
    fun refresh() {
        val c = client ?: return
        if (_state.value.refreshing) return
        _state.value = _state.value.copy(refreshing = true, lastError = null)
        scope.launch {
            try {
                val list = withTimeoutOrNull(10000) { c.unary("session.list") }
                val describe = withTimeoutOrNull(10000) { c.unary("host.describe") }
                if (list == null) {
                    _state.value = _state.value.copy(refreshing = false, lastError = "刷新失败：服务器不可达或令牌错误")
                    return@launch
                }
                val summaries = Parse.sessionList(list)
                val sessions = _state.value.sessions.toMutableMap()
                for (s in summaries) {
                    val existing = sessions[s.sessionId]
                    sessions[s.sessionId] = (existing ?: SessionView(s.sessionId)).copy(
                        running = s.running,
                        blank = s.blank,
                        cwd = s.cwd,
                        agentPreset = s.agentPreset,
                        parentSessionId = s.parentSessionId,
                        updatedAt = s.updatedAt,
                        title = Parse.titleFrom(s.projections) ?: existing?.title,
                        goal = Parse.goalFrom(s.projections) ?: existing?.goal,
                        stats = Parse.statsFrom(s.projections) ?: existing?.stats
                    )
                }
                val serverInfo = describe?.let { d ->
                    listOfNotNull(
                        d.optString("version").ifEmpty { null },
                        d.optString("model").ifEmpty { null }
                    ).joinToString(" · ").ifEmpty { null }
                }
                _state.value = _state.value.copy(
                    sessions = sessions,
                    serverInfo = serverInfo ?: _state.value.serverInfo,
                    refreshing = false,
                    currentTask = appContext?.let { Prefs(it).currentTaskNumber() } ?: _state.value.currentTask,
                    lastError = null
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(refreshing = false, lastError = "刷新失败：${e.message ?: "未知错误"}")
            }
        }
    }

    private fun closeSockets() {
        try { muxSocket?.close(1000, "client stop"); muxSocket?.cancel() } catch (_: Exception) {}
        try { hostSocket?.close(1000, "client stop"); hostSocket?.cancel() } catch (_: Exception) {}
        muxSocket = null
        hostSocket = null
        client = null
    }

    private suspend fun connectLoop() {
        var backoffMs = 1000L
        while (active) {
            val cfg = _state.value
            if (cfg.serverUrl.isBlank()) {
                _state.value = cfg.copy(phase = Phase.Disconnected, lastError = "未配置服务器地址，请在设置中填写")
                delay(2000)
                continue
            }
            _state.value = cfg.copy(phase = Phase.Connecting, lastError = null)
            val ok = try {
                runConnection(cfg.serverUrl)
            } catch (e: Exception) {
                _state.value = _state.value.copy(lastError = e.message ?: "连接失败")
                false
            }
            if (!active) break
            if (!ok) {
                _state.value = _state.value.copy(phase = Phase.Disconnected)
                delay(backoffMs)
                backoffMs = min(backoffMs * 2, 30000L)
            } else {
                backoffMs = 1000L
                delay(1000)
            }
        }
    }

    /** 建立一次完整连接（含播种 + 双流订阅），直到任一流断开。 */
    private suspend fun runConnection(serverUrl: String): Boolean {
        val ctx = appContext ?: return false
        val token = Prefs(ctx).token
        val c = DshClient(serverUrl, token)
        client = c

        // 播种：host.describe + session.list（只对播种阶段限时，流式阶段不设上限）
        val describe = withTimeoutOrNull(10000) { c.unary("host.describe") }
        val list = withTimeoutOrNull(10000) { c.unary("session.list") }
        if (list == null) {
            _state.value = _state.value.copy(lastError = "无法获取会话列表（服务器不可达或令牌错误）")
            closeSockets()
            return false
        }
        val summaries = Parse.sessionList(list)
        val serverInfo = describe?.let { d ->
            val model = d.optString("model").ifEmpty { null }
            val version = d.optString("version").ifEmpty { null }
            listOfNotNull(version, model).joinToString(" · ").ifEmpty { null }
        }
        val seeded = LinkedHashMap<String, SessionView>()
        for (s in summaries) {
            seeded[s.sessionId] = SessionView(
                sessionId = s.sessionId,
                running = s.running,
                blank = s.blank,
                cwd = s.cwd,
                agentPreset = s.agentPreset,
                parentSessionId = s.parentSessionId,
                updatedAt = s.updatedAt,
                title = Parse.titleFrom(s.projections),
                goal = Parse.goalFrom(s.projections),
                stats = Parse.statsFrom(s.projections)
            )
        }
        _state.value = _state.value.copy(
            phase = Phase.Connected,
            serverInfo = serverInfo,
            lastError = null,
            lastConnectedAt = System.currentTimeMillis(),
            currentTask = Prefs(ctx).currentTaskNumber(),
            sessions = seeded
        )
        ensureSelected()

        val frames = Channel<ServerRequest>(Channel.UNLIMITED)
        val muxClosed = Channel<Boolean>(Channel.UNLIMITED)
        val hostClosed = Channel<Boolean>(Channel.UNLIMITED)

        val mux = c.newMuxSocket(object : WebSocketListener() {
            override fun onMessage(webSocket: WebSocket, text: String) {
                try {
                    val env = Parse.serverRequest(JSONObject(text))
                    frames.trySend(env)
                } catch (_: Exception) {}
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(1000, null)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                muxClosed.trySend(true)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                muxClosed.trySend(true)
            }
        })
        muxSocket = mux

        val host = c.newHostSocket(object : WebSocketListener() {
            override fun onMessage(webSocket: WebSocket, text: String) {
                try {
                    val env = Parse.serverRequest(JSONObject(text))
                    frames.trySend(env)
                } catch (_: Exception) {}
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(1000, null)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                hostClosed.trySend(true)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                hostClosed.trySend(true)
            }
        })
        hostSocket = host

        // 消费帧，直到任一 WebSocket 关闭
        while (active) {
            val closed = selectFrames(frames, muxClosed, hostClosed)
            if (closed) break
        }
        closeSockets()
        return true
    }

    /** 从帧通道读取一条并处理；返回 true 表示流已关闭。 */
    private suspend fun selectFrames(
        frames: Channel<ServerRequest>,
        muxClosed: Channel<Boolean>,
        hostClosed: Channel<Boolean>
    ): Boolean {
        val result = kotlinx.coroutines.selects.select<Any?> {
            frames.onReceiveCatching { it.getOrNull() }
            muxClosed.onReceive { true }
            hostClosed.onReceive { true }
        }
        return when (result) {
            true -> true
            null -> true
            is ServerRequest -> {
                dispatch(result)
                false
            }
            else -> false
        }
    }

    private fun dispatch(req: ServerRequest) {
        val ctx = appContext ?: return
        val payload = req.payload
        val frame = Parse.muxFrame(req.rpcId, payload) ?: Parse.hostFrame(req.rpcId, payload) ?: return
        when (frame) {
            is SessionSubscribed -> {} // 连接建立信号，无需处理
            is SessionEvent -> handleSessionEvent(ctx, frame)
            is SessionJobs -> handleJobs(ctx, frame)
            is ApprovalRequested -> handleApprovalRequested(ctx, frame)
            is ApprovalResolved -> handleApprovalResolved(ctx, frame)
            is QuestionRequested -> handleQuestionRequested(ctx, frame)
            is QuestionResolved -> handleQuestionResolved(ctx, frame)
            is SessionProjection -> handleProjection(ctx, frame)
            is StreamError -> pushFeed(frame.sessionId, "${L10n.s.evStreamError}${frame.message}", "error")
            is HostSessionAdded -> handleSessionAdded(frame)
            is HostSessionRemoved -> {
                _state.value = _state.value.copy(sessions = _state.value.sessions - frame.sessionId)
                ensureSelected()
            }
            is HostSessionStatus -> {
                val s = _state.value.sessions[frame.sessionId]
                if (s != null) _state.value = _state.value.copy(
                    sessions = _state.value.sessions + (frame.sessionId to s.copy(running = frame.running))
                )
            }
            is HostAgentError -> pushFeed(frame.sessionId, "${L10n.s.evAgentError}${frame.message}", "error")
        }
    }

    // ---- 帧处理 ----

    private fun handleSessionEvent(ctx: Context, f: SessionEvent) {
        val e = f.event
        // 后台轻量模式：只保留「任务完成」通知通道，其余数据进 App 后刷新
        if (!appInForeground) {
            if (e.type == "turn/end" && Prefs(ctx).notifyJobs) {
                val n = Prefs(ctx).nextTaskNumber()
                _state.value = _state.value.copy(currentTask = n)
                Notifications.postTurnDone(ctx, n, Prefs(ctx).notifyText)
            }
            return
        }
        val s = _state.value.sessions[f.sessionId]
        val text = describeEvent(e)
        var kind = kindOf(e.type)
        // 工具返回结果若带错误标记 → 归类为"报错"
        if (e.type == "tool/result") {
            val isErr = e.data
                ?.optJSONObject("message")
                ?.optJSONArray("content")
                ?.optJSONObject(0)
                ?.optBoolean("isError") == true
            if (isErr) kind = "error"
        }
        if (text != null) pushFeed(f.sessionId, text, kind, turnEnd = e.type == "turn/end")
        // 每一轮处理完成 → 推送"任务完成"通知（自定义文本 + TaskNNN 每天重置）
        if (e.type == "turn/end" && Prefs(ctx).notifyJobs) {
            val n = Prefs(ctx).nextTaskNumber()
            _state.value = _state.value.copy(currentTask = n)
            Notifications.postTurnDone(ctx, n, Prefs(ctx).notifyText)
        }
        val updated = s?.copy(
            lastEventAt = e.time,
            lastActivity = text,
            updatedAt = maxOf(s.updatedAt, e.time),
            running = if (e.type == "turn/start") true else s.running,
            turnDone = when (e.type) {
                "turn/end" -> true
                "turn/start" -> false
                else -> s.turnDone
            }
        )
        if (e.type == "todo/write" && e.data != null) {
            val todos = e.data.optJSONArray("todos")
            if (todos != null) {
                val items = ArrayList<TodoItem>(todos.length())
                for (i in 0 until todos.length()) {
                    val t = todos.optJSONObject(i) ?: continue
                    items.add(TodoItem(t.optString("content"), t.optString("status")))
                }
                _state.value = _state.value.copy(
                    sessions = _state.value.sessions + (f.sessionId to (updated ?: SessionView(f.sessionId)).copy(todos = items))
                )
                return
            }
        }
        if (updated != null) {
            _state.value = _state.value.copy(sessions = _state.value.sessions + (f.sessionId to updated))
        }
    }

    private fun handleJobs(ctx: Context, f: SessionJobs) {
        val s = _state.value.sessions[f.sessionId]
        val current = s?.jobs ?: emptyList()
        // 检测任务完成/失败转移 → 通知
        val prefs = Prefs(ctx)
        for (j in f.jobs) {
            val prev = lastJobStatus[j.id]
            val terminal = j.status == "completed" || j.status == "failed" || j.status == "killed"
            if (prefs.notifyJobs && terminal && prev != null && prev != j.status && (prev == "running" || prev == "stopping")) {
                Notifications.postJobEvent(ctx, j.label, j.status, f.sessionId)
            }
            lastJobStatus[j.id] = j.status
        }
        // 清理已消失的任务记录
        val ids = f.jobs.map { it.id }.toSet()
        lastJobStatus.keys.removeIf { it !in ids }
        _state.value = _state.value.copy(
            sessions = _state.value.sessions + (f.sessionId to (s ?: SessionView(f.sessionId)).copy(jobs = f.jobs))
        )
    }

    private fun handleApprovalRequested(ctx: Context, f: ApprovalRequested) {
        val autoApprove = Prefs(ctx).autoApprove
        val autoAt = if (autoApprove) System.currentTimeMillis() + AUTO_APPROVE_DELAY_MS else null
        val pending = PendingApproval(f.rpcId, f.sessionId, f.approvalId, f.toolName, f.reason, System.currentTimeMillis(), autoAt)
        _state.value = _state.value.copy(approvals = _state.value.approvals.filter { it.approvalId != f.approvalId } + pending)
        pushFeed(f.sessionId, "${L10n.s.evApprovalNeeded}${f.toolName}${f.reason?.let { " — $it" } ?: ""}", "approval")
        if (Prefs(ctx).notifyApproval) Notifications.postApproval(ctx, pending)

        // 懒人模式：5s 倒计时后自动授权（期间仍可手动允许/拒绝）
        if (autoApprove) {
            scope.launch {
                delay(AUTO_APPROVE_DELAY_MS)
                autoApproveIfPending(f)
            }
        }
    }

    /** 懒人模式：若该授权仍处于待处理状态，则自动批准。 */
    private fun autoApproveIfPending(f: ApprovalRequested) {
        val stillPending = _state.value.approvals.any { it.approvalId == f.approvalId }
        if (stillPending) {
            approve(f.rpcId, f.approvalId, f.sessionId)
            pushFeed(f.sessionId, "${L10n.s.evAutoApproved}${f.toolName}", "approval")
        }
    }

    private fun handleApprovalResolved(ctx: Context, f: ApprovalResolved) {
        _state.value = _state.value.copy(approvals = _state.value.approvals.filter { it.approvalId != f.approvalId })
        Notifications.cancelApproval(ctx, f.approvalId)
        pushFeed(f.sessionId, "${L10n.s.evApprovalOutcome}${f.outcome}", "approval")
    }

    private fun handleQuestionRequested(ctx: Context, f: QuestionRequested) {
        val pending = PendingQuestion(f.rpcId, f.sessionId, f.questions, System.currentTimeMillis())
        _state.value = _state.value.copy(questions = _state.value.questions.filter { it.rpcId != f.rpcId } + pending)
        val summary = f.questions.firstOrNull()?.question ?: "需要你的回答"
        pushFeed(f.sessionId, "${L10n.s.evQuestion}$summary", "question")
        if (Prefs(ctx).notifyQuestion) Notifications.postQuestion(ctx, pending)
    }

    private fun handleQuestionResolved(ctx: Context, f: QuestionResolved) {
        _state.value = _state.value.copy(questions = _state.value.questions.filter { it.rpcId != f.questionRpcId })
        Notifications.cancelQuestion(ctx, f.questionRpcId)
        pushFeed(f.sessionId, "${L10n.s.evQuestion}${f.outcome}", "question")
    }

    private fun handleProjection(ctx: Context, f: SessionProjection) {
        if (!appInForeground) return
        val s = _state.value.sessions[f.sessionId] ?: return
        val updated = when (f.key) {
            "title" -> s.copy(title = (f.value as? String)?.takeIf { it.isNotBlank() })
            "goal" -> s.copy(goal = (f.value as? JSONObject)?.optJSONObject("goal")?.optString("objective"))
            "sessionStats" -> {
                val st = f.value as? JSONObject
                if (st != null && st.optLong("steps") > 0) {
                    s.copy(stats = "${st.optLong("turns")}轮 · ${st.optLong("steps")}步 · LLM ${"%.0f".format(st.optLong("llmMs") / 1000.0)}s")
                } else s
            }
            else -> s
        }
        if (updated !== s) {
            _state.value = _state.value.copy(sessions = _state.value.sessions + (f.sessionId to updated))
        }
    }

    /** 若当前没有有效选中，自动选一个稳定默认（运行中的主会话优先，多者按 sessionId 排序），保证概览聚焦不来回跳。 */
    private fun ensureSelected() {
        val st = _state.value
        if (st.selectedSessionId != null && st.sessions.containsKey(st.selectedSessionId)) return
        val best = st.mainSessions.sortedWith(compareByDescending<SessionView> { it.running }.thenBy { it.sessionId }).firstOrNull()
            ?: st.allSessions.sortedBy { it.sessionId }.firstOrNull()
        if (best != null) {
            _state.value = st.copy(selectedSessionId = best.sessionId)
        }
    }

    private fun handleSessionAdded(f: HostSessionAdded) {
        if (_state.value.sessions.containsKey(f.sessionId)) return
        _state.value = _state.value.copy(
            sessions = _state.value.sessions + (
                f.sessionId to SessionView(
                    sessionId = f.sessionId,
                    blank = f.blank,
                    cwd = f.cwd,
                    agentPreset = f.agentPreset,
                    parentSessionId = f.parentSessionId,
                    updatedAt = System.currentTimeMillis()
                )
                )
        )
        ensureSelected()
    }

    private fun kindOf(type: String): String = when (type) {
        "tool/call", "tool/result" -> "tool"
        "message", "user/message" -> "message"
        "todo/write" -> "todo"
        "approval/asked", "approval/decided" -> "approval"
        "turn/start", "turn/end" -> "event"
        else -> "event"
    }

    private fun describeEvent(e: SessionEventData): String? {
        val d = e.data
        return when (e.type) {
            "turn/start" -> L10n.s.evTurnStart
            "turn/end" -> L10n.s.evTurnEnd
            "tool/call" -> {
                val name = d?.optString("name") ?: "?"
                "${L10n.s.evToolCall}$name"
            }
            "tool/result" -> {
                val isErr = d?.optJSONObject("message")
                    ?.optJSONArray("content")
                    ?.optJSONObject(0)
                    ?.optBoolean("isError") == true
                if (isErr) L10n.s.evToolError else L10n.s.evToolResult
            }
            "todo/write" -> L10n.s.evTodoUpdate
            "approval/asked" -> "${L10n.s.evAwaitApproval}${d?.optString("toolName") ?: "?"}"
            "approval/decided" -> "${L10n.s.evApprovalOutcome}${d?.optString("outcome") ?: "?"}"
            "message" -> messageSnippet(d)
            "user/message" -> L10n.s.evUserMessage
            else -> null
        }
    }

    private fun messageSnippet(d: JSONObject?): String? {
        // 消息事件 data 形如 { message: { role, content: [ {type:"text", text:...}, ... ] } }
        val message = d?.optJSONObject("message") ?: return null
        val content = message.opt("content") ?: return null
        val sb = StringBuilder()
        if (content is org.json.JSONArray) {
            for (i in 0 until content.length()) {
                val block = content.optJSONObject(i) ?: continue
                when (block.optString("type")) {
                    "text" -> {
                        val t = block.optString("text")
                        if (t.isNotBlank()) sb.append(t)
                    }
                    "tool-call" -> sb.append("[工具调用]")
                }
                if (sb.length > 120) break
            }
        }
        val text = sb.toString().replace('\n', ' ').trim()
        return if (text.isNotEmpty()) "${L10n.s.evMessage}${text.take(120)}" else null
    }

    private fun pushFeed(sessionId: String?, text: String, kind: String, turnEnd: Boolean = false) {
        val line = FeedLine(System.currentTimeMillis(), sessionId ?: "", text, kind, turnEnd)
        val feed = (_state.value.feed + line).takeLast(120)
        _state.value = _state.value.copy(feed = feed)
    }

    // ---- 用户操作 ----

    /** 批准一次授权。 */
    fun approve(rpcId: String, approvalId: String, sessionId: String) {
        val c = client ?: return
        scope.launch {
            c.respond(rpcId, Rpc.approvalAnswer(approvalId, sessionId, "allowed-once"))
        }
    }

    /** 拒绝一次授权。 */
    fun reject(rpcId: String, approvalId: String, sessionId: String) {
        val c = client ?: return
        scope.launch {
            c.respond(rpcId, Rpc.approvalAnswer(approvalId, sessionId, "rejected"))
        }
    }

    /** 回答提问。answers: 每个问题的 (问题id, 选中的选项标签列表)。 */
    fun answerQuestion(rpcId: String, sessionId: String, answers: List<Pair<String, List<String>>>) {
        val c = client ?: return
        scope.launch {
            c.respond(rpcId, Rpc.questionAnswer(sessionId, answers))
        }
    }

    /** 取消提问。 */
    fun cancelQuestion(rpcId: String) {
        val c = client ?: return
        scope.launch { c.respondCancel(rpcId) }
    }

    /** 选择要聚焦查看的会话（主会话或子代理）。 */
    fun selectSession(sessionId: String) {
        if (_state.value.sessions.containsKey(sessionId)) {
            _state.value = _state.value.copy(selectedSessionId = sessionId)
        }
    }

    /**
     * 重置状态与概览：清空会话/动态/待办/任务计数，然后重新拉取。
     * 连接与服务器配置保持不变。
     */
    fun resetState() {
        _state.value = _state.value.copy(
            sessions = emptyMap(),
            approvals = emptyList(),
            questions = emptyList(),
            feed = emptyList(),
            currentTask = 0,
            lastError = null
        )
        lastJobStatus.clear()
        appContext?.let { Prefs(it).resetTaskCounter() }
        refresh()
    }

    fun shutdown() {
        stop()
        scope.cancel()
    }
}
