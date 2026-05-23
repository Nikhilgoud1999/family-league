package com.familyleague.service;

import com.familyleague.dto.request.PublishResultRequest;
import com.familyleague.dto.response.MatchResultResponse;
import com.familyleague.entity.*;
import com.familyleague.enums.MatchStatus;
import com.familyleague.exception.BusinessException;
import com.familyleague.exception.ResourceNotFoundException;
import com.familyleague.repository.*;
import com.familyleague.service.impl.ResultServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ResultServiceTest {

    @Mock private MatchResultRepository matchResultRepository;
    @Mock private PredictionScoreRepository predictionScoreRepository;
    @Mock private UserRepository userRepository;
    @Mock private TeamRepository teamRepository;
    @Mock private PlayerRepository playerRepository;
    @Mock private MatchRepository matchRepository;
    @Mock private SeasonTeamRepository seasonTeamRepository;
    @Mock private MatchService matchService;
    @Mock private ScoringService scoringService;
    @Mock private EmailService emailService;

    @InjectMocks
    private ResultServiceImpl resultService;

    private UUID matchId;
    private UUID seasonId;
    private Match match;
    private Season season;
    private User publisher;

    @BeforeEach
    void setUp() {
        matchId = UUID.randomUUID();
        seasonId = UUID.randomUUID();

        season = new Season();
        season.setId(seasonId);

        match = new Match();
        match.setId(matchId);
        match.setSeason(season);
        match.setMatchNumber(1);
        match.setStatus(MatchStatus.SCHEDULED);
        match.setLockTime(Instant.now().minusSeconds(3600));

        publisher = new User();
        publisher.setId(UUID.randomUUID());
        publisher.setUsername("admin");

        Authentication auth = mock(Authentication.class);
        when(auth.getName()).thenReturn("admin@test.com");
        SecurityContext ctx = mock(SecurityContext.class);
        when(ctx.getAuthentication()).thenReturn(auth);
        SecurityContextHolder.setContext(ctx);

        when(userRepository.findByEmailAndDeletedFalse("admin@test.com"))
                .thenReturn(Optional.of(publisher));
    }

    @Test
    void publishResult_succeeds_withTie() {
        PublishResultRequest req = new PublishResultRequest();
        req.setTie(true);

        Team tossWinner = new Team();
        tossWinner.setId(UUID.randomUUID());
        tossWinner.setName("Team A");
        tossWinner.setShortName("TA");
        req.setTossWinnerTeamId(tossWinner.getId());

        when(matchService.getMatchEntity(matchId)).thenReturn(match);
        when(matchResultRepository.existsByMatchIdAndDeletedFalse(matchId)).thenReturn(false);
        when(seasonTeamRepository.existsBySeasonIdAndTeamIdAndDeletedFalse(seasonId, tossWinner.getId()))
                .thenReturn(true);
        when(teamRepository.findByIdAndDeletedFalse(tossWinner.getId())).thenReturn(Optional.of(tossWinner));

        MatchResult saved = MatchResult.builder()
                .match(match).tossWinnerTeam(tossWinner).tie(true).publishedBy(publisher).build();
        saved.setId(UUID.randomUUID());
        when(matchResultRepository.save(any())).thenReturn(saved);

        MatchResultResponse response = resultService.publishResult(matchId, req);

        assertThat(response).isNotNull();
        assertThat(response.isTie()).isTrue();
        verify(scoringService).calculateMatchScores(any());
    }

    @Test
    void publishResult_rejects_cancelledMatch() {
        match.setStatus(MatchStatus.CANCELLED);
        when(matchService.getMatchEntity(matchId)).thenReturn(match);

        PublishResultRequest req = new PublishResultRequest();
        req.setTie(false);
        req.setWinnerTeamId(UUID.randomUUID());

        assertThatThrownBy(() -> resultService.publishResult(matchId, req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("CANCELLED");
    }

    @Test
    void publishResult_rejects_duplicateResult() {
        when(matchService.getMatchEntity(matchId)).thenReturn(match);
        when(matchResultRepository.existsByMatchIdAndDeletedFalse(matchId)).thenReturn(true);

        PublishResultRequest req = new PublishResultRequest();
        req.setTie(true);

        assertThatThrownBy(() -> resultService.publishResult(matchId, req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    void publishResult_rejects_missingWinnerWhenNotTie() {
        when(matchService.getMatchEntity(matchId)).thenReturn(match);
        when(matchResultRepository.existsByMatchIdAndDeletedFalse(matchId)).thenReturn(false);

        PublishResultRequest req = new PublishResultRequest();
        req.setTie(false);

        assertThatThrownBy(() -> resultService.publishResult(matchId, req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("winnerTeamId");
    }

    @Test
    void getResult_throwsWhenNotFound() {
        when(matchResultRepository.findByMatchIdAndDeletedFalse(matchId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> resultService.getResult(matchId))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
