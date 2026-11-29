package com.nexusapi.persistence.repository;

import com.nexusapi.common.enums.ApiLifecycle;
import com.nexusapi.persistence.entity.ApiVersion;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ApiVersionRepository extends JpaRepository<ApiVersion, UUID> {
    List<ApiVersion> findByApiId(UUID apiId);
    Optional<ApiVersion> findByApiIdAndVersion(UUID apiId, String version);
    List<ApiVersion> findByStatus(ApiLifecycle status);
    Optional<ApiVersion> findFirstByApiIdOrderByCreatedAtDesc(UUID apiId);
}
