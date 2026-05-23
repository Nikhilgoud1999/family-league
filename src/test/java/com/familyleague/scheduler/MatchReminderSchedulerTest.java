package com.familyleague.scheduler;

import com.familyleague.entity.Match;
import com.familyleague.entity.Season;
import com.familyleague.entity.User;
import com.familyleague.repository.MatchPredictionRepository;
import com.familyleague.repository.MatchRepository;
import com.familyleague.service.EmailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MatchReminderSchedulerTest {

    @Mock private MatchRepository matchRepository;
    @Mock private MatchPredictionRepository matchPredictionRepository;
    @Mock private EmailService emailService;

    @InjectMocks
    private MatchReminderScheduler scheduler;

    private Match match;
    private User user;

    @BeforeEach
    void setUp() {
        Season season = new Season();
        season.setId(UUID.randomUUID());

        match = new Match();
        match.setId(UUID.randomUUID());
        match.setSeason(season);
        match.setMatchNumber(1);
        match.setLockTime(Instant.now().plusSeconds(3600));

        user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("user@test.com");
        user.setUsername("user");
    }

    @Test
    void sendMatchReminders_sendsEmailsToUsersWithoutPrediction() {
        when(matchRepository.findMatchesAboutToLock(any(), any())).thenReturn(List.of(match));
        when(matchPredictionRepository.findUsersWithNoPredictionForMatch(match.getId()))
                .thenReturn(List.of(user));

        scheduler.sendMatchReminders();

        verify(emailService).sendMatchReminderEmail(user, match);
    }

    @Test
    void sendMatchReminders_doesNothing_whenNoUpcomingMatches() {
        when(matchRepository.findMatchesAboutToLock(any(), any())).thenReturn(Collections.emptyList());

        scheduler.sendMatchReminders();

        verifyNoInteractions(emailService);
    }

    @Test
    void sendMatchReminders_continuesOnEmailError() {
        when(matchRepository.findMatchesAboutToLock(any(), any())).thenReturn(List.of(match));
        when(matchPredictionRepository.findUsersWithNoPredictionForMatch(match.getId()))
                .thenReturn(List.of(user));
        doThrow(new RuntimeException("SMTP failure")).when(emailService).sendMatchReminderEmail(any(), any());

        org.junit.jupiter.api.Assertions.assertDoesNotThrow(() -> scheduler.sendMatchReminders());
    }
}
