package com.familyleague.scheduler;

import com.familyleague.entity.Match;
import com.familyleague.entity.User;
import com.familyleague.repository.MatchPredictionRepository;
import com.familyleague.repository.MatchRepository;
import com.familyleague.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class MatchReminderScheduler {

    private final MatchRepository matchRepository;
    private final MatchPredictionRepository matchPredictionRepository;
    private final EmailService emailService;

    @Value("${app.scheduler.match-reminder-lead-hours:2}")
    private int leadHours;

    @Scheduled(cron = "${app.scheduler.match-reminder-cron:0 */30 * * * *}")
    public void sendMatchReminders() {
        Instant now = Instant.now();
        Instant threshold = now.plus(leadHours, ChronoUnit.HOURS);
        List<Match> upcomingMatches = matchRepository.findMatchesAboutToLock(now, threshold);

        if (upcomingMatches.isEmpty()) return;
        log.info("Match reminder scheduler: {} matches about to lock", upcomingMatches.size());

        for (Match match : upcomingMatches) {
            List<User> usersWithoutPrediction =
                    matchPredictionRepository.findUsersWithNoPredictionForMatch(match.getId());

            for (User user : usersWithoutPrediction) {
                try {
                    emailService.sendMatchReminderEmail(user, match);
                } catch (Exception e) {
                    log.error("Failed reminder for user={} match={}: {}", user.getId(), match.getId(), e.getMessage());
                }
            }
        }
    }
}
