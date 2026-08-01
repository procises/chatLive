package com.example.chat.websocket;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MessageParserTest {

    private final MessageParser parser = new MessageParser();

    @Test
    void parsesTextMessage() throws Exception {
        ParsedMessage parsed = parser.parse("{\"type\":\"text\",\"clientId\":\"c1\",\"content\":\"hello\"}");
        assertEquals("text", parsed.kind());
        assertEquals("hello", parsed.content());
    }

    @Test
    void parsesVoiceMessage() throws Exception {
        ParsedMessage parsed = parser.parse("{\"type\":\"voice\",\"clientId\":\"c2\",\"url\":\"/files/a.m4a\",\"durationMs\":3500,\"mime\":\"audio/mp4\",\"size\":123}");
        assertEquals("voice", parsed.kind());
        assertEquals("/files/a.m4a", parsed.url());
    }

    @Test
    void rejectsInvalidJson() {
        assertThrows(MessageParseException.class, () -> parser.parse("{bad"));
    }

    @Test
    void rejectsEmptyText() {
        assertThrows(MessageParseException.class, () -> parser.parse("{\"type\":\"text\",\"clientId\":\"c1\",\"content\":\"   \"}"));
    }

    @Test
    void rejectsUnsafeVoiceUrl() {
        assertThrows(MessageParseException.class, () -> parser.parse("{\"type\":\"voice\",\"clientId\":\"c2\",\"url\":\"/etc/passwd\",\"durationMs\":3500}"));
    }

    @Test
    void rejectsUnsupportedType() {
        assertThrows(MessageParseException.class, () -> parser.parse("{\"type\":\"image\",\"clientId\":\"c1\",\"content\":\"x\"}"));
    }
}
