# Assignment — User Management RESTful API

A production-ready User Management microservice built with **Java 21 LTS** and **Spring Boot 4.2.0** (`com.example.assignment`).

---

## 1. Project Overview & Architecture

### Tech Stack
| Component | Version / Technology |
| :--- | :--- |
| Language & Runtime | Java 21 LTS (records, pattern-matching `switch`, Stream API) |
| Framework | Spring Boot `4.2.0` (`spring-boot-starter-web`, `spring-boot-starter-validation`) |
| Object Mapping | MapStruct `1.6.3` + `lombok-mapstruct-binding:0.2.0` (Spring component model, `ReportingPolicy.ERROR`) |
| Utilities | Apache Commons Lang `3.22.0` (`ObjectUtils`, `StringUtils`), Lombok |
| Testing | JUnit 5, Mockito, `@WebMvcTest` (`spring-boot-starter-webmvc-test`), Instancio `6.2.2` |
| Build & Container | Maven Wrapper (`./mvnw` / `.\mvnw.cmd`), Multi-stage Docker (`eclipse-temurin:21-jre-alpine`) |
| CI/CD | GitHub Actions (`.github/workflows/ci.yml`) |

### Layered Architecture
```text
HTTP Request
   │
   ▼
Filter      (RequestLoggingFilter: X-Request-Id, MDC traceId/action, latency)
   │
   ▼
Controller  (UserController: /users, numeric path regex /{userId:\d+}, @Valid)
   │
   ▼
Service     (UserServiceImpl: business orchestration, key=value action logs)
   │
   ├──▶ Mapper      (UserMapper: MapStruct -> StringUtils trimming -> immutable UserResponse record)
   │
   ▼
Repository  (InMemoryUserRepository: ConcurrentHashMap + AtomicLong + capacity guard + defensive copies)
```

### Key Production Features
- **Thread-Safe Bounded In-Memory Store:** `InMemoryUserRepository` uses `ConcurrentHashMap<Long, User>` and `AtomicLong` with a configurable maximum capacity guard (`app.user-store.max-capacity`, default `10000`) returning `507 Insufficient Storage` when full, plus defensive copies on all reads/writes to prevent external state mutation.
- **Resilient Startup Data Seeder:** `UserDataSeeder` (`ApplicationRunner`) fetches initial users from `https://jsonplaceholder.typicode.com/users` using `RestClient` with a **2s connect timeout** and **3s read timeout**, verifies `200 OK` and a non-empty payload, advances the `AtomicLong` ID sequence to prevent collisions, and falls back to 3 local sample users on any timeout, non-200 status, empty payload, or network failure.
- **RFC 9457 `ProblemDetail` Error Handling:** `GlobalExceptionHandler` translates validation failures (`400` with `validationErrors`), malformed payloads (`400`), missing users/routes (`404`), capacity exhaustion (`507`), and unhandled errors (`500`) into standard `application/problem+json` responses.
- **Structured MDC Request & Action Logging:** `RequestLoggingFilter` propagates or generates an 8-character `traceId`, echoes `X-Request-Id` on every response, tags semantic actions (`GET_ALL_USERS`, `GET_USER_BY_ID`, `CREATE_USER`, `UPDATE_USER`, `DELETE_USER`), logs request/completion key=value metrics, and always clears `MDC` in a `finally` block.
- **Graceful Shutdown & Container-Aware JVM:** `server.shutdown: graceful` enabled in `application.yml`, and `Dockerfile` runs as a non-root user with `-XX:+UseContainerSupport`, `-XX:MaxRAMPercentage=75.0`, and `-XX:+HeapDumpOnOutOfMemoryError`.

---

## 2. Prerequisites

- **JDK 21+** (Eclipse Temurin / Amazon Corretto / OpenJDK 21)
- **Maven 3.9+** — optional; the included Maven Wrapper (`./mvnw` on Linux/macOS, `.\mvnw.cmd` on Windows) is recommended
- **Docker 24+** & **Docker Compose v2+** (for containerized builds and multi-environment deployment)

---

## 3. Build & Local Execution

### Clean Build & Package JAR
**Linux / macOS:**
```bash
./mvnw clean package
```

**Windows PowerShell:**
```powershell
.\mvnw.cmd clean package
```

