package com.example.chat.controller;

import com.example.chat.service.MessageService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class MessageController {

    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    @GetMapping("/messages")
    public Map<String, Object> history(
        @RequestParam(defaultValue = "50") int limit,
        @RequestParam(defaultValue = "0") long beforeId
    ) {
        int safeLimit = Math.max(1, Math.min(limit, 200));
        return Map.of("messages", messageService.history(safeLimit, beforeId));
    }
}
