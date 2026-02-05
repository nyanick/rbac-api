# 🚀 Quick Start Guide

This guide will get you up and running with the RBAC API in less than 5 minutes.

## Prerequisites

- Docker and Docker Compose installed
- Terminal/Command line access

## Step-by-Step Setup

### 1. Start the Services

```bash
docker-compose up --build
```

Wait approximately 1-2 minutes for all services to start. You'll see:
```
rbac-keycloak   | Keycloak 23.0.7 started
rbac-api        | Started RbacApiApplication
```

### 2. Verify Services are Running

Open these URLs in your browser:

- **Keycloak Admin**: http://localhost:8080 (admin/admin)
- **API Swagger UI**: http://localhost:8081/swagger-ui.html
- **API Health**: http://localhost:8081/actuator/health

### 3. Get Your First Token

```bash
curl -X POST "http://localhost:8080/realms/rbac-realm/protocol/openid-connect/token" \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "client_id=rbac-client" \
  -d "client_secret=rbac-client-secret-12345" \
  -d "grant_type=password" \
  -d "username=admin@company.com" \
  -d "password=admin123" \
  | jq -r '.access_token'
```

Copy the token (it's a long string starting with `eyJ...`)

### 4. Make Your First API Call

Replace `{TOKEN}` with your token:

```bash
curl -X GET "http://localhost:8081/api/me" \
  -H "Authorization: Bearer {TOKEN}"
```

You should see your user information!

### 5. Create a Resource

```bash
curl -X POST "http://localhost:8081/api/resources" \
  -H "Authorization: Bearer {TOKEN}" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "My First Project",
    "content": "This is amazing!"
  }'
```

### 6. List All Resources

```bash
curl -X GET "http://localhost:8081/api/resources" \
  -H "Authorization: Bearer {TOKEN}"
```

## Test Users

| Username | Password | Role |
|----------|----------|------|
| admin@company.com | admin123 | ADMIN |
| editor@company.com | editor123 | EDITOR |
| viewer@company.com | viewer123 | VIEWER |

## Automated Testing

Run the comprehensive test suite:

```bash
chmod +x test-api.sh
./test-api.sh
```

This will test all RBAC rules automatically!

## Using Postman

1. Import `RBAC-API.postman_collection.json` into Postman
2. Run "Get Admin Token" from the Authentication folder
3. Try the different endpoints with different user roles

## Stopping the Services

```bash
docker-compose down
```

To remove all data:
```bash
docker-compose down -v
```

## Troubleshooting

**Services won't start?**
- Check Docker has at least 4GB RAM
- Ensure ports 8080, 8081, 5432 are not in use

**Can't get a token?**
- Wait 60 seconds after starting - Keycloak takes time to initialize
- Check Keycloak is running: `docker-compose logs keycloak`

**401 Unauthorized?**
- Your token expired (tokens last 1 hour)
- Get a fresh token

**403 Forbidden?**
- You're using the wrong role (e.g., VIEWER trying to create)
- Check your role with `/api/me`

## Next Steps

- Read the full [README.md](README.md) for detailed documentation
- Explore the Swagger UI at http://localhost:8081/swagger-ui.html
- Check the code in `src/main/java/com/viasay/rbac/`
- Review RBAC rules in the README

## Architecture

```
┌──────────┐      ┌─────────────┐      ┌────────────┐
│ Keycloak │ JWT  │ Spring Boot │ JPA  │ PostgreSQL │
│  :8080   │─────▶│    :8081    │─────▶│   :5432    │
└──────────┘      └─────────────┘      └────────────┘
```

Happy coding! 🎉
