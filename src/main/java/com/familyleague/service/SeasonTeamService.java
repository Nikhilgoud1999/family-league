package com.familyleague.service;

import com.familyleague.dto.response.SeasonTeamResponse;
import com.familyleague.dto.response.TeamResponse;

import java.util.List;
import java.util.UUID;

public interface SeasonTeamService {

    /** Assign a team to a season. Throws 409 if already assigned. */
    SeasonTeamResponse assignTeamToSeason(UUID seasonId, UUID teamId);

    /** Remove a team from a season (soft delete). */
    void removeTeamFromSeason(UUID seasonId, UUID teamId);

    /** Get all active teams assigned to a season. */
    List<TeamResponse> getTeamsInSeason(UUID seasonId);

    /** Throws BusinessException(400) if team is not assigned to the season. */
    void assertTeamInSeason(UUID seasonId, UUID teamId);
}
