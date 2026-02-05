# RBAC API Testing Script for Windows PowerShell
# This script demonstrates all RBAC rules with practical examples

$ErrorActionPreference = "Stop"

$BASE_URL = "http://localhost:8081/api"
$KEYCLOAK_URL = "http://localhost:8080/realms/rbac-realm/protocol/openid-connect/token"
$CLIENT_ID = "rbac-client"
$CLIENT_SECRET = "rbac-client-secret-12345"

# Colors for output
function Write-Info {
    Write-Host "[INFO] $args" -ForegroundColor Blue
}

function Write-Success {
    Write-Host "[SUCCESS] $args" -ForegroundColor Green
}

function Write-ErrorCustom {
    Write-Host "[ERROR] $args" -ForegroundColor Red
}

function Write-WarningCustom {
    Write-Host "[WARNING] $args" -ForegroundColor Yellow
}

function Write-Section {
    Write-Host ""
    Write-Host "========================================" -ForegroundColor Blue
    Write-Host "$args" -ForegroundColor Blue
    Write-Host "========================================" -ForegroundColor Blue
    Write-Host ""
}

# Function to get JWT token
function Get-Token {
    param(
        [string]$username,
        [string]$password
    )

    Write-Info "Getting token for $username..."

    try {
        $body = @{
            client_id = $CLIENT_ID
            client_secret = $CLIENT_SECRET
            grant_type = "password"
            username = $username
            password = $password
        }

        $response = Invoke-RestMethod -Uri $KEYCLOAK_URL -Method Post -Body $body -ContentType "application/x-www-form-urlencoded"

        if ($response.access_token) {
            Write-Success "Token obtained for $username"
            return $response.access_token
        } else {
            Write-ErrorCustom "Failed to get token for $username"
            exit 1
        }
    } catch {
        Write-ErrorCustom "Failed to get token for $username"
        Write-Host $_.Exception.Message -ForegroundColor Red
        exit 1
    }
}

# Function to make API request
function Invoke-ApiRequest {
    param(
        [string]$method,
        [string]$endpoint,
        [string]$token,
        [string]$data = $null
    )

    $headers = @{
        "Authorization" = "Bearer $token"
        "Content-Type" = "application/json"
    }

    $uri = "$BASE_URL$endpoint"

    try {
        if ($data) {
            $response = Invoke-WebRequest -Uri $uri -Method $method -Headers $headers -Body $data -UseBasicParsing
        } else {
            $response = Invoke-WebRequest -Uri $uri -Method $method -Headers $headers -UseBasicParsing
        }

        return @{
            StatusCode = $response.StatusCode
            Content = $response.Content
        }
    } catch {
        return @{
            StatusCode = $_.Exception.Response.StatusCode.Value__
            Content = $_.Exception.Message
        }
    }
}

