package com.studybuddy.backend.service;

import com.studybuddy.backend.dto.DashboardResponse;
import com.studybuddy.backend.entity.*;
import com.studybuddy.backend.exception.ApiException;
import com.studybuddy.backend.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class DashboardService {

    @Autowired private UserRepository userRepository;
    @Autowired private UltimateGoalRepository goalRepository;
    @Autowired private RoadmapStepRepository stepRepository;
    @Autowired private DailyGoalRepository dailyGoalRepository;
    @Autowired private ChatSessionRepository sessionRepository;
    @Autowired private StudyResourceRepository resourceRepository;
    @Autowired private StreakService streakService;

    public DashboardResponse getDashboard(String phoneNumber) {
        User user = userRepository.findByPhoneNumber(phoneNumber)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));

        List<DailyGoal> today = dailyGoalRepository
                .findByUserAndGoalDateOrderByIdAsc(user, LocalDate.now());
        int done = (int) today.stream().filter(DailyGoal::isCompleted).count();

        String goalTitle = null;
        int progress = 0;
        Optional<UltimateGoal> goal = goalRepository.findByUserAndActiveTrue(user);
        if (goal.isPresent()) {
            goalTitle = goal.get().getTitle();
            List<RoadmapStep> steps = stepRepository.findByGoalOrderByStepOrderAsc(goal.get());
            if (!steps.isEmpty()) {
                long completed = steps.stream()
                        .filter(s -> s.getStatus() == RoadmapStep.Status.COMPLETED).count();
                progress = (int) (completed * 100 / steps.size());
            }
        }

        return new DashboardResponse(
                user.getFullName(),
                streakService.getStreak(phoneNumber).getCurrentStreak(),
                done, today.size(),
                sessionRepository.countByUser(user),
                resourceRepository.countByUser(user),
                goalTitle, progress);
    }
}	