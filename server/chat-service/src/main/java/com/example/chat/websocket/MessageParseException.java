package com.example.chat.websocket;

public class MessageParseException extends Exception {

    private final String code;

    public MessageParseException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
