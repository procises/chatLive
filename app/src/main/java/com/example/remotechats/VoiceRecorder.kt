package com.example.remotechats

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import java.io.File

class VoiceRecorder(private val context: Context) {

    data class Result(val file: File, val durationMs: Long)

    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startedAt: Long = 0L

    fun start(): Boolean {
        return try {
            val file = File(context.cacheDir, "voice_${System.currentTimeMillis()}.m4a")
            val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else MediaRecorder()
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioEncodingBitRate(128000)
            r.setAudioSamplingRate(44100)
            r.setOutputFile(file.absolutePath)
            r.prepare()
            r.start()
            recorder = r
            outputFile = file
            startedAt = System.currentTimeMillis()
            true
        } catch (e: Exception) {
            recorder?.release()
            recorder = null
            false
        }
    }

    fun amplitude(): Int = recorder?.maxAmplitude ?: 0

    fun stop(): Result? {
        val file = outputFile ?: return null
        val duration = System.currentTimeMillis() - startedAt
        return try {
            recorder?.stop()
            recorder?.release()
            recorder = null
            outputFile = null
            Result(file, duration)
        } catch (e: Exception) {
            recorder?.release()
            recorder = null
            outputFile = null
            file.delete()
            null
        }
    }
}
