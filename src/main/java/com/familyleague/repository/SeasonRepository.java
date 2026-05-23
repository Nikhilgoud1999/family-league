package com.familyleague.repository;

import com.familyleague.entity.Season;
import com.familyleague.enums.SeasonStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SeasonRepository extends JpaRepository<Season, UUID> {

    Optional<Season> findByIdAndDeletedFalse(UUID id);

    Page<Season> findAllByLeagueIdAndDeletedFalse(UUID leagueId, Pageable pageable);

    Page<Season> findAllByDeletedFalse(Pageable pageable);

    /** Used by LeagueLockScheduler to find seasons whose lock time has passed. */
    List<Season> findByStatusInAndLeagueLockTimeBefore(List<SeasonStatus> statuses, Instant time);

    List<Season> findByStatusAndLeagueLockTimeBefore(SeasonStatus status, Instant time);
}
