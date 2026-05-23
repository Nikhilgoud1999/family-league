package com.familyleague.service;

import com.familyleague.dto.request.CreateLeagueRequest;
import com.familyleague.dto.request.UpdateLeagueRequest;
import com.familyleague.dto.response.LeagueResponse;
import com.familyleague.dto.response.PagedResponse;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface LeagueService {

    /** Create a new league. Throws 409 if name already exists. */
    LeagueResponse createLeague(CreateLeagueRequest request);

    /** Get league by ID. Throws 404 if not found. */
    LeagueResponse getLeagueById(UUID id);

    /** Get paginated list of leagues, optionally filtered by search term. */
    PagedResponse<LeagueResponse> getAllLeagues(Pageable pageable, String search);

    /** Update league metadata. */
    LeagueResponse updateLeague(UUID id, UpdateLeagueRequest request);

    /** Soft-delete a league. */
    void deleteLeague(UUID id);
}
