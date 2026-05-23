package com.familyleague.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
public class LeaderboardEntryResponse {

    private Integer rank;
    private UUID userId;
    private String username;
    private String avatarUrl;
    private int totalPoints;
    private Instant lastCalculatedAt;
}
