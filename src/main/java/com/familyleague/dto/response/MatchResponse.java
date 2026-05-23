package com.familyleague.dto.response;

import com.familyleague.enums.MatchStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
public class MatchResponse {

    private UUID id;
    private UUID seasonId;
    private String seasonName;
    private TeamSummary homeTeam;
    private TeamSummary awayTeam;
    private Integer matchNumber;
    private String venue;
    private Instant startTime;
    private Instant lockTime;
    private MatchStatus status;
    private boolean predictionOpen;
    private Instant createdAt;

    @Getter
    @Builder
    public static class TeamSummary {
        private UUID id;
        private String name;
        private String shortName;
    }
}
