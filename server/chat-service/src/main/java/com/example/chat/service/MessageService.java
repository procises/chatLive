package com.example.chat.service;

import com.example.chat.dto.MessageDto;
import com.example.chat.dto.MessageRowDto;
import com.example.chat.dto.SenderDto;
import com.example.chat.dto.UserContext;
import com.example.chat.dto.VoiceDto;
import com.example.chat.entity.Message;
import com.example.chat.repository.MessageRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
public class MessageService {

    private final MessageRepository messages;

    public MessageService(MessageRepository messages) {
        this.messages = messages;
    }

    @Transactional
    public MessageDto saveText(UserContext user, String content) {
        Message message = new Message();
        message.setType("text");
        message.setSenderId(user.id());
        message.setContent(content);
        Message saved = messages.save(message);
        return toDto(saved, user);
    }

    @Transactional
    public MessageDto saveVoice(UserContext user, String url, Integer durationMs, String mime, Long size) {
        Message message = new Message();
        message.setType("voice");
        message.setSenderId(user.id());
        message.setVoiceUrl(url);
        message.setVoiceDurationMs(durationMs);
        message.setVoiceMime(mime);
        message.setVoiceSize(size);
        Message saved = messages.save(message);
        return toDto(saved, user);
    }

    @Transactional(readOnly = true)
    public List<MessageDto> history(int limit, long beforeId) {
        long cursor = beforeId <= 0 ? Long.MAX_VALUE : beforeId;
        Page<MessageRowDto> page = messages.findWithSender(cursor, PageRequest.of(0, limit));
        List<MessageRowDto> rows = new ArrayList<>(page.getContent());
        Collections.reverse(rows);
        return rows.stream().map(this::toDto).toList();
    }

    private MessageDto toDto(Message message, UserContext user) {
        VoiceDto voice = "voice".equals(message.getType())
            ? new VoiceDto(message.getVoiceUrl(), message.getVoiceDurationMs(), message.getVoiceMime(), message.getVoiceSize())
            : null;
        return new MessageDto(
            message.getId(),
            message.getType(),
            new SenderDto(user.id(), user.username(), user.nickname()),
            message.getContent(),
            voice,
            message.getCreatedAt().toString()
        );
    }

    private MessageDto toDto(MessageRowDto row) {
        VoiceDto voice = "voice".equals(row.getType())
            ? new VoiceDto(row.getVoiceUrl(), row.getVoiceDurationMs(), row.getVoiceMime(), row.getVoiceSize())
            : null;
        return new MessageDto(
            row.getId(),
            row.getType(),
            new SenderDto(row.getSenderId(), row.getUsername(), row.getNickname()),
            row.getContent(),
            voice,
            row.getCreatedAt().toString()
        );
    }
}
