package com.familyleague.service;

import com.familyleague.dto.request.FinalStandingItemRequest;
import com.familyleague.entity.*;
import com.familyleague.enums.PredictionType;
import com.familyleague.repository.*;
import com.familyleague.service.impl.ScoringServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ScoringServiceTest {

    @Mock private MatchResultRepository matchResultRepository;
    @Mock private MatchPredictionRepository matchPredictionRepository;
    @Mock private LeaguePredictionRepository leaguePredictionRepository;
    @Mock private PredictionScoreRepository predictionScoreRepository;
    @Mock private SeasonRepository seasonRepository;
    @Mock private LeaderboardService leaderboardService;

    @InjectMocks
    private ScoringServiceImpl scoringService;

    private UUID seasonId;
    private UUID matchResultId;
    private Season season;
    private Match match;
    private MatchResult matchResult;
    private Team winnerTeam;
    private Team tossTeam;
    private Player player;

    @BeforeEach
    void setUp() {
        seasonId = UUID.randomUUID();
        matchResultId = UUID.randomUUID();

        season = new Season();
        season.setId(seasonId);

        match = new Match();
        match.setId(UUID.randomUUID());
        match.setSeason(season);

        winnerTeam = new Team();
        winnerTeam.setId(UUID.randomUUID());

        tossTeam = new Team();
        tossTeam.setId(UUID.randomUUID());

        player = new Player();
        player.setId(UUID.randomUUID());
        player.setActive(true);

        matchResult = MatchResult.builder()
                .match(match)
                .winnerTeam(winnerTeam)
                .tossWinnerTeam(tossTeam)
                .playerOfMatch(player)
                .tie(false)
                .build();
        matchResult.setId(matchResultId);
    }

    @Test
    void calculateMatchScores_awardsPointsForCorrectPredictions() {
        User user = new User();
        user.setId(UUID.randomUUID());

        MatchPrediction prediction = new MatchPrediction();
        prediction.setId(UUID.randomUUID());
        prediction.setUser(user);
        prediction.setPredictedWinnerTeam(winnerTeam);
        prediction.setPredictedTossWinner(tossTeam);
        prediction.setPredictedPlayerOfMatch(player);

        when(matchResultRepository.findById(matchResultId)).thenReturn(Optional.of(matchResult));
        when(matchPredictionRepository.findAllByMatchIdAndDeletedFalse(match.getId()))
                .thenReturn(List.of(prediction));

        scoringService.calculateMatchScores(matchResultId);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<PredictionScore>> captor = ArgumentCaptor.forClass(List.class);
        verify(predictionScoreRepository).saveAll(captor.capture());
        assertThat(captor.getValue()).hasSize(3);
        assertThat(captor.getValue()).extracting(PredictionScore::getPredictionType)
                .containsExactlyInAnyOrder(
                        PredictionType.MATCH_WINNER,
                        PredictionType.TOSS_WINNER,
                        PredictionType.PLAYER_OF_MATCH);
        verify(leaderboardService).recalculateLeaderboard(seasonId);
    }

    @Test
    void calculateMatchScores_awardsWinnerPoint_whenTie() {
        matchResult.setTie(true);
        matchResult.setWinnerTeam(null);

        User user = new User();
        user.setId(UUID.randomUUID());

        MatchPrediction prediction = new MatchPrediction();
        prediction.setId(UUID.randomUUID());
        prediction.setUser(user);
        prediction.setPredictedWinnerTeam(winnerTeam);

        when(matchResultRepository.findById(matchResultId)).thenReturn(Optional.of(matchResult));
        when(matchPredictionRepository.findAllByMatchIdAndDeletedFalse(match.getId()))
                .thenReturn(List.of(prediction));

        scoringService.calculateMatchScores(matchResultId);

        verify(predictionScoreRepository).saveAll(any());
    }

    @Test
    void calculateMatchScores_savesNothing_whenNoCorrectPredictions() {
        User user = new User();
        user.setId(UUID.randomUUID());

        Team wrongTeam = new Team();
        wrongTeam.setId(UUID.randomUUID());

        MatchPrediction prediction = new MatchPrediction();
        prediction.setId(UUID.randomUUID());
        prediction.setUser(user);
        prediction.setPredictedWinnerTeam(wrongTeam);

        when(matchResultRepository.findById(matchResultId)).thenReturn(Optional.of(matchResult));
        when(matchPredictionRepository.findAllByMatchIdAndDeletedFalse(match.getId()))
                .thenReturn(List.of(prediction));

        scoringService.calculateMatchScores(matchResultId);

        verify(predictionScoreRepository, never()).saveAll(any());
        verify(leaderboardService).recalculateLeaderboard(seasonId);
    }

    @Test
    void calculateLeagueScores_awardsPointForCorrectPosition() {
        User user = new User();
        user.setId(UUID.randomUUID());

        Team team = new Team();
        team.setId(UUID.randomUUID());

        LeaguePrediction prediction = new LeaguePrediction();
        prediction.setId(UUID.randomUUID());
        prediction.setUser(user);
        prediction.setTeam(team);
        prediction.setPredictedPosition(1);

        FinalStandingItemRequest standing = new FinalStandingItemRequest();
        standing.setTeamId(team.getId());
        standing.setFinalPosition(1);

        when(seasonRepository.findByIdAndDeletedFalse(seasonId)).thenReturn(Optional.of(season));
        when(leaguePredictionRepository.findAllBySeasonIdAndDeletedFalse(seasonId))
                .thenReturn(List.of(prediction));
        when(matchResultRepository.findAll()).thenReturn(List.of(matchResult));

        scoringService.calculateLeagueScores(seasonId, List.of(standing));

        verify(predictionScoreRepository).saveAll(any());
        verify(leaderboardService).recalculateLeaderboard(seasonId);
    }

    @Test
    void calculateLeagueScores_noScores_whenNoPredictionsMatch() {
        Team team = new Team();
        team.setId(UUID.randomUUID());

        FinalStandingItemRequest standing = new FinalStandingItemRequest();
        standing.setTeamId(team.getId());
        standing.setFinalPosition(1);

        when(seasonRepository.findByIdAndDeletedFalse(seasonId)).thenReturn(Optional.of(season));
        when(leaguePredictionRepository.findAllBySeasonIdAndDeletedFalse(seasonId))
                .thenReturn(Collections.emptyList());

        scoringService.calculateLeagueScores(seasonId, List.of(standing));

        verify(predictionScoreRepository, never()).saveAll(any());
        verify(leaderboardService).recalculateLeaderboard(seasonId);
    }
}
