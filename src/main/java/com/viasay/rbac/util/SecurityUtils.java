package com.viasay.rbac.util;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class SecurityUtils {

    /**
     * Get the current authenticated user's JWT token
     */
    public Jwt getCurrentUserJwt() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof Jwt) {
            return (Jwt) authentication.getPrincipal();
        }
        return null;
    }

    /**
     * Get the current user's subject (sub claim from JWT)
     */
    public String getCurrentUserId() {
        Jwt jwt = getCurrentUserJwt();
        return jwt != null ? jwt.getSubject() : null;
    }

    /**
     * Get the current user's organization ID from JWT claims
     */
    public String getCurrentUserOrganizationId() {
        Jwt jwt = getCurrentUserJwt();
        if (jwt != null) {
            return jwt.getClaimAsString("organizationId");
        }
        return null;
    }

    /**
     * Get the current user's username (preferred_username claim)
     */
    public String getCurrentUsername() {
        Jwt jwt = getCurrentUserJwt();
        if (jwt != null) {
            return jwt.getClaimAsString("preferred_username");
        }
        return null;
    }

    /**
     * Get the current user's email
     */
    public String getCurrentUserEmail() {
        Jwt jwt = getCurrentUserJwt();
        if (jwt != null) {
            return jwt.getClaimAsString("email");
        }
        return null;
    }

    /**
     * Get the current user's first name
     */
    public String getCurrentUserFirstName() {
        Jwt jwt = getCurrentUserJwt();
        if (jwt != null) {
            return jwt.getClaimAsString("given_name");
        }
        return null;
    }

    /**
     * Get the current user's last name
     */
    public String getCurrentUserLastName() {
        Jwt jwt = getCurrentUserJwt();
        if (jwt != null) {
            return jwt.getClaimAsString("family_name");
        }
        return null;
    }

    /**
     * Get all roles of the current user
     */
    public List<String> getCurrentUserRoles() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null) {
            Collection<? extends GrantedAuthority> authorities = authentication.getAuthorities();
            return authorities.stream()
                    .map(GrantedAuthority::getAuthority)
                    .collect(Collectors.toList());
        }
        return List.of();
    }

    /**
     * Check if the current user has a specific role
     */
    public boolean hasRole(String role) {
        return getCurrentUserRoles().contains(role);
    }

    /**
     * Check if the current user has any of the specified roles
     */
    public boolean hasAnyRole(String... roles) {
        List<String> userRoles = getCurrentUserRoles();
        for (String role : roles) {
            if (userRoles.contains(role)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Check if the current user is an admin
     */
    public boolean isAdmin() {
        return hasRole("ROLE_ADMIN");
    }

    /**
     * Check if the current user is an editor
     */
    public boolean isEditor() {
        return hasRole("ROLE_EDITOR");
    }

    /**
     * Check if the current user is a viewer
     */
    public boolean isViewer() {
        return hasRole("ROLE_VIEWER");
    }
}
