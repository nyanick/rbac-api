package com.viasay.rbac.service;

import com.viasay.rbac.dto.ResourceDto;
import com.viasay.rbac.entity.Resource;
import com.viasay.rbac.exception.ForbiddenException;
import com.viasay.rbac.exception.ResourceNotFoundException;
import com.viasay.rbac.repository.ResourceRepository;
import com.viasay.rbac.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ResourceServiceImpl implements ResourceService {

    private final ResourceRepository resourceRepository;
    private final SecurityUtils securityUtils;

    @Override
    @Transactional(readOnly = true)
    public List<ResourceDto.Response> getAllResources() {
        String organizationId = securityUtils.getCurrentUserOrganizationId();

        if (organizationId == null) {
            throw new ForbiddenException("Organization ID not found in token");
        }

        log.debug("Fetching resources for organization: {}", organizationId);

        List<Resource> resources = resourceRepository.findByOrganizationId(organizationId);

        return resources.stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public ResourceDto.Response getResourceById(UUID id) {
        String organizationId = securityUtils.getCurrentUserOrganizationId();

        if (organizationId == null) {
            throw new ForbiddenException("Organization ID not found in token");
        }

        Resource resource = resourceRepository.findByIdAndOrganizationId(id, organizationId)
                .orElseThrow(() -> new ResourceNotFoundException(id));

        return toDto(resource);
    }

    @Override
    @Transactional
    public ResourceDto.Response createResource(ResourceDto.CreateRequest request) {
        String userId = securityUtils.getCurrentUserId();
        String organizationId = securityUtils.getCurrentUserOrganizationId();

        if (userId == null || organizationId == null) {
            throw new ForbiddenException("User ID or Organization ID not found in token");
        }

        log.info("Creating resource '{}' for user {} in organization {}",
                request.getName(), userId, organizationId);

        Resource resource = Resource.builder()
                .name(request.getName())
                .content(request.getContent())
                .ownerId(userId)
                .organizationId(organizationId)
                .build();

        Resource savedResource = resourceRepository.save(resource);

        log.info("Resource created successfully with ID: {}", savedResource.getId());

        return toDto(savedResource);
    }

    @Override
    @Transactional
    public ResourceDto.Response updateResource(UUID id, ResourceDto.UpdateRequest request) {
        String userId = securityUtils.getCurrentUserId();
        String organizationId = securityUtils.getCurrentUserOrganizationId();

        if (userId == null || organizationId == null) {
            throw new ForbiddenException("User ID or Organization ID not found in token");
        }

        // Fetch the resource
        Resource resource = resourceRepository.findByIdAndOrganizationId(id, organizationId)
                .orElseThrow(() -> new ResourceNotFoundException(id));

        // Check ownership for EDITOR role
        if (securityUtils.isEditor() && !resource.getOwnerId().equals(userId)) {
            log.warn("User {} attempted to update resource {} owned by {}",
                    userId, id, resource.getOwnerId());
            throw new ForbiddenException("You can only update your own resources");
        }

        // ADMIN can update any resource in their organization
        // This is already handled by @PreAuthorize in the controller

        log.info("Updating resource {} by user {}", id, userId);

        resource.setName(request.getName());
        resource.setContent(request.getContent());

        Resource updatedResource = resourceRepository.save(resource);

        log.info("Resource {} updated successfully", id);

        return toDto(updatedResource);
    }

    @Override
    @Transactional
    public void deleteResource(UUID id) {
        String userId = securityUtils.getCurrentUserId();
        String organizationId = securityUtils.getCurrentUserOrganizationId();

        if (organizationId == null) {
            throw new ForbiddenException("Organization ID not found in token");
        }

        // Verify the resource exists and belongs to the organization
        Resource resource = resourceRepository.findByIdAndOrganizationId(id, organizationId)
                .orElseThrow(() -> new ResourceNotFoundException(id));

        log.info("Deleting resource {} by admin user {}", id, userId);

        resourceRepository.delete(resource);

        log.info("Resource {} deleted successfully", id);
    }

    @Override
    public boolean canModifyResource(UUID resourceId) {
        String userId = securityUtils.getCurrentUserId();
        String organizationId = securityUtils.getCurrentUserOrganizationId();

        if (securityUtils.isAdmin()) {
            // Admin can modify any resource in their organization
            return resourceRepository.existsByIdAndOrganizationId(resourceId, organizationId);
        }

        if (securityUtils.isEditor()) {
            // Editor can only modify their own resources
            return resourceRepository.findByIdAndOrganizationId(resourceId, organizationId)
                    .map(resource -> resource.getOwnerId().equals(userId))
                    .orElse(false);
        }

        // Viewer cannot modify
        return false;
    }

    /**
     * Convert Resource entity to DTO
     */
    private ResourceDto.Response toDto(Resource resource) {
        return ResourceDto.Response.builder()
                .id(resource.getId())
                .name(resource.getName())
                .content(resource.getContent())
                .ownerId(resource.getOwnerId())
                .organizationId(resource.getOrganizationId())
                .createdAt(resource.getCreatedAt())
                .updatedAt(resource.getUpdatedAt())
                .build();
    }
}
