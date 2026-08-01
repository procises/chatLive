package com.example.remotechats

import android.app.Application

class ChatApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppSession.init(this)
    }
}
