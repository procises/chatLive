package com.example.remotechats

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.remotechats.databinding.ActivityLoginBinding
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private var registerMode = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (AppSession.token != null) {
            openChat()
            return
        }

        binding.baseUrl.setText(AppSession.baseUrl)
        binding.btnToggle.setOnClickListener { toggleMode() }
        binding.btnSubmit.setOnClickListener { submit() }
    }

    private fun toggleMode() {
        registerMode = !registerMode
        binding.nickname.visibility = if (registerMode) View.VISIBLE else View.GONE
        binding.btnSubmit.text = getString(if (registerMode) R.string.register else R.string.login)
        binding.btnToggle.text = getString(
            if (registerMode) R.string.switch_to_login else R.string.switch_to_register
        )
    }

    private fun submit() {
        val baseUrl = binding.baseUrl.text.toString().trim().trimEnd('/')
        if (baseUrl.isBlank()) {
            Toast.makeText(this, R.string.server_url_hint, Toast.LENGTH_SHORT).show()
            return
        }
        AppSession.baseUrl = baseUrl
        val username = binding.username.text.toString().trim()
        val password = binding.password.text.toString()
        val nickname = binding.nickname.text.toString().trim()
        binding.btnSubmit.isEnabled = false

        lifecycleScope.launch {
            try {
                val api = ChatApi(baseUrl) { null }
                val response = if (registerMode) {
                    api.register(username, password, nickname)
                } else {
                    api.login(username, password)
                }
                val token = response.getString("token")
                val user = response.getJSONObject("user")
                AppSession.token = token
                AppSession.userId = user.getLong("id")
                AppSession.username = user.optString("username")
                AppSession.nickname = user.optString("nickname")
                openChat()
            } catch (e: Exception) {
                binding.btnSubmit.isEnabled = true
                Toast.makeText(this@LoginActivity, e.message ?: "请求失败", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun openChat() {
        startActivity(Intent(this, ChatActivity::class.java))
        finish()
    }
}
