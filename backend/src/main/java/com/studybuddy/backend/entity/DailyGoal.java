package com.studybuddy.backend.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "daily_goals")
public class DailyGoal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(length = 50)
    private String subject;

    @Column(name = "is_completed", nullable = false)
    private boolean completed = false;

    @Column(name = "goal_date", nullable = false)
    private LocalDate goalDate;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;
}