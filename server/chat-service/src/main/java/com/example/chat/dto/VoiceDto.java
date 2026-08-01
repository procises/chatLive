package com.example.chat.dto;

public record VoiceDto(String url, Integer durationMs, String mime, Long size) {
}
