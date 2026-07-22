# TripSplit

A Spring Boot application for splitting expenses with friends, groups, and travel companions.

## Tech Stack

- **Java 21** - Modern Java features including records, pattern matching, and sealed classes
- **Spring Boot 3.5** - Production-ready framework
- **Maven** - Build and dependency management
- **PostgreSQL** - Primary database
- **Spring Data JPA** - Database access and ORM
- **Spring Security** - Authentication and authorization
- **JWT** - Token-based authentication (to be implemented)
- **Lombok** - Boilerplate code reduction
- **Bean Validation** - Input validation
- **SpringDoc OpenAPI** - API documentation (Swagger UI)
- **Flyway** - Database migrations

## Prerequisites

- JDK 21 or later
- Maven 3.9+
- PostgreSQL 16+

## Getting Started

### 1. Clone the repository

```bash
git clone <repository-url>
cd tripsplit
```

### 2. Configure the database

Create a PostgreSQL database:

```sql
CREATE DATABASE tripsplit;
```

### 3. Configure environment variables

Set the following environment variables (or use defaults):

| Variable | Default | Description |
|----------|---------|-------------|
| `DB_USERNAME` | `postgres` | Database username |
| `DB_PASSWORD` | `postgres` | Database password |
| `JWT_SECRET` | *(default secret)* | JWT signing key |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:3000,http://localhost:5173` | Allowed CORS origins |

### 4. Build and run

```bash
# Build the project
mvn clean install

# Run with default profile
mvn spring-boot:run

# Run with dev profile
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

### 5. Access the API

| Endpoint | Description |
|----------|-------------|
| `http://localhost:8080/api/v1/health` | Health check |
| `http://localhost:8080/api/v1/swagger-ui.html` | Swagger UI |
| `http://localhost:8080/api/v1/api-docs` | OpenAPI spec (JSON) |

## Project Structure

```
src/main/java/com/tripsplit/
├── config/          # Application configuration (CORS, OpenAPI, Validation)
├── constants/       # Application-wide constants
├── controller/      # REST controllers
├── dto/
│   ├── request/     # Request DTOs
│   └── response/    # Response DTOs
├── entity/          # JPA entities
├── exception/       # Custom exceptions and global handler
├── mapper/          # Entity-to-DTO mapping interfaces
├── repository/      # Spring Data JPA repositories
├── security/        # Security configuration and JWT utilities
└── service/
    └── impl/        # Service implementations

src/main/resources/
├── db/migration/    # Flyway migration scripts
├── messages/        # i18n validation messages
└── application.yml  # Application configuration
```

## Available Profiles

| Profile | Description |
|---------|-------------|
| `default` | Production-like configuration with PostgreSQL |
| `dev` | Development mode with SQL logging and Hibernate DDL auto-update |
| `test` | Test mode using H2 in-memory database |

## API Response Format

All API responses follow a consistent format:

### Success Response

```json
{
  "success": true,
  "message": "Operation completed successfully",
  "data": { ... },
  "timestamp": "2026-07-22T12:00:00Z",
  "path": "/api/v1/resource"
}
```

### Error Response

```json
{
  "success": false,
  "message": "Error description",
  "errors": { "field1": ["error message"] },
  "timestamp": "2026-07-22T12:00:00Z",
  "path": "/api/v1/resource"
}
```

## Development

### Code Style

- Follow standard Java conventions
- Use Lombok annotations to reduce boilerplate
- Write meaningful DTOs with Bean Validation annotations
- Keep controllers thin; business logic belongs in services

### Adding a new entity

1. Create the JPA entity in `entity/`
2. Create the repository interface in `repository/`
3. Create request/response DTOs in `dto/request/` and `dto/response/`
4. Create the service interface and implementation
5. Create the REST controller
6. Create the Flyway migration script in `db/migration/`

## License

MIT
