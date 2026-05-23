package com.familyleague.service.impl;

import com.familyleague.dto.request.CreatePlayerRequest;
import com.familyleague.dto.request.UpdatePlayerRequest;
import com.familyleague.dto.response.PagedResponse;
import com.familyleague.dto.response.PlayerResponse;
import com.familyleague.entity.Player;
import com.familyleague.entity.Team;
import com.familyleague.exception.ResourceNotFoundException;
import com.familyleague.repository.PlayerRepository;
import com.familyleague.service.PlayerService;
import com.familyleague.service.TeamService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PlayerServiceImpl implements PlayerService {

    private final PlayerRepository playerRepository;
    private final TeamService teamService;

    @Override
    @Transactional
    public PlayerResponse addPlayer(UUID teamId, CreatePlayerRequest request) {
        Team team = teamService.getTeamEntity(teamId);
        Player player = Player.builder()
                .team(team)
                .name(request.getName())
                .jerseyNumber(request.getJerseyNumber())
                .playerRole(request.getPlayerRole())
                .avatarUrl(request.getAvatarUrl())
                .build();
        player = playerRepository.save(player);
        log.info("Player created: id={}, team={}", player.getId(), teamId);
        return toResponse(player);
    }

    @Override
    public PlayerResponse getPlayerById(UUID id) {
        return toResponse(findOrThrow(id));
    }

    @Override
    public PagedResponse<PlayerResponse> getPlayersByTeam(UUID teamId, Pageable pageable) {
        return PagedResponse.of(playerRepository.findAllByTeamIdAndDeletedFalse(teamId, pageable)
                .map(this::toResponse));
    }

    @Override
    @Transactional
    public PlayerResponse updatePlayer(UUID id, UpdatePlayerRequest request) {
        Player player = findOrThrow(id);
        if (request.getJerseyNumber() != null) player.setJerseyNumber(request.getJerseyNumber());
        if (request.getPlayerRole() != null) player.setPlayerRole(request.getPlayerRole());
        if (request.getAvatarUrl() != null) player.setAvatarUrl(request.getAvatarUrl());
        if (request.getActive() != null) player.setActive(request.getActive());
        player = playerRepository.save(player);
        log.info("Player updated: id={}", id);
        return toResponse(player);
    }

    @Override
    @Transactional
    public void deletePlayer(UUID id) {
        Player player = findOrThrow(id);
        player.setDeleted(true);
        playerRepository.save(player);
        log.info("Player soft-deleted: id={}", id);
    }

    @Override
    public List<PlayerResponse> getActivePlayersBySeason(UUID seasonId) {
        return playerRepository.findActivePlayersBySeasonId(seasonId)
                .stream().map(this::toResponse).toList();
    }

    @Override
    public Player getPlayerEntity(UUID id) {
        return findOrThrow(id);
    }

    private Player findOrThrow(UUID id) {
        return playerRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Player not found: " + id));
    }

    public PlayerResponse toResponse(Player p) {
        return PlayerResponse.builder()
                .id(p.getId())
                .teamId(p.getTeam().getId())
                .teamName(p.getTeam().getName())
                .name(p.getName())
                .jerseyNumber(p.getJerseyNumber())
                .playerRole(p.getPlayerRole())
                .avatarUrl(p.getAvatarUrl())
                .active(p.isActive())
                .createdAt(p.getCreatedAt())
                .updatedAt(p.getUpdatedAt())
                .build();
    }
}
