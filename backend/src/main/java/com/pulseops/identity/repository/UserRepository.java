package com.pulseops.identity.repository;

import com.pulseops.identity.domain.Role;
import com.pulseops.identity.domain.User;
import com.pulseops.identity.domain.UserStatus;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA repository for workspace users.
 */
public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    long countByRoleAndStatus(Role role, UserStatus status);
}
