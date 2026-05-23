package com.familyleague.repository;

import com.familyleague.entity.Team;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface TeamRepository extends JpaRepository<Team, UUID> {

    boolean existsByNameAndDeletedFalse(String name);

    Optional<Team> findByIdAndDeletedFalse(UUID id);

    Page<Team> findAllByDeletedFalse(Pageable pageable);

    @Query("""
        SELECT t FROM Team t
        WHERE t.deleted = false
          AND (
              LOWER(t.name)      LIKE LOWER(CONCAT('%', :search, '%')) OR
              LOWER(t.shortName) LIKE LOWER(CONCAT('%', :search, '%'))
          )
        """)
    Page<Team> searchTeams(@Param("search") String search, Pageable pageable);
}
