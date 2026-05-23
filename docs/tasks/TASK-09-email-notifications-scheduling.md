# TASK-09 — Email Notifications & Scheduling
**Status:** ⬜ Not Started  
**Sprint:** 6  
**Depends On:** TASK-08 (Results & Scoring)  
**Blocks:** TASK-10 (Admin Bulk Communication — shares email infrastructure)

---

## Overview

Implement all system-triggered email notifications: welcome email on registration, match prediction reminders for users who haven't predicted before the window closes, league lock notifications, result-update alerts to admin, and leaderboard-updated alerts to admin. All emails — whether sent, pending, or failed — are persisted in `email_logs`. Scheduled tasks use Spring `@Scheduled` with configurable cron expressions.

---

## User Stories Covered

| Story | Description |
|-------|-------------|
| US-8.1 | System sends match reminder email to users who haven't predicted |
| US-8.2 | System sends league locked notification to all users |
| US-8.3 | System sends result update alert to admin |
| US-8.4 | System sends leaderboard updated alert to admin |
| US-8.5 | Welcome email sent on user registration |
| US-8.6 (partial) | Admin views email logs |

---

## Business Rules Applied

- Requirement: "Users must get emails to indicate prior to match closure if one hasn't opted the predictions"
- Requirement: "Admin must get email alerts for Results updation"
- Requirement: "Leader board calculations needs to be performed in async mode and informed to admin via email"
- Requirement: "All the emails must be available in data store (When, to whom, for what, timestamp, status and so on)"
- Requirement: "Time driven notifications must be through scheduling"
- Requirement: "Configurability to the max" — cron expressions and batch size configurable via env
- **NFR-06** — All email attempts persisted whether success or failure
- **BR-07** — email_logs soft-delete + full audit

---

## Database Changes

### Migration: `V7__email_logs.sql`

```sql
-- ─── Email Logs ────────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS email_logs (
    id                  UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    recipient_user_id   UUID         REFERENCES users(id),   -- nullable for external recipients
    recipient_email     VARCHAR(255) NOT NULL,               -- denormalised for durability
    subject             VARCHAR(500) NOT NULL,
    body                TEXT         NOT NULL,
    email_type          VARCHAR(50)  NOT NULL,
    status              VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    scheduled_at        TIMESTAMPTZ,
    sent_at             TIMESTAMPTZ,
    error_message       TEXT,
    triggered_by        UUID         REFERENCES users(id),   -- null = system, UUID = admin bulk
    is_deleted          BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    created_by          VARCHAR(255),
    updated_at          TIMESTAMPTZ,
    updated_by          VARCHAR(255),
    version             BIGINT       NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_email_logs_recipient_user_id
    ON email_logs (recipient_user_id) WHERE is_deleted = FALSE;
CREATE INDEX IF NOT EXISTS idx_email_logs_pending
    ON email_logs (status, scheduled_at) WHERE status = 'PENDING';
CREATE INDEX IF NOT EXISTS idx_email_logs_email_type
    ON email_logs (email_type);
CREATE INDEX IF NOT EXISTS idx_email_logs_status
    ON email_logs (status) WHERE is_deleted = FALSE;
```

---

## Entity

### `EmailLog.java`
```java
@Entity
@Table(name = "email_logs")
public class EmailLog extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recipient_user_id")
    private User recipientUser;  // nullable

    @Column(name = "recipient_email", nullable = false, length = 255)
    private String recipientEmail;  // denormalised — preserved even if user is deleted

    @Column(nullable = false, length = 500)
    private String subject;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String body;

    @Enumerated(EnumType.STRING)
    @Column(name = "email_type", nullable = false, length = 50)
    private EmailType emailType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EmailStatus status = EmailStatus.PENDING;

    @Column(name = "scheduled_at")
    private Instant scheduledAt;

    @Column(name = "sent_at")
    private Instant sentAt;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "triggered_by")
    private User triggeredBy;  // null = system; admin user = bulk send
}
```

---

## Enums

### `EmailType.java`
```java
public enum EmailType {
    WELCOME,
    MATCH_REMINDER,
    LEAGUE_LOCKED,
    RESULT_UPDATE,
    LEADERBOARD_UPDATED,
    BULK_COMMUNICATION
}
```

### `EmailStatus.java`
```java
public enum EmailStatus {
    PENDING,
    SENT,
    FAILED
}
```

---

## Repository

