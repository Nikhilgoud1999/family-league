package com.familyleague.service;

import com.familyleague.entity.EmailLog;
import com.familyleague.entity.User;
import com.familyleague.enums.EmailStatus;
import com.familyleague.enums.EmailType;
import com.familyleague.repository.EmailLogRepository;
import com.familyleague.service.impl.EmailServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmailServiceTest {

    @Mock private EmailLogRepository emailLogRepository;
    @Mock private JavaMailSender mailSender;

    @InjectMocks
    private EmailServiceImpl emailService;

    private User user;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(UUID.randomUUID());
        user.setUsername("testuser");
        user.setEmail("test@test.com");

        when(emailLogRepository.save(any(EmailLog.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void sendWelcomeEmail_savesLogAndSendsMessage() {
        emailService.sendWelcomeEmail(user);

        ArgumentCaptor<SimpleMailMessage> msgCaptor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(msgCaptor.capture());
        assertThat(msgCaptor.getValue().getTo()).contains("test@test.com");

        ArgumentCaptor<EmailLog> logCaptor = ArgumentCaptor.forClass(EmailLog.class);
        verify(emailLogRepository, atLeast(2)).save(logCaptor.capture());
        EmailLog sentLog = logCaptor.getAllValues().stream()
                .filter(l -> l.getStatus() == EmailStatus.SENT).findFirst().orElseThrow();
        assertThat(sentLog.getEmailType()).isEqualTo(EmailType.WELCOME);
    }

    @Test
    void sendWelcomeEmail_marksFailedOnException() {
        doThrow(new RuntimeException("SMTP down")).when(mailSender).send(any(SimpleMailMessage.class));

        emailService.sendWelcomeEmail(user);

        ArgumentCaptor<EmailLog> logCaptor = ArgumentCaptor.forClass(EmailLog.class);
        verify(emailLogRepository, atLeast(2)).save(logCaptor.capture());
        EmailLog failedLog = logCaptor.getAllValues().stream()
                .filter(l -> l.getStatus() == EmailStatus.FAILED).findFirst().orElseThrow();
        assertThat(failedLog.getErrorMessage()).contains("SMTP down");
    }

    @Test
    void sendWelcomeEmail_doesNotThrow_onMailFailure() {
        doThrow(new RuntimeException("connection refused")).when(mailSender).send(any(SimpleMailMessage.class));

        org.junit.jupiter.api.Assertions.assertDoesNotThrow(() -> emailService.sendWelcomeEmail(user));
    }
}
