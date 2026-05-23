package com.familyleague.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class LeaguePredictionResponse {

    private UUID id;
    private UUID seasonId;
    private TeamSummary team;
    private Integer predictedPosition;
    private boolean locked;
    private Instant submittedAt;

    @Getter
    @Builder
    public static class TeamSummary {
        private UUID id;
        private String name;
        private String shortName;
    }
}
