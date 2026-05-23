package com.familyleague.repository;

import com.familyleague.entity.League;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface LeagueRepository extends JpaRepository<League, UUID> {

    boolean existsByNameAndDeletedFalse(String name);

    Optional<League> findByIdAndDeletedFalse(UUID id);

    Page<League> findAllByDeletedFalse(Pageable pageable);

    @Query("""
        SELECT l FROM League l
        WHERE l.deleted = false
          AND (
              LOWER(l.name)  LIKE LOWER(CONCAT('%', :search, '%')) OR
              LOWER(l.sport) LIKE LOWER(CONCAT('%', :search, '%'))
          )
        """)
    Page<League> searchLeagues(@Param("search") String search, Pageable pageable);
}
