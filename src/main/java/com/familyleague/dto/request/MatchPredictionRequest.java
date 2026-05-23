package com.familyleague.dto.request;

import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
public class MatchPredictionRequest {

    private UUID predictedWinnerTeamId;

    private UUID predictedTossWinnerId;

    private UUID predictedPlayerOfMatchId;
}
