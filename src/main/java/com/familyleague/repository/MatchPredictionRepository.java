package com.familyleague.repository;

import com.familyleague.entity.MatchPrediction;
import com.familyleague.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface MatchPredictionRepository extends JpaRepository<MatchPrediction, UUID> {

    Optional<MatchPrediction> findByUserIdAndMatchIdAndDeletedFalse(UUID userId, UUID matchId);

    List<MatchPrediction> findAllByMatchIdAndDeletedFalse(UUID matchId);

    long countByMatchIdAndDeletedFalse(UUID matchId);

    /** Users who have NOT predicted for a given match — used by reminder scheduler. */
    @Query("""
        SELECT u FROM User u
        WHERE u.deleted = false AND u.active = true AND u.role = 'USER'
          AND NOT EXISTS (
              SELECT 1 FROM MatchPrediction mp
              WHERE mp.user = u AND mp.match.id = :matchId AND mp.deleted = false
          )
        """)
    List<User> findUsersWithNoPredictionForMatch(@Param("matchId") UUID matchId);
}
