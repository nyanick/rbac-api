# 🔐 RBAC API with Keycloak, Spring Boot & PostgreSQL

A complete Role-Based Access Control (RBAC) system implementation using Keycloak for authentication/authorization, Spring Boot for the REST API, and PostgreSQL for data persistence.

## 📋 Table of Contents

- [Architecture Overview](#architecture-overview)
- [RBAC Model](#rbac-model)
- [Technology Stack](#technology-stack)
- [Prerequisites](#prerequisites)
- [Quick Start](#quick-start)
- [API Documentation](#api-documentation)
- [Testing the API](#testing-the-api)
- [RBAC Rules Implementation](#rbac-rules-implementation)
- [Security Configuration](#security-configuration)
- [Project Structure](#project-structure)
- [Environment Variables](#environment-variables)
- [Troubleshooting](#troubleshooting)

## 🏗️ Architecture Overview

```
┌─────────────────┐         ┌─────────────────┐         ┌─────────────────┐
│                 │         │                 │         │                 │
│   Keycloak      │◄────────┤  Spring Boot    │◄────────┤   PostgreSQL    │
│   (Auth Server) │  JWT    │  (Resource      │  JPA    │   (Database)    │
│                 │  Token  │   Server)       │         │                 │
└─────────────────┘         └─────────────────┘         └─────────────────┘
```

The system implements:
- **Authentication**: Keycloak issues JWT tokens after user login
- **Authorization**: Spring Boot validates JWT tokens and enforces RBAC rules
- **Data Persistence**: PostgreSQL stores business resources with organization isolation

## 🎭 RBAC Model

### Roles

| Role | Description | Permissions |
|------|-------------|-------------|
| `ROLE_ADMIN` | Administrator | Full access to all resources in their organization |
| `ROLE_EDITOR` | Content Editor | Create resources, modify their own resources, read all |
| `ROLE_VIEWER` | Read-only User | Read access only |

### RBAC Rules

1. **Organization Isolation**: Users can only access resources within their organization
2. **Role-Based Permissions**:
   - `VIEWER`: GET operations only
   - `EDITOR`: GET + POST + PUT (own resources only)
   - `ADMIN`: All operations (GET, POST, PUT, DELETE)
3. **Ownership**: Editors can only modify resources they created
4. **Hierarchical**: Admin rights supersede all other roles

### Keycloak → Spring Security Mapping

```yaml
Keycloak Realm Roles → JWT Token → Spring Security GrantedAuthority

ROLE_ADMIN (Keycloak)  → realm_access.roles → ROLE_ADMIN (Spring)
ROLE_EDITOR (Keycloak) → realm_access.roles → ROLE_EDITOR (Spring)
ROLE_VIEWER (Keycloak) → realm_access.roles → ROLE_VIEWER (Spring)
```

The mapping is handled by `KeycloakRoleConverter` in `SecurityConfig.java`.

## 🛠️ Technology Stack

- **Java**: 17
- **Spring Boot**: 3.2.2
  - Spring Web
  - Spring Security
  - Spring Data JPA
  - OAuth2 Resource Server
- **Keycloak**: 23.0.7
- **PostgreSQL**: 15
- **Maven**: 3.9+
- **Docker & Docker Compose**
- **Swagger/OpenAPI**: 3.0

## 📦 Prerequisites

- Docker & Docker Compose installed
- Java 17+ (for local development)
- Maven 3.9+ (for local development)
- cURL or Postman (for API testing)

## 🚀 Quick Start

### 1. Clone the repository

```bash
git clone <repository-url>
cd keycloak-rbac-project
```

### 2. Start all services

```bash
docker-compose up --build
```

This will start:
- **PostgreSQL** (port 5432) - Application database
- **Keycloak PostgreSQL** (internal) - Keycloak database
- **Keycloak** (port 8080) - Authentication server
- **Spring Boot API** (port 8081) - REST API

### 3. Wait for services to be ready

The startup takes approximately 1-2 minutes. You'll know it's ready when you see:

```
rbac-api        | Started RbacApiApplication in X.XXX seconds
rbac-keycloak   | Keycloak X.X.X started
```

### 4. Access the services

- **Keycloak Admin Console**: http://localhost:8080
  - Username: `admin`
  - Password: `admin`
- **API Swagger UI**: http://localhost:8081/swagger-ui.html
- **API Base URL**: http://localhost:8081/api

### 5. Test users (pre-configured)

| Username | Password | Role | Organization |
|----------|----------|------|--------------|
| admin@viasay.io | admin123 | ROLE_ADMIN | org-001 |
| editor@viasay.io | editor123 | ROLE_EDITOR | org-001 |
| viewer@viasay.io | viewer123 | ROLE_VIEWER | org-001 |

## 📚 API Documentation

### Base URL
```
http://localhost:8081/api
```

### Endpoints

| Method | Endpoint | Description | Required Role |
|--------|----------|-------------|---------------|
| GET | `/public` | Public endpoint (no auth) | None |
| GET | `/me` | Get current user info | Authenticated |
| GET | `/resources` | List all resources | VIEWER/EDITOR/ADMIN |
| GET | `/resources/{id}` | Get specific resource | VIEWER/EDITOR/ADMIN |
| POST | `/resources` | Create resource | EDITOR/ADMIN |
| PUT | `/resources/{id}` | Update resource | EDITOR/ADMIN* |
| DELETE | `/resources/{id}` | Delete resource | ADMIN |

*EDITOR can only update their own resources

### Interactive API Documentation

Visit **Swagger UI**: http://localhost:8081/swagger-ui.html

## 🧪 Testing the API

### Step 1: Obtain JWT Token

```bash
# Replace {USERNAME} and {PASSWORD} with one of the test users
curl -X POST "http://localhost:8080/realms/rbac-realm/protocol/openid-connect/token" \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "client_id=rbac-client" \
  -d "client_secret=rbac-client-secret-12345" \
  -d "grant_type=password" \
  -d "username=admin@viasay.io" \
  -d "password=admin123"
```

Response:
```json
{
  "access_token": "eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9...",
  "expires_in": 3600,
  "refresh_expires_in": 1800,
  "refresh_token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "token_type": "Bearer"
}
```

Save the `access_token` for subsequent requests.

### Step 2: Test Public Endpoint (No Auth)

```bash
curl -X GET "http://localhost:8081/api/public"
```

Expected Response:
```json
{
  "message": "This is a public endpoint accessible without authentication",
  "timestamp": "1707123456789"
}
```

### Step 3: Test User Info Endpoint

```bash
# Replace {TOKEN} with your access_token
curl -X GET "http://localhost:8081/api/me" \
  -H "Authorization: Bearer {TOKEN}"
```

Expected Response:
```json
{
  "sub": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
  "username": "admin@viasay.io",
  "email": "admin@viasay.io",
  "firstName": "Admin",
  "lastName": "User",
  "organizationId": "org-001",
  "roles": ["ROLE_ADMIN"]
}
```

### Step 4: Create a Resource (EDITOR or ADMIN)

```bash
curl -X POST "http://localhost:8081/api/resources" \
  -H "Authorization: Bearer {TOKEN}" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "My First Project",
    "content": "This is a test project content"
  }'
```

Expected Response:
```json
{
  "id": "123e4567-e89b-12d3-a456-426614174000",
  "name": "My First Project",
  "content": "This is a test project content",
  "ownerId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
  "organizationId": "org-001",
  "createdAt": "2024-02-05T10:30:00",
  "updatedAt": "2024-02-05T10:30:00"
}
```

### Step 5: List All Resources (Any authenticated user)

```bash
curl -X GET "http://localhost:8081/api/resources" \
  -H "Authorization: Bearer {TOKEN}"
```

### Step 6: Update a Resource (Owner or ADMIN)

```bash
curl -X PUT "http://localhost:8081/api/resources/{RESOURCE_ID}" \
  -H "Authorization: Bearer {TOKEN}" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Updated Project Name",
    "content": "Updated content"
  }'
```

### Step 7: Delete a Resource (ADMIN only)

```bash
curl -X DELETE "http://localhost:8081/api/resources/{RESOURCE_ID}" \
  -H "Authorization: Bearer {TOKEN}"
```

Expected Response: `204 No Content`

### Testing RBAC Restrictions

#### Test 1: VIEWER trying to create (should fail)

```bash
# Get token for viewer
TOKEN=$(curl -s -X POST "http://localhost:8080/realms/rbac-realm/protocol/openid-connect/token" \
  -d "client_id=rbac-client" \
  -d "client_secret=rbac-client-secret-12345" \
  -d "grant_type=password" \
  -d "username=viewer@viasay.io" \
  -d "password=viewer123" | jq -r '.access_token')

# Try to create (should return 403 Forbidden)
curl -X POST "http://localhost:8081/api/resources" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"name": "Test", "content": "Test"}'
```

#### Test 2: EDITOR trying to update another user's resource (should fail)

```bash
# 1. Admin creates a resource
# 2. Editor tries to update it (should return 403 Forbidden)
```

#### Test 3: EDITOR trying to delete (should fail)

```bash
# Get token for editor
TOKEN=$(curl -s -X POST "http://localhost:8080/realms/rbac-realm/protocol/openid-connect/token" \
  -d "client_id=rbac-client" \
  -d "client_secret=rbac-client-secret-12345" \
  -d "grant_type=password" \
  -d "username=editor@viasay.io" \
  -d "password=editor123" | jq -r '.access_token')

# Try to delete (should return 403 Forbidden)
curl -X DELETE "http://localhost:8081/api/resources/{RESOURCE_ID}" \
  -H "Authorization: Bearer $TOKEN"
```

## 🔒 RBAC Rules Implementation

### 1. Controller Level (@PreAuthorize)

Used for coarse-grained access control:

```java
@PreAuthorize("hasRole('ROLE_ADMIN')")
public void deleteResource(UUID id) { ... }
```

### 2. Service Level (Programmatic Checks)

Used for fine-grained business logic:

```java
// EDITOR can only update their own resources
if (securityUtils.isEditor() && !resource.getOwnerId().equals(userId)) {
    throw new ForbiddenException("You can only update your own resources");
}
```

### 3. Repository Level (Data Filtering)

Used to enforce organization isolation:

```java
List<Resource> findByOrganizationId(String organizationId);
Optional<Resource> findByIdAndOrganizationId(UUID id, String organizationId);
```

### Security Flow

```
1. Request arrives with JWT token
   ↓
2. Spring Security validates JWT (signature, expiration, issuer)
   ↓
3. KeycloakRoleConverter extracts roles from JWT
   ↓
4. @PreAuthorize checks role permissions
   ↓
5. SecurityUtils provides user context (organizationId, userId)
   ↓
6. Service layer enforces business rules
   ↓
7. Repository layer filters data by organization
   ↓
8. Response sent to client
```

## 🛡️ Security Configuration

### JWT Token Validation

The API validates:
- ✅ **Signature**: Using Keycloak's public key
- ✅ **Expiration**: Token must not be expired
- ✅ **Issuer**: Must match configured issuer URI
- ✅ **Claims**: Extracts roles and organizationId

### Error Responses

| Status Code | Description |
|-------------|-------------|
| 401 Unauthorized | Missing or invalid JWT token |
| 403 Forbidden | Valid token but insufficient permissions |
| 404 Not Found | Resource doesn't exist or wrong organization |

## 📁 Project Structure

```
keycloak-rbac-project/
├── src/
│   ├── main/
│   │   ├── java/com/viasay/rbac/
│   │   │   ├── RbacApiApplication.java
│   │   │   ├── config/
│   │   │   │   ├── SecurityConfig.java
│   │   │   │   └── OpenApiConfig.java
│   │   │   ├── controller/
│   │   │   │   ├── PublicController.java
│   │   │   │   └── ResourceController.java
│   │   │   ├── service/
│   │   │   │   └── ResourceService.java
│   │   │   │   └── ResourceServiceImpl.java
│   │   │   ├── repository/
│   │   │   │   └── ResourceRepository.java
│   │   │   ├── entity/
│   │   │   │   └── Resource.java
│   │   │   ├── dto/
│   │   │   │   ├── ResourceDto.java
│   │   │   │   └── UserInfoDto.java
│   │   │   ├── exception/
│   │   │   │   ├── GlobalExceptionHandler.java
│   │   │   │   ├── ResourceNotFoundException.java
│   │   │   │   ├── ForbiddenException.java
│   │   │   │   └── ErrorResponse.java
│   │   │   └── util/
│   │   │       └── SecurityUtils.java
│   │   └── resources/
│   │       └── application.yml
│   └── test/
│       └── java/com/viasay/rbac/
│           └── (test files)
├── keycloak/
│   └── realm-export.json
├── docker-compose.yml
├── Dockerfile
├── pom.xml
└── README.md
```

## 🌍 Environment Variables

### Spring Boot Application

| Variable | Default | Description |
|----------|---------|-------------|
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://localhost:5432/rbac_db` | PostgreSQL connection URL |
| `SPRING_DATASOURCE_USERNAME` | `rbac_user` | Database username |
| `SPRING_DATASOURCE_PASSWORD` | `rbac_password` | Database password |
| `SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_ISSUER_URI` | `http://localhost:8080/realms/rbac-realm` | Keycloak issuer URI |
| `SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_JWK_SET_URI` | `http://localhost:8080/realms/rbac-realm/protocol/openid-connect/certs` | JWK Set URI |

### Keycloak

| Variable | Default | Description |
|----------|---------|-------------|
| `KEYCLOAK_ADMIN` | `admin` | Keycloak admin username |
| `KEYCLOAK_ADMIN_PASSWORD` | `admin` | Keycloak admin password |
| `KC_DB` | `postgres` | Database type |
| `KC_DB_URL` | `jdbc:postgresql://keycloak-postgres:5432/keycloak` | Keycloak database URL |

## 🔧 Troubleshooting

### Issue: Services not starting

**Solution**: Ensure Docker has sufficient resources (4GB RAM minimum)

```bash
docker-compose down -v
docker-compose up --build
```

### Issue: Keycloak realm not imported

**Solution**: Check that `keycloak/realm-export.json` exists and restart Keycloak

```bash
docker-compose restart keycloak
```

### Issue: 401 Unauthorized errors

**Causes**:
1. Token expired (tokens expire after 1 hour)
2. Invalid token format
3. Keycloak not accessible from Spring Boot

**Solution**: 
- Obtain a fresh token
- Check token format: `Authorization: Bearer {token}`
- Verify Keycloak is running: `curl http://localhost:8080/health`

### Issue: 403 Forbidden errors

**Causes**:
1. User doesn't have required role
2. Trying to access another organization's resources
3. EDITOR trying to modify someone else's resource

**Solution**: Verify user roles and resource ownership

### Issue: Database connection errors

**Solution**: Wait for PostgreSQL to be fully ready

```bash
docker-compose logs postgres
```

## 🧹 Cleanup

Stop all services:
```bash
docker-compose down
```

Remove all data (volumes):
```bash
docker-compose down -v
```

## 📊 Database Schema

### Resources Table

```sql
CREATE TABLE resources (
    id UUID PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    content TEXT,
    owner_id VARCHAR(255) NOT NULL,
    organization_id VARCHAR(255) NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP
);

CREATE INDEX idx_resources_organization_id ON resources(organization_id);
CREATE INDEX idx_resources_owner_id ON resources(owner_id);
```

## 🎯 Key Implementation Choices

1. **@PreAuthorize vs Custom Filters**: Used `@PreAuthorize` for clarity and declarative security
2. **Service Layer RBAC**: Business rules enforced in service layer for testability
3. **Organization Isolation**: Repository layer ensures data isolation
4. **SecurityUtils**: Centralized helper for extracting JWT claims
5. **Global Exception Handler**: Consistent error responses across the API

## 📝 Additional Notes

- Tokens expire after 3600 seconds (1 hour)
- Refresh tokens can be used to obtain new access tokens
- All timestamps are in UTC
- UUIDs are used for all entity IDs
- Soft delete is not implemented (hard delete)
- Audit logging can be added via JPA auditing


**Built By Yanick Nde**
