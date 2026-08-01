package com.example.remotechats

import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class ChatSocket(
    private val baseUrl: String,
    private val token: String,
    private val listener: Listener
) {

    interface Listener {
        fun onOpen(user: JSONObject)
        fun onPresence(online: JSONArray)
        fun onMessage(message: JSONObject)
        fun onAck(clientId: String, messageId: Long, createdAt: String)
        fun onError(code: String, message: String)
        fun onClosed(reason: String)
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .pingInterval(30, TimeUnit.SECONDS)
        .build()

    private val executor = Executors.newSingleThreadScheduledExecutor()
    private var webSocket: WebSocket? = null
    private var closedByUser = false
    private var reconnectScheduled = false
    private var reconnectAttempts = 0

    private val socketListener = object : WebSocketListener() {
        override fun onOpen(webSocket: WebSocket, response: Response) {
            reconnectAttempts = 0
        }

        override fun onMessage(webSocket: WebSocket, text: String) {
            handleFrame(text)
        }

        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
            listener.onClosed(t.message ?: "网络连接失败")
            scheduleReconnect()
        }

        override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
            if (!closedByUser) scheduleReconnect()
            listener.onClosed(reason)
        }
    }

    fun connect() {
        closedByUser = false
        val wsBase = baseUrl.replaceFirst("http", "ws")
        val request = Request.Builder()
            .url("$wsBase/ws?token=$token")
            .build()
        webSocket = client.newWebSocket(request, socketListener)
    }

    fun sendText(content: String): String? {
        val clientId = UUID.randomUUID().toString()
        val json = JSONObject()
            .put("type", "text")
            .put("clientId", clientId)
            .put("content", content)
        val sent = webSocket?.send(json.toString()) ?: false
        return if (sent) clientId else null
    }

    fun sendVoice(url: String, durationMs: Int, mime: String, size: Long): String? {
        val clientId = UUID.randomUUID().toString()
        val json = JSONObject()
            .put("type", "voice")
            .put("clientId", clientId)
            .put("url", url)
            .put("durationMs", durationMs)
            .put("mime", mime)
            .put("size", size)
        val sent = webSocket?.send(json.toString()) ?: false
        return if (sent) clientId else null
    }

    fun close() {
        closedByUser = true
        webSocket?.close(1000, "bye")
        client.dispatcher.executorService.shutdown()
        executor.shutdown()
    }

    private fun handleFrame(text: String) {
        try {
            val json = JSONObject(text)
            when (json.optString("type")) {
                "hello" -> listener.onOpen(json.optJSONObject("data") ?: JSONObject())
                "presence" -> {
                    val data = json.optJSONObject("data") ?: JSONObject()
                    listener.onPresence(data.optJSONArray("onlineUsers") ?: JSONArray())
                }
                "message" -> listener.onMessage(json.optJSONObject("data") ?: JSONObject())
                "ack" -> listener.onAck(
                    json.optString("clientId"),
                    json.optLong("messageId"),
                    json.optString("createdAt")
                )
                "error" -> {
                    val data = json.optJSONObject("data") ?: JSONObject()
                    listener.onError(data.optString("code"), data.optString("message"))
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun scheduleReconnect() {
        if (closedByUser || reconnectScheduled) return
        reconnectScheduled = true
        val delay = minOf(1000L shl reconnectAttempts.coerceAtMost(4), 10000L)
        reconnectAttempts++
        executor.schedule({
            reconnectScheduled = false
            if (!closedByUser) connect()
        }, delay, TimeUnit.MILLISECONDS)
    }
}
