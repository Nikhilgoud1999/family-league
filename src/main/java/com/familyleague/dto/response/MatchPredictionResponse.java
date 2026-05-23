package com.familyleague.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MatchPredictionResponse {

    private UUID id;
    private UUID matchId;
    private UUID userId;
    private String username;
    private TeamSummary predictedWinnerTeam;
    private TeamSummary predictedTossWinner;
    private PlayerSummary predictedPlayerOfMatch;
    private boolean locked;
    private Correctness correctness;
    private Instant submittedAt;

    @Getter
    @Builder
    public static class TeamSummary {
        private UUID id;
        private String name;
        private String shortName;
    }

    @Getter
    @Builder
    public static class PlayerSummary {
        private UUID id;
        private String name;
    }

    @Getter
    @Builder
    @JsonInclude(JsonInclude.Include.ALWAYS)
    public static class Correctness {
        private Boolean winnerCorrect;
        private Boolean tossCorrect;
        private Boolean playerCorrect;
    }
}
