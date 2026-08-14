package com.dshwatch.app.data

import org.json.JSONArray
import org.json.JSONObject

/** DSH /api RPC 线格式（来自 dsh-client-connection / dsh-host-apiproxy 的协议）。 */
object Rpc {
    /** 构造 client-request 信封（unary 调用用）。 */
    fun clientRequest(rpcId: String, method: String, payload: JSONObject = JSONObject()): JSONObject =
        JSONObject()
            .put("type", "client-request")
            .put("rpcId", rpcId)
            .put("method", method)
            .put("payload", payload)

    /** 构造 client-response 信封（/api/respond 用）。 */
    fun clientResponse(rpcId: String, ok: Boolean, value: JSONObject? = null, error: JSONObject? = null): JSONObject {
        val result = JSONObject().put("ok", ok)
        if (ok) {
            result.put("value", value ?: JSONObject())
        } else {
            result.put(
                "error",
                error ?: JSONObject()
                    .put("code", "cancelled")
                    .put("message", "cancelled")
                    .put("details", JSONObject())
            )
        }
        return JSONObject()
            .put("type", "client-response")
            .put("rpcId", rpcId)
            .put("result", result)
    }

    /** 批准授权应答 payload。 */
    fun approvalAnswer(approvalId: String, sessionId: String, outcome: String): JSONObject =
        JSONObject()
            .put("approvalId", approvalId)
            .put("sessionId", sessionId)
            .put("outcome", outcome)

    /** 回答问题应答 payload。answers: List<Pair<String /*questionId*/, List<String> /*selected labels*/>> */
    fun questionAnswer(sessionId: String, answers: List<Pair<String, List<String>>>): JSONObject {
        val arr = JSONArray()
        for ((id, selected) in answers) {
            val a = JSONObject().put("id", id).put("selected", JSONArray(selected))
            arr.put(a)
        }
        return JSONObject()
            .put("sessionId", sessionId)
            .put("answer", JSONObject().put("answers", arr))
    }
}

/** 一条 WebSocket 服务端消息（server-request 信封：method 即帧类型，payload 即帧体）。 */
data class ServerRequest(val rpcId: String, val method: String, val payload: JSONObject)

// ---- 帧模型（MuxFrame / HostFrame 的 payload 部分）----

sealed interface Frame {
    val rpcId: String
    val sessionId: String?
}

data class SessionSubscribed(override val rpcId: String, override val sessionId: String, val lastSeq: Long) : Frame
data class SessionEvent(override val rpcId: String, override val sessionId: String, val event: SessionEventData) : Frame
data class SessionJobs(override val rpcId: String, override val sessionId: String, val jobs: List<JobView>) : Frame

data class ApprovalRequested(
    override val rpcId: String,
    override val sessionId: String,
    val approvalId: String,
    val toolName: String,
    val callId: String?,
    val reason: String?
) : Frame

data class ApprovalResolved(
    override val rpcId: String,
    override val sessionId: String,
    val approvalId: String,
    val outcome: String
) : Frame

data class QuestionRequested(override val rpcId: String, override val sessionId: String, val questions: List<QuestionItem>) : Frame
data class QuestionResolved(override val rpcId: String, override val sessionId: String, val questionRpcId: String, val outcome: String) : Frame
data class SessionProjection(override val rpcId: String, override val sessionId: String, val key: String, val value: Any?, val seq: Long) : Frame
data class StreamError(override val rpcId: String, override val sessionId: String? = null, val message: String) : Frame

// ---- host 帧 ----
data class HostSessionAdded(
    override val rpcId: String,
    override val sessionId: String,
    val blank: Boolean,
    val parentSessionId: String?,
    val origin: String?,
    val cwd: String?,
    val agentPreset: String?
) : Frame

data class HostSessionRemoved(override val rpcId: String, override val sessionId: String) : Frame
data class HostSessionStatus(override val rpcId: String, override val sessionId: String, val running: Boolean) : Frame
data class HostAgentError(override val rpcId: String, override val sessionId: String, val message: String) : Frame

