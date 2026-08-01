package com.example.chat.websocket;

import com.example.chat.dto.MessageDto;
import com.example.chat.dto.OnlineUserDto;
import com.example.chat.dto.UserContext;
import com.example.chat.service.MessageService;
import com.example.chat.service.PresenceService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class ChatWebSocketHandler extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(ChatWebSocketHandler.class);

    private final Set<WebSocketSession> sessions = ConcurrentHashMap.newKeySet();
    private final MessageService messageService;
    private final PresenceService presenceService;
    private final MessageParser messageParser;
    private final ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();

    public ChatWebSocketHandler(MessageService messageService, PresenceService presenceService, MessageParser messageParser) {
        this.messageService = messageService;
        this.presenceService = presenceService;
        this.messageParser = messageParser;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        UserContext user = context(session);
        sessions.add(session);
        presenceService.addOnline(user.id(), user.nickname());
        send(session, Map.of(
            "type", "hello",
            "data", Map.of("user", Map.of("id", user.id(), "username", user.username(), "nickname", user.nickname()))
        ));
        broadcastPresence();
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        ParsedMessage parsed;
        try {
            parsed = messageParser.parse(message.getPayload());
        } catch (MessageParseException e) {
            send(session, Map.of("type", "error", "data", Map.of("code", e.getCode(), "message", e.getMessage())));
            return;
        }
        if ("ping".equals(parsed.kind())) {
            send(session, Map.of("type", "pong"));
            return;
        }

        UserContext user = context(session);
        try {
            MessageDto saved;
            if ("text".equals(parsed.kind())) {
                saved = messageService.saveText(user, parsed.content());
            } else {
                saved = messageService.saveVoice(user, parsed.url(), parsed.durationMs(), parsed.mime(), parsed.size());
            }
            send(session, Map.of(
                "type", "ack",
                "clientId", parsed.clientId(),
                "messageId", saved.id(),
                "createdAt", saved.createdAt()
            ));
            String frame = mapper.writeValueAsString(Map.of("type", "message", "data", saved));
            for (WebSocketSession s : sessions) {
                if (s != session && s.isOpen()) {
                    s.sendMessage(new TextMessage(frame));
                }
            }
        } catch (Exception e) {
            log.error("Failed to save websocket message", e);
            send(session, Map.of("type", "error", "data", Map.of("code", "SERVER_ERROR", "message", "Failed to save message.")));
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        sessions.remove(session);
        UserContext user = context(session);
        presenceService.removeOnline(user.id());
        broadcastPresence();
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) throws Exception {
        log.warn("WebSocket transport error", exception);
        sessions.remove(session);
    }

    private UserContext context(WebSocketSession session) {
        Long userId = (Long) session.getAttributes().get("userId");
        String username = (String) session.getAttributes().get("username");
        String nickname = (String) session.getAttributes().get("nickname");
        return new UserContext(userId, username, nickname);
    }

    private void broadcastPresence() {
        List<OnlineUserDto> users = presenceService.onlineUsers();
        sendAll(Map.of("type", "presence", "data", Map.of("onlineUsers", users)));
    }

    private void sendAll(Object payload) {
        for (WebSocketSession session : sessions) {
            send(session, payload);
        }
    }

    private void send(WebSocketSession session, Object payload) {
        try {
            if (session.isOpen()) {
                session.sendMessage(new TextMessage(mapper.writeValueAsString(payload)));
            }
        } catch (Exception e) {
            log.warn("Failed to send websocket frame", e);
        }
    }
}
