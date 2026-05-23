package com.familyleague.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
public class PublishResultRequest {

    private UUID winnerTeamId;

    @NotNull
    private UUID tossWinnerTeamId;

    private UUID playerOfMatchId;

    @NotNull
    private Boolean tie;
}
