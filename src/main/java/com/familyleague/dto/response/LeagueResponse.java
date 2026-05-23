package com.familyleague.dto.response;

import com.familyleague.enums.LeagueStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
public class LeagueResponse {

    private UUID id;
    private String name;
    private String description;
    private String sport;
    private LeagueStatus status;
    private Instant createdAt;
    private String createdBy;
    private Instant updatedAt;
}
