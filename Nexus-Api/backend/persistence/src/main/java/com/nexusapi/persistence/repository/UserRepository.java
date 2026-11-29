package com.nexusapi.persistence.repository;

import com.nexusapi.persistence.entity.UserAccount;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<UserAccount, UUID> {
    Optional<UserAccount> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    List<UserAccount> findByOrganizationId(UUID organizationId);
    Page<UserAccount> findByOrganizationId(UUID organizationId, Pageable pageable);
}
