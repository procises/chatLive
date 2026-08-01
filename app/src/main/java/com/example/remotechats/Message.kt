package com.example.remotechats

import org.json.JSONObject

data class Message(
    val id: Long?,
    val clientId: String,
    val type: String,
    val senderId: Long,
    val senderName: String,
    val content: String?,
    val voiceUrl: String?,
    val durationMs: Int?,
    val createdAt: String?,
    val status: Int
) {
    val isMine: Boolean
        get() = senderId == AppSession.userId

    companion object {
        const val STATUS_SENDING = 0
        const val STATUS_SENT = 1
        const val STATUS_FAILED = 2

        fun fromJson(obj: JSONObject): Message {
            val sender = obj.optJSONObject("sender")
            val voice = obj.optJSONObject("voice")
            return Message(
                id = if (obj.isNull("id")) null else obj.optLong("id"),
                clientId = "",
                type = obj.optString("type", "text"),
                senderId = sender?.optLong("id") ?: 0L,
                senderName = sender?.optString("nickname") ?: "unknown",
                content = if (obj.isNull("content")) null else obj.optString("content"),
                voiceUrl = voice?.optString("url"),
                durationMs = if (voice != null && !voice.isNull("durationMs")) voice.optInt("durationMs") else null,
                createdAt = if (obj.isNull("createdAt")) null else obj.optString("createdAt"),
                status = STATUS_SENT
            )
        }

        fun local(clientId: String, type: String, content: String?, voiceUrl: String?, durationMs: Int?): Message {
            return Message(
                id = null,
                clientId = clientId,
                type = type,
                senderId = AppSession.userId,
                senderName = AppSession.nickname ?: "我",
                content = content,
                voiceUrl = voiceUrl,
                durationMs = durationMs,
                createdAt = null,
                status = STATUS_SENDING
            )
        }
    }
}
