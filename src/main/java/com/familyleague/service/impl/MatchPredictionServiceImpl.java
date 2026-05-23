package com.familyleague.service.impl;

import com.familyleague.dto.request.MatchPredictionRequest;
import com.familyleague.dto.response.MatchPredictionResponse;
import com.familyleague.entity.*;
import com.familyleague.exception.BusinessException;
import com.familyleague.exception.ResourceNotFoundException;
import com.familyleague.repository.*;
import com.familyleague.service.MatchPredictionService;
import com.familyleague.service.MatchService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MatchPredictionServiceImpl implements MatchPredictionService {

    private final MatchPredictionRepository predictionRepository;
    private final MatchResultRepository matchResultRepository;
    private final UserRepository userRepository;
    private final TeamRepository teamRepository;
    private final PlayerRepository playerRepository;
    private final SeasonTeamRepository seasonTeamRepository;
    private final MatchService matchService;

    @Override
    @Transactional
    public MatchPredictionResponse submitPrediction(UUID matchId, MatchPredictionRequest request) {
        User user = currentUser();
        Match match = matchService.getMatchEntity(matchId);

        if (match.getLockTime().isBefore(Instant.now()) || match.getLockTime().equals(Instant.now())) {
            throw new BusinessException("Prediction window is closed for this match", HttpStatus.CONFLICT);
        }

        if (predictionRepository.findByUserIdAndMatchIdAndDeletedFalse(user.getId(), matchId).isPresent()) {
            throw new BusinessException("You have already submitted a prediction for this match", HttpStatus.CONFLICT);
        }

        UUID seasonId = match.getSeason().getId();
        MatchPrediction prediction = MatchPrediction.builder()
                .user(user)
                .match(match)
                .predictedWinnerTeam(resolveTeam(request.getPredictedWinnerTeamId(), seasonId))
                .predictedTossWinner(resolveTeam(request.getPredictedTossWinnerId(), seasonId))
                .predictedPlayerOfMatch(resolvePlayer(request.getPredictedPlayerOfMatchId(), seasonId))
                .build();

        prediction = predictionRepository.save(prediction);
        log.info("Prediction submitted: user={}, match={}", user.getId(), matchId);
        return toResponse(prediction);
    }

    @Override
    @Transactional
    public MatchPredictionResponse updatePrediction(UUID matchId, MatchPredictionRequest request) {
        User user = currentUser();
        Match match = matchService.getMatchEntity(matchId);

        if (match.getLockTime().isBefore(Instant.now()) || match.getLockTime().equals(Instant.now())) {
            throw new BusinessException("Prediction window is closed for this match", HttpStatus.CONFLICT);
        }

        MatchPrediction prediction = predictionRepository.findByUserIdAndMatchIdAndDeletedFalse(user.getId(), matchId)
                .orElseThrow(() -> new ResourceNotFoundException("Prediction not found for this match"));

        UUID seasonId = match.getSeason().getId();
        prediction.setPredictedWinnerTeam(resolveTeam(request.getPredictedWinnerTeamId(), seasonId));
        prediction.setPredictedTossWinner(resolveTeam(request.getPredictedTossWinnerId(), seasonId));
        prediction.setPredictedPlayerOfMatch(resolvePlayer(request.getPredictedPlayerOfMatchId(), seasonId));

        prediction = predictionRepository.save(prediction);
        log.info("Prediction updated: user={}, match={}", user.getId(), matchId);
        return toResponse(prediction);
    }

    @Override
    public MatchPredictionResponse getMyPrediction(UUID matchId) {
        User user = currentUser();
        MatchPrediction prediction = predictionRepository.findByUserIdAndMatchIdAndDeletedFalse(user.getId(), matchId)
                .orElseThrow(() -> new ResourceNotFoundException("No prediction found for this match"));
        return toResponse(prediction);
    }

    @Override
    public List<MatchPredictionResponse> getAllPredictions(UUID matchId) {
        Match match = matchService.getMatchEntity(matchId);
        if (match.getLockTime().isAfter(Instant.now())) {
            throw new BusinessException("Predictions are not visible until the window closes", HttpStatus.FORBIDDEN);
        }
        return predictionRepository.findAllByMatchIdAndDeletedFalse(matchId)
                .stream().map(this::toResponse).toList();
    }

    @Override
    public List<User> getUsersWithNoPrediction(UUID matchId) {
        return predictionRepository.findUsersWithNoPredictionForMatch(matchId);
    }

    private User currentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmailAndDeletedFalse(email)
                .orElseThrow(() -> new ResourceNotFoundException("Current user not found"));
    }

    private Team resolveTeam(UUID teamId, UUID seasonId) {
        if (teamId == null) return null;
        if (!seasonTeamRepository.existsBySeasonIdAndTeamIdAndDeletedFalse(seasonId, teamId)) {
            throw new BusinessException("Team is not part of this season", HttpStatus.BAD_REQUEST);
        }
        return teamRepository.findByIdAndDeletedFalse(teamId)
                .orElseThrow(() -> new ResourceNotFoundException("Team not found: " + teamId));
    }

    private Player resolvePlayer(UUID playerId, UUID seasonId) {
        if (playerId == null) return null;
        Player player = playerRepository.findByIdAndDeletedFalse(playerId)
                .orElseThrow(() -> new ResourceNotFoundException("Player not found: " + playerId));
        if (!seasonTeamRepository.existsBySeasonIdAndTeamIdAndDeletedFalse(seasonId, player.getTeam().getId())) {
            throw new BusinessException("Player's team is not part of this season", HttpStatus.BAD_REQUEST);
        }
        return player;
    }

    private MatchPredictionResponse toResponse(MatchPrediction p) {
        Optional<MatchResult> resultOpt = matchResultRepository.findByMatchIdAndDeletedFalse(p.getMatch().getId());

        MatchPredictionResponse.Correctness correctness = null;
        if (resultOpt.isPresent()) {
            MatchResult result = resultOpt.get();
            correctness = MatchPredictionResponse.Correctness.builder()
                    .winnerCorrect(computeWinnerCorrect(result, p))
                    .tossCorrect(p.getPredictedTossWinner() != null &&
                            p.getPredictedTossWinner().getId().equals(
                                    result.getTossWinnerTeam() != null ? result.getTossWinnerTeam().getId() : null))
                    .playerCorrect(p.getPredictedPlayerOfMatch() != null && result.getPlayerOfMatch() != null &&
                            p.getPredictedPlayerOfMatch().getId().equals(result.getPlayerOfMatch().getId()))
                    .build();
        }

        return MatchPredictionResponse.builder()
                .id(p.getId())
                .matchId(p.getMatch().getId())
                .userId(p.getUser().getId())
                .username(p.getUser().getUsername())
                .predictedWinnerTeam(p.getPredictedWinnerTeam() == null ? null :
                        MatchPredictionResponse.TeamSummary.builder()
                                .id(p.getPredictedWinnerTeam().getId())
                                .name(p.getPredictedWinnerTeam().getName())
                                .shortName(p.getPredictedWinnerTeam().getShortName()).build())
                .predictedTossWinner(p.getPredictedTossWinner() == null ? null :
                        MatchPredictionResponse.TeamSummary.builder()
                                .id(p.getPredictedTossWinner().getId())
                                .name(p.getPredictedTossWinner().getName())
                                .shortName(p.getPredictedTossWinner().getShortName()).build())
                .predictedPlayerOfMatch(p.getPredictedPlayerOfMatch() == null ? null :
                        MatchPredictionResponse.PlayerSummary.builder()
                                .id(p.getPredictedPlayerOfMatch().getId())
                                .name(p.getPredictedPlayerOfMatch().getName()).build())
                .locked(p.isLocked())
                .correctness(correctness)
                .submittedAt(p.getCreatedAt())
                .build();
    }

    private Boolean computeWinnerCorrect(MatchResult result, MatchPrediction prediction) {
        if (prediction.getPredictedWinnerTeam() == null) return false;
        if (result.isTie()) return true;
        return result.getWinnerTeam() != null &&
                result.getWinnerTeam().getId().equals(prediction.getPredictedWinnerTeam().getId());
    }
}
