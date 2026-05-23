package com.familyleague.dto.response;

import com.familyleague.enums.EmailStatus;
import com.familyleague.enums.EmailType;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
public class EmailLogResponse {
    private UUID id;
    private String recipientEmail;
    private UUID recipientUserId;
    private EmailType emailType;
    private String subject;
    private EmailStatus status;
    private String errorMessage;
    private Instant sentAt;
    private Instant createdAt;
}
