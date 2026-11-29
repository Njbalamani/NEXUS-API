package com.nexusapi.persistence.repository;

import com.nexusapi.persistence.entity.Project;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface ProjectRepository extends JpaRepository<Project, UUID> {
    List<Project> findByOrganizationId(UUID organizationId);
    List<Project> findByTeamId(UUID teamId);
}
