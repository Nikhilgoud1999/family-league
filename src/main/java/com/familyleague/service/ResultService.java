package com.familyleague.service;

import com.familyleague.dto.request.PublishResultRequest;
import com.familyleague.dto.response.MatchResultResponse;

import java.util.UUID;

public interface ResultService {

    /** Publish a match result. Triggers async scoring. */
    MatchResultResponse publishResult(UUID matchId, PublishResultRequest request);

    /** Update a result (inserts reversal rows). */
    MatchResultResponse updateResult(UUID matchId, PublishResultRequest request);

    /** Get result for a match. */
    MatchResultResponse getResult(UUID matchId);
}
