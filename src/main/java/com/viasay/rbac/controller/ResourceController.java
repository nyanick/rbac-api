package com.viasay.rbac.controller;

import com.viasay.rbac.dto.ResourceDto;
import com.viasay.rbac.service.ResourceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/resources")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Resources", description = "Resource management endpoints with RBAC")
@SecurityRequirement(name = "bearerAuth")
public class ResourceController {

    private final ResourceService resourceService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ROLE_VIEWER', 'ROLE_EDITOR', 'ROLE_ADMIN')")
    @Operation(summary = "Get all resources", 
               description = "Retrieve all resources in the user's organization. Available to VIEWER, EDITOR, and ADMIN roles.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Successfully retrieved resources"),
        @ApiResponse(responseCode = "401", description = "Unauthorized - Invalid or missing JWT token"),
        @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient permissions")
    })
    public ResponseEntity<List<ResourceDto.Response>> getAllResources() {
        log.info("GET /api/resources - Fetching all resources");
        List<ResourceDto.Response> resources = resourceService.getAllResources();
        return ResponseEntity.ok(resources);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ROLE_VIEWER', 'ROLE_EDITOR', 'ROLE_ADMIN')")
    @Operation(summary = "Get resource by ID", 
               description = "Retrieve a specific resource by its ID. Available to VIEWER, EDITOR, and ADMIN roles.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Successfully retrieved resource"),
        @ApiResponse(responseCode = "401", description = "Unauthorized - Invalid or missing JWT token"),
        @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient permissions"),
        @ApiResponse(responseCode = "404", description = "Resource not found")
    })
    public ResponseEntity<ResourceDto.Response> getResourceById(@PathVariable UUID id) {
        log.info("GET /api/resources/{} - Fetching resource", id);
        ResourceDto.Response resource = resourceService.getResourceById(id);
        return ResponseEntity.ok(resource);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ROLE_EDITOR', 'ROLE_ADMIN')")
    @Operation(summary = "Create a new resource", 
               description = "Create a new resource in the user's organization. Available to EDITOR and ADMIN roles.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", description = "Resource created successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid request body"),
        @ApiResponse(responseCode = "401", description = "Unauthorized - Invalid or missing JWT token"),
        @ApiResponse(responseCode = "403", description = "Forbidden - Insufficient permissions")
    })
    public ResponseEntity<ResourceDto.Response> createResource(
            @Valid @RequestBody ResourceDto.CreateRequest request) {
        log.info("POST /api/resources - Creating new resource: {}", request.getName());
        ResourceDto.Response createdResource = resourceService.createResource(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(createdResource);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ROLE_EDITOR', 'ROLE_ADMIN')")
    @Operation(summary = "Update an existing resource", 
               description = "Update a resource. EDITOR can only update their own resources, ADMIN can update any resource in the organization.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Resource updated successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid request body"),
        @ApiResponse(responseCode = "401", description = "Unauthorized - Invalid or missing JWT token"),
        @ApiResponse(responseCode = "403", description = "Forbidden - Cannot update this resource"),
        @ApiResponse(responseCode = "404", description = "Resource not found")
    })
    public ResponseEntity<ResourceDto.Response> updateResource(
            @PathVariable UUID id,
            @Valid @RequestBody ResourceDto.UpdateRequest request) {
        log.info("PUT /api/resources/{} - Updating resource", id);
        ResourceDto.Response updatedResource = resourceService.updateResource(id, request);
        return ResponseEntity.ok(updatedResource);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    @Operation(summary = "Delete a resource", 
               description = "Delete a resource. Only available to ADMIN role.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "204", description = "Resource deleted successfully"),
        @ApiResponse(responseCode = "401", description = "Unauthorized - Invalid or missing JWT token"),
        @ApiResponse(responseCode = "403", description = "Forbidden - Only ADMIN can delete resources"),
        @ApiResponse(responseCode = "404", description = "Resource not found")
    })
    public ResponseEntity<Void> deleteResource(@PathVariable UUID id) {
        log.info("DELETE /api/resources/{} - Deleting resource", id);
        resourceService.deleteResource(id);
        return ResponseEntity.noContent().build();
    }
}
