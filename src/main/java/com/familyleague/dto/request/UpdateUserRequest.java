package com.familyleague.dto.request;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdateUserRequest {

    @Size(max = 100)
    private String firstName;

    @Size(max = 100)
    private String lastName;

    private String avatarUrl;

    /** Null means "no change". Only ADMIN may flip this. */
    private Boolean active;
}
