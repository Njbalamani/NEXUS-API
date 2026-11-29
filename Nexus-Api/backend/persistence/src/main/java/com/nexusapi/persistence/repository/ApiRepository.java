package com.nexusapi.persistence.repository;

import com.nexusapi.common.enums.ApiLifecycle;
import com.nexusapi.common.enums.Visibility;
import com.nexusapi.persistence.entity.ApiDefinition;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ApiRepository extends JpaRepository<ApiDefinition, UUID> {
    Optional<ApiDefinition> findBySlug(String slug);
    List<ApiDefinition> findByProviderOrganizationId(UUID organizationId);
    List<ApiDefinition> findByStatus(ApiLifecycle status);

    @Query("select a from ApiDefinition a where a.visibility = :visibility and a.status = :status " +
            "and (:query is null or :query = '' or lower(a.name) like lower(concat('%', :query, '%')) " +
            "or lower(a.slug) like lower(concat('%', :query, '%')) " +
            "or lower(a.category) like lower(concat('%', :query, '%')))")
    Page<ApiDefinition> discover(@Param("visibility") Visibility visibility,
                                 @Param("status") ApiLifecycle status,
                                 @Param("query") String query,
                                 Pageable pageable);
}
