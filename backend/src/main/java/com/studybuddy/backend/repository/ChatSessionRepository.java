package com.studybuddy.backend.repository;

import com.studybuddy.backend.entity.ChatSession;
import com.studybuddy.backend.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ChatSessionRepository extends JpaRepository<ChatSession, Long> {

    List<ChatSession> findByUserOrderByLastMessageAtDesc(User user);
    
    long countByUser(User user);
}