/** 会话日志事件（session/event 帧里的 event 对象）。 */
data class SessionEventData(
    val type: String,
    val seq: Long,
    val time: Long,
    val data: JSONObject?,
    val raw: JSONObject
)

data class JobView(
    val id: String,
    val kind: String,
    val label: String,
    val status: String,
    val detail: String?,
    val startedAt: Long,
    val finishedAt: Long?
)

data class OptionItem(val label: String, val description: String?)

data class QuestionItem(
    val id: String,
    val question: String,
    val header: String?,
    val detail: String?,
    val options: List<OptionItem>,
    val multiSelect: Boolean
)

data class TodoItem(val content: String, val status: String)

data class SessionSummary(
    val sessionId: String,
    val updatedAt: Long,
    val running: Boolean,
    val blank: Boolean,
    val parentSessionId: String?,
    val origin: String?,
    val cwd: String?,
    val agentPreset: String?,
    val projections: JSONObject?
)

object Parse {

    fun serverRequest(json: JSONObject): ServerRequest =
        ServerRequest(
            rpcId = json.optString("rpcId"),
            method = json.optString("method"),
            payload = json.optJSONObject("payload") ?: JSONObject()
        )

    /** 解析一条 mux 帧。未知类型返回 null（静默跳过，保持兼容）。 */
    fun muxFrame(rpcId: String, p: JSONObject): Frame? {
        val event = p.optJSONObject("event")
        return when (p.optString("type")) {
            "session/subscribed" -> SessionSubscribed(rpcId, p.optString("sessionId"), p.optLong("lastSeq"))
            "session/event" -> if (event == null) null else SessionEvent(rpcId, p.optString("sessionId"), sessionEvent(event))
            "session/jobs" -> SessionJobs(rpcId, p.optString("sessionId"), jobs(p.optJSONArray("jobs")))
            "approval/requested" -> ApprovalRequested(
                rpcId, p.optString("sessionId"), p.optString("approvalId"), p.optString("toolName"),
                p.optString("callId").ifEmpty { null }, p.optString("reason").ifEmpty { null }
            )
            "approval/resolved" -> ApprovalResolved(rpcId, p.optString("sessionId"), p.optString("approvalId"), p.optString("outcome"))
            "question/requested" -> QuestionRequested(rpcId, p.optString("sessionId"), questions(p.optJSONArray("questions")))
            "question/resolved" -> QuestionResolved(rpcId, p.optString("sessionId"), p.optString("questionRpcId"), p.optString("outcome"))
            "session/projection" -> SessionProjection(rpcId, p.optString("sessionId"), p.optString("key"), p.opt("value"), p.optLong("seq"))
            "stream/error" -> StreamError(rpcId, message = p.optJSONObject("error")?.optString("message") ?: "流错误")
            else -> null
        }
    }

    /** 解析一条 host 帧。 */
    fun hostFrame(rpcId: String, p: JSONObject): Frame? = when (p.optString("type")) {
        "host/session-added" -> HostSessionAdded(
            rpcId, p.optString("sessionId"), p.optBoolean("blank"),
            p.optString("parentSessionId").ifEmpty { null },
            p.optString("origin").ifEmpty { null },
            p.optString("cwd").ifEmpty { null },
            p.optString("agentPreset").ifEmpty { null }
        )
        "host/session-removed" -> HostSessionRemoved(rpcId, p.optString("sessionId"))
        "host/session-status" -> HostSessionStatus(rpcId, p.optString("sessionId"), p.optBoolean("running"))
        "host/agent-error" -> HostAgentError(rpcId, p.optString("sessionId"), p.optString("message"))
        else -> null
    }

