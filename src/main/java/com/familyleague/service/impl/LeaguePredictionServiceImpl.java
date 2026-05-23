package com.familyleague.service.impl;

import com.familyleague.dto.request.LeaguePredictionItemRequest;
import com.familyleague.dto.response.LeaguePredictionResponse;
import com.familyleague.dto.response.UserLeaguePredictionResponse;
import com.familyleague.entity.*;
import com.familyleague.exception.BusinessException;
import com.familyleague.exception.ResourceNotFoundException;
import com.familyleague.repository.*;
import com.familyleague.service.LeaguePredictionService;
import com.familyleague.service.SeasonService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LeaguePredictionServiceImpl implements LeaguePredictionService {

    private final LeaguePredictionRepository leaguePredictionRepository;
    private final SeasonTeamRepository seasonTeamRepository;
    private final UserRepository userRepository;
    private final TeamRepository teamRepository;
    private final SeasonService seasonService;

    @Override
    @Transactional
    public List<LeaguePredictionResponse> submitPredictions(UUID seasonId, List<LeaguePredictionItemRequest> items) {
        User user = currentUser();
        Season season = seasonService.getSeasonEntity(seasonId);

        assertWindowOpen(season);

        if (leaguePredictionRepository.existsByUserIdAndSeasonIdAndDeletedFalse(user.getId(), seasonId)) {
            throw new BusinessException("You have already submitted league predictions for this season", HttpStatus.CONFLICT);
        }

        validatePredictionSet(items, seasonId);

        List<LeaguePrediction> predictions = buildPredictions(items, user, season, seasonId);
        List<LeaguePrediction> saved = leaguePredictionRepository.saveAll(predictions);
        log.info("League predictions submitted: user={}, season={}", user.getId(), seasonId);
        return saved.stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional
    public List<LeaguePredictionResponse> updatePredictions(UUID seasonId, List<LeaguePredictionItemRequest> items) {
        User user = currentUser();
        Season season = seasonService.getSeasonEntity(seasonId);

        assertWindowOpen(season);
        validatePredictionSet(items, seasonId);

        List<LeaguePrediction> existing = leaguePredictionRepository
                .findAllByUserIdAndSeasonIdAndDeletedFalse(user.getId(), seasonId);
        existing.forEach(p -> p.setDeleted(true));
        leaguePredictionRepository.saveAll(existing);

        List<LeaguePrediction> newPredictions = buildPredictions(items, user, season, seasonId);
        List<LeaguePrediction> saved = leaguePredictionRepository.saveAll(newPredictions);
        log.info("League predictions updated: user={}, season={}", user.getId(), seasonId);
        return saved.stream().map(this::toResponse).toList();
    }

    @Override
    public List<LeaguePredictionResponse> getMyPredictions(UUID seasonId) {
        User user = currentUser();
        return leaguePredictionRepository.findAllByUserIdAndSeasonIdAndDeletedFalse(user.getId(), seasonId)
                .stream()
                .sorted(Comparator.comparing(LeaguePrediction::getPredictedPosition))
                .map(this::toResponse).toList();
    }

    @Override
    public List<UserLeaguePredictionResponse> getAllPredictions(UUID seasonId) {
        Season season = seasonService.getSeasonEntity(seasonId);
        if (season.getLeagueLockTime() == null || season.getLeagueLockTime().isAfter(Instant.now())) {
            throw new BusinessException("League predictions are not visible until the window closes", HttpStatus.FORBIDDEN);
        }

        List<LeaguePrediction> all = leaguePredictionRepository.findAllBySeasonIdAndDeletedFalse(seasonId);
        Map<UUID, List<LeaguePrediction>> byUser = all.stream()
                .collect(Collectors.groupingBy(p -> p.getUser().getId()));

        return byUser.entrySet().stream()
                .map(entry -> {
                    User u = entry.getValue().get(0).getUser();
                    List<LeaguePredictionResponse> preds = entry.getValue().stream()
                            .sorted(Comparator.comparing(LeaguePrediction::getPredictedPosition))
                            .map(this::toResponse).toList();
                    return UserLeaguePredictionResponse.builder()
                            .userId(u.getId()).username(u.getUsername()).predictions(preds).build();
                }).toList();
    }

    @Override
    public List<User> getUsersWithNoLeaguePrediction(UUID seasonId) {
        return leaguePredictionRepository.findUsersWithNoLeaguePrediction(seasonId);
    }

    private void assertWindowOpen(Season season) {
        if (season.getLeagueLockTime() != null && !season.getLeagueLockTime().isAfter(Instant.now())) {
            throw new BusinessException("League prediction window is closed for this season", HttpStatus.CONFLICT);
        }
    }

    private void validatePredictionSet(List<LeaguePredictionItemRequest> items, UUID seasonId) {
        List<UUID> seasonTeamIds = seasonTeamRepository.findTeamIdsBySeasonId(seasonId);
        int expectedCount = seasonTeamIds.size();

        if (items.size() != expectedCount) {
            throw new BusinessException("You must predict all " + expectedCount + " teams in the season", HttpStatus.BAD_REQUEST);
        }

        Set<UUID> submittedTeams = new HashSet<>();
        Set<Integer> submittedPositions = new HashSet<>();
        for (LeaguePredictionItemRequest item : items) {
            if (!submittedTeams.add(item.getTeamId())) {
                throw new BusinessException("Duplicate team in predictions: " + item.getTeamId(), HttpStatus.BAD_REQUEST);
            }
            if (!submittedPositions.add(item.getPredictedPosition())) {
                throw new BusinessException("Duplicate position in predictions: " + item.getPredictedPosition(), HttpStatus.BAD_REQUEST);
            }
            if (!seasonTeamIds.contains(item.getTeamId())) {
                throw new BusinessException("Team " + item.getTeamId() + " is not assigned to this season", HttpStatus.BAD_REQUEST);
            }
        }

        for (int i = 1; i <= expectedCount; i++) {
            if (!submittedPositions.contains(i)) {
                throw new BusinessException("Positions must be contiguous from 1 to " + expectedCount, HttpStatus.BAD_REQUEST);
            }
        }
    }

    private List<LeaguePrediction> buildPredictions(List<LeaguePredictionItemRequest> items,
                                                     User user, Season season, UUID seasonId) {
        return items.stream().map(item -> {
            Team team = teamRepository.findByIdAndDeletedFalse(item.getTeamId())
                    .orElseThrow(() -> new ResourceNotFoundException("Team not found: " + item.getTeamId()));
            return LeaguePrediction.builder()
                    .user(user).season(season).team(team)
                    .predictedPosition(item.getPredictedPosition()).build();
        }).toList();
    }

    private User currentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmailAndDeletedFalse(email)
                .orElseThrow(() -> new ResourceNotFoundException("Current user not found"));
    }

    private LeaguePredictionResponse toResponse(LeaguePrediction p) {
        return LeaguePredictionResponse.builder()
                .id(p.getId())
                .seasonId(p.getSeason().getId())
                .team(LeaguePredictionResponse.TeamSummary.builder()
                        .id(p.getTeam().getId())
                        .name(p.getTeam().getName())
                        .shortName(p.getTeam().getShortName()).build())
                .predictedPosition(p.getPredictedPosition())
                .locked(p.isLocked())
                .submittedAt(p.getCreatedAt())
                .build();
    }
}
