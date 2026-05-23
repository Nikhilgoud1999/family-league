package com.familyleague.service.impl;

import com.familyleague.dto.response.LeaderboardEntryResponse;
import com.familyleague.dto.response.PagedResponse;
import com.familyleague.dto.response.PersonalScoreResponse;
import com.familyleague.entity.PredictionScore;
import com.familyleague.entity.Season;
import com.familyleague.entity.User;
import com.familyleague.entity.UserSeasonScore;
import com.familyleague.exception.ResourceNotFoundException;
import com.familyleague.repository.*;
import com.familyleague.service.EmailService;
import com.familyleague.service.LeaderboardService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LeaderboardServiceImpl implements LeaderboardService {

    private final UserSeasonScoreRepository userSeasonScoreRepository;
    private final PredictionScoreRepository predictionScoreRepository;
    private final SeasonRepository seasonRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;

    @Override
    @Transactional
    public void recalculateLeaderboard(UUID seasonId) {
        log.info("Recalculating leaderboard for season: {}", seasonId);
        List<Object[]> pointsData = predictionScoreRepository.sumPointsBySeasonId(seasonId);

        // Build map userId -> total points
        Map<UUID, Integer> pointsMap = new LinkedHashMap<>();
        for (Object[] row : pointsData) {
            UUID userId = (UUID) row[0];
            int points = ((Number) row[1]).intValue();
            pointsMap.put(userId, points);
        }

        // Sort by points descending, assign ranks with ties
        List<Map.Entry<UUID, Integer>> sorted = new ArrayList<>(pointsMap.entrySet());
        sorted.sort((a, b) -> b.getValue() - a.getValue());

        int rank = 1;
        for (int i = 0; i < sorted.size(); i++) {
            if (i > 0 && !sorted.get(i).getValue().equals(sorted.get(i - 1).getValue())) {
                rank = i + 1;
            }
            UUID userId = sorted.get(i).getKey();
            int points = sorted.get(i).getValue();

            UserSeasonScore score = userSeasonScoreRepository
                    .findByUserIdAndSeasonIdAndDeletedFalse(userId, seasonId)
                    .orElse(null);

            if (score == null) {
                User user = userRepository.findByIdAndDeletedFalse(userId).orElse(null);
                if (user == null) continue;
                score = UserSeasonScore.builder()
                        .user(user)
                        .season(seasonRepository.findById(seasonId).orElseThrow())
                        .build();
            }
            score.setTotalPoints(points);
            score.setRank(rank);
            score.setLastCalculatedAt(Instant.now());
            userSeasonScoreRepository.save(score);
        }
        log.info("Leaderboard recalculated for season {}: {} entries", seasonId, sorted.size());

        seasonRepository.findByIdAndDeletedFalse(seasonId).ifPresent(season -> {
            userRepository.findAllByActiveTrueAndDeletedFalse().forEach(user -> {
                try {
                    emailService.sendLeaderboardUpdatedEmail(user, season.getName());
                } catch (Exception e) {
                    log.warn("Leaderboard email failed for user={}: {}", user.getId(), e.getMessage());
                }
            });
        });
    }

    @Override
    public PagedResponse<LeaderboardEntryResponse> getLeaderboard(UUID seasonId, Pageable pageable) {
        return PagedResponse.of(
                userSeasonScoreRepository.findAllBySeasonIdAndDeletedFalseOrderByRankAsc(seasonId, pageable)
                        .map(s -> LeaderboardEntryResponse.builder()
                                .rank(s.getRank())
                                .userId(s.getUser().getId())
                                .username(s.getUser().getUsername())
                                .avatarUrl(s.getUser().getAvatarUrl())
                                .totalPoints(s.getTotalPoints())
                                .lastCalculatedAt(s.getLastCalculatedAt())
                                .build()));
    }

    @Override
    public PersonalScoreResponse getMyScore(UUID seasonId) {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userRepository.findByEmailAndDeletedFalse(email)
                .orElseThrow(() -> new ResourceNotFoundException("Current user not found"));
        return buildPersonalScore(seasonId, user.getId());
    }

    @Override
    public PersonalScoreResponse getUserScore(UUID seasonId, UUID userId) {
        return buildPersonalScore(seasonId, userId);
    }

    private PersonalScoreResponse buildPersonalScore(UUID seasonId, UUID userId) {
        var season = seasonRepository.findByIdAndDeletedFalse(seasonId)
                .orElseThrow(() -> new ResourceNotFoundException("Season not found: " + seasonId));
        var scoreOpt = userSeasonScoreRepository.findByUserIdAndSeasonIdAndDeletedFalse(userId, seasonId);

        int totalPoints = scoreOpt.map(UserSeasonScore::getTotalPoints).orElse(0);
        Integer rank = scoreOpt.map(UserSeasonScore::getRank).orElse(null);
        Instant lastCalc = scoreOpt.map(UserSeasonScore::getLastCalculatedAt).orElse(null);

        List<PredictionScore> scores = predictionScoreRepository.findAllByUserIdAndSeasonId(userId, seasonId);
        List<PersonalScoreResponse.ScoreBreakdownDto> breakdown = scores.stream()
                .map(s -> PersonalScoreResponse.ScoreBreakdownDto.builder()
                        .matchResultId(s.getMatchResult() != null ? s.getMatchResult().getId() : null)
                        .pointsEarned(s.getPointsAwarded())
                        .predictionType(s.getPredictionType().name())
                        .build())
                .toList();

        return PersonalScoreResponse.builder()
                .userId(userId)
                .seasonId(seasonId)
                .seasonName(season.getName())
                .totalPoints(totalPoints)
                .rank(rank)
                .lastCalculatedAt(lastCalc)
                .breakdown(breakdown)
                .build();
    }
}
