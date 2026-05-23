package com.familyleague.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.util.UUID;

@Getter
@Builder
public class SeasonTeamResponse {

    private UUID seasonId;
    private UUID teamId;
    private String teamName;
    private String shortName;
    private String logoUrl;
}
