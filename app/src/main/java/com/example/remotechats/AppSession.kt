package com.example.remotechats

import android.content.Context
import android.content.SharedPreferences

object AppSession {

    private const val PREFS = "chat_session"
    private const val KEY_BASE_URL = "base_url"
    private const val KEY_TOKEN = "token"
    private const val KEY_USER_ID = "user_id"
    private const val KEY_USERNAME = "username"
    private const val KEY_NICKNAME = "nickname"

    private lateinit var prefs: SharedPreferences

    fun init(context: Context) {
        prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    }

    var baseUrl: String
        get() = prefs.getString(KEY_BASE_URL, "http://192.168.0.107:8080") ?: "http://192.168.0.107:8080"
        set(value) {
            prefs.edit().putString(KEY_BASE_URL, value.trimEnd('/')).apply()
        }

    var token: String?
        get() = prefs.getString(KEY_TOKEN, null)
        set(value) {
            prefs.edit().putString(KEY_TOKEN, value).apply()
        }

    var userId: Long
        get() = prefs.getLong(KEY_USER_ID, 0L)
        set(value) {
            prefs.edit().putLong(KEY_USER_ID, value).apply()
        }

    var username: String?
        get() = prefs.getString(KEY_USERNAME, null)
        set(value) {
            prefs.edit().putString(KEY_USERNAME, value).apply()
        }

    var nickname: String?
        get() = prefs.getString(KEY_NICKNAME, null)
        set(value) {
            prefs.edit().putString(KEY_NICKNAME, value).apply()
        }

    fun clear() {
        prefs.edit().clear().apply()
    }
}
