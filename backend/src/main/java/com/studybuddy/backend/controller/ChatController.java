package com.studybuddy.backend.controller;

import com.studybuddy.backend.dto.ChatMessageResponse;
import com.studybuddy.backend.dto.ChatSessionResponse;
import com.studybuddy.backend.dto.SendMessageRequest;
import com.studybuddy.backend.service.ChatService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    @Autowired
    private ChatService chatService;

    private String currentPhone() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    @PostMapping("/sessions")
    public ResponseEntity<ChatSessionResponse> createSession() {
        return ResponseEntity.ok(chatService.createSession(currentPhone()));
    }

    @GetMapping("/sessions")
    public ResponseEntity<List<ChatSessionResponse>> getSessions() {
        return ResponseEntity.ok(chatService.getSessions(currentPhone()));
    }

    @GetMapping("/sessions/{sessionId}/messages")
    public ResponseEntity<List<ChatMessageResponse>> getMessages(@PathVariable Long sessionId) {
        return ResponseEntity.ok(chatService.getMessages(currentPhone(), sessionId));
    }

    @PostMapping("/sessions/{sessionId}/messages")
    public ResponseEntity<ChatMessageResponse> sendMessage(
            @PathVariable Long sessionId, @RequestBody SendMessageRequest request) {
        return ResponseEntity.ok(
                chatService.sendMessage(currentPhone(), sessionId, request.getContent()));
    }
}