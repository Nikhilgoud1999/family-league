package com.familyleague.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Getter
@Builder
public class PersonalScoreResponse {

    private UUID userId;
    private UUID seasonId;
    private String seasonName;
    private int totalPoints;
    private Integer rank;
    private Instant lastCalculatedAt;
    private List<ScoreBreakdownDto> breakdown;

    @Getter
    @Builder
    public static class ScoreBreakdownDto {
        private UUID matchResultId;
        private int pointsEarned;
        private String predictionType;
    }
}
