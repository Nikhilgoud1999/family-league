package com.familyleague.service.impl;

import com.familyleague.dto.request.CreateSeasonRequest;
import com.familyleague.dto.request.UpdateSeasonRequest;
import com.familyleague.dto.response.PagedResponse;
import com.familyleague.dto.response.SeasonResponse;
import com.familyleague.entity.League;
import com.familyleague.entity.Season;
import com.familyleague.enums.SeasonStatus;
import com.familyleague.exception.BusinessException;
import com.familyleague.exception.ResourceNotFoundException;
import com.familyleague.repository.LeagueRepository;
import com.familyleague.repository.SeasonRepository;
import com.familyleague.service.SeasonService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SeasonServiceImpl implements SeasonService {

    private final SeasonRepository seasonRepository;
    private final LeagueRepository leagueRepository;

    @Override
    @Transactional
    public SeasonResponse createSeason(UUID leagueId, CreateSeasonRequest request) {
        League league = leagueRepository.findByIdAndDeletedFalse(leagueId)
                .orElseThrow(() -> new ResourceNotFoundException("League not found: " + leagueId));

        Season season = Season.builder()
                .league(league)
                .name(request.getName())
                .description(request.getDescription())
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .build();
        season = seasonRepository.save(season);
        log.info("Season created: id={}, league={}", season.getId(), leagueId);
        return toResponse(season);
    }

    @Override
    public SeasonResponse getSeasonById(UUID id) {
        return toResponse(findOrThrow(id));
    }

    @Override
    public PagedResponse<SeasonResponse> getSeasonsByLeague(UUID leagueId, Pageable pageable) {
        Page<Season> page = seasonRepository.findAllByLeagueIdAndDeletedFalse(leagueId, pageable);
        return PagedResponse.of(page.map(this::toResponse));
    }

    @Override
    @Transactional
    public SeasonResponse updateSeason(UUID id, UpdateSeasonRequest request) {
        Season season = findOrThrow(id);
        assertNotClosedInternal(season);
        if (request.getName() != null) season.setName(request.getName());
        if (request.getDescription() != null) season.setDescription(request.getDescription());
        if (request.getEndDate() != null) season.setEndDate(request.getEndDate());
        season = seasonRepository.save(season);
        log.info("Season updated: id={}", id);
        return toResponse(season);
    }

    @Override
    @Transactional
    public SeasonResponse transitionStatus(UUID id, SeasonStatus newStatus) {
        Season season = findOrThrow(id);
        validateTransition(season.getStatus(), newStatus);
        season.setStatus(newStatus);
        season = seasonRepository.save(season);
        log.info("Season status transitioned: id={}, status={}", id, newStatus);
        return toResponse(season);
    }

    @Override
    @Transactional
    public void deleteSeason(UUID id) {
        Season season = findOrThrow(id);
        assertNotClosedInternal(season);
        season.setDeleted(true);
        seasonRepository.save(season);
        log.info("Season soft-deleted: id={}", id);
    }

    @Override
    public void assertNotClosed(UUID seasonId) {
        Season season = findOrThrow(seasonId);
        assertNotClosedInternal(season);
    }

    @Override
    public Season getSeasonEntity(UUID id) {
        return findOrThrow(id);
    }

    private void assertNotClosedInternal(Season season) {
        if (season.getStatus() == SeasonStatus.CLOSED) {
            throw new BusinessException("Season is closed and cannot be modified", HttpStatus.FORBIDDEN);
        }
    }

    private void validateTransition(SeasonStatus current, SeasonStatus next) {
        boolean valid = switch (current) {
            case UPCOMING -> next == SeasonStatus.IN_PROGRESS;
            case IN_PROGRESS -> next == SeasonStatus.COMPLETED;
            case COMPLETED -> next == SeasonStatus.CLOSED;
            case CLOSED -> false;
        };
        if (!valid) {
            throw new BusinessException(
                    "Invalid status transition: " + current + " → " + next, HttpStatus.BAD_REQUEST);
        }
    }

    private Season findOrThrow(UUID id) {
        return seasonRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Season not found: " + id));
    }

    public SeasonResponse toResponse(Season s) {
        return SeasonResponse.builder()
                .id(s.getId())
                .leagueId(s.getLeague().getId())
                .leagueName(s.getLeague().getName())
                .name(s.getName())
                .description(s.getDescription())
                .status(s.getStatus())
                .startDate(s.getStartDate())
                .endDate(s.getEndDate())
                .leagueLockTime(s.getLeagueLockTime())
                .createdAt(s.getCreatedAt())
                .createdBy(s.getCreatedBy())
                .updatedAt(s.getUpdatedAt())
                .build();
    }
}
