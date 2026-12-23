package com.studybuddy.backend.service;

import com.studybuddy.backend.dto.StreakResponse;
import com.studybuddy.backend.entity.Streak;
import com.studybuddy.backend.entity.User;
import com.studybuddy.backend.repository.StreakRepository;
import com.studybuddy.backend.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Optional;

@Service
public class StreakService {

    @Autowired
    private StreakRepository streakRepository;

    @Autowired
    private UserRepository userRepository;

    @Transactional
    public void markToday(User user, Streak.Reason reason) {
        LocalDate today = LocalDate.now();

        // already earned today, nothing to do
        if (streakRepository.findByUserAndStreakDate(user, today).isPresent()) {
            return;
        }

        int current = 1;
        int longest = 1;

        Optional<Streak> last = streakRepository.findTopByUserOrderByStreakDateDesc(user);
        if (last.isPresent()) {
            Streak l = last.get();
            longest = l.getLongestStreak();
            if (l.getStreakDate().equals(today.minusDays(1))) {
                current = l.getCurrentStreak() + 1;   // yesterday counted, so the streak continues
            }
        }
        longest = Math.max(longest, current);

        Streak streak = new Streak();
        streak.setUser(user);
        streak.setStreakDate(today);
        streak.setReason(reason);
        streak.setCurrentStreak(current);
        streak.setLongestStreak(longest);
        streakRepository.save(streak);
    }

    public StreakResponse getStreak(String phoneNumber) {
        User user = userRepository.findByPhoneNumber(phoneNumber)
                .orElseThrow(() -> new RuntimeException("User not found"));

        LocalDate today = LocalDate.now();
        int current = 0;
        int longest = 0;
        boolean earnedToday = false;

        Optional<Streak> last = streakRepository.findTopByUserOrderByStreakDateDesc(user);
        if (last.isPresent()) {
            Streak l = last.get();
            longest = l.getLongestStreak();
            earnedToday = l.getStreakDate().equals(today);
            // a streak is still alive if the last earned day was today or yesterday
            if (earnedToday || l.getStreakDate().equals(today.minusDays(1))) {
                current = l.getCurrentStreak();
            }
        }

        LocalDate weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        List<LocalDate> weekDates = streakRepository
                .findByUserAndStreakDateBetweenOrderByStreakDateAsc(
                        user, weekStart, weekStart.plusDays(6))
                .stream().map(Streak::getStreakDate).toList();

        return new StreakResponse(current, longest, earnedToday, weekDates);
    }
}