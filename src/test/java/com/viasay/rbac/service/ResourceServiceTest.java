package com.viasay.rbac.service;

import com.viasay.rbac.dto.ResourceDto;
import com.viasay.rbac.entity.Resource;
import com.viasay.rbac.exception.ForbiddenException;
import com.viasay.rbac.exception.ResourceNotFoundException;
import com.viasay.rbac.repository.ResourceRepository;
import com.viasay.rbac.util.SecurityUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("Resource Service Tests")
class ResourceServiceTest {

    @Mock
    private ResourceRepository resourceRepository;

    @Mock
    private SecurityUtils securityUtils;

    @InjectMocks
    private ResourceServiceImpl resourceService;

    private UUID resourceId;
    private String userId;
    private String organizationId;
    private Resource testResource;

    @BeforeEach
    void setUp() {
        resourceId = UUID.randomUUID();
        userId = "test-user-id";
        organizationId = "org-001";

        testResource = Resource.builder()
                .id(resourceId)
                .name("Test Resource")
                .content("Test Content")
                .ownerId(userId)
                .organizationId(organizationId)
                .build();
    }

    @Test
    @DisplayName("Should get all resources for user's organization")
    void shouldGetAllResourcesForOrganization() {
        // Given
        when(securityUtils.getCurrentUserOrganizationId()).thenReturn(organizationId);
        when(resourceRepository.findByOrganizationId(organizationId))
                .thenReturn(List.of(testResource));

        // When
        List<ResourceDto.Response> results = resourceService.getAllResources();

        // Then
        assertThat(results).hasSize(1);
        assertThat(results.get(0).getName()).isEqualTo("Test Resource");
        verify(resourceRepository).findByOrganizationId(organizationId);
    }

    @Test
    @DisplayName("Should throw ForbiddenException when organization ID is missing")
    void shouldThrowExceptionWhenOrganizationIdMissing() {
        // Given
        when(securityUtils.getCurrentUserOrganizationId()).thenReturn(null);

        // When & Then
        assertThatThrownBy(() -> resourceService.getAllResources())
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("Organization ID not found");
    }

