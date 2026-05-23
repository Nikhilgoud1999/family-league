package com.familyleague.service.impl;

import com.familyleague.dto.response.EmailLogResponse;
import com.familyleague.dto.response.PagedResponse;
import com.familyleague.entity.EmailLog;
import com.familyleague.entity.Match;
import com.familyleague.entity.User;
import com.familyleague.enums.EmailStatus;
import com.familyleague.enums.EmailType;
import com.familyleague.repository.EmailLogRepository;
import com.familyleague.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Pageable;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EmailServiceImpl implements EmailService {

    private final EmailLogRepository emailLogRepository;
    private final JavaMailSender mailSender;

    @Value("${app.admin.email:admin@familyleague.com}")
    private String adminEmail;

    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;

    @Override
    public void sendWelcomeEmail(User user) {
        String subject = "Welcome to Family League!";
        String body = "Hi " + user.getUsername() + ",\n\nWelcome to Family League! Start predicting matches and climbing the leaderboard.\n\n" + baseUrl;
        sendEmail(user, null, EmailType.WELCOME, subject, body);
    }

    @Override
    public void sendMatchReminderEmail(User user, Match match) {
        String subject = "Prediction reminder: Match " + match.getMatchNumber() + " locks soon!";
        String body = "Hi " + user.getUsername() + ",\n\nMatch " + match.getMatchNumber()
                + " prediction window closes at " + match.getLockTime() + ". Submit your prediction now!\n\n" + baseUrl;
        sendEmail(user, null, EmailType.MATCH_REMINDER, subject, body);
    }

    @Override
    public void sendLeagueLockEmail(User user, UUID seasonId, String seasonName) {
        String subject = "League predictions locked for " + seasonName;
        String body = "Hi " + user.getUsername() + ",\n\nThe league prediction window for season '" + seasonName
                + "' has closed. Check your standings at:\n" + baseUrl;
        sendEmail(user, null, EmailType.LEAGUE_LOCKED, subject, body);
    }

    @Override
    public void sendResultPublishedEmail(User user, String matchDescription) {
        String subject = "Result published: " + matchDescription;
        String body = "Hi " + user.getUsername() + ",\n\nThe result for " + matchDescription
                + " has been published. Check how your predictions scored!\n\n" + baseUrl;
        sendEmail(user, null, EmailType.RESULT_PUBLISHED, subject, body);
    }

    @Override
    public void sendLeaderboardUpdatedEmail(User user, String seasonName) {
        String subject = "Leaderboard updated for " + seasonName;
        String body = "Hi " + user.getUsername() + ",\n\nThe leaderboard for '" + seasonName
                + "' has been updated. See your rank at:\n" + baseUrl;
        sendEmail(user, null, EmailType.LEADERBOARD_UPDATED, subject, body);
    }

    @Override
    public EmailLogResponse sendCustomEmail(User recipient, User triggeredBy, String subject, String body) {
        EmailLog log = sendEmail(recipient, triggeredBy, EmailType.BULK_CUSTOM, subject, body);
        return toResponse(log);
    }

    @Override
    public PagedResponse<EmailLogResponse> getEmailLogs(Pageable pageable) {
        return PagedResponse.of(
                emailLogRepository.findAllByDeletedFalseOrderByCreatedAtDesc(pageable)
                        .map(this::toResponse));
    }

    private EmailLog sendEmail(User recipient, User triggeredBy, EmailType type, String subject, String body) {
        EmailLog emailLog = EmailLog.builder()
                .recipientEmail(recipient.getEmail())
                .recipientUser(recipient)
                .emailType(type)
                .subject(subject)
                .body(body)
                .triggeredBy(triggeredBy)
                .status(EmailStatus.PENDING)
                .build();
        emailLog = emailLogRepository.save(emailLog);

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(recipient.getEmail());
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);

            emailLog.setStatus(EmailStatus.SENT);
            emailLog.setSentAt(Instant.now());
        } catch (Exception e) {
            log.error("Failed to send email type={} to={}: {}", type, recipient.getEmail(), e.getMessage());
            emailLog.setStatus(EmailStatus.FAILED);
            emailLog.setErrorMessage(e.getMessage());
        }

        return emailLogRepository.save(emailLog);
    }

    private EmailLogResponse toResponse(EmailLog e) {
        return EmailLogResponse.builder()
                .id(e.getId())
                .recipientEmail(e.getRecipientEmail())
                .recipientUserId(e.getRecipientUser() != null ? e.getRecipientUser().getId() : null)
                .emailType(e.getEmailType())
                .subject(e.getSubject())
                .status(e.getStatus())
                .errorMessage(e.getErrorMessage())
                .sentAt(e.getSentAt())
                .createdAt(e.getCreatedAt())
                .build();
    }
}
