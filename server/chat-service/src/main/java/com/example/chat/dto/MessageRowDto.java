package com.example.chat.dto;

import java.time.LocalDateTime;

public class MessageRowDto {

    private final Long id;
    private final String type;
    private final Long senderId;
    private final String content;
    private final String voiceUrl;
    private final Integer voiceDurationMs;
    private final String voiceMime;
    private final Long voiceSize;
    private final LocalDateTime createdAt;
    private final String username;
    private final String nickname;

    public MessageRowDto(
        Long id,
        String type,
        Long senderId,
        String content,
        String voiceUrl,
        Integer voiceDurationMs,
        String voiceMime,
        Long voiceSize,
        LocalDateTime createdAt,
        Long senderIdForJoin,
        String username,
        String nickname
    ) {
        this.id = id;
        this.type = type;
        this.senderId = senderId;
        this.content = content;
        this.voiceUrl = voiceUrl;
        this.voiceDurationMs = voiceDurationMs;
        this.voiceMime = voiceMime;
        this.voiceSize = voiceSize;
        this.createdAt = createdAt;
        this.username = username;
        this.nickname = nickname;
    }

    public Long getId() {
        return id;
    }

    public String getType() {
        return type;
    }

    public Long getSenderId() {
        return senderId;
    }

    public String getContent() {
        return content;
    }

    public String getVoiceUrl() {
        return voiceUrl;
    }

    public Integer getVoiceDurationMs() {
        return voiceDurationMs;
    }

    public String getVoiceMime() {
        return voiceMime;
    }

    public Long getVoiceSize() {
        return voiceSize;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public String getUsername() {
        return username;
    }

    public String getNickname() {
        return nickname;
    }
}
