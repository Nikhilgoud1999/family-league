package com.familyleague.service;

import com.familyleague.dto.response.LeaderboardEntryResponse;
import com.familyleague.dto.response.PagedResponse;
import com.familyleague.dto.response.PersonalScoreResponse;
import com.familyleague.entity.*;
import com.familyleague.exception.ResourceNotFoundException;
import com.familyleague.repository.*;
import com.familyleague.service.impl.LeaderboardServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LeaderboardServiceTest {

    @Mock private UserSeasonScoreRepository userSeasonScoreRepository;
    @Mock private PredictionScoreRepository predictionScoreRepository;
    @Mock private SeasonRepository seasonRepository;
    @Mock private UserRepository userRepository;
    @Mock private EmailService emailService;

    @InjectMocks
    private LeaderboardServiceImpl leaderboardService;

    private UUID seasonId;
    private Season season;
    private User user;

    @BeforeEach
    void setUp() {
        seasonId = UUID.randomUUID();

        season = new Season();
        season.setId(seasonId);
        season.setName("IPL 2026");

        user = new User();
        user.setId(UUID.randomUUID());
        user.setUsername("testuser");
        user.setEmail("test@test.com");
    }

    @Test
    void getLeaderboard_returnsPagedEntries() {
        UserSeasonScore score = new UserSeasonScore();
        score.setUser(user);
        score.setTotalPoints(10);
        score.setRank(1);

        Pageable pageable = PageRequest.of(0, 20);
        when(userSeasonScoreRepository.findAllBySeasonIdAndDeletedFalseOrderByRankAsc(seasonId, pageable))
                .thenReturn(new PageImpl<>(List.of(score)));

        PagedResponse<LeaderboardEntryResponse> result = leaderboardService.getLeaderboard(seasonId, pageable);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getRank()).isEqualTo(1);
        assertThat(result.getContent().get(0).getTotalPoints()).isEqualTo(10);
    }

    @Test
    void getMyScore_returnsPersonalScore() {
        Authentication auth = mock(Authentication.class);
        when(auth.getName()).thenReturn("test@test.com");
        SecurityContext ctx = mock(SecurityContext.class);
        when(ctx.getAuthentication()).thenReturn(auth);
        SecurityContextHolder.setContext(ctx);

        when(userRepository.findByEmailAndDeletedFalse("test@test.com")).thenReturn(Optional.of(user));

        UserSeasonScore score = new UserSeasonScore();
        score.setUser(user);
        score.setTotalPoints(15);
        score.setRank(2);

        when(seasonRepository.findByIdAndDeletedFalse(seasonId)).thenReturn(Optional.of(season));
        when(userSeasonScoreRepository.findByUserIdAndSeasonIdAndDeletedFalse(user.getId(), seasonId))
                .thenReturn(Optional.of(score));
        when(predictionScoreRepository.findAllByUserIdAndSeasonId(user.getId(), seasonId))
                .thenReturn(Collections.emptyList());

        PersonalScoreResponse response = leaderboardService.getMyScore(seasonId);

        assertThat(response.getTotalPoints()).isEqualTo(15);
        assertThat(response.getRank()).isEqualTo(2);
        assertThat(response.getSeasonName()).isEqualTo("IPL 2026");
    }

    @Test
    void getMyScore_throwsWhenUserNotFound() {
        Authentication auth = mock(Authentication.class);
        when(auth.getName()).thenReturn("ghost@test.com");
        SecurityContext ctx = mock(SecurityContext.class);
        when(ctx.getAuthentication()).thenReturn(auth);
        SecurityContextHolder.setContext(ctx);

        when(userRepository.findByEmailAndDeletedFalse("ghost@test.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> leaderboardService.getMyScore(seasonId))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getUserScore_returnsZeroWhenNoScoreExists() {
        when(seasonRepository.findByIdAndDeletedFalse(seasonId)).thenReturn(Optional.of(season));
        when(userSeasonScoreRepository.findByUserIdAndSeasonIdAndDeletedFalse(user.getId(), seasonId))
                .thenReturn(Optional.empty());
        when(predictionScoreRepository.findAllByUserIdAndSeasonId(user.getId(), seasonId))
                .thenReturn(Collections.emptyList());

        PersonalScoreResponse response = leaderboardService.getUserScore(seasonId, user.getId());

        assertThat(response.getTotalPoints()).isEqualTo(0);
        assertThat(response.getRank()).isNull();
        assertThat(response.getBreakdown()).isEmpty();
    }
}
