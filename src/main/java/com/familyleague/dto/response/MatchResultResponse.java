package com.familyleague.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MatchResultResponse {

    private UUID id;
    private UUID matchId;
    private Integer matchNumber;
    private TeamSummary winnerTeam;
    private TeamSummary tossWinnerTeam;
    private PlayerSummary playerOfMatch;
    private boolean tie;
    private String publishedBy;
    private Instant publishedAt;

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
}
