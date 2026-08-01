package com.example.chat.websocket;

import com.example.chat.dto.ClientFrame;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

@Component
public class MessageParser {

    private static final Pattern VOICE_URL = Pattern.compile("^/files/[A-Za-z0-9._-]+$");
    private static final int TEXT_MAX_LENGTH = 2000;

    private final ObjectMapper mapper = new ObjectMapper()
        .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    public ParsedMessage parse(String raw) throws MessageParseException {
        ClientFrame frame;
        try {
            frame = mapper.readValue(raw, ClientFrame.class);
        } catch (Exception e) {
            throw new MessageParseException("INVALID_JSON", "Message must be valid JSON.");
        }
        if (frame == null) {
            throw new MessageParseException("INVALID_MESSAGE", "Message must be a JSON object.");
        }
        if ("ping".equals(frame.type())) {
            return ParsedMessage.ping();
        }

        String clientId = frame.clientId() == null ? "" : frame.clientId();
        if (clientId.isEmpty() || clientId.length() > 64) {
            throw new MessageParseException("INVALID_CLIENT_ID", "clientId is required and must be at most 64 characters.");
        }

        if ("text".equals(frame.type())) {
            String content = frame.content() == null ? "" : frame.content().trim();
            if (content.isEmpty()) {
                throw new MessageParseException("EMPTY_CONTENT", "Text content must not be empty.");
            }
            if (content.length() > TEXT_MAX_LENGTH) {
                throw new MessageParseException("CONTENT_TOO_LONG", "Text content must be at most " + TEXT_MAX_LENGTH + " characters.");
            }
            return ParsedMessage.text(clientId, content);
        }

        if ("voice".equals(frame.type())) {
            String url = frame.url() == null ? "" : frame.url();
            if (url.length() > 500 || !VOICE_URL.matcher(url).matches()) {
                throw new MessageParseException("INVALID_VOICE_URL", "Voice url must look like /files/<filename>.");
            }
            Integer durationMs = frame.durationMs();
            if (durationMs == null || durationMs < 500 || durationMs > 600000) {
                throw new MessageParseException("INVALID_VOICE_DURATION", "durationMs must be an integer between 500 and 600000.");
            }
            return ParsedMessage.voice(clientId, url, durationMs, frame.mime(), frame.size());
        }

        throw new MessageParseException("UNSUPPORTED_TYPE", "type must be \"text\", \"voice\" or \"ping\".");
    }
}
