package com.familyleague.enums;

public enum SeasonStatus {
    /** Predictions open for league-level standings. */
    UPCOMING,
    /** Matches being played; match predictions open per match. */
    IN_PROGRESS,
    /** All matches done; admin verifies before closing. */
    COMPLETED,
    /** Immutable — no changes allowed by anyone. */
    CLOSED
}
