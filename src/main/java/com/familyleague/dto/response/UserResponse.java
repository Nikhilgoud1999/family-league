package com.familyleague.dto.response;

import com.familyleague.enums.Role;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
public class UserResponse {

    private UUID id;
    private String username;
    private String email;
    private String firstName;
    private String lastName;
    private String displayName;
    private String avatarUrl;
    private Role role;
    private boolean active;
    private Instant createdAt;
    private Instant updatedAt;
}
