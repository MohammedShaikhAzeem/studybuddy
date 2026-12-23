package com.studybuddy.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import java.time.LocalDate;
import java.util.List;

@Data
@AllArgsConstructor
public class StreakResponse {

    private int currentStreak;
    private int longestStreak;
    private boolean earnedToday;
    private List<LocalDate> weekDates;   // days this week (Mon to Sun) with a streak
}