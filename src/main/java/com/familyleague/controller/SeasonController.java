package com.familyleague.controller;

import com.familyleague.dto.request.CreateSeasonRequest;
import com.familyleague.dto.request.FinalStandingsRequest;
import com.familyleague.dto.request.SeasonStatusRequest;
import com.familyleague.dto.request.UpdateSeasonRequest;
import com.familyleague.dto.response.ApiResponse;
import com.familyleague.dto.response.PagedResponse;
import com.familyleague.dto.response.SeasonResponse;
import com.familyleague.enums.SeasonStatus;
import com.familyleague.service.ScoringService;
import com.familyleague.service.SeasonService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Tag(name = "Seasons")
@RestController
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class SeasonController {

    private final SeasonService seasonService;
    private final ScoringService scoringService;

    @Operation(summary = "List seasons for a league")
    @GetMapping("/v1/leagues/{leagueId}/seasons")
    public ResponseEntity<ApiResponse<PagedResponse<SeasonResponse>>> getSeasonsByLeague(
            @PathVariable UUID leagueId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "startDate") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir) {
        Sort sort = sortDir.equalsIgnoreCase("asc") ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        return ResponseEntity.ok(ApiResponse.ok(
                seasonService.getSeasonsByLeague(leagueId, PageRequest.of(page, size, sort))));
    }

    @Operation(summary = "Create a season under a league")
    @PostMapping("/v1/leagues/{leagueId}/seasons")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<SeasonResponse>> createSeason(
            @PathVariable UUID leagueId, @Valid @RequestBody CreateSeasonRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Season created", seasonService.createSeason(leagueId, request)));
    }

    @Operation(summary = "Get season by ID")
    @GetMapping("/v1/seasons/{id}")
    public ResponseEntity<ApiResponse<SeasonResponse>> getSeason(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(seasonService.getSeasonById(id)));
    }

    @Operation(summary = "Update season metadata")
    @PutMapping("/v1/seasons/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<SeasonResponse>> updateSeason(
            @PathVariable UUID id, @Valid @RequestBody UpdateSeasonRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Season updated", seasonService.updateSeason(id, request)));
    }

    @Operation(summary = "Transition season status")
    @PatchMapping("/v1/seasons/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<SeasonResponse>> transitionStatus(
            @PathVariable UUID id, @Valid @RequestBody SeasonStatusRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Status updated",
                seasonService.transitionStatus(id, request.getStatus())));
    }

    @Operation(summary = "Soft-delete a season")
    @DeleteMapping("/v1/seasons/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteSeason(@PathVariable UUID id) {
        seasonService.deleteSeason(id);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).body(ApiResponse.ok(null));
    }

    @Operation(summary = "Close a season with final team standings — triggers league scoring")
    @PostMapping("/v1/seasons/{id}/close")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<SeasonResponse>> closeSeason(
            @PathVariable UUID id, @Valid @RequestBody FinalStandingsRequest request) {
        SeasonResponse season = seasonService.transitionStatus(id, SeasonStatus.CLOSED);
        scoringService.calculateLeagueScores(id, request.getStandings());
        return ResponseEntity.ok(ApiResponse.ok("Season closed and league scoring triggered", season));
    }
}
