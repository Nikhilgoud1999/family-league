package com.familyleague.service.impl;

import com.familyleague.dto.request.CreateMatchRequest;
import com.familyleague.dto.request.UpdateMatchRequest;
import com.familyleague.dto.response.MatchResponse;
import com.familyleague.dto.response.PagedResponse;
import com.familyleague.entity.Match;
import com.familyleague.entity.Season;
import com.familyleague.entity.Team;
import com.familyleague.enums.MatchStatus;
import com.familyleague.exception.BusinessException;
import com.familyleague.exception.ResourceNotFoundException;
import com.familyleague.repository.MatchRepository;
import com.familyleague.repository.SeasonRepository;
import com.familyleague.service.MatchService;
import com.familyleague.service.SeasonService;
import com.familyleague.service.SeasonTeamService;
import com.familyleague.service.TeamService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MatchServiceImpl implements MatchService {

    private final MatchRepository matchRepository;
    private final SeasonRepository seasonRepository;
    private final SeasonService seasonService;
    private final SeasonTeamService seasonTeamService;
    private final TeamService teamService;

    @Value("${app.prediction.match-lock-hours:1}")
    private int matchLockHours;

    @Value("${app.prediction.league-lock-hours:4}")
    private int leagueLockHours;

    @Override
    @Transactional
    public MatchResponse createMatch(UUID seasonId, CreateMatchRequest request) {
        Season season = seasonService.getSeasonEntity(seasonId);
        seasonService.assertNotClosed(seasonId);

        UUID homeId = request.getHomeTeamId();
        UUID awayId = request.getAwayTeamId();

        if (homeId.equals(awayId)) {
            throw new BusinessException("Home team and away team must be different", HttpStatus.BAD_REQUEST);
        }

        seasonTeamService.assertTeamInSeason(seasonId, homeId);
        seasonTeamService.assertTeamInSeason(seasonId, awayId);

        if (matchRepository.existsBySeasonIdAndMatchNumberAndDeletedFalse(seasonId, request.getMatchNumber())) {
            throw new BusinessException("Match number " + request.getMatchNumber() + " already exists in this season", HttpStatus.CONFLICT);
        }

        Team homeTeam = teamService.getTeamEntity(homeId);
        Team awayTeam = teamService.getTeamEntity(awayId);
        Instant lockTime = request.getStartTime().minus(matchLockHours, ChronoUnit.HOURS);

        boolean isFirstMatch = !matchRepository.existsBySeasonIdAndDeletedFalse(seasonId);

        Match match = Match.builder()
                .season(season)
                .homeTeam(homeTeam)
                .awayTeam(awayTeam)
                .matchNumber(request.getMatchNumber())
                .venue(request.getVenue())
                .startTime(request.getStartTime())
                .lockTime(lockTime)
                .build();
        match = matchRepository.save(match);

        if (isFirstMatch) {
            season.setLeagueLockTime(request.getStartTime().minus(leagueLockHours, ChronoUnit.HOURS));
            seasonRepository.save(season);
            log.info("League lock time set for season {}: {}", seasonId, season.getLeagueLockTime());
        }

        log.info("Match created: id={}, season={}, number={}", match.getId(), seasonId, request.getMatchNumber());
        return toResponse(match);
    }

    @Override
    public MatchResponse getMatchById(UUID id) {
        return toResponse(findOrThrow(id));
    }

    @Override
    public PagedResponse<MatchResponse> getMatchesBySeason(UUID seasonId, Pageable pageable) {
        return PagedResponse.of(matchRepository.findAllBySeasonIdAndDeletedFalse(seasonId, pageable)
                .map(this::toResponse));
    }

    @Override
    @Transactional
    public MatchResponse updateMatch(UUID id, UpdateMatchRequest request) {
        Match match = findOrThrow(id);
        seasonService.assertNotClosed(match.getSeason().getId());

        if (match.getStatus() == MatchStatus.COMPLETED || match.getStatus() == MatchStatus.CANCELLED) {
            throw new BusinessException("Cannot update a " + match.getStatus() + " match", HttpStatus.BAD_REQUEST);
        }

        if (request.getVenue() != null) match.setVenue(request.getVenue());
        if (request.getStartTime() != null) {
            match.setStartTime(request.getStartTime());
            match.setLockTime(request.getStartTime().minus(matchLockHours, ChronoUnit.HOURS));
            recalculateLeagueLockTime(match.getSeason());
        }

        match = matchRepository.save(match);
        log.info("Match updated: id={}", id);
        return toResponse(match);
    }

    @Override
    @Transactional
    public MatchResponse updateMatchStatus(UUID id, MatchStatus newStatus) {
        Match match = findOrThrow(id);
        validateStatusTransition(match.getStatus(), newStatus);
        match.setStatus(newStatus);
        match = matchRepository.save(match);
        log.info("Match status updated: id={}, status={}", id, newStatus);
        return toResponse(match);
    }

    @Override
    @Transactional
    public void deleteMatch(UUID id) {
        Match match = findOrThrow(id);
        seasonService.assertNotClosed(match.getSeason().getId());
        match.setDeleted(true);
        matchRepository.save(match);
        recalculateLeagueLockTime(match.getSeason());
        log.info("Match soft-deleted: id={}", id);
    }

    @Override
    public Match getMatchEntity(UUID id) {
        return findOrThrow(id);
    }

    private void recalculateLeagueLockTime(Season season) {
        matchRepository.findFirstBySeasonIdAndDeletedFalseOrderByStartTimeAsc(season.getId())
                .ifPresentOrElse(
                        earliest -> {
                            season.setLeagueLockTime(earliest.getStartTime().minus(leagueLockHours, ChronoUnit.HOURS));
                            seasonRepository.save(season);
                        },
                        () -> {
                            season.setLeagueLockTime(null);
                            seasonRepository.save(season);
                        });
    }

    private void validateStatusTransition(MatchStatus current, MatchStatus next) {
        boolean valid = switch (current) {
            case SCHEDULED -> next == MatchStatus.LIVE || next == MatchStatus.CANCELLED;
            case LIVE -> next == MatchStatus.COMPLETED || next == MatchStatus.CANCELLED;
            default -> false;
        };
        if (!valid) {
            throw new BusinessException("Invalid match status transition: " + current + " → " + next, HttpStatus.BAD_REQUEST);
        }
    }

    private Match findOrThrow(UUID id) {
        return matchRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Match not found: " + id));
    }

    public MatchResponse toResponse(Match m) {
        return MatchResponse.builder()
                .id(m.getId())
                .seasonId(m.getSeason().getId())
                .seasonName(m.getSeason().getName())
                .homeTeam(MatchResponse.TeamSummary.builder()
                        .id(m.getHomeTeam().getId())
                        .name(m.getHomeTeam().getName())
                        .shortName(m.getHomeTeam().getShortName())
                        .build())
                .awayTeam(MatchResponse.TeamSummary.builder()
                        .id(m.getAwayTeam().getId())
                        .name(m.getAwayTeam().getName())
                        .shortName(m.getAwayTeam().getShortName())
                        .build())
                .matchNumber(m.getMatchNumber())
                .venue(m.getVenue())
                .startTime(m.getStartTime())
                .lockTime(m.getLockTime())
                .status(m.getStatus())
                .predictionOpen(m.getLockTime().isAfter(Instant.now()))
                .createdAt(m.getCreatedAt())
                .build();
    }
}