### `EmailLogRepository.java`
```java
public interface EmailLogRepository extends JpaRepository<EmailLog, UUID> {
    Page<EmailLog> findAllByIsDeletedFalse(Pageable pageable);
    Page<EmailLog> findAllByEmailTypeAndIsDeletedFalse(EmailType type, Pageable pageable);
    Page<EmailLog> findAllByStatusAndIsDeletedFalse(EmailStatus status, Pageable pageable);
    Page<EmailLog> findAllByRecipientUserIdAndIsDeletedFalse(UUID userId, Pageable pageable);
    // pending emails ready to send (for retry scheduler)
    List<EmailLog> findAllByStatusOrderByScheduledAtAsc(EmailStatus status, Pageable pageable);
}
```

---

## Services

### `EmailService.java` (Interface)
```java
public interface EmailService {
    void sendWelcomeEmail(User user);
    void sendMatchReminder(User user, Match match);
    void sendLeagueLockedNotification(User user, Season season);
    void sendResultUpdateAlert(MatchResult result, List<User> admins);
    void sendLeaderboardUpdatedAlert(Season season, List<User> admins);
    void sendEmail(UUID recipientUserId, String recipientEmail, String subject,
                   String body, EmailType emailType, UUID triggeredBy);
}
```

### `EmailServiceImpl.java` — Key Logic

```
sendEmail(recipientUserId, recipientEmail, subject, body, emailType, triggeredBy):
  1. Create EmailLog with status = PENDING, scheduledAt = now()
  2. Save EmailLog to DB
  3. Try: javaMailSender.send(MimeMessage)
       On success: update emailLog.status = SENT, sentAt = now()
       On failure: update emailLog.status = FAILED, errorMessage = exception.getMessage()
  4. Save updated EmailLog
  5. Log at INFO level on success, ERROR level on failure

sendWelcomeEmail(user):
  → calls sendEmail with type = WELCOME
  Subject: "Welcome to Family League!"
  Body: "Hi {firstName}, your account is ready."

sendMatchReminder(user, match):
  Subject: "Reminder: Predict {homeTeam} vs {awayTeam} before {lockTime}"
  Body: "The prediction window closes at {lockTime}. Don't miss it!"
  Type: MATCH_REMINDER

sendLeagueLockedNotification(user, season):
  Subject: "League Predictions Locked — {seasonName}"
  Body: "The league prediction window for {seasonName} has closed."
  Type: LEAGUE_LOCKED

sendResultUpdateAlert(result, admins):
  For each admin:
    Subject: "Result Published: Match {matchNumber} — {winnerTeam} wins"
    Body: "Admin, please verify the leaderboard for season {seasonName}."
    Type: RESULT_UPDATE

sendLeaderboardUpdatedAlert(season, admins):
  For each admin:
    Subject: "Leaderboard Updated — {seasonName}"
    Body: "The leaderboard has been recalculated after match {matchNumber}."
    Type: LEADERBOARD_UPDATED
```

### Email Trigger Points (where other services call EmailService)
```
AuthServiceImpl.register()       → emailService.sendWelcomeEmail(user)
ResultServiceImpl.publishResult() → emailService.sendResultUpdateAlert(result, admins)
LeaderboardServiceImpl.recalculateLeaderboard() → emailService.sendLeaderboardUpdatedAlert(season, admins)
```

---

## Scheduled Tasks

### `MatchReminderScheduler.java`
```java
@Component
public class MatchReminderScheduler {

    @Scheduled(cron = "${app.scheduler.match-reminder-cron}")
    public void sendMatchReminders() {
        // 1. Find all SCHEDULED matches whose lock_time is within the next N hours
        //    threshold = now() + MATCH_LOCK_HOURS (from config) — check before lock
        Instant threshold = Instant.now().plus(reminderLeadHours, ChronoUnit.HOURS);
        List<Match> upcomingMatches = matchRepository.findMatchesAboutToLock(Instant.now(), threshold);

        for (Match match : upcomingMatches) {
            // 2. Find users with no prediction for this match
            List<User> usersWithoutPrediction =
                matchPredictionRepository.findUsersWithNoPredictionForMatch(match.getId());

            // 3. Send reminder to each
            for (User user : usersWithoutPrediction) {
                emailService.sendMatchReminder(user, match);
            }
        }
    }
}
```

### `LeagueLockScheduler.java`
```java
@Component
public class LeagueLockScheduler {

    @Scheduled(cron = "${app.scheduler.league-lock-cron}")
    public void checkLeagueLocks() {
        // 1. Find seasons in UPCOMING or IN_PROGRESS with league_lock_time that just passed
        List<Season> lockedSeasons = seasonRepository
            .findByStatusInAndLeagueLockTimeBefore(
                List.of(SeasonStatus.UPCOMING, SeasonStatus.IN_PROGRESS), Instant.now());

        for (Season season : lockedSeasons) {
            // 2. Find users with no league predictions for this season
            List<User> usersWithoutPrediction =
                leaguePredictionRepository.findUsersWithNoLeaguePrediction(season.getId());

            // 3. Send LEAGUE_LOCKED notification to all users (predicted or not)
            List<User> allActiveUsers = userRepository.findAllActiveUsers();
            for (User user : allActiveUsers) {
                emailService.sendLeagueLockedNotification(user, season);
            }
        }
    }
}
```

