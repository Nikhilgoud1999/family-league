package com.familyleague.dto.response;

import com.familyleague.enums.PlayerRole;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
public class PlayerResponse {

    private UUID id;
    private UUID teamId;
    private String teamName;
    private String name;
    private Integer jerseyNumber;
    private PlayerRole playerRole;
    private String avatarUrl;
    private boolean active;
    private Instant createdAt;
    private Instant updatedAt;
}
