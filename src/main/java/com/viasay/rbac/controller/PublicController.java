package com.viasay.rbac.controller;

import com.viasay.rbac.dto.UserInfoDto;
import com.viasay.rbac.util.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequiredArgsConstructor
public class PublicController {

    private final SecurityUtils securityUtils;

    @GetMapping("/api/public")
    @Tag(name = "Public", description = "Public endpoints")
    @Operation(summary = "Public endpoint", description = "Accessible without authentication")
    @ApiResponse(responseCode = "200", description = "Success")
    public ResponseEntity<Map<String, String>> publicEndpoint() {
        return ResponseEntity.ok(Map.of(
                "message", "This is a public endpoint accessible without authentication",
                "timestamp", String.valueOf(System.currentTimeMillis())
        ));
    }

    @GetMapping("/api/me")
    @Tag(name = "User", description = "User information endpoints")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Get current user info", 
               description = "Get information about the currently authenticated user from JWT token")
    @ApiResponse(responseCode = "200", description = "Successfully retrieved user information")
    @ApiResponse(responseCode = "401", description = "Unauthorized - Invalid or missing JWT token")
    public ResponseEntity<UserInfoDto> getCurrentUser() {
        UserInfoDto userInfo = UserInfoDto.builder()
                .sub(securityUtils.getCurrentUserId())
                .username(securityUtils.getCurrentUsername())
                .email(securityUtils.getCurrentUserEmail())
                .firstName(securityUtils.getCurrentUserFirstName())
                .lastName(securityUtils.getCurrentUserLastName())
                .organizationId(securityUtils.getCurrentUserOrganizationId())
                .roles(securityUtils.getCurrentUserRoles())
                .build();

        return ResponseEntity.ok(userInfo);
    }
}
