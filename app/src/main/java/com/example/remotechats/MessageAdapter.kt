package com.example.remotechats

import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.recyclerview.widget.RecyclerView
import com.example.remotechats.databinding.ItemMessageBinding

class MessageAdapter(
    private val messages: MutableList<Message>,
    private val onVoiceClick: (Message) -> Unit
) : RecyclerView.Adapter<MessageAdapter.VH>() {

    var playingMessageKey: String? = null

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemMessageBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding)
    }

    override fun getItemCount(): Int = messages.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(messages[position])
    }

    inner class VH(private val binding: ItemMessageBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(message: Message) {
            val gravity = if (message.isMine) Gravity.END else Gravity.START
            (binding.bubble.layoutParams as FrameLayout.LayoutParams).gravity = gravity
            binding.bubble.background = itemView.context.getDrawable(
                if (message.isMine) R.drawable.bg_bubble_out else R.drawable.bg_bubble_in
            )
            binding.senderName.text = if (message.isMine) "我" else message.senderName

            if (message.type == "voice") {
                binding.textContent.visibility = View.GONE
                binding.voiceBox.visibility = View.VISIBLE
                binding.voiceDuration.text = formatDuration(message.durationMs ?: 0)
                binding.voiceSpeaker.setPlaying(
                    (message.id?.toString() ?: message.clientId) == playingMessageKey
                )
                binding.voiceBox.setOnClickListener { onVoiceClick(message) }
            } else {
                binding.voiceBox.visibility = View.GONE
                binding.textContent.visibility = View.VISIBLE
                binding.textContent.text = message.content ?: ""
            }

            binding.status.text = when (message.status) {
                Message.STATUS_SENDING -> "发送中"
                Message.STATUS_FAILED -> "发送失败"
                else -> ""
            }
            binding.status.visibility = if (binding.status.text.isNullOrEmpty()) View.GONE else View.VISIBLE
        }

        private fun formatDuration(ms: Int): String {
            val totalSeconds = ms / 1000
            return if (totalSeconds < 60) "${totalSeconds}s" else "${totalSeconds / 60}m ${totalSeconds % 60}s"
        }
    }
}
