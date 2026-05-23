package com.familyleague.service;

import com.familyleague.dto.request.MatchPredictionRequest;
import com.familyleague.dto.response.MatchPredictionResponse;
import com.familyleague.entity.User;

import java.util.List;
import java.util.UUID;

public interface MatchPredictionService {

    /** Submit a new prediction for a match. Throws 409 if window is closed or duplicate. */
    MatchPredictionResponse submitPrediction(UUID matchId, MatchPredictionRequest request);

    /** Update an existing prediction. Throws 409 if window is closed. */
    MatchPredictionResponse updatePrediction(UUID matchId, MatchPredictionRequest request);

    /** Get the current user's own prediction for a match. */
    MatchPredictionResponse getMyPrediction(UUID matchId);

    /** Get all predictions for a match — only available after lock_time has passed. */
    List<MatchPredictionResponse> getAllPredictions(UUID matchId);

    /** Users who have not predicted for a match — used by the email scheduler. */
    List<User> getUsersWithNoPrediction(UUID matchId);
}
