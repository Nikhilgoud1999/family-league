package com.familyleague.repository;

import com.familyleague.entity.PredictionScore;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface PredictionScoreRepository extends JpaRepository<PredictionScore, UUID> {

    List<PredictionScore> findAllByUserIdAndSeasonId(UUID userId, UUID seasonId);

    List<PredictionScore> findAllByMatchResultId(UUID matchResultId);

    @Query("SELECT ps.user.id, SUM(ps.pointsAwarded) FROM PredictionScore ps " +
           "WHERE ps.season.id = :seasonId GROUP BY ps.user.id")
    List<Object[]> sumPointsBySeasonId(@Param("seasonId") UUID seasonId);
}
