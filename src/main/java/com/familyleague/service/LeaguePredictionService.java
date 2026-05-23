package com.familyleague.service;

import com.familyleague.dto.request.LeaguePredictionItemRequest;
import com.familyleague.dto.response.LeaguePredictionResponse;
import com.familyleague.dto.response.UserLeaguePredictionResponse;
import com.familyleague.entity.User;

import java.util.List;
import java.util.UUID;

public interface LeaguePredictionService {

    /** Submit league standings predictions for a season. */
    List<LeaguePredictionResponse> submitPredictions(UUID seasonId, List<LeaguePredictionItemRequest> items);

    /** Atomically replace existing league predictions with new ones. */
    List<LeaguePredictionResponse> updatePredictions(UUID seasonId, List<LeaguePredictionItemRequest> items);

    /** Get the current user's own predictions. */
    List<LeaguePredictionResponse> getMyPredictions(UUID seasonId);

    /** Get all users' predictions — only available after league_lock_time. */
    List<UserLeaguePredictionResponse> getAllPredictions(UUID seasonId);

    /** Users with no league prediction — used by the email scheduler. */
    List<User> getUsersWithNoLeaguePrediction(UUID seasonId);
}
