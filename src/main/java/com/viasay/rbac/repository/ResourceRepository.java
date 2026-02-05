package com.viasay.rbac.repository;

import com.viasay.rbac.entity.Resource;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ResourceRepository extends JpaRepository<Resource, UUID> {

    /**
     * Find all resources belonging to a specific organization
     */
    List<Resource> findByOrganizationId(String organizationId);

    /**
     * Find a resource by ID and organization (for organization-scoped access)
     */
    Optional<Resource> findByIdAndOrganizationId(UUID id, String organizationId);

    /**
     * Find resources by owner in a specific organization
     */
    List<Resource> findByOwnerIdAndOrganizationId(String ownerId, String organizationId);

    /**
     * Check if a resource exists by ID and organization
     */
    boolean existsByIdAndOrganizationId(UUID id, String organizationId);
}
