package com.example.chat.dto;

public record MessageDto(
    Long id,
    String type,
    SenderDto sender,
    String content,
    VoiceDto voice,
    String createdAt
) {
}
