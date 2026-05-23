package com.familyleague.dto.response;

import com.familyleague.enums.SeasonStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Getter
@Builder
public class SeasonResponse {

    private UUID id;
    private UUID leagueId;
    private String leagueName;
    private String name;
    private String description;
    private SeasonStatus status;
    private LocalDate startDate;
    private LocalDate endDate;
    private Instant leagueLockTime;
    private Instant createdAt;
    private String createdBy;
    private Instant updatedAt;
}
