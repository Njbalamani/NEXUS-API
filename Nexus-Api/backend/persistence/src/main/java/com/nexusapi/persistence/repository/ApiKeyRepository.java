package com.nexusapi.persistence.repository;

import com.nexusapi.common.enums.ApiKeyStatus;
import com.nexusapi.persistence.entity.ApiKey;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ApiKeyRepository extends JpaRepository<ApiKey, UUID> {
    Optional<ApiKey> findByKeyHash(String keyHash);
    List<ApiKey> findByOrganizationId(UUID organizationId);
    List<ApiKey> findBySubscriptionId(UUID subscriptionId);
    List<ApiKey> findByStatus(ApiKeyStatus status);
    boolean existsByNameAndOrganizationIdAndStatus(String name, UUID organizationId, ApiKeyStatus status);
}
