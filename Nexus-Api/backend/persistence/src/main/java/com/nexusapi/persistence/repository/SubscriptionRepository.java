package com.nexusapi.persistence.repository;

import com.nexusapi.common.enums.SubscriptionStatus;
import com.nexusapi.persistence.entity.Subscription;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface SubscriptionRepository extends JpaRepository<Subscription, UUID> {
    List<Subscription> findByOrganizationId(UUID organizationId);
    List<Subscription> findByStatus(SubscriptionStatus status);
    List<Subscription> findByApiVersionId(UUID apiVersionId);
    List<Subscription> findByOrganizationIdAndStatus(UUID organizationId, SubscriptionStatus status);
    boolean existsByOrganizationIdAndApiVersionIdAndStatus(UUID organizationId, UUID apiVersionId, SubscriptionStatus status);
}
