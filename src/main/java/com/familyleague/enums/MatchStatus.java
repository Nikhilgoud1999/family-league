package com.familyleague.enums;

public enum MatchStatus {
    /** Upcoming; predictions open until lock_time. */
    SCHEDULED,
    /** In progress; predictions locked. */
    LIVE,
    /** Result published; points calculated. */
    COMPLETED,
    /** No points awarded. */
    CANCELLED
}