This compiles the project (running Lombok → `lombok-mapstruct-binding` → MapStruct annotation processors in order), runs all tests, and produces `target/assignment-0.0.1-SNAPSHOT.jar`.

### Run Locally
**Using Maven:**
```bash
# Linux / macOS
./mvnw spring-boot:run

# Windows PowerShell
.\mvnw.cmd spring-boot:run
```

**Using the packaged JAR:**
```bash
java -jar target/assignment-0.0.1-SNAPSHOT.jar
```

The API starts on `http://localhost:8080` by default.

### Running with Spring Profiles (`dev`, `staging`, `prod`)
```bash
# Via Maven plugin
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev

# Via environment variable + JAR (Linux / macOS)
SPRING_PROFILES_ACTIVE=prod java -jar target/assignment-0.0.1-SNAPSHOT.jar
```

**Windows PowerShell:**
```powershell
$env:SPRING_PROFILES_ACTIVE = "dev"
java -jar target/assignment-0.0.1-SNAPSHOT.jar
```

---

## 4. Running Tests

### Run All Unit & Web Slice Tests
```bash
# Linux / macOS
./mvnw clean test

# Windows PowerShell
.\mvnw.cmd clean test
```

### Run Full Verification Lifecycle
```bash
# Linux / macOS
./mvnw clean verify

# Windows PowerShell
.\mvnw.cmd clean verify
```

### Testing Architecture
- **Instancio (`6.2.2`):** Tests use `@ExtendWith(InstancioExtension.class)` together with shared models in `src/test/java/com/example/assignment/testutil/UserTestModels.java` to generate randomized, schema-valid `User`, `UserRequest`, and `UserResponse` objects with reproducible seeds.
- **MapStruct Verification:** `UserMapperTest` and `UserServiceTest` instantiate the compiled `UserMapperImpl` via `Mappers.getMapper(UserMapper.class)` to verify compile-time unmapped-target checks, whitespace trimming (`StringUtils.trim`), and blank-to-null normalization (`StringUtils.trimToNull`).
- **Web Slice & Filter Tests:** `UserControllerTest` (`@WebMvcTest(UserController.class)`), `RequestLoggingFilterTest`, `UserDataSeederTest` (`MockRestServiceServer`), and `InMemoryUserRepositoryTest` verify HTTP routing, validation rules, `ProblemDetail` payloads, MDC cleanup, offline seeder fallback, capacity limits, and defensive copies.

---

## 5. Docker Build & Multi-Environment Deployment

### Build Docker Image
```bash
docker build -t assignment-api:latest .
```

**Multi-architecture build (for Linux `amd64` servers & Apple Silicon `arm64`):**
```bash
docker buildx build \
  --platform linux/amd64,linux/arm64 \
  -t your-registry/assignment-api:latest \
  --push .
```

### Configurable Environment Variables
| Environment Variable | Default | Description |
| :--- | :--- | :--- |
| `SPRING_PROFILES_ACTIVE` | *(default)* | Active Spring profile (`dev`, `staging`, `prod`). |
| `SERVER_PORT` | `8080` | HTTP port exposed by embedded Tomcat (`server.port`). |
| `APP_USER_STORE_MAX_CAPACITY` | `10000` | Maximum number of users allowed in `InMemoryUserRepository` (`app.user-store.max-capacity`). |
| `LOGGING_LEVEL_COM_EXAMPLE_ASSIGNMENT` | `DEBUG` | Log level for `com.example.assignment` (set to `INFO` in `prod`). |
| `JAVA_TOOL_OPTIONS` | *(set in Dockerfile)* | Additional JVM flags appended at startup (e.g., `-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0`). |

> **Note:** The `Dockerfile` already configures `-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=/tmp/heapdump.hprof` on the `ENTRYPOINT`.

### Run Container Across Environments

**Local / Development:**
```bash
docker run -d \
  --name assignment-dev \
  -p 8080:8080 \
  -e SPRING_PROFILES_ACTIVE=dev \
  assignment-api:latest
```

**Staging / Production (with resource limits & restart policy):**
```bash
docker run -d \
  --name assignment-prod \
  --restart unless-stopped \
  -p 8080:8080 \
  --memory="512m" \
  --cpus="1.0" \
  -e SPRING_PROFILES_ACTIVE=prod \
  -e APP_USER_STORE_MAX_CAPACITY=10000 \
  -e LOGGING_LEVEL_COM_EXAMPLE_ASSIGNMENT=INFO \
  -e JAVA_TOOL_OPTIONS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -XX:+HeapDumpOnOutOfMemoryError" \
  assignment-api:latest
```

