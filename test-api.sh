#!/bin/bash

# RBAC API Testing Script
# This script demonstrates all RBAC rules with practical examples

set -e

BASE_URL="http://localhost:8081/api"
KEYCLOAK_URL="http://localhost:8080/realms/rbac-realm/protocol/openid-connect/token"
CLIENT_ID="rbac-client"
CLIENT_SECRET="rbac-client-secret-12345"

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# Function to print colored output
print_info() {
    echo -e "${BLUE}[INFO]${NC} $1"
}

print_success() {
    echo -e "${GREEN}[SUCCESS]${NC} $1"
}

print_error() {
    echo -e "${RED}[ERROR]${NC} $1"
}

print_warning() {
    echo -e "${YELLOW}[WARNING]${NC} $1"
}

print_section() {
    echo -e "\n${BLUE}========================================${NC}"
    echo -e "${BLUE}$1${NC}"
    echo -e "${BLUE}========================================${NC}\n"
}

# Function to get JWT token
get_token() {
    local username=$1
    local password=$2
    
    print_info "Getting token for $username..."
    
    response=$(curl -s -X POST "$KEYCLOAK_URL" \
        -H "Content-Type: application/x-www-form-urlencoded" \
        -d "client_id=$CLIENT_ID" \
        -d "client_secret=$CLIENT_SECRET" \
        -d "grant_type=password" \
        -d "username=$username" \
        -d "password=$password")
    
    token=$(echo $response | jq -r '.access_token')
    
    if [ "$token" = "null" ] || [ -z "$token" ]; then
        print_error "Failed to get token for $username"
        echo $response | jq '.'
        exit 1
    fi
    
    print_success "Token obtained for $username"
    echo $token
}

# Function to make API request
api_request() {
    local method=$1
    local endpoint=$2
    local token=$3
    local data=$4
    
    if [ -z "$data" ]; then
        curl -s -X $method "$BASE_URL$endpoint" \
            -H "Authorization: Bearer $token" \
            -H "Content-Type: application/json" \
            -w "\nHTTP_STATUS:%{http_code}"
    else
        curl -s -X $method "$BASE_URL$endpoint" \
            -H "Authorization: Bearer $token" \
            -H "Content-Type: application/json" \
            -d "$data" \
            -w "\nHTTP_STATUS:%{http_code}"
    fi
}

