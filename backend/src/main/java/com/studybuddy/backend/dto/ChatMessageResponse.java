package com.studybuddy.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class ChatMessageResponse {

    private Long id;
    private String sender;
    private String content;
    private LocalDateTime sentAt;
}