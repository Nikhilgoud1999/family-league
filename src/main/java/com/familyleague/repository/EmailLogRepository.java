package com.familyleague.repository;

import com.familyleague.entity.EmailLog;
import com.familyleague.enums.EmailStatus;
import com.familyleague.enums.EmailType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface EmailLogRepository extends JpaRepository<EmailLog, UUID> {

    Page<EmailLog> findAllByDeletedFalseOrderByCreatedAtDesc(Pageable pageable);

    Page<EmailLog> findAllByRecipientUserIdAndDeletedFalseOrderByCreatedAtDesc(UUID userId, Pageable pageable);

    Page<EmailLog> findAllByEmailTypeAndDeletedFalseOrderByCreatedAtDesc(EmailType type, Pageable pageable);

    Page<EmailLog> findAllByStatusAndDeletedFalseOrderByCreatedAtDesc(EmailStatus status, Pageable pageable);
}