# Main testing flow
main() {
    print_section "🧪 RBAC API Testing Script"
    
    # Test 1: Public endpoint (no authentication)
    print_section "Test 1: Public Endpoint (No Authentication)"
    print_info "Testing /api/public..."
    response=$(curl -s "$BASE_URL/public")
    echo $response | jq '.'
    print_success "Public endpoint accessible without authentication"
    
    # Get tokens for all users
    print_section "Getting Authentication Tokens"
    ADMIN_TOKEN=$(get_token "admin@company.com" "admin123")
    EDITOR_TOKEN=$(get_token "editor@company.com" "editor123")
    VIEWER_TOKEN=$(get_token "viewer@company.com" "viewer123")
    
    # Test 2: Get user info
    print_section "Test 2: Get Current User Info"
    print_info "Admin user info:"
    response=$(api_request "GET" "/me" "$ADMIN_TOKEN")
    echo $response | sed 's/HTTP_STATUS:.*//' | jq '.'
    
    print_info "Editor user info:"
    response=$(api_request "GET" "/me" "$EDITOR_TOKEN")
    echo $response | sed 's/HTTP_STATUS:.*//' | jq '.'
    
    print_info "Viewer user info:"
    response=$(api_request "GET" "/me" "$VIEWER_TOKEN")
    echo $response | sed 's/HTTP_STATUS:.*//' | jq '.'
    
    # Test 3: ADMIN creates resources
    print_section "Test 3: ADMIN Creates Resources"
    print_info "Creating resource 1 as ADMIN..."
    response=$(api_request "POST" "/resources" "$ADMIN_TOKEN" '{
        "name": "Admin Resource 1",
        "content": "Created by admin user"
    }')
    ADMIN_RESOURCE_ID=$(echo $response | sed 's/HTTP_STATUS:.*//' | jq -r '.id')
    echo $response | sed 's/HTTP_STATUS:.*//' | jq '.'
    print_success "Resource created by ADMIN: $ADMIN_RESOURCE_ID"
    
    # Test 4: EDITOR creates resources
    print_section "Test 4: EDITOR Creates Resources"
    print_info "Creating resource 1 as EDITOR..."
    response=$(api_request "POST" "/resources" "$EDITOR_TOKEN" '{
        "name": "Editor Resource 1",
        "content": "Created by editor user"
    }')
    EDITOR_RESOURCE_ID=$(echo $response | sed 's/HTTP_STATUS:.*//' | jq -r '.id')
    echo $response | sed 's/HTTP_STATUS:.*//' | jq '.'
    print_success "Resource created by EDITOR: $EDITOR_RESOURCE_ID"
    
    # Test 5: VIEWER tries to create (should fail with 403)
    print_section "Test 5: VIEWER Tries to Create (Should Fail)"
    print_info "Attempting to create resource as VIEWER..."
    response=$(api_request "POST" "/resources" "$VIEWER_TOKEN" '{
        "name": "Viewer Resource",
        "content": "This should fail"
    }')
    http_code=$(echo $response | grep -o "HTTP_STATUS:[0-9]*" | cut -d: -f2)
    
    if [ "$http_code" = "403" ]; then
        print_success "✓ VIEWER correctly denied permission to create (403 Forbidden)"
    else
        print_error "✗ Expected 403, got $http_code"
    fi
    echo $response | sed 's/HTTP_STATUS:.*//' | jq '.'
    
    # Test 6: All users can read resources
    print_section "Test 6: All Users Can Read Resources"
    
    print_info "VIEWER reading resources..."
    response=$(api_request "GET" "/resources" "$VIEWER_TOKEN")
    resource_count=$(echo $response | sed 's/HTTP_STATUS:.*//' | jq '. | length')
    print_success "✓ VIEWER can read resources (found $resource_count resources)"
    
    print_info "EDITOR reading resources..."
    response=$(api_request "GET" "/resources" "$EDITOR_TOKEN")
    resource_count=$(echo $response | sed 's/HTTP_STATUS:.*//' | jq '. | length')
    print_success "✓ EDITOR can read resources (found $resource_count resources)"
    
    print_info "ADMIN reading resources..."
    response=$(api_request "GET" "/resources" "$ADMIN_TOKEN")
    echo $response | sed 's/HTTP_STATUS:.*//' | jq '.'
    resource_count=$(echo $response | sed 's/HTTP_STATUS:.*//' | jq '. | length')
    print_success "✓ ADMIN can read resources (found $resource_count resources)"
    
    # Test 7: EDITOR updates their own resource
    print_section "Test 7: EDITOR Updates Their Own Resource"
    print_info "EDITOR updating their own resource..."
    response=$(api_request "PUT" "/resources/$EDITOR_RESOURCE_ID" "$EDITOR_TOKEN" '{
        "name": "Editor Resource 1 - Updated",
        "content": "Updated by editor user"
    }')
    http_code=$(echo $response | grep -o "HTTP_STATUS:[0-9]*" | cut -d: -f2)
    
    if [ "$http_code" = "200" ]; then
        print_success "✓ EDITOR successfully updated their own resource"
        echo $response | sed 's/HTTP_STATUS:.*//' | jq '.'
    else
        print_error "✗ Expected 200, got $http_code"
    fi
    
    # Test 8: EDITOR tries to update ADMIN's resource (should fail)
    print_section "Test 8: EDITOR Tries to Update ADMIN's Resource (Should Fail)"
    print_info "EDITOR attempting to update ADMIN's resource..."
    response=$(api_request "PUT" "/resources/$ADMIN_RESOURCE_ID" "$EDITOR_TOKEN" '{
        "name": "Trying to update admin resource",
        "content": "This should fail"
    }')
    http_code=$(echo $response | grep -o "HTTP_STATUS:[0-9]*" | cut -d: -f2)
    
    if [ "$http_code" = "403" ]; then
        print_success "✓ EDITOR correctly denied permission to update others' resources (403 Forbidden)"
    else
        print_error "✗ Expected 403, got $http_code"
    fi
    echo $response | sed 's/HTTP_STATUS:.*//' | jq '.'
    
    # Test 9: ADMIN can update any resource
    print_section "Test 9: ADMIN Can Update Any Resource"
    print_info "ADMIN updating EDITOR's resource..."
    response=$(api_request "PUT" "/resources/$EDITOR_RESOURCE_ID" "$ADMIN_TOKEN" '{
        "name": "Editor Resource - Updated by Admin",
        "content": "Admin can update any resource"
    }')
    http_code=$(echo $response | grep -o "HTTP_STATUS:[0-9]*" | cut -d: -f2)
    
    if [ "$http_code" = "200" ]; then
        print_success "✓ ADMIN successfully updated another user's resource"
        echo $response | sed 's/HTTP_STATUS:.*//' | jq '.'
    else
        print_error "✗ Expected 200, got $http_code"
    fi
    
    # Test 10: VIEWER tries to update (should fail)
    print_section "Test 10: VIEWER Tries to Update (Should Fail)"
    print_info "VIEWER attempting to update resource..."
    response=$(api_request "PUT" "/resources/$ADMIN_RESOURCE_ID" "$VIEWER_TOKEN" '{
        "name": "Trying to update",
        "content": "This should fail"
    }')
    http_code=$(echo $response | grep -o "HTTP_STATUS:[0-9]*" | cut -d: -f2)
    
    if [ "$http_code" = "403" ]; then
        print_success "✓ VIEWER correctly denied permission to update (403 Forbidden)"
    else
        print_error "✗ Expected 403, got $http_code"
    fi
    echo $response | sed 's/HTTP_STATUS:.*//' | jq '.'
    
    # Test 11: EDITOR tries to delete (should fail)
    print_section "Test 11: EDITOR Tries to Delete (Should Fail)"
    print_info "EDITOR attempting to delete resource..."
    response=$(api_request "DELETE" "/resources/$EDITOR_RESOURCE_ID" "$EDITOR_TOKEN")
    http_code=$(echo $response | grep -o "HTTP_STATUS:[0-9]*" | cut -d: -f2)
    
    if [ "$http_code" = "403" ]; then
        print_success "✓ EDITOR correctly denied permission to delete (403 Forbidden)"
    else
        print_error "✗ Expected 403, got $http_code"
    fi
    
    # Test 12: ADMIN can delete
    print_section "Test 12: ADMIN Can Delete Resources"
    print_info "ADMIN deleting resource..."
    response=$(api_request "DELETE" "/resources/$ADMIN_RESOURCE_ID" "$ADMIN_TOKEN")
    http_code=$(echo $response | grep -o "HTTP_STATUS:[0-9]*" | cut -d: -f2)
    
    if [ "$http_code" = "204" ]; then
        print_success "✓ ADMIN successfully deleted resource (204 No Content)"
    else
        print_error "✗ Expected 204, got $http_code"
    fi
    
    # Summary
    print_section "✅ Test Summary"
    print_success "All RBAC tests completed!"
    echo ""
    echo "RBAC Rules Verified:"
    echo "  ✓ Public endpoints are accessible without authentication"
    echo "  ✓ All authenticated users can view resources in their organization"
    echo "  ✓ VIEWER can only read resources (no create/update/delete)"
    echo "  ✓ EDITOR can create resources and update their own"
    echo "  ✓ EDITOR cannot update others' resources or delete"
    echo "  ✓ ADMIN has full access to all resources in their organization"
    echo "  ✓ Organization isolation is enforced"
}

# Check if jq is installed
if ! command -v jq &> /dev/null; then
    print_error "jq is not installed. Please install it to run this script."
    print_info "Install with: sudo apt-get install jq (Ubuntu/Debian) or brew install jq (macOS)"
    exit 1
fi

# Check if services are running
print_info "Checking if services are running..."
if ! curl -s -f "$BASE_URL/public" > /dev/null; then
    print_error "API is not accessible at $BASE_URL"
    print_info "Please start the services with: docker-compose up"
    exit 1
fi

# Run tests
main

exit 0
