package com.studybuddy.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class DashboardResponse {

    private String fullName;
    private int currentStreak;
    private int goalsDone;
    private int goalsTotal;
    private long aiSessions;
    private long resources;
    private String ultimateGoal;       // null if the student has not set one
    private int roadmapProgressPercent;
}