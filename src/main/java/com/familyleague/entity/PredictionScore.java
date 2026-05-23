package com.familyleague.entity;

import com.familyleague.enums.PredictionType;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

/** Immutable scoring record — does NOT extend BaseEntity. Corrections use negative-point rows. */
@Entity
@Table(name = "prediction_scores")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PredictionScore {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "season_id", nullable = false)
    private Season season;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "match_result_id", nullable = false)
    private MatchResult matchResult;

    @Enumerated(EnumType.STRING)
    @Column(name = "prediction_type", nullable = false, length = 30)
    private PredictionType predictionType;

    @Column(name = "prediction_ref_id", nullable = false)
    private UUID predictionRefId;

    @Column(name = "points_awarded", nullable = false)
    @Builder.Default
    private int pointsAwarded = 1;

    @Column(name = "calculated_at", nullable = false)
    @Builder.Default
    private Instant calculatedAt = Instant.now();

    @Version
    private Long version;
}
