package com.familyleague.service;

import com.familyleague.dto.request.CreateMatchRequest;
import com.familyleague.dto.request.UpdateMatchRequest;
import com.familyleague.dto.response.MatchResponse;
import com.familyleague.dto.response.PagedResponse;
import com.familyleague.entity.Match;
import com.familyleague.enums.MatchStatus;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface MatchService {

    /** Create a match in a season. Sets lock_time and optionally league_lock_time. */
    MatchResponse createMatch(UUID seasonId, CreateMatchRequest request);

    /** Get match by ID. */
    MatchResponse getMatchById(UUID id);

    /** Paginated match list for a season. */
    PagedResponse<MatchResponse> getMatchesBySeason(UUID seasonId, Pageable pageable);

    /** Update match venue / start time. */
    MatchResponse updateMatch(UUID id, UpdateMatchRequest request);

    /** Transition match status. */
    MatchResponse updateMatchStatus(UUID id, MatchStatus newStatus);

    /** Soft-delete a match. */
    void deleteMatch(UUID id);

    /** Load entity — used by other services. */
    Match getMatchEntity(UUID id);
}
