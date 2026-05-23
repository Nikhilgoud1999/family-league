package com.familyleague.service.impl;

import com.familyleague.dto.request.BulkEmailRequest;
import com.familyleague.dto.response.BulkEmailResponse;
import com.familyleague.entity.User;
import com.familyleague.exception.BusinessException;
import com.familyleague.repository.UserRepository;
import com.familyleague.service.BulkEmailService;
import com.familyleague.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class BulkEmailServiceImpl implements BulkEmailService {

    private final UserRepository userRepository;
    private final EmailService emailService;

    @Value("${app.email.bulk-batch-size:50}")
    private int batchSize;

    @Override
    public BulkEmailResponse sendBulkEmail(BulkEmailRequest request, User triggeredBy) {
        if (!request.isSendToAll() && (request.getRecipientUserIds() == null || request.getRecipientUserIds().isEmpty())) {
            throw new BusinessException("Either sendToAll must be true or recipientUserIds must be non-empty",
                    HttpStatus.BAD_REQUEST);
        }

        List<User> recipients = resolveRecipients(request);
        log.info("Bulk email triggered by {} to {} recipients", triggeredBy.getEmail(), recipients.size());

        int sent = 0, failed = 0;
        for (int i = 0; i < recipients.size(); i += batchSize) {
            List<User> batch = recipients.subList(i, Math.min(i + batchSize, recipients.size()));
            for (User recipient : batch) {
                try {
                    emailService.sendCustomEmail(recipient, triggeredBy, request.getSubject(), request.getBody());
                    sent++;
                } catch (Exception e) {
                    log.error("Bulk email failed for user={}: {}", recipient.getId(), e.getMessage());
                    failed++;
                }
            }
        }

        log.info("Bulk email complete: sent={}, failed={}", sent, failed);
        return BulkEmailResponse.builder()
                .totalRecipients(recipients.size())
                .sent(sent)
                .failed(failed)
                .build();
    }

    private List<User> resolveRecipients(BulkEmailRequest request) {
        if (request.isSendToAll()) {
            return userRepository.findAllByActiveTrueAndDeletedFalse();
        }
        return request.getRecipientUserIds().stream()
                .map(id -> userRepository.findByIdAndDeletedFalse(id).orElse(null))
                .filter(u -> u != null && u.isActive())
                .toList();
    }
}
