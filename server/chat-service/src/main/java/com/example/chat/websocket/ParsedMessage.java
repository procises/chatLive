package com.example.chat.websocket;

public record ParsedMessage(
    String kind,
    String clientId,
    String content,
    String url,
    Integer durationMs,
    String mime,
    Long size
) {

    public static ParsedMessage ping() {
        return new ParsedMessage("ping", null, null, null, null, null, null);
    }

    public static ParsedMessage text(String clientId, String content) {
        return new ParsedMessage("text", clientId, content, null, null, null, null);
    }

    public static ParsedMessage voice(String clientId, String url, Integer durationMs, String mime, Long size) {
        return new ParsedMessage("voice", clientId, null, url, durationMs, mime, size);
    }
}
