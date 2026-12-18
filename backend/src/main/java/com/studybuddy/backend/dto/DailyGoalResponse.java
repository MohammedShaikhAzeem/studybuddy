package com.studybuddy.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class DailyGoalResponse {

    private Long id;
    private String title;
    private String subject;
    private boolean completed;
    private LocalDate goalDate;
    private LocalDateTime completedAt;
}