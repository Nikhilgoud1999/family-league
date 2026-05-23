package com.familyleague.dto.request;

import com.familyleague.enums.SeasonStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SeasonStatusRequest {

    @NotNull
    private SeasonStatus status;
}