### `SchedulerConfig.java`
```yaml
# application.yml
app:
  scheduler:
    match-reminder-cron: ${MATCH_REMINDER_CRON:0 */30 * * * *}    # every 30 min
    league-lock-cron: ${LEAGUE_LOCK_CRON:0 0 * * * *}             # every hour
    match-reminder-lead-hours: ${MATCH_REMINDER_LEAD_HOURS:2}      # remind 2h before lock
```

### `MailConfig.java`
```java
@Configuration
public class MailConfig {
    // JavaMailSender auto-configured from spring.mail.* properties
    // Add custom mime message helper factory if needed
}
```

---

## Controller

### `AdminEmailController.java` (log view only — bulk send in TASK-10)
```
GET    /api/v1/admin/emails                 → getEmailLogs(page, size, type, status) [ADMIN]
GET    /api/v1/admin/emails/{id}            → getEmailLogById [ADMIN]
```

---

## DTOs

### Response DTOs

**`EmailLogResponse`**
```json
{
  "id": "uuid",
  "recipientEmail": "john@example.com",
  "recipientUserId": "uuid",
  "subject": "Reminder: Predict MI vs CSK",
  "emailType": "MATCH_REMINDER",
  "status": "SENT",
  "scheduledAt": "2026-05-23T10:00:00Z",
  "sentAt": "2026-05-23T10:00:01Z",
  "errorMessage": null,
  "triggeredBy": null,
  "createdAt": "2026-05-23T10:00:00Z"
}
```

---

## Configuration Properties

| Property | Env Variable | Default | Description |
|----------|-------------|---------|-------------|
| `spring.mail.host` | `MAIL_HOST` | `smtp.gmail.com` | SMTP host |
| `spring.mail.port` | `MAIL_PORT` | `587` | SMTP port |
| `spring.mail.username` | `MAIL_USERNAME` | — | SMTP user |
| `spring.mail.password` | `MAIL_PASSWORD` | — | SMTP password |
| `app.scheduler.match-reminder-cron` | `MATCH_REMINDER_CRON` | `0 */30 * * * *` | Match reminder schedule |
| `app.scheduler.league-lock-cron` | `LEAGUE_LOCK_CRON` | `0 0 * * * *` | League lock check schedule |
| `app.scheduler.match-reminder-lead-hours` | `MATCH_REMINDER_LEAD_HOURS` | `2` | Hours ahead to send reminder |

---

## Tests

### Unit Tests: `EmailServiceTest.java`
- [ ] `sendEmail` — successful send → status = SENT, sentAt populated
- [ ] `sendEmail` — mail send fails → status = FAILED, errorMessage populated
- [ ] `sendEmail` — EmailLog always persisted regardless of send outcome
- [ ] Welcome email content includes first name
- [ ] Match reminder email includes match details and lockTime
- [ ] Result alert sent to all admin users

### Unit Tests: `MatchReminderSchedulerTest.java`
- [ ] Finds matches within the reminder lead window
- [ ] Excludes matches outside the lead window
- [ ] Only sends to users with no prediction for that match
- [ ] Does not send if all users already predicted

### Unit Tests: `LeagueLockSchedulerTest.java`
- [ ] Detects seasons whose league_lock_time has passed
- [ ] Sends LEAGUE_LOCKED to all active users

### Controller Tests: `AdminEmailControllerTest.java`
- [ ] `GET /admin/emails` as USER → 403
- [ ] `GET /admin/emails` as ADMIN → 200 paginated log
- [ ] Filter by `type=MATCH_REMINDER` → returns only that type

---

## Acceptance Criteria

- [ ] Welcome email sent immediately on successful user registration
- [ ] Match reminder sent to users without prediction when match is within `MATCH_REMINDER_LEAD_HOURS`
- [ ] No reminder sent if user has already predicted
- [ ] League locked notification sent to all active users when `league_lock_time` passes
- [ ] Admin notified (email) immediately when result is published
- [ ] Admin notified (email) when async leaderboard recalculation completes
- [ ] Every email attempt (success or fail) saved in `email_logs` with all required fields
- [ ] Scheduler cron expressions configurable via environment variables
- [ ] `GET /admin/emails` paginated; filterable by `type` and `status`
- [ ] Email body never contains hardcoded credentials or internal data
