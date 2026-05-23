package com.familyleague.service;

import com.familyleague.dto.request.CreateTeamRequest;
import com.familyleague.dto.request.UpdateTeamRequest;
import com.familyleague.dto.response.PagedResponse;
import com.familyleague.dto.response.TeamResponse;
import com.familyleague.entity.Team;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface TeamService {

    /** Create a new team. Throws 409 if name exists. */
    TeamResponse createTeam(CreateTeamRequest request);

    /** Get team by ID. */
    TeamResponse getTeamById(UUID id);

    /** Paginated team list with optional search. */
    PagedResponse<TeamResponse> getAllTeams(Pageable pageable, String search);

    /** Update team metadata. */
    TeamResponse updateTeam(UUID id, UpdateTeamRequest request);

    /** Soft-delete a team. */
    void deleteTeam(UUID id);

    /** Load entity — used by other services. */
    Team getTeamEntity(UUID id);
}
