package com.example.remotechats

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.MotionEvent
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AlertDialog
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.remotechats.databinding.ActivityChatBinding
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

class ChatActivity : AppCompatActivity(), ChatSocket.Listener {

    private lateinit var binding: ActivityChatBinding
    private lateinit var api: ChatApi
    private lateinit var socket: ChatSocket
    private val messages = mutableListOf<Message>()
    private lateinit var adapter: MessageAdapter
    private val recorder by lazy { VoiceRecorder(this) }
    private val player by lazy { VoicePlayer(this) }
    private var recording = false
    private var playingMessageKey: String? = null
    private val onlineUsers = mutableListOf<String>()

    private val amplitudeHandler = Handler(Looper.getMainLooper())
    private val amplitudeRunnable = object : Runnable {
        override fun run() {
            if (recording) {
                binding.voiceLevel.setLevel(normalizedLevel(recorder.amplitude()))
                amplitudeHandler.postDelayed(this, 100L)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityChatBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (AppSession.token == null) {
            goLogin()
            return
        }

        val baseUrl = AppSession.baseUrl
        api = ChatApi(baseUrl) { AppSession.token }
        binding.toolbarTitle.text = "${AppSession.nickname ?: "我"} · 公共聊天室"

        adapter = MessageAdapter(messages) { message -> playVoice(message) }
        binding.messageList.layoutManager = LinearLayoutManager(this)
        binding.messageList.adapter = adapter

        binding.btnSend.setOnClickListener { sendText() }
        binding.btnVoice.setOnTouchListener { _, event ->
            handleRecord(event)
            true
        }
        binding.btnLogout.setOnClickListener { logout() }
        binding.onlineCount.setOnClickListener { showOnlineUsers() }

        lifecycleScope.launch { loadHistory() }
        socket = ChatSocket(baseUrl, AppSession.token ?: "", this)
        socket.connect()
    }

    override fun onDestroy() {
        socket.close()
        player.stop()
        amplitudeHandler.removeCallbacks(amplitudeRunnable)
        super.onDestroy()
    }

    private suspend fun loadHistory() {
        try {
            val array = api.history(100)
            for (i in 0 until array.length()) {
                messages.add(Message.fromJson(array.getJSONObject(i)))
            }
            adapter.notifyDataSetChanged()
            scrollToBottom()
        } catch (e: Exception) {
            Log.e("ChatActivity", "loadHistory failed", e)
            Toast.makeText(this, e.message ?: "历史加载失败", Toast.LENGTH_SHORT).show()
        }
    }

    private fun sendText() {
        val text = binding.inputText.text.toString().trim()
        if (text.isEmpty()) return
        binding.inputText.setText("")
        val clientId = socket.sendText(text)
        if (clientId == null) {
            Toast.makeText(this, "连接未就绪", Toast.LENGTH_SHORT).show()
            return
        }
        messages.add(Message.local(clientId, "text", text, null, null))
        adapter.notifyItemInserted(messages.size - 1)
        scrollToBottom()
    }

    private fun handleRecord(event: MotionEvent) {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> startRecording()
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> stopRecording()
        }
    }

    private fun startRecording() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.RECORD_AUDIO),
                REQUEST_RECORD_AUDIO
            )
            return
        }
        recording = recorder.start()
        if (recording) {
            binding.recordOverlay.visibility = View.VISIBLE
            amplitudeHandler.post(amplitudeRunnable)
        } else {
            Toast.makeText(this, "录音启动失败", Toast.LENGTH_SHORT).show()
        }
    }

    private fun stopRecording() {
        if (!recording) return
        recording = false
        amplitudeHandler.removeCallbacks(amplitudeRunnable)
        binding.recordOverlay.visibility = View.GONE
        val result = recorder.stop() ?: return
        if (result.durationMs < 500) {
            result.file.delete()
            Toast.makeText(this, "录音时间太短", Toast.LENGTH_SHORT).show()
            return
        }
        lifecycleScope.launch {
            try {
                val upload = api.uploadVoice(result.file, "audio/mp4")
                val url = upload.getString("url")
                val size = upload.optLong("size", result.file.length())
                val clientId = socket.sendVoice(url, result.durationMs.toInt(), "audio/mp4", size)
                if (clientId != null) {
                    messages.add(Message.local(clientId, "voice", null, url, result.durationMs.toInt()))
                    adapter.notifyItemInserted(messages.size - 1)
                    scrollToBottom()
                } else {
                    Toast.makeText(this@ChatActivity, "连接未就绪", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@ChatActivity, e.message ?: "语音上传失败", Toast.LENGTH_LONG).show()
            } finally {
                result.file.delete()
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_RECORD_AUDIO &&
            grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED
        ) {
            startRecording()
        }
    }

    private fun playVoice(message: Message) {
        val url = message.voiceUrl ?: return
        val key = message.id?.toString() ?: message.clientId
        if (playingMessageKey == key) {
            player.stop()
            setVoicePlaying(null)
            return
        }
        setVoicePlaying(key)
        player.onCompletion = {
            runOnUiThread { setVoicePlaying(null) }
        }
        player.play(AppSession.baseUrl + url)
    }

    private fun setVoicePlaying(key: String?) {
        playingMessageKey = key
        adapter.playingMessageKey = key
        adapter.notifyDataSetChanged()
    }

    private fun showOnlineUsers() {
        if (onlineUsers.isEmpty()) {
            Toast.makeText(this, "当前无人在线", Toast.LENGTH_SHORT).show()
            return
        }
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.online_title, onlineUsers.size))
            .setItems(onlineUsers.toTypedArray(), null)
            .setPositiveButton(R.string.close, null)
            .show()
    }

    private fun logout() {
        socket.close()
        AppSession.clear()
        goLogin()
    }

    private fun goLogin() {
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }

    private fun normalizedLevel(amplitude: Int): Float {
        if (amplitude <= 0) return 0f
        val minLog = 2.0
        val maxLog = Math.log10(32767.0)
        val log = Math.log10(amplitude.coerceAtLeast(100).toDouble())
        return ((log - minLog) / (maxLog - minLog)).toFloat().coerceIn(0f, 1f)
    }

    private fun scrollToBottom() {
        binding.messageList.post {
            if (messages.isNotEmpty()) {
                (binding.messageList.layoutManager as LinearLayoutManager)
                    .scrollToPosition(messages.size - 1)
            }
        }
    }

    override fun onOpen(user: JSONObject) {
        runOnUiThread {
            Toast.makeText(this, "已连接", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onPresence(online: JSONArray) {
        runOnUiThread {
            onlineUsers.clear()
            for (i in 0 until online.length()) {
                val user = online.optJSONObject(i)
                val nickname = user?.optString("nickname").orEmpty()
                if (nickname.isNotEmpty()) onlineUsers.add(nickname)
            }
            binding.onlineCount.text = getString(R.string.online, onlineUsers.size)
        }
    }

    override fun onMessage(message: JSONObject) {
        runOnUiThread {
            messages.add(Message.fromJson(message))
            adapter.notifyItemInserted(messages.size - 1)
            scrollToBottom()
        }
    }

    override fun onAck(clientId: String, messageId: Long, createdAt: String) {
        runOnUiThread {
            val index = messages.indexOfFirst { it.clientId == clientId }
            if (index >= 0) {
                messages[index] = messages[index].copy(
                    id = messageId,
                    status = Message.STATUS_SENT
                )
                adapter.notifyItemChanged(index)
            }
        }
    }

    override fun onError(code: String, message: String) {
        runOnUiThread {
            Toast.makeText(this, message.ifEmpty { code }, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onClosed(reason: String) {
        runOnUiThread {
            binding.onlineCount.text = "连接断开"
        }
    }

    companion object {
        private const val REQUEST_RECORD_AUDIO = 100
    }
}
