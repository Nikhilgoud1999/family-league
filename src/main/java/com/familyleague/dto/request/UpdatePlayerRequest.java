package com.familyleague.dto.request;

import com.familyleague.enums.PlayerRole;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpdatePlayerRequest {

    private Integer jerseyNumber;

    private PlayerRole playerRole;

    private String avatarUrl;

    private Boolean active;
}
