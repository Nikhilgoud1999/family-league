package com.familyleague.controller;

import com.familyleague.dto.request.LeaguePredictionRequest;
import com.familyleague.dto.response.ApiResponse;
import com.familyleague.dto.response.LeaguePredictionResponse;
import com.familyleague.dto.response.UserLeaguePredictionResponse;
import com.familyleague.service.LeaguePredictionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Tag(name = "League Predictions")
@RestController
@RequestMapping("/v1/seasons/{seasonId}/league-predictions")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class LeaguePredictionController {

    private final LeaguePredictionService predictionService;

    @Operation(summary = "Submit league standings predictions")
    @PostMapping
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<ApiResponse<List<LeaguePredictionResponse>>> submit(
            @PathVariable UUID seasonId, @Valid @RequestBody LeaguePredictionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Predictions submitted",
                        predictionService.submitPredictions(seasonId, request.getPredictions())));
    }

    @Operation(summary = "Update (replace) league standings predictions")
    @PutMapping
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<ApiResponse<List<LeaguePredictionResponse>>> update(
            @PathVariable UUID seasonId, @Valid @RequestBody LeaguePredictionRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Predictions updated",
                predictionService.updatePredictions(seasonId, request.getPredictions())));
    }

    @Operation(summary = "Get own league predictions")
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<List<LeaguePredictionResponse>>> getMyPredictions(@PathVariable UUID seasonId) {
        return ResponseEntity.ok(ApiResponse.ok(predictionService.getMyPredictions(seasonId)));
    }

    @Operation(summary = "Get all users' league predictions (post-lock only)")
    @GetMapping
    public ResponseEntity<ApiResponse<List<UserLeaguePredictionResponse>>> getAllPredictions(@PathVariable UUID seasonId) {
        return ResponseEntity.ok(ApiResponse.ok(predictionService.getAllPredictions(seasonId)));
    }
}
