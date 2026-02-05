package com.viasay.rbac.service;

import com.viasay.rbac.dto.ResourceDto;

import java.util.List;
import java.util.UUID;

/**
 * Service interface for managing resources with organization-based access control.
 */
public interface ResourceService {

    /**
     * Get all resources accessible to the current user based on their organization
     */
    List<ResourceDto.Response> getAllResources();

    /**
     * Get a specific resource by ID
     * Ensures the resource belongs to the user's organization
     */
    ResourceDto.Response getResourceById(UUID id);

    /**
     * Create a new resource
     * The resource is automatically assigned to the current user's organization
     */
    ResourceDto.Response createResource(ResourceDto.CreateRequest request);

    /**
     * Update an existing resource
     * RBAC Rules:
     * - ADMIN: Can update any resource in their organization
     * - EDITOR: Can only update their own resources
     * - VIEWER: Cannot update
     */
    ResourceDto.Response updateResource(UUID id, ResourceDto.UpdateRequest request);

    /**
     * Delete a resource
     * Only ADMIN can delete resources
     */
    void deleteResource(UUID id);

    /**
     * Check if a user can modify a specific resource
     * Used for additional programmatic checks
     */
    boolean canModifyResource(UUID resourceId);
}
