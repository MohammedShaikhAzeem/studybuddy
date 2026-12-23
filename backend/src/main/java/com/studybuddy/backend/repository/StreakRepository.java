package com.studybuddy.backend.repository;

import com.studybuddy.backend.entity.Streak;
import com.studybuddy.backend.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface StreakRepository extends JpaRepository<Streak, Long> {

    Optional<Streak> findByUserAndStreakDate(User user, LocalDate date);

    Optional<Streak> findTopByUserOrderByStreakDateDesc(User user);

    List<Streak> findByUserAndStreakDateBetweenOrderByStreakDateAsc(
            User user, LocalDate from, LocalDate to);
}