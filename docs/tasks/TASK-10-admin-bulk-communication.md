# TASK-10 — Admin Bulk Communication
**Status:** ⬜ Not Started  
**Sprint:** 6  
**Depends On:** TASK-09 (Email infrastructure — EmailService, EmailLog)  
**Blocks:** None

---

## Overview

Provide admins the ability to send custom messages to selected users. The admin picks one or more users (or all users), provides a subject and body, and the system dispatches the emails in configurable batches. Every sent or failed email is logged in `email_logs` with `email_type = BULK_COMMUNICATION` and `triggered_by` set to the admin's user ID.

---

## User Stories Covered

| Story | Description |
|-------|-------------|
| US-8.5 | Admin sends bulk custom message to selected users |
| US-8.6 | Admin views email log (paginated, filterable) |

---

## Business Rules Applied

- Requirement: "Admin should have ability to bulk communicate by choosing users and event types with custom messaging"
- Requirement: "All the emails must be available in data store (When, to whom, for what, timestamp, status and so on)"
- **BR-08** — "Admin can broadcast custom messages to selected users filtered by event type"
- Requirement: "Batch Processing (example sending emails)" — good to have
- Emails sent in batches to avoid overloading the SMTP server

---

## No New Database Migration Required

Reuses the `email_logs` table from `V7__email_logs.sql` (TASK-09).  
`triggered_by` column is populated with the admin's user ID for all bulk sends.

---

## Services

### `BulkEmailService.java` (Interface)
```java
public interface BulkEmailService {
    BulkEmailResponse sendBulkEmail(BulkEmailRequest request, UUID triggeredByAdminId);
}
```

### `BulkEmailServiceImpl.java` — Key Logic
```
sendBulkEmail(request, triggeredByAdminId):
  1. Resolve recipient list:
       - If request.recipientUserIds is non-empty → use exact list
       - If request.sendToAll = true → fetch all active, non-deleted USERs
       - If request.roleFilter = 'USER' or 'ADMIN' → filter by role
  2. Validate recipient list is non-empty → 400 if empty
  3. Process in batches of BULK_EMAIL_BATCH_SIZE (default 50, configurable):
       For each batch:
         For each user in batch:
           emailService.sendEmail(
             recipientUserId = user.id,
             recipientEmail  = user.email,
             subject         = request.subject,
             body            = request.body,
             emailType       = BULK_COMMUNICATION,
             triggeredBy     = triggeredByAdminId
           )
  4. Return BulkEmailResponse: { totalSent, totalFailed, emailLogIds }
```

---

## Controllers

### Extend `AdminEmailController.java`
```
POST   /api/v1/admin/emails/bulk            → sendBulkEmail [ADMIN]
GET    /api/v1/admin/emails                 → getEmailLogs(page, size, type, status) [ADMIN]
GET    /api/v1/admin/emails/{id}            → getEmailLogById [ADMIN]
```

---

## DTOs

### Request DTO

**`BulkEmailRequest`**
```json
{
  "subject": "Important Update for IPL 2024",
  "body": "Dear participant, the schedule has been updated. Please check the latest matches.",
  "recipientUserIds": ["uuid1", "uuid2"],
  "sendToAll": false
}
```

Rules:
- `subject` @NotBlank, @Size(max=500)
- `body` @NotBlank
- Either `sendToAll = true` OR `recipientUserIds` must be non-empty (mutually exclusive)
- `sendToAll = true` sends to all active, non-deleted USERs

### Response DTO

**`BulkEmailResponse`**
```json
{
  "totalRecipients": 10,
  "totalSent": 9,
  "totalFailed": 1,
  "failedRecipients": ["failed@example.com"]
}
```

---

## Configuration Property

| Property | Env Variable | Default | Description |
|----------|-------------|---------|-------------|
| `app.email.bulk-batch-size` | `BULK_EMAIL_BATCH_SIZE` | `50` | Recipients per processing batch |

---

## Tests

### Unit Tests: `BulkEmailServiceTest.java`
- [ ] Send to specific user IDs — creates one EmailLog per recipient
- [ ] Send to all users — resolves full active user list
- [ ] Empty recipient list → BusinessException 400
- [ ] Batch processing — large list split correctly into batches of configured size
- [ ] Partial failure — failed emails logged with FAILED status; others with SENT

### Controller Tests: `AdminEmailControllerTest.java`
- [ ] `POST /admin/emails/bulk` as USER → 403
- [ ] `POST /admin/emails/bulk` valid request → 200 with summary
- [ ] `POST /admin/emails/bulk` empty recipients → 400
- [ ] `POST /admin/emails/bulk` with `sendToAll = true` → sends to all users

---

## Acceptance Criteria

- [ ] Admin can target specific users by ID list
- [ ] Admin can broadcast to all active users via `sendToAll = true`
- [ ] Emails sent in configurable batches (default 50)
- [ ] Every email persisted in `email_logs` with `email_type = BULK_COMMUNICATION`
- [ ] `triggered_by` field in `email_logs` records the admin's user ID
- [ ] Failed emails do not stop the batch; processing continues
- [ ] Response summarises total sent, total failed, and failed recipient emails
- [ ] ADMIN role required; USER returns 403
