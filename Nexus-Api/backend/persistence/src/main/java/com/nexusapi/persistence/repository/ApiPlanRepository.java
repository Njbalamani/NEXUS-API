package com.nexusapi.persistence.repository;

import com.nexusapi.persistence.entity.ApiPlan;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface ApiPlanRepository extends JpaRepository<ApiPlan, UUID> {
    List<ApiPlan> findByApiVersionId(UUID apiVersionId);
}