    fun sessionEvent(e: JSONObject): SessionEventData =
        SessionEventData(
            type = e.optString("type"),
            seq = e.optLong("seq"),
            time = e.optLong("time"),
            data = e.optJSONObject("data"),
            raw = e
        )

    fun jobs(arr: JSONArray?): List<JobView> {
        if (arr == null) return emptyList()
        val out = ArrayList<JobView>(arr.length())
        for (i in 0 until arr.length()) {
            val j = arr.optJSONObject(i) ?: continue
            out.add(
                JobView(
                    id = j.optString("id"),
                    kind = j.optString("kind"),
                    label = j.optString("label"),
                    status = j.optString("status"),
                    detail = j.optString("detail").ifEmpty { null },
                    startedAt = j.optLong("startedAt"),
                    finishedAt = if (j.has("finishedAt")) j.optLong("finishedAt") else null
                )
            )
        }
        return out
    }

    fun questions(arr: JSONArray?): List<QuestionItem> {
        if (arr == null) return emptyList()
        val out = ArrayList<QuestionItem>(arr.length())
        for (i in 0 until arr.length()) {
            val q = arr.optJSONObject(i) ?: continue
            val opts = ArrayList<OptionItem>()
            val oa = q.optJSONArray("options")
            if (oa != null) for (k in 0 until oa.length()) {
                val o = oa.optJSONObject(k) ?: continue
                opts.add(OptionItem(o.optString("label"), o.optString("description").ifEmpty { null }))
            }
            out.add(
                QuestionItem(
                    id = q.optString("id"),
                    question = q.optString("question"),
                    header = q.optString("header").ifEmpty { null },
                    detail = q.optString("detail").ifEmpty { null },
                    options = opts,
                    multiSelect = q.optBoolean("multiSelect")
                )
            )
        }
        return out
    }

    /** session.list 返回值 → 会话摘要列表。 */
    fun sessionList(value: JSONObject): List<SessionSummary> {
        val items = value.optJSONArray("items") ?: return emptyList()
        val out = ArrayList<SessionSummary>(items.length())
        for (i in 0 until items.length()) {
            val s = items.optJSONObject(i) ?: continue
            out.add(
                SessionSummary(
                    sessionId = s.optString("sessionId"),
                    updatedAt = s.optLong("updatedAt"),
                    running = s.optBoolean("running"),
                    blank = s.optBoolean("blank"),
                    parentSessionId = s.optString("parentSessionId").ifEmpty { null },
                    origin = s.optString("origin").ifEmpty { null },
                    cwd = s.optString("cwd").ifEmpty { null },
                    agentPreset = s.optString("agentPreset").ifEmpty { null },
                    projections = s.optJSONObject("projections")
                )
            )
        }
        return out
    }

    /** 从 projections 里提取标题（"title" 键）。 */
    fun titleFrom(projections: JSONObject?): String? {
        val values = projections?.optJSONObject("values") ?: return null
        val t = values.opt("title") ?: return null
        return if (t is String && t.isNotBlank()) t else null
    }

    /** 从 projections 里提取目标文本（goal.goal.objective）。 */
    fun goalFrom(projections: JSONObject?): String? {
        val values = projections?.optJSONObject("values") ?: return null
        val goal = values.optJSONObject("goal")?.optJSONObject("goal") ?: return null
        val obj = goal.optString("objective")
        return obj.ifBlank { null }
    }

    /** 从 projections 里提取会话统计摘要（sessionStats）。 */
    fun statsFrom(projections: JSONObject?): String? {
        val values = projections?.optJSONObject("values") ?: return null
        val s = values.optJSONObject("sessionStats") ?: return null
        val steps = s.optLong("steps")
        val turns = s.optLong("turns")
        val llmMs = s.optLong("llmMs")
        if (steps == 0L && turns == 0L) return null
        val llmSec = if (llmMs > 0) "%.0f".format(llmMs / 1000.0) else "?"
        return "${turns}轮 · ${steps}步 · LLM ${llmSec}s"
    }
}
