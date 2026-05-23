package com.familyleague.controller;

import com.familyleague.dto.request.MatchPredictionRequest;
import com.familyleague.dto.response.ApiResponse;
import com.familyleague.dto.response.MatchPredictionResponse;
import com.familyleague.service.MatchPredictionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Tag(name = "Match Predictions")
@RestController
@RequestMapping("/v1/matches/{matchId}/predictions")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class MatchPredictionController {

    private final MatchPredictionService predictionService;

    @Operation(summary = "Submit a match prediction")
    @PostMapping
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<ApiResponse<MatchPredictionResponse>> submit(
            @PathVariable UUID matchId, @RequestBody MatchPredictionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Prediction submitted", predictionService.submitPrediction(matchId, request)));
    }

    @Operation(summary = "Update a match prediction")
    @PutMapping
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<ApiResponse<MatchPredictionResponse>> update(
            @PathVariable UUID matchId, @RequestBody MatchPredictionRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Prediction updated", predictionService.updatePrediction(matchId, request)));
    }

    @Operation(summary = "Get own prediction for a match")
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<MatchPredictionResponse>> getMyPrediction(@PathVariable UUID matchId) {
        return ResponseEntity.ok(ApiResponse.ok(predictionService.getMyPrediction(matchId)));
    }

    @Operation(summary = "Get all predictions for a match (post-lock only)")
    @GetMapping
    public ResponseEntity<ApiResponse<List<MatchPredictionResponse>>> getAllPredictions(@PathVariable UUID matchId) {
        return ResponseEntity.ok(ApiResponse.ok(predictionService.getAllPredictions(matchId)));
    }
}
