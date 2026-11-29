package com.nexusapi.persistence.repository;

import com.nexusapi.persistence.entity.TestRun;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface TestRunRepository extends JpaRepository<TestRun, UUID> {
    List<TestRun> findByOrganizationId(UUID organizationId);
    List<TestRun> findByApiVersionId(UUID apiVersionId);
    List<TestRun> findTop50ByOrganizationIdOrderByCreatedAtDesc(UUID organizationId);
}
