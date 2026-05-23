package com.familyleague.service;

import com.familyleague.dto.request.BulkEmailRequest;
import com.familyleague.dto.response.BulkEmailResponse;
import com.familyleague.entity.User;
import com.familyleague.exception.BusinessException;
import com.familyleague.repository.UserRepository;
import com.familyleague.service.impl.BulkEmailServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BulkEmailServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private EmailService emailService;

    @InjectMocks
    private BulkEmailServiceImpl bulkEmailService;

    private User admin;
    private User recipient1;
    private User recipient2;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(bulkEmailService, "batchSize", 50);

        admin = new User();
        admin.setId(UUID.randomUUID());
        admin.setEmail("admin@test.com");

        recipient1 = new User();
        recipient1.setId(UUID.randomUUID());
        recipient1.setEmail("user1@test.com");
        recipient1.setActive(true);

        recipient2 = new User();
        recipient2.setId(UUID.randomUUID());
        recipient2.setEmail("user2@test.com");
        recipient2.setActive(true);
    }

    @Test
    void sendBulkEmail_sendToAll_returnsCorrectCounts() {
        BulkEmailRequest request = new BulkEmailRequest();
        request.setSubject("Test subject");
        request.setBody("Test body");
        request.setSendToAll(true);

        when(userRepository.findAllByActiveTrueAndDeletedFalse()).thenReturn(List.of(recipient1, recipient2));
        when(emailService.sendCustomEmail(any(), any(), any(), any())).thenReturn(null);

        BulkEmailResponse response = bulkEmailService.sendBulkEmail(request, admin);

        assertThat(response.getTotalRecipients()).isEqualTo(2);
        assertThat(response.getSent()).isEqualTo(2);
        assertThat(response.getFailed()).isEqualTo(0);
    }

    @Test
    void sendBulkEmail_specificRecipients_onlySendsToThem() {
        BulkEmailRequest request = new BulkEmailRequest();
        request.setSubject("Test");
        request.setBody("Body");
        request.setSendToAll(false);
        request.setRecipientUserIds(List.of(recipient1.getId()));

        when(userRepository.findByIdAndDeletedFalse(recipient1.getId())).thenReturn(Optional.of(recipient1));
        when(emailService.sendCustomEmail(any(), any(), any(), any())).thenReturn(null);

        BulkEmailResponse response = bulkEmailService.sendBulkEmail(request, admin);

        assertThat(response.getTotalRecipients()).isEqualTo(1);
        assertThat(response.getSent()).isEqualTo(1);
    }

    @Test
    void sendBulkEmail_countsFailures_withoutAborting() {
        BulkEmailRequest request = new BulkEmailRequest();
        request.setSubject("Test");
        request.setBody("Body");
        request.setSendToAll(true);

        when(userRepository.findAllByActiveTrueAndDeletedFalse()).thenReturn(List.of(recipient1, recipient2));
        when(emailService.sendCustomEmail(eq(recipient1), any(), any(), any()))
                .thenThrow(new RuntimeException("SMTP failure"));
        when(emailService.sendCustomEmail(eq(recipient2), any(), any(), any())).thenReturn(null);

        BulkEmailResponse response = bulkEmailService.sendBulkEmail(request, admin);

        assertThat(response.getFailed()).isEqualTo(1);
        assertThat(response.getSent()).isEqualTo(1);
    }

    @Test
    void sendBulkEmail_rejectsWhenNoRecipientsSpecified() {
        BulkEmailRequest request = new BulkEmailRequest();
        request.setSubject("Test");
        request.setBody("Body");
        request.setSendToAll(false);

        assertThatThrownBy(() -> bulkEmailService.sendBulkEmail(request, admin))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("sendToAll");
    }
}
