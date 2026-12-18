package com.studybuddy.backend.service;

import com.studybuddy.backend.dto.DailyGoalRequest;
import com.studybuddy.backend.dto.DailyGoalResponse;
import com.studybuddy.backend.entity.DailyGoal;
import com.studybuddy.backend.entity.User;
import com.studybuddy.backend.repository.DailyGoalRepository;
import com.studybuddy.backend.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class DailyGoalService {

    @Autowired
    private DailyGoalRepository dailyGoalRepository;

    @Autowired
    private UserRepository userRepository;

    private User getUser(String phoneNumber) {
        return userRepository.findByPhoneNumber(phoneNumber)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    private DailyGoal getOwnedGoal(String phoneNumber, Long id) {
        User user = getUser(phoneNumber);
        DailyGoal goal = dailyGoalRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Daily goal not found"));
        if (!goal.getUser().getId().equals(user.getId())) {
            throw new RuntimeException("This goal does not belong to you");
        }
        return goal;
    }

    private DailyGoalResponse toResponse(DailyGoal g) {
        return new DailyGoalResponse(g.getId(), g.getTitle(), g.getSubject(),
                g.isCompleted(), g.getGoalDate(), g.getCompletedAt());
    }

    public DailyGoalResponse addGoal(String phoneNumber, DailyGoalRequest request) {
        if (request.getTitle() == null || request.getTitle().isBlank()) {
            throw new RuntimeException("Goal title is required");
        }
        DailyGoal goal = new DailyGoal();
        goal.setUser(getUser(phoneNumber));
        goal.setTitle(request.getTitle().trim());
        goal.setSubject(request.getSubject());
        goal.setGoalDate(LocalDate.now());
        return toResponse(dailyGoalRepository.save(goal));
    }

    public List<DailyGoalResponse> getToday(String phoneNumber) {
        return dailyGoalRepository
                .findByUserAndGoalDateOrderByIdAsc(getUser(phoneNumber), LocalDate.now())
                .stream().map(this::toResponse).toList();
    }

    public DailyGoalResponse complete(String phoneNumber, Long id) {
        DailyGoal goal = getOwnedGoal(phoneNumber, id);
        if (!goal.isCompleted()) {
            goal.setCompleted(true);
            goal.setCompletedAt(LocalDateTime.now());
            dailyGoalRepository.save(goal);
        }
        return toResponse(goal);
    }

    public void delete(String phoneNumber, Long id) {
        dailyGoalRepository.delete(getOwnedGoal(phoneNumber, id));
    }
}