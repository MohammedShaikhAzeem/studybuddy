package com.studybuddy.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class ResourceResponse {

    private Long id;
    private String fileName;
    private String fileType;
    private long fileSize;
    private String subject;
    private LocalDateTime uploadedAt;
}