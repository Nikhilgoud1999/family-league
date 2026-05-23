package com.familyleague.controller;

import com.familyleague.dto.request.PublishResultRequest;
import com.familyleague.dto.response.ApiResponse;
import com.familyleague.dto.response.MatchResultResponse;
import com.familyleague.service.ResultService;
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

@Tag(name = "Match Results")
@RestController
@RequestMapping("/v1/matches/{matchId}/results")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class ResultController {

    private final ResultService resultService;

    @Operation(summary = "Publish a match result")
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<MatchResultResponse>> publishResult(
            @PathVariable UUID matchId,
            @Valid @RequestBody PublishResultRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Result published", resultService.publishResult(matchId, request)));
    }

    @Operation(summary = "Update a match result")
    @PutMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<MatchResultResponse>> updateResult(
            @PathVariable UUID matchId,
            @Valid @RequestBody PublishResultRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Result updated", resultService.updateResult(matchId, request)));
    }

    @Operation(summary = "Get result for a match")
    @GetMapping
    public ResponseEntity<ApiResponse<MatchResultResponse>> getResult(@PathVariable UUID matchId) {
        return ResponseEntity.ok(ApiResponse.ok(resultService.getResult(matchId)));
    }
}
