package com.familyleague.service;

import com.familyleague.dto.request.BulkEmailRequest;
import com.familyleague.dto.response.BulkEmailResponse;
import com.familyleague.entity.User;

public interface BulkEmailService {

    /** Send a bulk email according to request parameters. Partial failures do not abort the batch. */
    BulkEmailResponse sendBulkEmail(BulkEmailRequest request, User triggeredBy);
}
