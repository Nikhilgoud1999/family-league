package com.familyleague.service;

import com.familyleague.dto.request.CreateSeasonRequest;
import com.familyleague.dto.request.UpdateSeasonRequest;
import com.familyleague.dto.response.PagedResponse;
import com.familyleague.dto.response.SeasonResponse;
import com.familyleague.entity.Season;
import com.familyleague.enums.SeasonStatus;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface SeasonService {

    /** Create a new season under a league. */
    SeasonResponse createSeason(UUID leagueId, CreateSeasonRequest request);

    /** Get season by ID. */
    SeasonResponse getSeasonById(UUID id);

    /** Get paginated seasons for a league. */
    PagedResponse<SeasonResponse> getSeasonsByLeague(UUID leagueId, Pageable pageable);

    /** Update season metadata. Blocked if CLOSED. */
    SeasonResponse updateSeason(UUID id, UpdateSeasonRequest request);

    /** Transition season status following the defined lifecycle. */
    SeasonResponse transitionStatus(UUID id, SeasonStatus newStatus);

    /** Soft-delete a season. Blocked if CLOSED. */
    void deleteSeason(UUID id);

    /** Throws BusinessException(403) if the season is CLOSED. */
    void assertNotClosed(UUID seasonId);

    /** Load the Season entity by ID — used by other services. */
    Season getSeasonEntity(UUID id);
}
