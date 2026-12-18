package com.studybuddy.backend.controller;

import com.studybuddy.backend.dto.DailyGoalRequest;
import com.studybuddy.backend.dto.DailyGoalResponse;
import com.studybuddy.backend.service.DailyGoalService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/daily-goals")
public class DailyGoalController {

    @Autowired
    private DailyGoalService dailyGoalService;

    private String currentPhone() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    @PostMapping
    public ResponseEntity<DailyGoalResponse> add(@RequestBody DailyGoalRequest request) {
        return ResponseEntity.ok(dailyGoalService.addGoal(currentPhone(), request));
    }

    @GetMapping("/today")
    public ResponseEntity<List<DailyGoalResponse>> today() {
        return ResponseEntity.ok(dailyGoalService.getToday(currentPhone()));
    }

    @PutMapping("/{id}/complete")
    public ResponseEntity<DailyGoalResponse> complete(@PathVariable Long id) {
        return ResponseEntity.ok(dailyGoalService.complete(currentPhone(), id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        dailyGoalService.delete(currentPhone(), id);
        return ResponseEntity.noContent().build();
    }
}