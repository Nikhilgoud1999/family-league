package com.familyleague.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.util.List;
import java.util.UUID;

@Getter
@Builder
public class UserLeaguePredictionResponse {

    private UUID userId;
    private String username;
    private List<LeaguePredictionResponse> predictions;
}
