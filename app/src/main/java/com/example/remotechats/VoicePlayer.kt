package com.example.remotechats

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer

class VoicePlayer(private val context: Context) {

    private var player: MediaPlayer? = null

    var onCompletion: (() -> Unit)? = null

    fun play(url: String) {
        stop()
        player = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            setDataSource(url)
            setOnPreparedListener { start() }
            setOnCompletionListener {
                onCompletion?.invoke()
                stop()
            }
            prepareAsync()
        }
    }

    fun stop() {
        try {
            player?.stop()
        } catch (_: Exception) {
        }
        player?.release()
        player = null
    }
}