**Using an `.env` file:**
```bash
docker run -d \
  --name assignment-api \
  -p 8080:8080 \
  --env-file .env \
  assignment-api:latest
```

### Docker Compose Example (`docker-compose.yml`)
Use `${ENV_VAR:-default}` syntax so the same Compose file works across `dev`, `staging`, and `prod`:

```yaml
services:
  assignment-api:
    build:
      context: .
      dockerfile: Dockerfile
    image: ${APP_IMAGE:-assignment-api:latest}
    container_name: ${CONTAINER_NAME:-assignment-api}
    restart: unless-stopped
    ports:
      - "${HOST_PORT:-8080}:${SERVER_PORT:-8080}"
    environment:
      SPRING_PROFILES_ACTIVE: ${SPRING_PROFILES_ACTIVE:-dev}
      SERVER_PORT: ${SERVER_PORT:-8080}
      APP_USER_STORE_MAX_CAPACITY: ${APP_USER_STORE_MAX_CAPACITY:-10000}
      LOGGING_LEVEL_COM_EXAMPLE_ASSIGNMENT: ${APP_LOG_LEVEL:-INFO}
      JAVA_TOOL_OPTIONS: ${JAVA_TOOL_OPTIONS:--XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0}
    deploy:
      resources:
        limits:
          cpus: "${CPU_LIMIT:-1.0}"
          memory: ${MEMORY_LIMIT:-512M}
```

### Health Verification & Structured Logs
Inspect structured MDC logs (`[assignment,<traceId>,<action>]`):
```bash
docker logs -f assignment-api
```

Verify the service is responding:
```bash
curl -i http://localhost:8080/users
```

---

## 6. API Reference & Sample `curl` Requests

### Endpoints Summary
| Method | Path | Description | Success Status | Error Statuses |
| :--- | :--- | :--- | :--- | :--- |
| `GET` | `/users` | List all users sorted by `id` | `200 OK` | `500` |
| `GET` | `/users/{userId}` | Get a user by numeric ID (`\d+`) | `200 OK` | `404` |
| `POST` | `/users` | Create a new user (returns `Location` header) | `201 Created` | `400`, `507` |
| `PUT` | `/users/{userId}` | Update an existing user by numeric ID (`\d+`) | `200 OK` | `400`, `404` |
| `DELETE` | `/users/{userId}` | Delete a user by numeric ID (`\d+`) | `204 No Content` | `404` |

### Sample `curl` Requests

**1. List all users (with custom `X-Request-Id` trace header):**
```bash
curl -i -H "X-Request-Id: trace-001" http://localhost:8080/users
```

**2. Get user by ID:**
```bash
curl -i http://localhost:8080/users/1
```

**3. Create a new user (`201 Created`):**
```bash
curl -i -X POST http://localhost:8080/users \
  -H "Content-Type: application/json" \
  -H "X-Request-Id: create-001" \
  -d '{
    "name": "Suda Chaiyaporn",
    "username": "suda_chaiyaporn.01",
    "email": "suda@example.com",
    "phone": "1-770-736-8031 x56442",
    "website": "hildegard.org"
  }'
```

**4. Update an existing user (`200 OK`):**
```bash
curl -i -X PUT http://localhost:8080/users/1 \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Nadia Lindholm",
    "username": "nlindholm",
    "email": "nadia.updated@example.com",
    "phone": "+46-8-555-0199",
    "website": "https://nordicfield.example"
  }'
```

**5. Delete a user (`204 No Content`):**
```bash
curl -i -X DELETE http://localhost:8080/users/1
```

**6. Validation error example (`400 Bad Request` — RFC 9457 `ProblemDetail`):**
```bash
curl -i -X POST http://localhost:8080/users \
  -H "Content-Type: application/json" \
  -d '{
    "name": "",
    "username": "bad user",
    "email": "not-an-email",
    "phone": "abc-phone",
    "website": "invalid_url"
  }'
```

**7. Not found / non-numeric ID example (`404 Not Found`):**
```bash
curl -i http://localhost:8080/users/9999
curl -i http://localhost:8080/users/abc
```
