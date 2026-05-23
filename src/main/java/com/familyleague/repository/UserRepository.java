package com.familyleague.repository;

import com.familyleague.entity.User;
import com.familyleague.enums.Role;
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
public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmailAndDeletedFalse(String email);

    Optional<User> findByUsernameAndDeletedFalse(String username);

    Optional<User> findByIdAndDeletedFalse(UUID id);

    boolean existsByEmailAndDeletedFalse(String email);

    boolean existsByUsernameAndDeletedFalse(String username);

    Page<User> findAllByDeletedFalse(Pageable pageable);

    Page<User> findAllByRoleAndDeletedFalse(Role role, Pageable pageable);

    List<User> findAllByActiveTrueAndDeletedFalse();

    /**
     * Full-text search across username, email, first name and last name.
     */
    @Query("""
        SELECT u FROM User u
        WHERE u.deleted = false
          AND (
              LOWER(u.username)  LIKE LOWER(CONCAT('%', :query, '%')) OR
              LOWER(u.email)     LIKE LOWER(CONCAT('%', :query, '%')) OR
              LOWER(u.firstName) LIKE LOWER(CONCAT('%', :query, '%')) OR
              LOWER(u.lastName)  LIKE LOWER(CONCAT('%', :query, '%'))
          )
        """)
    Page<User> searchUsers(@Param("query") String query, Pageable pageable);
}
