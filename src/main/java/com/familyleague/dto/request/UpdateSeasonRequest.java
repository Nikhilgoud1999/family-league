package com.familyleague.dto.request;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class UpdateSeasonRequest {

    @Size(max = 150)
    private String name;

    private String description;

    private LocalDate endDate;
}
