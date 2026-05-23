package com.familyleague.service.impl;

import com.familyleague.dto.request.PublishResultRequest;
import com.familyleague.dto.response.MatchResultResponse;
import com.familyleague.entity.*;
import com.familyleague.enums.MatchStatus;
import com.familyleague.exception.BusinessException;
import com.familyleague.exception.ResourceNotFoundException;
import com.familyleague.repository.*;
import com.familyleague.service.EmailService;
import com.familyleague.service.MatchService;
import com.familyleague.service.ResultService;
import com.familyleague.service.ScoringService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ResultServiceImpl implements ResultService {

    private final MatchResultRepository matchResultRepository;
    private final PredictionScoreRepository predictionScoreRepository;
    private final UserRepository userRepository;
    private final TeamRepository teamRepository;
    private final PlayerRepository playerRepository;
    private final MatchRepository matchRepository;
    private final SeasonTeamRepository seasonTeamRepository;
    private final MatchService matchService;
    private final ScoringService scoringService;
    private final EmailService emailService;

    @Override
    @Transactional
    public MatchResultResponse publishResult(UUID matchId, PublishResultRequest request) {
        Match match = matchService.getMatchEntity(matchId);

        if (match.getStatus() == MatchStatus.CANCELLED) {
            throw new BusinessException("Cannot publish result for a CANCELLED match", HttpStatus.BAD_REQUEST);
        }
        if (matchResultRepository.existsByMatchIdAndDeletedFalse(matchId)) {
            throw new BusinessException("A result already exists for this match", HttpStatus.CONFLICT);
        }
        if (!request.getTie() && request.getWinnerTeamId() == null) {
            throw new BusinessException("winnerTeamId is required when isTie is false", HttpStatus.BAD_REQUEST);
        }

        User publisher = currentUser();
        UUID seasonId = match.getSeason().getId();

        MatchResult result = MatchResult.builder()
                .match(match)
                .winnerTeam(resolveTeam(request.getWinnerTeamId(), seasonId))
                .tossWinnerTeam(resolveTeamRequired(request.getTossWinnerTeamId(), seasonId))
                .playerOfMatch(resolvePlayer(request.getPlayerOfMatchId(), seasonId))
                .tie(request.getTie())
                .publishedBy(publisher)
                .build();

        result = matchResultRepository.save(result);
        match.setStatus(MatchStatus.COMPLETED);
        matchRepository.save(match);

        final UUID resultId = result.getId();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                scoringService.calculateMatchScores(resultId);
            }
        });

        String matchDesc = "Match " + match.getMatchNumber();
        userRepository.findAllByActiveTrueAndDeletedFalse().forEach(user -> {
            try {
                emailService.sendResultPublishedEmail(user, matchDesc);
            } catch (Exception e) {
                log.warn("Result email failed for user={}: {}", user.getId(), e.getMessage());
            }
        });

        log.info("Result published: match={}, resultId={}", matchId, resultId);
        return toResponse(result);
    }

    @Override
    @Transactional
    public MatchResultResponse updateResult(UUID matchId, PublishResultRequest request) {
        MatchResult existing = matchResultRepository.findByMatchIdAndDeletedFalse(matchId)
                .orElseThrow(() -> new ResourceNotFoundException("No result found for match: " + matchId));

        // Insert reversal rows for prior scores
        predictionScoreRepository.findAllByMatchResultId(existing.getId())
                .forEach(ps -> {
                    PredictionScore reversal = PredictionScore.builder()
                            .user(ps.getUser()).season(ps.getSeason())
                            .matchResult(existing)
                            .predictionType(ps.getPredictionType())
                            .predictionRefId(ps.getPredictionRefId())
                            .pointsAwarded(-ps.getPointsAwarded())
                            .build();
                    predictionScoreRepository.save(reversal);
                });

        UUID seasonId = existing.getMatch().getSeason().getId();
        existing.setWinnerTeam(resolveTeam(request.getWinnerTeamId(), seasonId));
        existing.setTossWinnerTeam(resolveTeamRequired(request.getTossWinnerTeamId(), seasonId));
        existing.setPlayerOfMatch(resolvePlayer(request.getPlayerOfMatchId(), seasonId));
        existing.setTie(request.getTie());
        matchResultRepository.save(existing);

        final UUID updatedResultId = existing.getId();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                scoringService.calculateMatchScores(updatedResultId);
            }
        });
        log.info("Result updated: match={}", matchId);
        return toResponse(existing);
    }

    @Override
    public MatchResultResponse getResult(UUID matchId) {
        MatchResult result = matchResultRepository.findByMatchIdAndDeletedFalse(matchId)
                .orElseThrow(() -> new ResourceNotFoundException("No result found for match: " + matchId));
        return toResponse(result);
    }

    private User currentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmailAndDeletedFalse(email)
                .orElseThrow(() -> new ResourceNotFoundException("Current user not found"));
    }

    private Team resolveTeam(UUID teamId, UUID seasonId) {
        if (teamId == null) return null;
        return resolveTeamRequired(teamId, seasonId);
    }

    private Team resolveTeamRequired(UUID teamId, UUID seasonId) {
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
        if (!player.isActive()) {
            throw new BusinessException("Player is not active", HttpStatus.BAD_REQUEST);
        }
        return player;
    }

    private MatchResultResponse toResponse(MatchResult r) {
        return MatchResultResponse.builder()
                .id(r.getId())
                .matchId(r.getMatch().getId())
                .matchNumber(r.getMatch().getMatchNumber())
                .winnerTeam(r.getWinnerTeam() == null ? null :
                        MatchResultResponse.TeamSummary.builder()
                                .id(r.getWinnerTeam().getId())
                                .name(r.getWinnerTeam().getName())
                                .shortName(r.getWinnerTeam().getShortName()).build())
                .tossWinnerTeam(r.getTossWinnerTeam() == null ? null :
                        MatchResultResponse.TeamSummary.builder()
                                .id(r.getTossWinnerTeam().getId())
                                .name(r.getTossWinnerTeam().getName())
                                .shortName(r.getTossWinnerTeam().getShortName()).build())
                .playerOfMatch(r.getPlayerOfMatch() == null ? null :
                        MatchResultResponse.PlayerSummary.builder()
                                .id(r.getPlayerOfMatch().getId())
                                .name(r.getPlayerOfMatch().getName()).build())
                .tie(r.isTie())
                .publishedBy(r.getPublishedBy().getUsername())
                .publishedAt(r.getPublishedAt())
                .build();
    }
}
