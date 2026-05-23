package com.familyleague.service;

import com.familyleague.dto.response.LeaderboardEntryResponse;
import com.familyleague.dto.response.PagedResponse;
import com.familyleague.dto.response.PersonalScoreResponse;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface LeaderboardService {

    /** Async: recalculate rankings for a season after scores change. */
    void recalculateLeaderboard(UUID seasonId);

    /** Get paginated leaderboard for a season. */
    PagedResponse<LeaderboardEntryResponse> getLeaderboard(UUID seasonId, Pageable pageable);

    /** Get the current user's personal score and breakdown. */
    PersonalScoreResponse getMyScore(UUID seasonId);

    /** Get a specific user's score (admin only). */
    PersonalScoreResponse getUserScore(UUID seasonId, UUID userId);
}