    @Test
    @DisplayName("Should create resource successfully")
    void shouldCreateResourceSuccessfully() {
        // Given
        ResourceDto.CreateRequest request = ResourceDto.CreateRequest.builder()
                .name("New Resource")
                .content("New Content")
                .build();

        when(securityUtils.getCurrentUserId()).thenReturn(userId);
        when(securityUtils.getCurrentUserOrganizationId()).thenReturn(organizationId);
        when(resourceRepository.save(any(Resource.class))).thenReturn(testResource);

        // When
        ResourceDto.Response result = resourceService.createResource(request);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getOwnerId()).isEqualTo(userId);
        assertThat(result.getOrganizationId()).isEqualTo(organizationId);
        verify(resourceRepository).save(any(Resource.class));
    }

    @Test
    @DisplayName("Should get resource by ID when in same organization")
    void shouldGetResourceByIdWhenInSameOrganization() {
        // Given
        when(securityUtils.getCurrentUserOrganizationId()).thenReturn(organizationId);
        when(resourceRepository.findByIdAndOrganizationId(resourceId, organizationId))
                .thenReturn(Optional.of(testResource));

        // When
        ResourceDto.Response result = resourceService.getResourceById(resourceId);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(resourceId);
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when resource not found")
    void shouldThrowExceptionWhenResourceNotFound() {
        // Given
        when(securityUtils.getCurrentUserOrganizationId()).thenReturn(organizationId);
        when(resourceRepository.findByIdAndOrganizationId(resourceId, organizationId))
                .thenReturn(Optional.empty());

        // When & Then
        assertThatThrownBy(() -> resourceService.getResourceById(resourceId))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Admin should update any resource in organization")
    void adminShouldUpdateAnyResource() {
        // Given
        ResourceDto.UpdateRequest request = ResourceDto.UpdateRequest.builder()
                .name("Updated Name")
                .content("Updated Content")
                .build();

        when(securityUtils.getCurrentUserId()).thenReturn("admin-user-id");
        when(securityUtils.getCurrentUserOrganizationId()).thenReturn(organizationId);
        when(securityUtils.isAdmin()).thenReturn(true); // Only stub what's needed
        // Remove this unnecessary stub: when(securityUtils.isEditor()).thenReturn(false);
        when(resourceRepository.findByIdAndOrganizationId(resourceId, organizationId))
                .thenReturn(Optional.of(testResource));
        when(resourceRepository.save(any(Resource.class))).thenReturn(testResource);

        // When
        ResourceDto.Response result = resourceService.updateResource(resourceId, request);

        // Then
        assertThat(result).isNotNull();
        verify(resourceRepository).save(any(Resource.class));
    }

    @Test
    @DisplayName("Editor should only update their own resources")
    void editorShouldOnlyUpdateOwnResources() {
        // Given
        String differentUserId = "different-user-id";
        ResourceDto.UpdateRequest request = ResourceDto.UpdateRequest.builder()
                .name("Updated Name")
                .content("Updated Content")
                .build();

        when(securityUtils.getCurrentUserId()).thenReturn(differentUserId);
        when(securityUtils.getCurrentUserOrganizationId()).thenReturn(organizationId);
        when(securityUtils.isEditor()).thenReturn(true);
        when(resourceRepository.findByIdAndOrganizationId(resourceId, organizationId))
                .thenReturn(Optional.of(testResource));

        // When & Then
        assertThatThrownBy(() -> resourceService.updateResource(resourceId, request))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("You can only update your own resources");
    }

    @Test
    @DisplayName("Editor can update their own resources")
    void editorCanUpdateOwnResources() {
        // Given
        ResourceDto.UpdateRequest request = ResourceDto.UpdateRequest.builder()
                .name("Updated Name")
                .content("Updated Content")
                .build();

        when(securityUtils.getCurrentUserId()).thenReturn(userId);
        when(securityUtils.getCurrentUserOrganizationId()).thenReturn(organizationId);
        when(securityUtils.isEditor()).thenReturn(true);
        when(resourceRepository.findByIdAndOrganizationId(resourceId, organizationId))
                .thenReturn(Optional.of(testResource));
        when(resourceRepository.save(any(Resource.class))).thenReturn(testResource);

        // When
        ResourceDto.Response result = resourceService.updateResource(resourceId, request);

        // Then
        assertThat(result).isNotNull();
        verify(resourceRepository).save(any(Resource.class));
    }

    @Test
    @DisplayName("Should delete resource successfully")
    void shouldDeleteResourceSuccessfully() {
        // Given
        when(securityUtils.getCurrentUserId()).thenReturn(userId);
        when(securityUtils.getCurrentUserOrganizationId()).thenReturn(organizationId);
        when(resourceRepository.findByIdAndOrganizationId(resourceId, organizationId))
                .thenReturn(Optional.of(testResource));

        // When
        resourceService.deleteResource(resourceId);

        // Then
        verify(resourceRepository).delete(testResource);
    }

    @Test
    @DisplayName("Admin can modify any resource in organization")
    void adminCanModifyAnyResource() {
        // Given
        when(securityUtils.getCurrentUserOrganizationId()).thenReturn(organizationId);
        when(securityUtils.isAdmin()).thenReturn(true);
        when(resourceRepository.existsByIdAndOrganizationId(resourceId, organizationId))
                .thenReturn(true);

        // When
        boolean canModify = resourceService.canModifyResource(resourceId);

        // Then
        assertThat(canModify).isTrue();
    }

    @Test
    @DisplayName("Editor cannot modify resources they don't own")
    void editorCannotModifyOthersResources() {
        // Given
        String differentUserId = "different-user-id";
        when(securityUtils.getCurrentUserId()).thenReturn(differentUserId);
        when(securityUtils.getCurrentUserOrganizationId()).thenReturn(organizationId);
        when(securityUtils.isAdmin()).thenReturn(false);
        when(securityUtils.isEditor()).thenReturn(true);
        when(resourceRepository.findByIdAndOrganizationId(resourceId, organizationId))
                .thenReturn(Optional.of(testResource));

        // When
        boolean canModify = resourceService.canModifyResource(resourceId);

        // Then
        assertThat(canModify).isFalse();
    }

    @Test
    @DisplayName("Viewer cannot modify any resources")
    void viewerCannotModifyResources() {
        // Given
        when(securityUtils.isAdmin()).thenReturn(false);
        when(securityUtils.isEditor()).thenReturn(false);

        // When
        boolean canModify = resourceService.canModifyResource(resourceId);

        // Then
        assertThat(canModify).isFalse();
    }
}
