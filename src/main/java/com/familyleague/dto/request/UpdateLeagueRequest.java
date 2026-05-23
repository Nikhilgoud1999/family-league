package com.familyleague.dto.request;

import com.familyleague.enums.LeagueStatus;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpdateLeagueRequest {

    @Size(max = 50)
    private String sport;

    private String description;

    private LeagueStatus status;
}
