package com.familyleague.repository;

import com.familyleague.entity.UserSeasonScore;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserSeasonScoreRepository extends JpaRepository<UserSeasonScore, UUID> {

    Optional<UserSeasonScore> findByUserIdAndSeasonIdAndDeletedFalse(UUID userId, UUID seasonId);

    Page<UserSeasonScore> findAllBySeasonIdAndDeletedFalseOrderByRankAsc(UUID seasonId, Pageable pageable);

    List<UserSeasonScore> findAllBySeasonIdAndDeletedFalse(UUID seasonId);
}
