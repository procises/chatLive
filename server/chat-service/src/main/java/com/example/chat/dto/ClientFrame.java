package com.example.chat.dto;

public record ClientFrame(
    String type,
    String clientId,
    String content,
    String url,
    Integer durationMs,
    String mime,
    Long size
) {
}
