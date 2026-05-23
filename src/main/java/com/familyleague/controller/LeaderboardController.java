package com.familyleague.controller;

import com.familyleague.dto.response.ApiResponse;
import com.familyleague.dto.response.LeaderboardEntryResponse;
import com.familyleague.dto.response.PagedResponse;
import com.familyleague.dto.response.PersonalScoreResponse;
import com.familyleague.service.LeaderboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Tag(name = "Leaderboard")
@RestController
@RequestMapping("/v1/seasons/{seasonId}")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class LeaderboardController {

    private final LeaderboardService leaderboardService;

    @Operation(summary = "Get leaderboard for a season")
    @GetMapping("/leaderboard")
    public ResponseEntity<ApiResponse<PagedResponse<LeaderboardEntryResponse>>> getLeaderboard(
            @PathVariable UUID seasonId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(
                leaderboardService.getLeaderboard(seasonId, PageRequest.of(page, size, Sort.by("rank").ascending()))));
    }

    @Operation(summary = "Get your own score for a season")
    @GetMapping("/scores/me")
    public ResponseEntity<ApiResponse<PersonalScoreResponse>> getMyScore(@PathVariable UUID seasonId) {
        return ResponseEntity.ok(ApiResponse.ok(leaderboardService.getMyScore(seasonId)));
    }

    @Operation(summary = "Get a specific user's score for a season")
    @GetMapping("/scores/{userId}")
    public ResponseEntity<ApiResponse<PersonalScoreResponse>> getUserScore(
            @PathVariable UUID seasonId,
            @PathVariable UUID userId) {
        return ResponseEntity.ok(ApiResponse.ok(leaderboardService.getUserScore(seasonId, userId)));
    }
}
