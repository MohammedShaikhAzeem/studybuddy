package com.studybuddy.backend.repository;

import com.studybuddy.backend.entity.DailyGoal;
import com.studybuddy.backend.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface DailyGoalRepository extends JpaRepository<DailyGoal, Long> {

    List<DailyGoal> findByUserAndGoalDateOrderByIdAsc(User user, LocalDate goalDate);
}