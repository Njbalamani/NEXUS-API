package com.nexusapi.persistence.repository;

import com.nexusapi.common.enums.RouteStatus;
import com.nexusapi.persistence.entity.ApiRoute;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface ApiRouteRepository extends JpaRepository<ApiRoute, UUID> {
    List<ApiRoute> findByApiVersionId(UUID apiVersionId);
    List<ApiRoute> findByStatus(RouteStatus status);
}