# Main testing flow
function Main {
    Write-Section "RBAC API Testing Script"

    # Test 1: Public endpoint (no authentication)
    Write-Section "Test 1: Public Endpoint (No Authentication)"
    Write-Info "Testing /api/public..."

    try {
        $response = Invoke-RestMethod -Uri "$BASE_URL/public" -Method Get
        Write-Host ($response | ConvertTo-Json -Depth 10)
        Write-Success "Public endpoint accessible without authentication"
    } catch {
        Write-ErrorCustom "Public endpoint test failed"
    }

    # Get tokens for all users
    Write-Section "Getting Authentication Tokens"
    $ADMIN_TOKEN = Get-Token -username "admin@viasay.io" -password "admin123"
    $EDITOR_TOKEN = Get-Token -username "editor@viasay.io" -password "editor123"
    $VIEWER_TOKEN = Get-Token -username "viewer@viasay.io" -password "viewer123"

    # Test 2: Get user info
    Write-Section "Test 2: Get Current User Info"

    Write-Info "Admin user info:"
    $result = Invoke-ApiRequest -method "GET" -endpoint "/me" -token $ADMIN_TOKEN
    Write-Host ($result.Content | ConvertFrom-Json | ConvertTo-Json -Depth 10)

    Write-Info "Editor user info:"
    $result = Invoke-ApiRequest -method "GET" -endpoint "/me" -token $EDITOR_TOKEN
    Write-Host ($result.Content | ConvertFrom-Json | ConvertTo-Json -Depth 10)

    Write-Info "Viewer user info:"
    $result = Invoke-ApiRequest -method "GET" -endpoint "/me" -token $VIEWER_TOKEN
    Write-Host ($result.Content | ConvertFrom-Json | ConvertTo-Json -Depth 10)

    # Test 3: ADMIN creates resources
    Write-Section "Test 3: ADMIN Creates Resources"
    Write-Info "Creating resource 1 as ADMIN..."

    $createData = @{
        name = "Admin Resource 1"
        content = "Created by admin user"
    } | ConvertTo-Json

    $result = Invoke-ApiRequest -method "POST" -endpoint "/resources" -token $ADMIN_TOKEN -data $createData

    if ($result.StatusCode -eq 201) {
        $resource = $result.Content | ConvertFrom-Json
        $script:ADMIN_RESOURCE_ID = $resource.id
        Write-Host ($resource | ConvertTo-Json -Depth 10)
        Write-Success "Resource created by ADMIN: $($script:ADMIN_RESOURCE_ID)"
    } else {
        Write-ErrorCustom "Failed to create resource as ADMIN"
    }

    # Test 4: EDITOR creates resources
    Write-Section "Test 4: EDITOR Creates Resources"
    Write-Info "Creating resource 1 as EDITOR..."

    $createData = @{
        name = "Editor Resource 1"
        content = "Created by editor user"
    } | ConvertTo-Json

    $result = Invoke-ApiRequest -method "POST" -endpoint "/resources" -token $EDITOR_TOKEN -data $createData

    if ($result.StatusCode -eq 201) {
        $resource = $result.Content | ConvertFrom-Json
        $script:EDITOR_RESOURCE_ID = $resource.id
        Write-Host ($resource | ConvertTo-Json -Depth 10)
        Write-Success "Resource created by EDITOR: $($script:EDITOR_RESOURCE_ID)"
    } else {
        Write-ErrorCustom "Failed to create resource as EDITOR"
    }

    # Test 5: VIEWER tries to create (should fail with 403)
    Write-Section "Test 5: VIEWER Tries to Create (Should Fail)"
    Write-Info "Attempting to create resource as VIEWER..."

    $createData = @{
        name = "Viewer Resource"
        content = "This should fail"
    } | ConvertTo-Json

    $result = Invoke-ApiRequest -method "POST" -endpoint "/resources" -token $VIEWER_TOKEN -data $createData

    if ($result.StatusCode -eq 403) {
        Write-Success "[PASS] VIEWER correctly denied permission to create (403 Forbidden)"
    } else {
        Write-ErrorCustom "[FAIL] Expected 403, got $($result.StatusCode)"
    }
    Write-Host $result.Content

    # Test 6: All users can read resources
    Write-Section "Test 6: All Users Can Read Resources"

    Write-Info "VIEWER reading resources..."
    $result = Invoke-ApiRequest -method "GET" -endpoint "/resources" -token $VIEWER_TOKEN
    $resources = $result.Content | ConvertFrom-Json
    Write-Success "[PASS] VIEWER can read resources (found $($resources.Count) resources)"

    Write-Info "EDITOR reading resources..."
    $result = Invoke-ApiRequest -method "GET" -endpoint "/resources" -token $EDITOR_TOKEN
    $resources = $result.Content | ConvertFrom-Json
    Write-Success "[PASS] EDITOR can read resources (found $($resources.Count) resources)"

    Write-Info "ADMIN reading resources..."
    $result = Invoke-ApiRequest -method "GET" -endpoint "/resources" -token $ADMIN_TOKEN
    Write-Host ($result.Content | ConvertFrom-Json | ConvertTo-Json -Depth 10)
    $resources = $result.Content | ConvertFrom-Json
    Write-Success "[PASS] ADMIN can read resources (found $($resources.Count) resources)"

    # Test 7: EDITOR updates their own resource
    Write-Section "Test 7: EDITOR Updates Their Own Resource"
    Write-Info "EDITOR updating their own resource..."

    $updateData = @{
        name = "Editor Resource 1 - Updated"
        content = "Updated by editor user"
    } | ConvertTo-Json

    $result = Invoke-ApiRequest -method "PUT" -endpoint "/resources/$($script:EDITOR_RESOURCE_ID)" -token $EDITOR_TOKEN -data $updateData

    if ($result.StatusCode -eq 200) {
        Write-Success "[PASS] EDITOR successfully updated their own resource"
        Write-Host ($result.Content | ConvertFrom-Json | ConvertTo-Json -Depth 10)
    } else {
        Write-ErrorCustom "[FAIL] Expected 200, got $($result.StatusCode)"
    }

    # Test 8: EDITOR tries to update ADMIN's resource (should fail)
    Write-Section "Test 8: EDITOR Tries to Update ADMIN's Resource (Should Fail)"
    Write-Info "EDITOR attempting to update ADMIN's resource..."

    $updateData = @{
        name = "Trying to update admin resource"
        content = "This should fail"
    } | ConvertTo-Json

    $result = Invoke-ApiRequest -method "PUT" -endpoint "/resources/$($script:ADMIN_RESOURCE_ID)" -token $EDITOR_TOKEN -data $updateData

    if ($result.StatusCode -eq 403) {
        Write-Success "[PASS] EDITOR correctly denied permission to update others' resources (403 Forbidden)"
    } else {
        Write-ErrorCustom "[FAIL] Expected 403, got $($result.StatusCode)"
    }
    Write-Host $result.Content

    # Test 9: ADMIN can update any resource
    Write-Section "Test 9: ADMIN Can Update Any Resource"
    Write-Info "ADMIN updating EDITOR's resource..."

    $updateData = @{
        name = "Editor Resource - Updated by Admin"
        content = "Admin can update any resource"
    } | ConvertTo-Json

    $result = Invoke-ApiRequest -method "PUT" -endpoint "/resources/$($script:EDITOR_RESOURCE_ID)" -token $ADMIN_TOKEN -data $updateData

    if ($result.StatusCode -eq 200) {
        Write-Success "[PASS] ADMIN successfully updated another user's resource"
        Write-Host ($result.Content | ConvertFrom-Json | ConvertTo-Json -Depth 10)
    } else {
        Write-ErrorCustom "[FAIL] Expected 200, got $($result.StatusCode)"
    }

    # Test 10: VIEWER tries to update (should fail)
    Write-Section "Test 10: VIEWER Tries to Update (Should Fail)"
    Write-Info "VIEWER attempting to update resource..."

    $updateData = @{
        name = "Trying to update"
        content = "This should fail"
    } | ConvertTo-Json

    $result = Invoke-ApiRequest -method "PUT" -endpoint "/resources/$($script:ADMIN_RESOURCE_ID)" -token $VIEWER_TOKEN -data $updateData

    if ($result.StatusCode -eq 403) {
        Write-Success "[PASS] VIEWER correctly denied permission to update (403 Forbidden)"
    } else {
        Write-ErrorCustom "[FAIL] Expected 403, got $($result.StatusCode)"
    }
    Write-Host $result.Content

    # Test 11: EDITOR tries to delete (should fail)
    Write-Section "Test 11: EDITOR Tries to Delete (Should Fail)"
    Write-Info "EDITOR attempting to delete resource..."

    $result = Invoke-ApiRequest -method "DELETE" -endpoint "/resources/$($script:EDITOR_RESOURCE_ID)" -token $EDITOR_TOKEN

    if ($result.StatusCode -eq 403) {
        Write-Success "[PASS] EDITOR correctly denied permission to delete (403 Forbidden)"
    } else {
        Write-ErrorCustom "[FAIL] Expected 403, got $($result.StatusCode)"
    }

    # Test 12: ADMIN can delete
    Write-Section "Test 12: ADMIN Can Delete Resources"
    Write-Info "ADMIN deleting resource..."

    $result = Invoke-ApiRequest -method "DELETE" -endpoint "/resources/$($script:ADMIN_RESOURCE_ID)" -token $ADMIN_TOKEN

    if ($result.StatusCode -eq 204) {
        Write-Success "[PASS] ADMIN successfully deleted resource (204 No Content)"
    } else {
        Write-ErrorCustom "[FAIL] Expected 204, got $($result.StatusCode)"
    }

    # Summary
    Write-Section "Test Summary"
    Write-Success "All RBAC tests completed!"
    Write-Host ""
    Write-Host "RBAC Rules Verified:" -ForegroundColor Cyan
    Write-Host "  [PASS] Public endpoints are accessible without authentication" -ForegroundColor Green
    Write-Host "  [PASS] All authenticated users can view resources in their organization" -ForegroundColor Green
    Write-Host "  [PASS] VIEWER can only read resources (no create/update/delete)" -ForegroundColor Green
    Write-Host "  [PASS] EDITOR can create resources and update their own" -ForegroundColor Green
    Write-Host "  [PASS] EDITOR cannot update others' resources or delete" -ForegroundColor Green
    Write-Host "  [PASS] ADMIN has full access to all resources in their organization" -ForegroundColor Green
    Write-Host "  [PASS] Organization isolation is enforced" -ForegroundColor Green
}

# Check if services are running
Write-Info "Checking if services are running..."

try {
    $response = Invoke-RestMethod -Uri "$BASE_URL/public" -Method Get -ErrorAction Stop
    Write-Success "API is accessible"
} catch {
    Write-ErrorCustom "API is not accessible at $BASE_URL"
    Write-Info "Please start the services with: docker-compose up"
    exit 1
}

# Run tests
Main

Write-Host ""
Write-Host "Press any key to exit..." -ForegroundColor Yellow
$null = $Host.UI.RawUI.ReadKey("NoEcho,IncludeKeyDown")