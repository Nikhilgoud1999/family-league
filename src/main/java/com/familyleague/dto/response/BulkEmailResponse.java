package com.familyleague.dto.response;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class BulkEmailResponse {
    private int totalRecipients;
    private int sent;
    private int failed;
}
