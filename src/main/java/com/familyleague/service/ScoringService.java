package com.familyleague.service;

import java.util.List;
import java.util.UUID;

import com.familyleague.dto.request.FinalStandingItemRequest;

public interface ScoringService {

    /** Async: calculate match prediction scores after a result is published. */
    void calculateMatchScores(UUID matchResultId);

    /** Calculate league prediction scores when a season is closed. */
    void calculateLeagueScores(UUID seasonId, List<FinalStandingItemRequest> finalStandings);
}
