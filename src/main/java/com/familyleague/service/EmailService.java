package com.familyleague.service;

import com.familyleague.dto.response.EmailLogResponse;
import com.familyleague.dto.response.PagedResponse;
import com.familyleague.entity.Match;
import com.familyleague.entity.User;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface EmailService {

    /** Send a welcome email when a user registers. */
    void sendWelcomeEmail(User user);

    /** Notify a user that their match prediction window is about to close. */
    void sendMatchReminderEmail(User user, Match match);

    /** Notify a user that the league prediction window has closed for a season. */
    void sendLeagueLockEmail(User user, UUID seasonId, String seasonName);

    /** Notify a user that a match result was published. */
    void sendResultPublishedEmail(User user, String matchDescription);

    /** Notify a user that the leaderboard has been updated. */
    void sendLeaderboardUpdatedEmail(User user, String seasonName);

    /** Send an arbitrary email with custom subject and body. Returns the log entry. */
    EmailLogResponse sendCustomEmail(User recipient, User triggeredBy, String subject, String body);

    /** Get paginated email log for admin view. */
    PagedResponse<EmailLogResponse> getEmailLogs(Pageable pageable);
}
