package com.dshwatch.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * DSH /api 客户端：unary RPC 走 HTTP POST，事件流走 WebSocket。
 * 所有请求携带 X-Dsh-Lan-Token（局域网桥接器的访问令牌）。
 */
class DshClient(val baseUrl: String, private val token: String) {

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .pingInterval(25, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private fun wsUrl(path: String): String = baseUrl.replaceFirst("http", "ws") + path

    fun newMuxSocket(listener: WebSocketListener): WebSocket =
        client.newWebSocket(
            Request.Builder().url(wsUrl("/api/events.mux")).header("X-Dsh-Lan-Token", token).build(),
            listener
        )

    fun newHostSocket(listener: WebSocketListener): WebSocket =
        client.newWebSocket(
            Request.Builder().url(wsUrl("/api/events.host")).header("X-Dsh-Lan-Token", token).build(),
            listener
        )

    /** 调用一个 unary RPC，返回 result.value（失败返回 null）。 */
    suspend fun unary(method: String, payload: JSONObject = JSONObject()): JSONObject? =
        withContext(Dispatchers.IO) {
            try {
                val rpcId = UUID.randomUUID().toString()
                val body = Rpc.clientRequest(rpcId, method, payload).toString().toRequestBody(jsonMedia)
                val req = Request.Builder()
                    .url("$baseUrl/api/$method")
                    .post(body)
                    .header("X-Dsh-Lan-Token", token)
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@withContext null
                    val obj = JSONObject(resp.body?.string() ?: "{}")
                    val result = obj.optJSONObject("result")
                    if (result?.optBoolean("ok", false) == true) {
                        result.opt("value") as? JSONObject ?: JSONObject()
                    } else null
                }
            } catch (e: Exception) {
                null
            }
        }

    /** 应答授权请求 / 提问（批准、拒绝、回答）。 */
    suspend fun respond(rpcId: String, value: JSONObject): Boolean =
        postRespond(Rpc.clientResponse(rpcId, ok = true, value = value))

    /** 取消应答（用户取消提问）。 */
    suspend fun respondCancel(rpcId: String): Boolean =
        postRespond(Rpc.clientResponse(rpcId, ok = false))

    private suspend fun postRespond(message: JSONObject): Boolean =
        withContext(Dispatchers.IO) {
            try {
                val body = message.toString().toRequestBody(jsonMedia)
                val req = Request.Builder()
                    .url("$baseUrl/api/respond")
                    .post(body)
                    .header("X-Dsh-Lan-Token", token)
                    .build()
                client.newCall(req).execute().use { resp ->
                    resp.isSuccessful && (resp.body?.string()?.contains("\"accepted\":true") == true)
                }
            } catch (e: Exception) {
                false
            }
        }
}
