package com.familyleague.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class FinalStandingsRequest {

    @NotEmpty
    @Valid
    private List<FinalStandingItemRequest> standings;
}
