package com.familyleague.controller;

import com.familyleague.dto.request.CreateMatchRequest;
import com.familyleague.dto.request.MatchStatusRequest;
import com.familyleague.dto.request.UpdateMatchRequest;
import com.familyleague.dto.response.ApiResponse;
import com.familyleague.dto.response.MatchResponse;
import com.familyleague.dto.response.PagedResponse;
import com.familyleague.service.MatchService;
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

@Tag(name = "Matches")
@RestController
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class MatchController {

    private final MatchService matchService;

    @Operation(summary = "List matches for a season")
    @GetMapping("/v1/seasons/{seasonId}/matches")
    public ResponseEntity<ApiResponse<PagedResponse<MatchResponse>>> getMatchesBySeason(
            @PathVariable UUID seasonId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "startTime") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir) {
        Sort sort = sortDir.equalsIgnoreCase("asc") ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        return ResponseEntity.ok(ApiResponse.ok(matchService.getMatchesBySeason(seasonId, PageRequest.of(page, size, sort))));
    }

    @Operation(summary = "Create a match in a season")
    @PostMapping("/v1/seasons/{seasonId}/matches")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<MatchResponse>> createMatch(
            @PathVariable UUID seasonId, @Valid @RequestBody CreateMatchRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Match created", matchService.createMatch(seasonId, request)));
    }

    @Operation(summary = "Get match by ID")
    @GetMapping("/v1/matches/{id}")
    public ResponseEntity<ApiResponse<MatchResponse>> getMatch(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(matchService.getMatchById(id)));
    }

    @Operation(summary = "Update match details")
    @PutMapping("/v1/matches/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<MatchResponse>> updateMatch(
            @PathVariable UUID id, @Valid @RequestBody UpdateMatchRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Match updated", matchService.updateMatch(id, request)));
    }

    @Operation(summary = "Update match status")
    @PatchMapping("/v1/matches/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<MatchResponse>> updateMatchStatus(
            @PathVariable UUID id, @Valid @RequestBody MatchStatusRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Status updated", matchService.updateMatchStatus(id, request.getStatus())));
    }

    @Operation(summary = "Soft-delete a match")
    @DeleteMapping("/v1/matches/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteMatch(@PathVariable UUID id) {
        matchService.deleteMatch(id);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).body(ApiResponse.ok(null));
    }
}
