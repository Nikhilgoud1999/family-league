package com.familyleague.service;

import com.familyleague.dto.request.CreatePlayerRequest;
import com.familyleague.dto.request.UpdatePlayerRequest;
import com.familyleague.dto.response.PagedResponse;
import com.familyleague.dto.response.PlayerResponse;
import com.familyleague.entity.Player;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.UUID;

public interface PlayerService {

    /** Add a player to a team. */
    PlayerResponse addPlayer(UUID teamId, CreatePlayerRequest request);

    /** Get player by ID. */
    PlayerResponse getPlayerById(UUID id);

    /** Paginated list of players for a team. */
    PagedResponse<PlayerResponse> getPlayersByTeam(UUID teamId, Pageable pageable);

    /** Update player details. */
    PlayerResponse updatePlayer(UUID id, UpdatePlayerRequest request);

    /** Soft-delete a player. */
    void deletePlayer(UUID id);

    /** All active players in teams assigned to the given season. */
    List<PlayerResponse> getActivePlayersBySeason(UUID seasonId);

    /** Load entity — used by other services. */
    Player getPlayerEntity(UUID id);
}
