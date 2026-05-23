package com.familyleague.repository;

import com.familyleague.entity.Match;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface MatchRepository extends JpaRepository<Match, UUID> {

    Optional<Match> findByIdAndDeletedFalse(UUID id);

    Page<Match> findAllBySeasonIdAndDeletedFalse(UUID seasonId, Pageable pageable);

    boolean existsBySeasonIdAndDeletedFalse(UUID seasonId);

    boolean existsBySeasonIdAndMatchNumberAndDeletedFalse(UUID seasonId, Integer matchNumber);

    Optional<Match> findFirstBySeasonIdAndDeletedFalseOrderByStartTimeAsc(UUID seasonId);

    /** Matches whose lock_time is within [now, threshold] for reminder scheduler. */
    @Query("""
        SELECT m FROM Match m
        WHERE m.deleted = false
          AND m.status = 'SCHEDULED'
          AND m.lockTime BETWEEN :now AND :threshold
        """)
    List<Match> findMatchesAboutToLock(@Param("now") Instant now, @Param("threshold") Instant threshold);
}
