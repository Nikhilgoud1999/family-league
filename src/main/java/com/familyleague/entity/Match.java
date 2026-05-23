package com.familyleague.entity;

import com.familyleague.enums.MatchStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "matches")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Match extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "season_id", nullable = false)
    private Season season;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "home_team_id", nullable = false)
    private Team homeTeam;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "away_team_id", nullable = false)
    private Team awayTeam;

    @Column(name = "match_number", nullable = false)
    private Integer matchNumber;

    @Column(length = 200)
    private String venue;

    @Column(name = "start_time", nullable = false)
    private Instant startTime;

    /** Derived: startTime - MATCH_LOCK_HOURS. Stored for DB-level trigger enforcement. */
    @Column(name = "lock_time", nullable = false)
    private Instant lockTime;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private MatchStatus status = MatchStatus.SCHEDULED;
}
