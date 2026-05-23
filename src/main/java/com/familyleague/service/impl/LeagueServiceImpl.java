package com.familyleague.service.impl;

import com.familyleague.dto.request.CreateLeagueRequest;
import com.familyleague.dto.request.UpdateLeagueRequest;
import com.familyleague.dto.response.LeagueResponse;
import com.familyleague.dto.response.PagedResponse;
import com.familyleague.entity.League;
import com.familyleague.exception.BusinessException;
import com.familyleague.exception.ResourceNotFoundException;
import com.familyleague.repository.LeagueRepository;
import com.familyleague.service.LeagueService;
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
public class LeagueServiceImpl implements LeagueService {

    private final LeagueRepository leagueRepository;

    @Override
    @Transactional
    public LeagueResponse createLeague(CreateLeagueRequest request) {
        if (leagueRepository.existsByNameAndDeletedFalse(request.getName())) {
            throw new BusinessException("League with name '" + request.getName() + "' already exists", HttpStatus.CONFLICT);
        }
        League league = League.builder()
                .name(request.getName())
                .description(request.getDescription())
                .sport(request.getSport())
                .build();
        league = leagueRepository.save(league);
        log.info("League created: id={}, name={}", league.getId(), league.getName());
        return toResponse(league);
    }

    @Override
    public LeagueResponse getLeagueById(UUID id) {
        return toResponse(findOrThrow(id));
    }

    @Override
    public PagedResponse<LeagueResponse> getAllLeagues(Pageable pageable, String search) {
        Page<League> page;
        if (StringUtils.hasText(search)) {
            page = leagueRepository.searchLeagues(search, pageable);
        } else {
            page = leagueRepository.findAllByDeletedFalse(pageable);
        }
        return PagedResponse.of(page.map(this::toResponse));
    }

    @Override
    @Transactional
    public LeagueResponse updateLeague(UUID id, UpdateLeagueRequest request) {
        League league = findOrThrow(id);
        if (request.getSport() != null) league.setSport(request.getSport());
        if (request.getDescription() != null) league.setDescription(request.getDescription());
        if (request.getStatus() != null) league.setStatus(request.getStatus());
        league = leagueRepository.save(league);
        log.info("League updated: id={}", league.getId());
        return toResponse(league);
    }

    @Override
    @Transactional
    public void deleteLeague(UUID id) {
        League league = findOrThrow(id);
        league.setDeleted(true);
        leagueRepository.save(league);
        log.info("League soft-deleted: id={}", id);
    }

    private League findOrThrow(UUID id) {
        return leagueRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("League not found: " + id));
    }

    private LeagueResponse toResponse(League l) {
        return LeagueResponse.builder()
                .id(l.getId())
                .name(l.getName())
                .description(l.getDescription())
                .sport(l.getSport())
                .status(l.getStatus())
                .createdAt(l.getCreatedAt())
                .createdBy(l.getCreatedBy())
                .updatedAt(l.getUpdatedAt())
                .build();
    }
}
