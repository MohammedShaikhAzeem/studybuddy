package com.studybuddy.backend.service;

import com.studybuddy.backend.dto.ChatMessageResponse;
import com.studybuddy.backend.dto.ChatSessionResponse;
import com.studybuddy.backend.entity.*;
import com.studybuddy.backend.exception.ApiException;
import com.studybuddy.backend.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class ChatService {

    private static final String DEFAULT_TITLE = "New chat";
    private static final int MAX_MESSAGE_LENGTH = 2000;

    @Autowired
    private ChatSessionRepository sessionRepository;

    @Autowired
    private ChatMessageRepository messageRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UltimateGoalRepository goalRepository;

    @Autowired
    private RoadmapStepRepository stepRepository;

    @Autowired
    private DailyGoalRepository dailyGoalRepository;

    @Autowired
    private StreakService streakService;

    @Autowired
    private GeminiService geminiService;

    private User getUser(String phoneNumber) {
        return userRepository.findByPhoneNumber(phoneNumber)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private ChatSession getOwnedSession(User user, Long sessionId) {
        ChatSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Chat not found"));
        if (!session.getUser().getId().equals(user.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "This chat does not belong to you");
        }
        return session;
    }

    private ChatSessionResponse toResponse(ChatSession s) {
        return new ChatSessionResponse(s.getId(), s.getTitle(),
                s.getStartedAt(), s.getLastMessageAt());
    }

    private ChatMessageResponse toResponse(ChatMessage m) {
        return new ChatMessageResponse(m.getId(), m.getSender().name(),
                m.getContent(), m.getSentAt());
    }

    public ChatSessionResponse createSession(String phoneNumber) {
        ChatSession session = new ChatSession();
        session.setUser(getUser(phoneNumber));
        session.setTitle(DEFAULT_TITLE);
        return toResponse(sessionRepository.save(session));
    }

    public List<ChatSessionResponse> getSessions(String phoneNumber) {
        return sessionRepository.findByUserOrderByLastMessageAtDesc(getUser(phoneNumber))
                .stream().map(this::toResponse).toList();
    }

    public List<ChatMessageResponse> getMessages(String phoneNumber, Long sessionId) {
        ChatSession session = getOwnedSession(getUser(phoneNumber), sessionId);
        return messageRepository.findBySessionOrderByIdAsc(session)
                .stream().map(this::toResponse).toList();
    }

    public ChatMessageResponse sendMessage(String phoneNumber, Long sessionId, String content) {
        if (content == null || content.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Message cannot be empty");
        }
        content = content.trim();
        if (content.length() > MAX_MESSAGE_LENGTH) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Message is too long (max " + MAX_MESSAGE_LENGTH + " characters)");
        }

        User user = getUser(phoneNumber);
        ChatSession session = getOwnedSession(user, sessionId);

        // last 20 messages, oldest first, so the mentor remembers this conversation
        List<ChatMessage> history = new ArrayList<>(
                messageRepository.findTop20BySessionOrderByIdDesc(session));
        Collections.reverse(history);

        List<Map<String, Object>> contents = new ArrayList<>();
        for (ChatMessage m : history) {
            contents.add(GeminiService.turn(
                    m.getSender() == ChatMessage.Sender.USER ? "user" : "model",
                    m.getContent()));
        }
        contents.add(GeminiService.turn("user", content));

        String systemPrompt = buildSystemPrompt(user, phoneNumber);

        // call the AI first, and save only if it succeeds
        String reply = geminiService.generateFromContents(systemPrompt, contents);

        ChatMessage userMsg = new ChatMessage();
        userMsg.setSession(session);
        userMsg.setSender(ChatMessage.Sender.USER);
        userMsg.setContent(content);
        messageRepository.save(userMsg);

        ChatMessage aiMsg = new ChatMessage();
        aiMsg.setSession(session);
        aiMsg.setSender(ChatMessage.Sender.AI);
        aiMsg.setContent(reply);
        messageRepository.save(aiMsg);

        if (DEFAULT_TITLE.equals(session.getTitle())) {
            session.setTitle(content.length() > 40 ? content.substring(0, 40) + "..." : content);
        }
        session.setLastMessageAt(aiMsg.getSentAt());
        sessionRepository.save(session);

        return toResponse(aiMsg);
    }

    private String buildSystemPrompt(User user, String phoneNumber) {
        String goalTitle = "Not set yet";
        String stepTitle = "No roadmap yet";

        Optional<UltimateGoal> goal = goalRepository.findByUserAndActiveTrue(user);
        if (goal.isPresent()) {
            goalTitle = goal.get().getTitle();
            stepTitle = stepRepository.findByGoalOrderByStepOrderAsc(goal.get()).stream()
                    .filter(s -> s.getStatus() == RoadmapStep.Status.IN_PROGRESS)
                    .map(RoadmapStep::getTitle)
                    .findFirst()
                    .orElse("No active step");
        }

        List<DailyGoal> todays = dailyGoalRepository
                .findByUserAndGoalDateOrderByIdAsc(user, LocalDate.now());
        String dailyGoals = todays.isEmpty()
                ? "None set today"
                : todays.stream()
                        .map(g -> g.getTitle() + (g.isCompleted() ? " (done)" : " (pending)"))
                        .collect(Collectors.joining(", "));

        int streak = streakService.getStreak(phoneNumber).getCurrentStreak();

        return MentorPrompt.build(user.getFullName(), goalTitle, stepTitle, dailyGoals, streak);
    }
}