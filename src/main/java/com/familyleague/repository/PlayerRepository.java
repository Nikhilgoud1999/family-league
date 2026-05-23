package com.familyleague.repository;

import com.familyleague.entity.Player;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PlayerRepository extends JpaRepository<Player, UUID> {

    Optional<Player> findByIdAndDeletedFalse(UUID id);

    Page<Player> findAllByTeamIdAndDeletedFalse(UUID teamId, Pageable pageable);

    List<Player> findAllByTeamIdAndActiveTrueAndDeletedFalse(UUID teamId);

    /** All active players from teams that participate in the given season. */
    @Query("""
        SELECT p FROM Player p
        JOIN p.team t
        JOIN SeasonTeam st ON st.team = t
        WHERE st.season.id = :seasonId
          AND p.active = true
          AND p.deleted = false
          AND t.deleted = false
          AND st.deleted = false
        """)
    List<Player> findActivePlayersBySeasonId(@Param("seasonId") UUID seasonId);
}
