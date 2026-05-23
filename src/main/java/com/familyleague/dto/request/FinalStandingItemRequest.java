package com.familyleague.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
public class FinalStandingItemRequest {

    @NotNull
    private UUID teamId;

    @NotNull
    @Min(1)
    private Integer finalPosition;
}
