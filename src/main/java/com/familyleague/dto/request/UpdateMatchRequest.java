package com.familyleague.dto.request;

import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
public class UpdateMatchRequest {

    private String venue;

    private Instant startTime;
}
