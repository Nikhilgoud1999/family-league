package com.familyleague.service.impl;

import com.familyleague.dto.request.CreateTeamRequest;
import com.familyleague.dto.request.UpdateTeamRequest;
import com.familyleague.dto.response.PagedResponse;
import com.familyleague.dto.response.TeamResponse;
import com.familyleague.entity.Team;
import com.familyleague.exception.BusinessException;
import com.familyleague.exception.ResourceNotFoundException;
import com.familyleague.repository.TeamRepository;
import com.familyleague.service.TeamService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TeamServiceImpl implements TeamService {

    private final TeamRepository teamRepository;

    @Override
    @Transactional
    public TeamResponse createTeam(CreateTeamRequest request) {
        if (teamRepository.existsByNameAndDeletedFalse(request.getName())) {
            throw new BusinessException("Team with name '" + request.getName() + "' already exists", HttpStatus.CONFLICT);
        }
        Team team = Team.builder()
                .name(request.getName())
                .shortName(request.getShortName())
                .logoUrl(request.getLogoUrl())
                .build();
        team = teamRepository.save(team);
        log.info("Team created: id={}, name={}", team.getId(), team.getName());
        return toResponse(team);
    }

    @Override
    public TeamResponse getTeamById(UUID id) {
        return toResponse(findOrThrow(id));
    }

    @Override
    public PagedResponse<TeamResponse> getAllTeams(Pageable pageable, String search) {
        Page<Team> page = StringUtils.hasText(search)
                ? teamRepository.searchTeams(search, pageable)
                : teamRepository.findAllByDeletedFalse(pageable);
        return PagedResponse.of(page.map(this::toResponse));
    }

    @Override
    @Transactional
    public TeamResponse updateTeam(UUID id, UpdateTeamRequest request) {
        Team team = findOrThrow(id);
        if (request.getShortName() != null) team.setShortName(request.getShortName());
        if (request.getLogoUrl() != null) team.setLogoUrl(request.getLogoUrl());
        team = teamRepository.save(team);
        log.info("Team updated: id={}", id);
        return toResponse(team);
    }

    @Override
    @Transactional
    public void deleteTeam(UUID id) {
        Team team = findOrThrow(id);
        team.setDeleted(true);
        teamRepository.save(team);
        log.info("Team soft-deleted: id={}", id);
    }

    @Override
    public Team getTeamEntity(UUID id) {
        return findOrThrow(id);
    }

    private Team findOrThrow(UUID id) {
        return teamRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Team not found: " + id));
    }

    public TeamResponse toResponse(Team t) {
        return TeamResponse.builder()
                .id(t.getId())
                .name(t.getName())
                .shortName(t.getShortName())
                .logoUrl(t.getLogoUrl())
                .createdAt(t.getCreatedAt())
                .updatedAt(t.getUpdatedAt())
                .build();
    }
}
