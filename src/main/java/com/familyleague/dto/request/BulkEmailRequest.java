package com.familyleague.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.List;
import java.util.UUID;

@Getter
@Setter
public class BulkEmailRequest {

    @NotBlank
    @Size(max = 500)
    private String subject;

    @NotBlank
    private String body;

    /** When true, email is sent to all active users (recipientUserIds is ignored). */
    private boolean sendToAll;

    /** Required when sendToAll is false. */
    private List<UUID> recipientUserIds;
}
