package com.familyleague.controller;

import com.familyleague.dto.response.ApiResponse;
import com.familyleague.dto.response.PlayerResponse;
import com.familyleague.dto.response.SeasonTeamResponse;
import com.familyleague.dto.response.TeamResponse;
import com.familyleague.service.PlayerService;
import com.familyleague.service.SeasonTeamService;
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

@Tag(name = "Season Teams")
@RestController
@RequestMapping("/v1/seasons/{seasonId}")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class SeasonTeamController {

    private final SeasonTeamService seasonTeamService;
    private final PlayerService playerService;

    @Operation(summary = "List teams assigned to a season")
    @GetMapping("/teams")
    public ResponseEntity<ApiResponse<List<TeamResponse>>> getTeamsInSeason(@PathVariable UUID seasonId) {
        return ResponseEntity.ok(ApiResponse.ok(seasonTeamService.getTeamsInSeason(seasonId)));
    }

    @Operation(summary = "Assign a team to a season")
    @PostMapping("/teams/{teamId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<SeasonTeamResponse>> assignTeam(
            @PathVariable UUID seasonId, @PathVariable UUID teamId) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Team assigned to season", seasonTeamService.assignTeamToSeason(seasonId, teamId)));
    }

    @Operation(summary = "Remove a team from a season")
    @DeleteMapping("/teams/{teamId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> removeTeam(
            @PathVariable UUID seasonId, @PathVariable UUID teamId) {
        seasonTeamService.removeTeamFromSeason(seasonId, teamId);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).body(ApiResponse.ok(null));
    }

    @Operation(summary = "List active players for teams in a season")
    @GetMapping("/players")
    public ResponseEntity<ApiResponse<List<PlayerResponse>>> getActivePlayersBySeason(@PathVariable UUID seasonId) {
        return ResponseEntity.ok(ApiResponse.ok(playerService.getActivePlayersBySeason(seasonId)));
    }
}
