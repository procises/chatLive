package com.example.remotechats

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class ChatApi(private val baseUrl: String, private val tokenProvider: () -> String?) {

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun register(username: String, password: String, nickname: String): JSONObject {
        val json = JSONObject()
            .put("username", username)
            .put("password", password)
            .put("nickname", nickname)
        return post("/api/auth/register", json)
    }

    suspend fun login(username: String, password: String): JSONObject {
        val json = JSONObject()
            .put("username", username)
            .put("password", password)
        return post("/api/auth/login", json)
    }

    suspend fun history(limit: Int = 100): JSONArray {
        val request = Request.Builder()
            .url("$baseUrl/api/messages?limit=$limit")
            .header("Authorization", "Bearer ${tokenProvider().orEmpty()}")
            .get()
            .build()
        return executeJson(request).optJSONArray("messages") ?: JSONArray()
    }

    suspend fun uploadVoice(file: File, mime: String): JSONObject {
        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("file", file.name, file.asRequestBody(mime.toMediaType()))
            .build()
        val request = Request.Builder()
            .url("$baseUrl/api/files")
            .header("Authorization", "Bearer ${tokenProvider().orEmpty()}")
            .post(body)
            .build()
        return executeJson(request)
    }

    private suspend fun post(path: String, json: JSONObject): JSONObject {
        val request = Request.Builder()
            .url(baseUrl + path)
            .post(json.toString().toRequestBody(jsonMediaType))
            .build()
        return executeJson(request)
    }

    private suspend fun executeJson(request: Request): JSONObject = withContext(Dispatchers.IO) {
        execute(request).parseJson()
    }

    private suspend fun execute(request: Request): Response = suspendCancellableCoroutine { cont ->
        val call = client.newCall(request)
        cont.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                Log.w("ChatApi", "request failed: ${request.method} ${request.url}", e)
                if (cont.isActive) cont.resumeWithException(e)
            }

            override fun onResponse(call: Call, response: Response) {
                if (cont.isActive) cont.resume(response)
            }
        })
    }

    private fun Response.parseJson(): JSONObject {
        use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                Log.w("ChatApi", "HTTP ${resp.code}: $text")
                throw IOException("HTTP ${resp.code}: $text")
            }
            return JSONObject(text)
        }
    }
}
