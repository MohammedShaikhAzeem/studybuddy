package com.studybuddy.backend.repository;

import com.studybuddy.backend.entity.ChatMessage;
import com.studybuddy.backend.entity.ChatSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    List<ChatMessage> findBySessionOrderByIdAsc(ChatSession session);

    List<ChatMessage> findTop20BySessionOrderByIdDesc(ChatSession session);
}