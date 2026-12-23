package com.studybuddy.backend.controller;

import com.studybuddy.backend.dto.StreakResponse;
import com.studybuddy.backend.service.StreakService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/streaks")
public class StreakController {

    @Autowired
    private StreakService streakService;

    @GetMapping("/me")
    public ResponseEntity<StreakResponse> getMyStreak() {
        String phone = SecurityContextHolder.getContext().getAuthentication().getName();
        return ResponseEntity.ok(streakService.getStreak(phone));
    }
}