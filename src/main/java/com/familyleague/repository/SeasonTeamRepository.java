package com.familyleague.repository;

import com.familyleague.entity.SeasonTeam;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SeasonTeamRepository extends JpaRepository<SeasonTeam, UUID> {

    boolean existsBySeasonIdAndTeamIdAndDeletedFalse(UUID seasonId, UUID teamId);

    Optional<SeasonTeam> findBySeasonIdAndTeamIdAndDeletedFalse(UUID seasonId, UUID teamId);

    List<SeasonTeam> findAllBySeasonIdAndDeletedFalse(UUID seasonId);

    @Query("SELECT st.team.id FROM SeasonTeam st WHERE st.season.id = :seasonId AND st.deleted = false")
    List<UUID> findTeamIdsBySeasonId(@Param("seasonId") UUID seasonId);

    long countBySeasonIdAndDeletedFalse(UUID seasonId);
}
