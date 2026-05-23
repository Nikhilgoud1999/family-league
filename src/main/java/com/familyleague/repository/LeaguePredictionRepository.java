package com.familyleague.repository;

import com.familyleague.entity.LeaguePrediction;
import com.familyleague.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface LeaguePredictionRepository extends JpaRepository<LeaguePrediction, UUID> {

    List<LeaguePrediction> findAllByUserIdAndSeasonIdAndDeletedFalse(UUID userId, UUID seasonId);

    List<LeaguePrediction> findAllBySeasonIdAndDeletedFalse(UUID seasonId);

    Optional<LeaguePrediction> findByUserIdAndSeasonIdAndTeamIdAndDeletedFalse(
            UUID userId, UUID seasonId, UUID teamId);

    boolean existsByUserIdAndSeasonIdAndDeletedFalse(UUID userId, UUID seasonId);

    /** Users who have not submitted any league prediction for a season. */
    @Query("""
        SELECT u FROM User u
        WHERE u.deleted = false AND u.active = true AND u.role = 'USER'
          AND NOT EXISTS (
              SELECT 1 FROM LeaguePrediction lp
              WHERE lp.user = u AND lp.season.id = :seasonId AND lp.deleted = false
          )
        """)
    List<User> findUsersWithNoLeaguePrediction(@Param("seasonId") UUID seasonId);
}
