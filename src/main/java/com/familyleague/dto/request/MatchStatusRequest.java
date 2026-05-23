package com.familyleague.dto.request;

import com.familyleague.enums.MatchStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class MatchStatusRequest {

    @NotNull
    private MatchStatus status;
}
