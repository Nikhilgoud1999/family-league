package com.familyleague.controller;

import com.familyleague.dto.request.BulkEmailRequest;
import com.familyleague.dto.response.ApiResponse;
import com.familyleague.dto.response.BulkEmailResponse;
import com.familyleague.dto.response.EmailLogResponse;
import com.familyleague.dto.response.PagedResponse;
import com.familyleague.entity.User;
import com.familyleague.exception.ResourceNotFoundException;
import com.familyleague.repository.UserRepository;
import com.familyleague.service.BulkEmailService;
import com.familyleague.service.EmailService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Admin - Email")
@RestController
@RequestMapping("/v1/admin/emails")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@PreAuthorize("hasRole('ADMIN')")
public class AdminEmailController {

    private final EmailService emailService;
    private final BulkEmailService bulkEmailService;
    private final UserRepository userRepository;

    @Operation(summary = "List all email logs")
    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<EmailLogResponse>>> getEmailLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(
                emailService.getEmailLogs(PageRequest.of(page, size, Sort.by("createdAt").descending()))));
    }

    @Operation(summary = "Send bulk email to users")
    @PostMapping("/bulk")
    public ResponseEntity<ApiResponse<BulkEmailResponse>> sendBulkEmail(
            @Valid @RequestBody BulkEmailRequest request) {
        String adminEmail = SecurityContextHolder.getContext().getAuthentication().getName();
        User admin = userRepository.findByEmailAndDeletedFalse(adminEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Admin user not found"));
        BulkEmailResponse response = bulkEmailService.sendBulkEmail(request, admin);
        return ResponseEntity.ok(ApiResponse.ok("Bulk email dispatched", response));
    }
}
