package com.familyleague.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
public class TeamResponse {

    private UUID id;
    private String name;
    private String shortName;
    private String logoUrl;
    private Instant createdAt;
    private Instant updatedAt;
}
