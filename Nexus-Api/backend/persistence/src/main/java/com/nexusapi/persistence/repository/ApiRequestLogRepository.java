package com.nexusapi.persistence.repository;

import com.nexusapi.persistence.entity.ApiRequestLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface ApiRequestLogRepository extends JpaRepository<ApiRequestLog, UUID> {
    List<ApiRequestLog> findByTimestampBetween(Instant from, Instant to);
    List<ApiRequestLog> findByApiIdAndTimestampBetween(UUID apiId, Instant from, Instant to);
    List<ApiRequestLog> findByOrganizationIdAndTimestampBetween(UUID organizationId, Instant from, Instant to);
    Page<ApiRequestLog> findByOrganizationId(UUID organizationId, Pageable pageable);
    List<ApiRequestLog> findTop100ByOrderByTimestampDesc();
}
