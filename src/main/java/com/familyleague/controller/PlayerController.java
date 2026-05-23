package com.familyleague.controller;

import com.familyleague.dto.request.UpdatePlayerRequest;
import com.familyleague.dto.response.ApiResponse;
import com.familyleague.dto.response.PlayerResponse;
import com.familyleague.service.PlayerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Tag(name = "Players")
@RestController
@RequestMapping("/v1/players")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class PlayerController {

    private final PlayerService playerService;

    @Operation(summary = "Get player by ID")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<PlayerResponse>> getPlayer(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(playerService.getPlayerById(id)));
    }

    @Operation(summary = "Update player")
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PlayerResponse>> updatePlayer(
            @PathVariable UUID id, @Valid @RequestBody UpdatePlayerRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Player updated", playerService.updatePlayer(id, request)));
    }

    @Operation(summary = "Soft-delete a player")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deletePlayer(@PathVariable UUID id) {
        playerService.deletePlayer(id);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).body(ApiResponse.ok(null));
    }
}
