package com.familyleague.dto.request;

import com.familyleague.enums.PlayerRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreatePlayerRequest {

    @NotBlank
    @Size(max = 150)
    private String name;

    private Integer jerseyNumber;

    private PlayerRole playerRole;

    private String avatarUrl;
}
