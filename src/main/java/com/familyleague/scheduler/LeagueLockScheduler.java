package com.familyleague.scheduler;

import com.familyleague.entity.Season;
import com.familyleague.entity.User;
import com.familyleague.enums.SeasonStatus;
import com.familyleague.repository.LeaguePredictionRepository;
import com.familyleague.repository.SeasonRepository;
import com.familyleague.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class LeagueLockScheduler {

    private final SeasonRepository seasonRepository;
    private final LeaguePredictionRepository leaguePredictionRepository;
    private final EmailService emailService;

    @Scheduled(cron = "${app.scheduler.league-lock-cron:0 0 * * * *}")
    public void sendLeagueLockReminders() {
        Instant now = Instant.now();
        List<Season> lockingSoons = seasonRepository.findByStatusInAndLeagueLockTimeBefore(
                List.of(SeasonStatus.UPCOMING, SeasonStatus.IN_PROGRESS), now);

        if (lockingSoons.isEmpty()) return;
        log.info("League lock scheduler: {} seasons have passed lock time", lockingSoons.size());

        for (Season season : lockingSoons) {
            List<User> usersWithoutPrediction =
                    leaguePredictionRepository.findUsersWithNoLeaguePrediction(season.getId());

            for (User user : usersWithoutPrediction) {
                try {
                    emailService.sendLeagueLockEmail(user, season.getId(), season.getName());
                } catch (Exception e) {
                    log.error("Failed league lock email for user={} season={}: {}",
                            user.getId(), season.getId(), e.getMessage());
                }
            }
        }
    }
}
