package com.familyleague.service.impl;

import com.familyleague.dto.request.FinalStandingItemRequest;
import com.familyleague.entity.*;
import com.familyleague.enums.PredictionType;
import com.familyleague.exception.ResourceNotFoundException;
import com.familyleague.repository.*;
import com.familyleague.service.LeaderboardService;
import com.familyleague.service.ScoringService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ScoringServiceImpl implements ScoringService {

    private final MatchResultRepository matchResultRepository;
    private final MatchPredictionRepository matchPredictionRepository;
    private final LeaguePredictionRepository leaguePredictionRepository;
    private final PredictionScoreRepository predictionScoreRepository;
    private final SeasonRepository seasonRepository;
    private final LeaderboardService leaderboardService;

    @Override
    @Async
    @Transactional
    public void calculateMatchScores(UUID matchResultId) {
        log.info("Calculating match scores for result: {}", matchResultId);
        MatchResult result = matchResultRepository.findById(matchResultId)
                .orElseThrow(() -> new ResourceNotFoundException("MatchResult not found: " + matchResultId));

        UUID matchId = result.getMatch().getId();
        UUID seasonId = result.getMatch().getSeason().getId();
        Season season = result.getMatch().getSeason();

        List<MatchPrediction> predictions = matchPredictionRepository.findAllByMatchIdAndDeletedFalse(matchId);
        List<PredictionScore> scores = new ArrayList<>();

        for (MatchPrediction p : predictions) {
            // Winner check
            if (p.getPredictedWinnerTeam() != null) {
                boolean winnerCorrect = result.isTie() ||
                        (result.getWinnerTeam() != null &&
                                result.getWinnerTeam().getId().equals(p.getPredictedWinnerTeam().getId()));
                if (winnerCorrect) {
                    scores.add(buildScore(p.getUser(), season, result, PredictionType.MATCH_WINNER, p.getId()));
                }
            }
            // Toss check
            if (p.getPredictedTossWinner() != null && result.getTossWinnerTeam() != null &&
                    p.getPredictedTossWinner().getId().equals(result.getTossWinnerTeam().getId())) {
                scores.add(buildScore(p.getUser(), season, result, PredictionType.TOSS_WINNER, p.getId()));
            }
            // Player of match check
            if (p.getPredictedPlayerOfMatch() != null && result.getPlayerOfMatch() != null &&
                    p.getPredictedPlayerOfMatch().getId().equals(result.getPlayerOfMatch().getId())) {
                scores.add(buildScore(p.getUser(), season, result, PredictionType.PLAYER_OF_MATCH, p.getId()));
            }
        }

        if (!scores.isEmpty()) {
            predictionScoreRepository.saveAll(scores);
        }
        log.info("Scores calculated for result {}: {} records inserted", matchResultId, scores.size());
        leaderboardService.recalculateLeaderboard(seasonId);
    }

    @Override
    @Transactional
    public void calculateLeagueScores(UUID seasonId, List<FinalStandingItemRequest> finalStandings) {
        log.info("Calculating league scores for season: {}", seasonId);
        Season season = seasonRepository.findByIdAndDeletedFalse(seasonId)
                .orElseThrow(() -> new ResourceNotFoundException("Season not found: " + seasonId));

        List<LeaguePrediction> predictions = leaguePredictionRepository.findAllBySeasonIdAndDeletedFalse(seasonId);
        List<PredictionScore> scores = new ArrayList<>();

        for (LeaguePrediction p : predictions) {
            finalStandings.stream()
                    .filter(s -> s.getTeamId().equals(p.getTeam().getId()) &&
                            s.getFinalPosition().equals(p.getPredictedPosition()))
                    .findFirst()
                    .ifPresent(match -> {
                        // Need a dummy matchResult context — use a placeholder from season's last result
                        // Score without matchResult FK: store season_id as predictionRefId
                        PredictionScore score = PredictionScore.builder()
                                .user(p.getUser())
                                .season(season)
                                .matchResult(null) // league scores don't tie to a specific match result
                                .predictionType(PredictionType.LEAGUE_POSITION)
                                .predictionRefId(p.getId())
                                .pointsAwarded(1)
                                .build();
                        scores.add(score);
                    });
        }

        if (!scores.isEmpty()) {
            // Store LEAGUE_POSITION scores against the season's first match result to satisfy the FK constraint.
            matchResultRepository.findAll().stream()
                    .filter(r -> r.getMatch().getSeason().getId().equals(seasonId) && !r.isDeleted())
                    .findFirst()
                    .ifPresent(firstResult -> {
                        List<PredictionScore> scoresToSave = scores.stream()
                                .map(s -> PredictionScore.builder()
                                        .user(s.getUser())
                                        .season(s.getSeason())
                                        .matchResult(firstResult)
                                        .predictionType(s.getPredictionType())
                                        .predictionRefId(s.getPredictionRefId())
                                        .pointsAwarded(s.getPointsAwarded())
                                        .build())
                                .toList();
                        predictionScoreRepository.saveAll(scoresToSave);
                        log.info("League scores saved for season {}: {} records", seasonId, scoresToSave.size());
                    });
        }

        leaderboardService.recalculateLeaderboard(seasonId);
    }

    private PredictionScore buildScore(User user, Season season, MatchResult result,
                                       PredictionType type, UUID refId) {
        return PredictionScore.builder()
                .user(user).season(season).matchResult(result)
                .predictionType(type).predictionRefId(refId)
                .pointsAwarded(1).build();
    }
}
