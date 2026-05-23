package com.familyleague.controller;

import com.familyleague.dto.request.CreateLeagueRequest;
import com.familyleague.dto.request.UpdateLeagueRequest;
import com.familyleague.dto.response.ApiResponse;
import com.familyleague.dto.response.LeagueResponse;
import com.familyleague.dto.response.PagedResponse;
import com.familyleague.service.LeagueService;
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

@Tag(name = "Leagues")
@RestController
@RequestMapping("/v1/leagues")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class LeagueController {

    private final LeagueService leagueService;

    @Operation(summary = "List all leagues with pagination and search")
    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<LeagueResponse>>> getAllLeagues(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir,
            @RequestParam(required = false) String search) {
        Sort sort = sortDir.equalsIgnoreCase("asc") ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        PagedResponse<LeagueResponse> result = leagueService.getAllLeagues(PageRequest.of(page, size, sort), search);
        return ResponseEntity.ok(ApiResponse.ok(result));
    }

    @Operation(summary = "Create a new league")
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<LeagueResponse>> createLeague(@Valid @RequestBody CreateLeagueRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("League created", leagueService.createLeague(request)));
    }

    @Operation(summary = "Get league by ID")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<LeagueResponse>> getLeague(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(leagueService.getLeagueById(id)));
    }

    @Operation(summary = "Update a league")
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<LeagueResponse>> updateLeague(
            @PathVariable UUID id, @Valid @RequestBody UpdateLeagueRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("League updated", leagueService.updateLeague(id, request)));
    }

    @Operation(summary = "Soft-delete a league")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteLeague(@PathVariable UUID id) {
        leagueService.deleteLeague(id);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).body(ApiResponse.ok(null));
    }
}
